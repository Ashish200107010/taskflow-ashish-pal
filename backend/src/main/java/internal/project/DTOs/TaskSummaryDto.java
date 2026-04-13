package internal.project.DTOs;

import lombok.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Lightweight task row for nesting inside {@link ProjectResponseDto} (string status/priority for simple JSON). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaskSummaryDto {
    private UUID id;
    private String title;
    private String status;
    private String priority;
    private UUID assigneeId;
    private LocalDate dueDate;
    private Instant createdAt;
}
