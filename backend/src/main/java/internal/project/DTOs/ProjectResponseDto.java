package internal.project.DTOs;

import lombok.*;
import java.time.Instant;
import java.util.UUID;
import java.util.List;

/** Project returned to clients; {@code tasks} is populated for detail views, often null for list responses. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProjectResponseDto {
    private UUID id;
    private String name;
    private String description;
    private UUID ownerId;
    private Instant createdAt;
    private List<TaskSummaryDto> tasks;
}
