package internal.project.Service;

import internal.common.dto.PagedResponse;
import internal.common.exception.BadRequestException;
import internal.common.exception.ErrorCode;
import internal.common.exception.ForbiddenException;
import internal.common.exception.ResourceNotFoundException;
import internal.project.DTOs.AssigneeTaskCountDto;
import internal.project.DTOs.ProjectCreateDto;
import internal.project.DTOs.ProjectResponseDto;
import internal.project.DTOs.ProjectStatsDto;
import internal.project.DTOs.TaskSummaryDto;
import internal.project.Entity.Project;
import internal.project.Repository.ProjectRepository;
import internal.task.Entity.Task;
import internal.task.Repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import internal.task.Enums.Status;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Domain logic for projects: ownership checks for mutating operations, merged list view (owned + assigned),
 * and mapping entities to {@link internal.project.DTOs.ProjectResponseDto} with optional {@link internal.project.DTOs.TaskSummaryDto} lists.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ProjectService {

    private static final Logger log = LoggerFactory.getLogger(ProjectService.class);

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;

    public ProjectResponseDto create(UUID ownerId, ProjectCreateDto dto) {
        log.debug("project create requested ownerId={}", ownerId);
        try {
            Project p = Project.builder()
                    .name(dto.getName())
                    .description(dto.getDescription())
                    .ownerId(ownerId)
                    .createdAt(Instant.now())
                    .build();
            Project saved = projectRepository.save(p);
            log.info("project created projectId={} ownerId={}", saved.getId(), ownerId);
            return toDto(saved, List.of());
        } catch (Exception e) {
            log.error("project create failed ownerId={}", ownerId, e);
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED,
                    "Could not create the project. Check the name and description, then try again.", e);
        }
    }

    /**
     * Paginated view of projects the user owns or is assigned to (via tasks). Ordering is stable within the merged set.
     */
    public PagedResponse<ProjectResponseDto> listForUserPaged(UUID userId, int page, int limit) {
        log.debug("project list paged userId={} page={} limit={}", userId, page, limit);
        try {
            List<ProjectResponseDto> all = buildMergedProjectDtos(userId);
            long total = all.size();
            int from = page * limit;
            if (from >= total) {
                log.debug("project list paged empty page userId={} total={}", userId, total);
                return PagedResponse.of(List.of(), page, limit, total);
            }
            int to = (int) Math.min(from + limit, total);
            log.debug("project list paged userId={} total={} returning={}", userId, total, to - from);
            return PagedResponse.of(all.subList(from, to), page, limit, total);
        } catch (Exception e) {
            log.error("project list paged failed userId={}", userId, e);
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED,
                    "Could not load projects for the current user.", e);
        }
    }

    /**
     * Task counts for reporting: grouped by {@link Status} name and by assignee (null = unassigned bucket).
     */
    public ProjectStatsDto getProjectStats(UUID projectId) {
        log.debug("project stats requested projectId={}", projectId);
        projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PROJECT_NOT_FOUND,
                        "No project exists with id " + projectId + "."));

        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (Object[] row : taskRepository.countTasksGroupedByStatus(projectId)) {
            Status st = (Status) row[0];
            Long cnt = (Long) row[1];
            byStatus.put(st.name(), cnt);
        }

        List<AssigneeTaskCountDto> byAssignee = new ArrayList<>();
        for (Object[] row : taskRepository.countTasksGroupedByAssignee(projectId)) {
            UUID assigneeId = (UUID) row[0];
            Long cnt = (Long) row[1];
            byAssignee.add(new AssigneeTaskCountDto(assigneeId, cnt));
        }
        byAssignee.sort(Comparator.comparingLong(AssigneeTaskCountDto::taskCount).reversed());

        log.debug("project stats computed projectId={} statusBuckets={} assigneeBuckets={}",
                projectId, byStatus.size(), byAssignee.size());
        return new ProjectStatsDto(projectId, byStatus, byAssignee);
    }

    private List<ProjectResponseDto> buildMergedProjectDtos(UUID userId) {
        List<Project> owned = projectRepository.findByOwnerId(userId);

        List<UUID> projectIdsFromTasks = taskRepository.findByAssigneeId(userId)
                .stream()
                .map(Task::getProjectId)
                .distinct()
                .collect(Collectors.toList());

        List<Project> assignedProjects = projectRepository.findAllById(projectIdsFromTasks);

        var merged = owned.stream()
                .collect(Collectors.toMap(Project::getId, p -> p));
        assignedProjects.forEach(p -> merged.putIfAbsent(p.getId(), p));

        return merged.values().stream()
                .map(p -> toDto(p, null))
                .collect(Collectors.toList());
    }

    public ProjectResponseDto getWithTasks(UUID projectId) {
        log.debug("project get with tasks projectId={}", projectId);
        Project p = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PROJECT_NOT_FOUND,
                        "No project exists with id " + projectId + "."));
        try {
            List<Task> tasks = taskRepository.findByProjectId(projectId);
            List<TaskSummaryDto> taskDtos = tasks.stream().map(this::taskToSummary).collect(Collectors.toList());
            log.debug("project get with tasks loaded projectId={} taskCount={}", projectId, taskDtos.size());
            return toDto(p, taskDtos);
        } catch (Exception e) {
            log.error("project get with tasks failed projectId={}", projectId, e);
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED,
                    "Could not load tasks for project " + projectId + ".", e);
        }
    }

    public ProjectResponseDto patchUpdate(UUID projectId, UUID userId, ProjectCreateDto dto) {
        log.debug("project patch requested projectId={} userId={}", projectId, userId);
        Project p = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PROJECT_NOT_FOUND,
                        "No project exists with id " + projectId + "."));
        if (!p.getOwnerId().equals(userId)) {
            log.warn("project patch denied (not owner) projectId={} userId={}", projectId, userId);
            throw new ForbiddenException(ErrorCode.PROJECT_ACCESS_DENIED,
                    "Only the project owner can update project settings.");
        }
        if (dto.getName() != null && !dto.getName().isBlank()) {
            p.setName(dto.getName());
        }
        if (dto.getDescription() != null) {
            p.setDescription(dto.getDescription());
        }
        try {
            Project saved = projectRepository.save(p);
            log.info("project updated projectId={} ownerId={}", saved.getId(), userId);
            return toDto(saved, null);
        } catch (Exception e) {
            log.error("project patch save failed projectId={} userId={}", projectId, userId, e);
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED,
                    "Could not update the project. Check field values and try again.", e);
        }
    }

    public void delete(UUID projectId, UUID userId) {
        log.debug("project delete requested projectId={} userId={}", projectId, userId);
        Project p = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PROJECT_NOT_FOUND,
                        "No project exists with id " + projectId + "."));
        if (!p.getOwnerId().equals(userId)) {
            log.warn("project delete denied (not owner) projectId={} userId={}", projectId, userId);
            throw new ForbiddenException(ErrorCode.PROJECT_ACCESS_DENIED,
                    "Only the project owner can delete this project.");
        }
        try {
            projectRepository.delete(p);
            log.info("project deleted projectId={} ownerId={}", projectId, userId);
        } catch (Exception e) {
            log.error("project delete failed projectId={} userId={}", projectId, userId, e);
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED,
                    "Could not delete the project. It may still have dependent data.", e);
        }
    }

    private ProjectResponseDto toDto(Project p, List<TaskSummaryDto> tasks) {
        return ProjectResponseDto.builder()
                .id(p.getId())
                .name(p.getName())
                .description(p.getDescription())
                .ownerId(p.getOwnerId())
                .createdAt(p.getCreatedAt())
                .tasks(tasks)
                .build();
    }

    private TaskSummaryDto taskToSummary(Task t) {
        return TaskSummaryDto.builder()
                .id(t.getId())
                .title(t.getTitle())
                .status(t.getStatus() != null ? t.getStatus().name() : null)
                .priority(t.getPriority() != null ? t.getPriority().name() : null)
                .assigneeId(t.getAssigneeId())
                .dueDate(t.getDueDate())
                .createdAt(t.getCreatedAt())
                .build();
    }
}
