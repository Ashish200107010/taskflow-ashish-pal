package internal.auth.DTOs;

import lombok.*;

/**
 * Successful auth response: JWT access token plus {@code tokenType} for OAuth2-style clients (typically {@code Bearer}).
 * {@link Builder.Default} ensures Lombok's builder sets {@code tokenType} when only {@code accessToken} is specified.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuthResponseDto {
    private String accessToken;

    @Builder.Default
    private String tokenType = "Bearer";
}
