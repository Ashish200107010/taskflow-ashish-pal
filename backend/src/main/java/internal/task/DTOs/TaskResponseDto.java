package internal.task.DTOs;

import internal.task.Enums.Priority;
import internal.task.Enums.Status;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Full task representation using enum types for status and priority (contrast with {@link internal.project.DTOs.TaskSummaryDto}). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaskResponseDto {
    private UUID id;
    private String title;
    private String description;
    private Status status;
    private Priority priority;
    private UUID projectId;
    private UUID assigneeId;
    private UUID creatorId;
    private LocalDate dueDate;
    private Instant createdAt;
    private Instant updatedAt;
}
