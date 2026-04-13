package internal.task.Service;

import internal.common.dto.PagedResponse;
import internal.common.exception.BadRequestException;
import internal.common.exception.ErrorCode;
import internal.common.exception.ForbiddenException;
import internal.common.exception.ResourceNotFoundException;
import internal.project.Entity.Project;
import internal.project.Repository.ProjectRepository;
import internal.task.DTOs.TaskCreateDto;
import internal.task.DTOs.TaskResponseDto;
import internal.task.DTOs.TaskUpdateDto;
import internal.task.Entity.Task;
import internal.task.Enums.Priority;
import internal.task.Enums.Status;
import internal.task.Repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Task lifecycle: list/filter within a project, create (owner-only), update/delete (owner or creator).
 * Status/priority strings are validated against {@link Status} and {@link Priority} enum names.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class TaskService {

    private static final Logger log = LoggerFactory.getLogger(TaskService.class);

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;

    public PagedResponse<TaskResponseDto> listForProject(UUID projectId, String status, UUID assigneeId,
                                                         int page, int limit) {
        Status statusFilter = parseOptionalStatusFilter(status);
        log.debug("task list projectId={} statusFilter={} assigneeFilter={} page={} limit={}",
                projectId, statusFilter, assigneeId, page, limit);
        projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PROJECT_NOT_FOUND,
                        "No project exists with id " + projectId + "."));
        Page<Task> result = taskRepository.pageByProjectAndFilters(
                projectId,
                statusFilter,
                assigneeId,
                PageRequest.of(page, limit, Sort.by(Sort.Direction.DESC, "createdAt")));
        List<TaskResponseDto> items = result.stream().map(this::toDto).collect(Collectors.toList());
        log.debug("task list result projectId={} totalElements={} pageSize={}", projectId, result.getTotalElements(), items.size());
        return PagedResponse.of(items, result.getNumber(), result.getSize(), result.getTotalElements());
    }

    public TaskResponseDto create(UUID currentUserId, UUID projectId, TaskCreateDto dto) {
        log.debug("task create requested projectId={} userId={}", projectId, currentUserId);
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PROJECT_NOT_FOUND,
                        "No project exists with id " + projectId + "."));
        if (!project.getOwnerId().equals(currentUserId)) {
            log.warn("task create denied (not project owner) projectId={} userId={}", projectId, currentUserId);
            throw new ForbiddenException(ErrorCode.TASK_CREATE_FORBIDDEN,
                    "Only the project owner can create tasks on this project.");
        }
        Status status = parseStatusForCreate(dto.getStatus());
        Priority priority = parsePriorityForCreate(dto.getPriority());
        Task t = Task.builder()
                .title(dto.getTitle())
                .description(dto.getDescription())
                .status(status)
                .priority(priority)
                .projectId(projectId)
                .assigneeId(dto.getAssigneeId())
                .creatorId(currentUserId)
                .dueDate(dto.getDueDate())
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        try {
            Task saved = taskRepository.save(t);
            log.info("task created taskId={} projectId={} creatorId={}", saved.getId(), projectId, currentUserId);
            return toDto(saved);
        } catch (Exception e) {
            log.error("task create save failed projectId={} userId={}", projectId, currentUserId, e);
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED,
                    "Could not save the task. Check field values and try again.", e);
        }
    }

    public TaskResponseDto patchUpdate(UUID currentUserId, UUID taskId, TaskUpdateDto dto) {
        log.debug("task patch requested taskId={} userId={}", taskId, currentUserId);
        Task t = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.TASK_NOT_FOUND,
                        "No task exists with id " + taskId + "."));
        Project project = projectRepository.findById(t.getProjectId())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PROJECT_NOT_FOUND,
                        "No project exists with id " + t.getProjectId() + " for this task."));

        boolean isOwner = project.getOwnerId().equals(currentUserId);
        boolean isCreator = t.getCreatorId() != null && t.getCreatorId().equals(currentUserId);
        if (!isOwner && !isCreator) {
            log.warn("task patch denied taskId={} userId={}", taskId, currentUserId);
            throw new ForbiddenException(ErrorCode.TASK_UPDATE_FORBIDDEN,
                    "Only the project owner or the task creator can update this task.");
        }

        if (dto.getTitle() != null) {
            t.setTitle(dto.getTitle());
        }
        if (dto.getDescription() != null) {
            t.setDescription(dto.getDescription());
        }
        if (dto.getStatus() != null) {
            t.setStatus(parseStatusForUpdate(dto.getStatus()));
        }
        if (dto.getPriority() != null) {
            t.setPriority(parsePriorityForUpdate(dto.getPriority()));
        }
        if (dto.getAssigneeId() != null) {
            t.setAssigneeId(dto.getAssigneeId());
        }
        if (dto.getDueDate() != null) {
            t.setDueDate(dto.getDueDate());
        }
        t.setUpdatedAt(Instant.now());
        try {
            Task saved = taskRepository.save(t);
            log.info("task updated taskId={} projectId={}", saved.getId(), saved.getProjectId());
            return toDto(saved);
        } catch (Exception e) {
            log.error("task patch save failed taskId={} userId={}", taskId, currentUserId, e);
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED,
                    "Could not update the task. Check field values and try again.", e);
        }
    }

    public void delete(UUID currentUserId, UUID taskId) {
        log.debug("task delete requested taskId={} userId={}", taskId, currentUserId);
        Task t = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.TASK_NOT_FOUND,
                        "No task exists with id " + taskId + "."));
        Project project = projectRepository.findById(t.getProjectId())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PROJECT_NOT_FOUND,
                        "No project exists with id " + t.getProjectId() + " for this task."));

        boolean isOwner = project.getOwnerId().equals(currentUserId);
        boolean isCreator = t.getCreatorId() != null && t.getCreatorId().equals(currentUserId);
        if (!isOwner && !isCreator) {
            log.warn("task delete denied taskId={} userId={}", taskId, currentUserId);
            throw new ForbiddenException(ErrorCode.TASK_DELETE_FORBIDDEN,
                    "Only the project owner or the task creator can delete this task.");
        }
        try {
            taskRepository.delete(t);
            log.info("task deleted taskId={} projectId={}", taskId, t.getProjectId());
        } catch (Exception e) {
            log.error("task delete failed taskId={} userId={}", taskId, currentUserId, e);
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED,
                    "Could not delete the task. It may have already been removed.", e);
        }
    }

    /**
     * Query param {@code status} is optional; when present it must match a {@link Status} enum name.
     */
    private static Status parseOptionalStatusFilter(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Status.valueOf(raw.trim());
        } catch (IllegalArgumentException e) {
            log.warn("task list invalid status filter value='{}'", raw);
            throw new BadRequestException(ErrorCode.TASK_VALIDATION_INVALID_STATUS,
                    "Invalid task status '" + raw + "'. Allowed values: TODO, IN_PROGRESS, DONE.", e);
        }
    }

    private static Status parseStatusForCreate(String raw) {
        if (raw == null || raw.isBlank()) {
            return Status.TODO;
        }
        try {
            return Status.valueOf(raw.trim());
        } catch (IllegalArgumentException e) {
            log.warn("task validation invalid status value='{}'", raw);
            throw new BadRequestException(ErrorCode.TASK_VALIDATION_INVALID_STATUS,
                    "Invalid task status '" + raw + "'. Allowed values: TODO, IN_PROGRESS, DONE.", e);
        }
    }

    private static Priority parsePriorityForCreate(String raw) {
        if (raw == null || raw.isBlank()) {
            return Priority.MEDIUM;
        }
        try {
            return Priority.valueOf(raw.trim());
        } catch (IllegalArgumentException e) {
            log.warn("task validation invalid priority value='{}'", raw);
            throw new BadRequestException(ErrorCode.TASK_VALIDATION_INVALID_PRIORITY,
                    "Invalid task priority '" + raw + "'. Allowed values: LOW, MEDIUM, HIGH.", e);
        }
    }

    private static Status parseStatusForUpdate(String raw) {
        try {
            return Status.valueOf(raw.trim());
        } catch (IllegalArgumentException e) {
            log.warn("task validation invalid status (update) value='{}'", raw);
            throw new BadRequestException(ErrorCode.TASK_VALIDATION_INVALID_STATUS,
                    "Invalid task status '" + raw + "'. Allowed values: TODO, IN_PROGRESS, DONE.", e);
        }
    }

    private static Priority parsePriorityForUpdate(String raw) {
        try {
            return Priority.valueOf(raw.trim());
        } catch (IllegalArgumentException e) {
            log.warn("task validation invalid priority (update) value='{}'", raw);
            throw new BadRequestException(ErrorCode.TASK_VALIDATION_INVALID_PRIORITY,
                    "Invalid task priority '" + raw + "'. Allowed values: LOW, MEDIUM, HIGH.", e);
        }
    }

    private TaskResponseDto toDto(Task t) {
        return TaskResponseDto.builder()
                .id(t.getId())
                .title(t.getTitle())
                .description(t.getDescription())
                .status(t.getStatus())
                .priority(t.getPriority())
                .projectId(t.getProjectId())
                .assigneeId(t.getAssigneeId())
                .creatorId(t.getCreatorId())
                .dueDate(t.getDueDate())
                .createdAt(t.getCreatedAt())
                .updatedAt(t.getUpdatedAt())
                .build();
    }
}
