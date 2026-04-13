package internal.project.DTOs;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Aggregated task counts for a project: by workflow status and by assignee (including unassigned).
 */
public record ProjectStatsDto(
        UUID projectId,
        Map<String, Long> taskCountByStatus,
        List<AssigneeTaskCountDto> taskCountByAssignee
) {
}
