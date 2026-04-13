package internal.auth.DTOs;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

/** Request body for {@code POST /api/auth/login}; credentials are checked against hashed passwords in the database. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AuthLoginDto {
    @Email @NotBlank
    private String email;

    @NotBlank
    private String password;
}
