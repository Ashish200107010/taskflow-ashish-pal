package internal.project.DTOs;

import java.util.UUID;

/**
 * Number of tasks assigned to a user within a project; {@code assigneeId} null means unassigned.
 */
public record AssigneeTaskCountDto(UUID assigneeId, long taskCount) {
}
