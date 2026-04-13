package internal.auth.Controller;

import internal.auth.DTOs.AuthLoginDto;
import internal.auth.DTOs.AuthRegisterDto;
import internal.auth.DTOs.AuthResponseDto;
import internal.auth.Service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * HTTP API for authentication: register a new account and obtain a JWT, or log in with email/password.
 * <p>
 * These endpoints are configured as permit-all in {@link internal.auth.Config.SecurityConfig} (no JWT required).
 * Successful responses include an access token for {@code Authorization: Bearer ...} on subsequent calls.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /** Creates a user row (hashed password) and returns a signed JWT. */
    @PostMapping("/register")
    public ResponseEntity<AuthResponseDto> register(@Validated @RequestBody AuthRegisterDto dto) {
        var resp = authService.register(dto);
        return ResponseEntity.ok(resp);
    }

    /** Validates credentials via Spring Security and returns a new JWT for the resolved user. */
    @PostMapping("/login")
    public ResponseEntity<AuthResponseDto> login(@Validated @RequestBody AuthLoginDto dto) {
        var resp = authService.login(dto);
        return ResponseEntity.ok(resp);
    }
}
