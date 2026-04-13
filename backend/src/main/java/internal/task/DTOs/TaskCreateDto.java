package internal.task.DTOs;

import jakarta.validation.constraints.NotBlank;
import lombok.*;
import java.time.LocalDate;

/** Request body for creating a task; status/priority strings must match {@link internal.task.Enums.Status} / {@link internal.task.Enums.Priority} names. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TaskCreateDto {
    @NotBlank
    private String title;
    private String description;
    private String status;   // TODO | IN_PROGRESS | DONE
    private String priority; // LOW | MEDIUM | HIGH
    private java.util.UUID assigneeId;
    private LocalDate dueDate;
}
