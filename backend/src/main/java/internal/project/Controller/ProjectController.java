package internal.project.Controller;

import internal.common.auth.AuthUtil;
import internal.common.dto.PagedResponse;
import internal.common.web.PaginationDefaults;
import internal.project.DTOs.ProjectCreateDto;
import internal.project.DTOs.ProjectResponseDto;
import internal.project.DTOs.ProjectStatsDto;
import internal.project.Service.ProjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * CRUD-style API for projects. All routes require a valid JWT; the current user id comes from
 * {@link AuthUtil#getCurrentUserId()} (Bearer token). Listing merges projects owned by the user and projects
 * where they have assigned tasks.
 */
@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;

    /** Returns projects the user owns or is assigned to via tasks (paginated: {@code ?page=}&{@code limit=}). */
    @GetMapping
    public ResponseEntity<PagedResponse<ProjectResponseDto>> list(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer limit) {
        UUID userId = AuthUtil.getCurrentUserId();
        int p = PaginationDefaults.normalizePage(page);
        int l = PaginationDefaults.normalizeLimit(limit);
        return ResponseEntity.ok(projectService.listForUserPaged(userId, p, l));
    }

    /** Creates a project with the current user as {@link internal.project.Entity.Project owner} ({@code owner_id}). */
    @PostMapping
    public ResponseEntity<ProjectResponseDto> create(@Validated @RequestBody ProjectCreateDto dto) {
        UUID userId = AuthUtil.getCurrentUserId();
        return ResponseEntity.ok(projectService.create(userId, dto));
    }

    /** Aggregated task counts by status and by assignee (including unassigned). */
    @GetMapping("/{id}/stats")
    public ResponseEntity<ProjectStatsDto> stats(@PathVariable("id") UUID id) {
        return ResponseEntity.ok(projectService.getProjectStats(id));
    }

    /** Single project with embedded task summaries (no auth check beyond "authenticated" — see service for rules). */
    @GetMapping("/{id}")
    public ResponseEntity<ProjectResponseDto> get(@PathVariable UUID id) {
        return ResponseEntity.ok(projectService.getWithTasks(id));
    }

    /** Partial update; only the project owner may change name/description. */
    @PatchMapping("/{id}")
    public ResponseEntity<ProjectResponseDto> patch(@PathVariable UUID id, @RequestBody ProjectCreateDto dto) {
        UUID userId = AuthUtil.getCurrentUserId();
        return ResponseEntity.ok(projectService.patchUpdate(id, userId, dto));
    }

    /** Deletes the project; only the owner may call this. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        UUID userId = AuthUtil.getCurrentUserId();
        projectService.delete(id, userId);
        return ResponseEntity.noContent().build();
    }
}
