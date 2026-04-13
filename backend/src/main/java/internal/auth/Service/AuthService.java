package internal.auth.Service;

import internal.auth.DTOs.AuthLoginDto;
import internal.auth.DTOs.AuthRegisterDto;
import internal.auth.DTOs.AuthResponseDto;
import internal.auth.Repository.UserRepository;
import internal.auth.Utils.JwtUtil;
import internal.common.exception.ApplicationException;
import internal.common.exception.ConflictException;
import internal.common.exception.ErrorCode;
import internal.common.exception.ResourceNotFoundException;
import internal.common.exception.UnauthorizedException;
import internal.user.User;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

/**
 * Application logic for registration and login: password encoding, duplicate-email handling,
 * Spring Security authentication for login, and JWT creation for both flows.
 * <p>
 * Registration persists a {@link User}; login does not change stored data after {@link AuthenticationManager}
 * succeeds. Database errors during save are classified so clients get meaningful HTTP statuses (see
 * {@link internal.common.exception.GlobalExceptionHandler}).
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;

    /**
     * Registers a new user if the email is unused. Password is never stored in plain text.
     *
     * @throws ConflictException if the email already exists (or unique constraint hit concurrently)
     * @throws ApplicationException if the database is unavailable or save fails for other reasons
     */
    @Transactional
    public AuthResponseDto register(AuthRegisterDto dto) {
        log.debug("Auth: register attempt");
        if (userRepository.existsByEmail(dto.getEmail())) {
            log.warn("Auth: registration rejected (email already registered)");
            throw new ConflictException(ErrorCode.AUTH_EMAIL_ALREADY_REGISTERED,
                    "An account with email '" + dto.getEmail() + "' already exists. Try logging in or use a different email.");
        }
        User u = User.builder()
                .name(dto.getName())
                .email(dto.getEmail())
                .passwordHash(passwordEncoder.encode(dto.getPassword()))
                .build();

        User saved;
        try {
            saved = userRepository.save(u);
        } catch (DataIntegrityViolationException e) {
            // Let GlobalExceptionHandler map unique violations to 409 CONFLICT when appropriate.
            log.warn("Auth: registration data integrity violation");
            throw e;
        } catch (DataAccessResourceFailureException e) {
            log.error("Auth: database unavailable during registration", e);
            throw new ApplicationException(ErrorCode.DATABASE_UNAVAILABLE,
                    "Cannot connect to the database. Check that the database is running and reachable on the network.", e);
        } catch (DataAccessException e) {
            if (isLikelyConnectivityFailure(e)) {
                log.error("Auth: connectivity failure during registration", e);
                throw new ApplicationException(ErrorCode.DATABASE_UNAVAILABLE,
                        "Cannot connect to the database. Check that the database is running and reachable on the network.", e);
            }
            Throwable cause = e.getMostSpecificCause();
            String detail = cause != null ? cause.getMessage() : e.getMessage();
            log.error("Auth: failed to persist user: {}", detail, e);
            throw new ApplicationException(ErrorCode.INTERNAL_ERROR,
                    "Could not save user" + (detail != null ? ": " + detail : "."), e);
        }

        log.info("Auth: user registered userId={}", saved.getId());
        return buildAuthResponseWithNewToken(saved.getId(), saved.getEmail());
    }

    /**
     * Authenticates email/password using the configured {@link AuthenticationManager} (backed by
     * {@link CustomUserDetailsService}), then loads the user and issues a JWT.
     */
    public AuthResponseDto login(AuthLoginDto dto) {
        log.debug("Auth: login attempt");
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(dto.getEmail(), dto.getPassword()));
        } catch (BadCredentialsException e) {
            log.warn("Auth: login failed (invalid credentials)");
            throw new UnauthorizedException(ErrorCode.AUTH_INVALID_CREDENTIALS,
                    "Incorrect email or password. Check your credentials and try again.", e);
        } catch (AuthenticationException e) {
            log.warn("Auth: login failed ({})", e.getClass().getSimpleName());
            throw new UnauthorizedException(ErrorCode.AUTH_INVALID_CREDENTIALS,
                    "Login failed: " + e.getMessage(), e);
        }
        User user = userRepository.findByEmail(dto.getEmail())
                .orElseThrow(() -> {
                    log.error("Auth: user missing after successful authentication (data inconsistency)");
                    return new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND,
                            "No user profile found for email '" + dto.getEmail() + "' after authentication.");
                });
        log.info("Auth: login succeeded userId={}", user.getId());
        return buildAuthResponseWithNewToken(user.getId(), user.getEmail());
    }

    /**
     * Issues a JWT for API access. Isolated from DB access so signing/configuration failures surface as
     * {@link ErrorCode#JWT_ISSUANCE_FAILED}, not database errors.
     */
    private AuthResponseDto buildAuthResponseWithNewToken(UUID userId, String email) {
        try {
            String token = jwtUtil.generateToken(userId, email);
            return AuthResponseDto.builder().accessToken(token).build();
        } catch (ApplicationException e) {
            throw e;
        } catch (Exception e) {
            log.error("Auth: JWT issuance failed userId={}", userId, e);
            throw new ApplicationException(ErrorCode.JWT_ISSUANCE_FAILED,
                    "Access token could not be issued. Please try again.", e);
        }
    }

    /**
     * Heuristic used when Spring does not throw a dedicated "connection" subtype: inspects the cause chain
     * for typical network/DB connectivity messages so we return 503 only when it is likely transient infrastructure.
     */
    private static boolean isLikelyConnectivityFailure(DataAccessException e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            String msg = t.getMessage();
            if (msg == null) {
                continue;
            }
            String m = msg.toLowerCase(Locale.ROOT);
            if (m.contains("connection refused")
                    || m.contains("connection reset")
                    || m.contains("connection timed out")
                    || m.contains("could not connect")
                    || m.contains("i/o error")
                    || m.contains("broken pipe")
                    || m.contains("no route to host")) {
                return true;
            }
        }
        return false;
    }
}
