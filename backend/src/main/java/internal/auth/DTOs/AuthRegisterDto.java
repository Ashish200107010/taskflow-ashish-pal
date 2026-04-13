package internal.auth.DTOs;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

/** Request body for {@code POST /api/auth/register}. Validation runs before the controller method body. */
@Getter 
@Setter 
@NoArgsConstructor 
@AllArgsConstructor
public class AuthRegisterDto {
    @NotBlank
    private String name;

    @Email @NotBlank
    private String email;

    @NotBlank @Size(min = 8)
    private String password;
}
