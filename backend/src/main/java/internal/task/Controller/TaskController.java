package internal.task.Controller;

import internal.common.auth.AuthUtil;
import internal.common.dto.PagedResponse;
import internal.common.web.PaginationDefaults;
import internal.task.DTOs.TaskCreateDto;
import internal.task.DTOs.TaskResponseDto;
import internal.task.DTOs.TaskUpdateDto;
import internal.task.Service.TaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Task API nested under {@code /api/projects/{projectId}/tasks} and single-task routes under {@code /api/tasks}.
 * Mutating calls require JWT; authorization (owner vs creator) is enforced in {@link TaskService}.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    /** Lists tasks in a project with optional filters and pagination ({@code ?page=}&{@code limit=}). */
    @GetMapping("/projects/{projectId}/tasks")
    public ResponseEntity<PagedResponse<TaskResponseDto>> listForProject(
            @PathVariable UUID projectId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID assignee,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer limit) {
        int p = PaginationDefaults.normalizePage(page);
        int l = PaginationDefaults.normalizeLimit(limit);
        return ResponseEntity.ok(taskService.listForProject(projectId, status, assignee, p, l));
    }

    /** Creates a task; only the project owner may create (see service). */
    @PostMapping("/projects/{projectId}/tasks")
    public ResponseEntity<TaskResponseDto> create(
            @PathVariable UUID projectId,
            @Validated @RequestBody TaskCreateDto dto) {
        UUID userId = AuthUtil.getCurrentUserId();
        return ResponseEntity.ok(taskService.create(userId, projectId, dto));
    }

    /** Partial update; project owner or task creator may update (see service). */
    @PatchMapping("/tasks/{id}")
    public ResponseEntity<TaskResponseDto> patchUpdate(
            @PathVariable UUID id,
            @RequestBody TaskUpdateDto dto) {
        UUID userId = AuthUtil.getCurrentUserId();
        return ResponseEntity.ok(taskService.patchUpdate(userId, id, dto));
    }

    /** Delete; project owner or task creator may delete (see service). */
    @DeleteMapping("/tasks/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        UUID userId = AuthUtil.getCurrentUserId();
        taskService.delete(userId, id);
        return ResponseEntity.noContent().build();
    }
}
