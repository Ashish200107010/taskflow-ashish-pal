package internal.project.DTOs;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

/** Payload for creating or partially updating a project (name required on create; description optional). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProjectCreateDto {
    @NotBlank
    private String name;
    private String description;
}
