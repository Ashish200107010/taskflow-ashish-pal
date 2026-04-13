package internal.task.DTOs;

import lombok.*;
import java.time.LocalDate;

/** Partial update: only non-null fields are applied by {@link internal.task.Service.TaskService#patchUpdate}. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TaskUpdateDto {
    private String title;
    private String description;
    private String status;
    private String priority;
    private java.util.UUID assigneeId;
    private LocalDate dueDate;
}
