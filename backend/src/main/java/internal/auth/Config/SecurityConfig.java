package internal.auth.Config;

import internal.auth.Service.CustomUserDetailsService;
import internal.auth.Utils.JwtAuthenticationFilter;
import internal.auth.Utils.JwtUtil;
import internal.common.exception.RestAccessDeniedHandler;
import internal.common.exception.RestAuthenticationEntryPoint;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Central security configuration: stateless JWT authentication, password hashing, and HTTP rules.
 * <p>
 * <b>Request flow:</b> For protected routes, {@link JwtAuthenticationFilter} runs before Spring Security's
 * username/password filter, parses {@code Authorization: Bearer &lt;token&gt;}, loads the user by email from the JWT,
 * and sets {@link org.springframework.security.core.context.SecurityContextHolder}. Public routes bypass JWT.
 * <p>
 * {@link org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity} allows
 * optional {@code @PreAuthorize} on methods; URL rules below remain the primary gate.
 */
@Configuration
@RequiredArgsConstructor
@EnableMethodSecurity
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;
    private final JwtUtil jwtUtil;
    private final RestAuthenticationEntryPoint authenticationEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;

    /** Strength 12 is a reasonable default for BCrypt (cost factor); tune if policy requires. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    /** Used by {@code /api/auth/login} to validate email/password via {@link CustomUserDetailsService}. */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    /** Stateless JWT filter registered on the security chain (see {@link #filterChain(HttpSecurity)}). */
    @Bean
    public JwtAuthenticationFilter jwtAuthenticationFilter() {
        return new JwtAuthenticationFilter(jwtUtil, userDetailsService);
    }

    /**
     * Defines which paths are anonymous vs authenticated and wires JSON 401/403 handlers (no HTML login page).
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .cors(Customizer.withDefaults())
                // REST API: no browser session / CSRF token; clients send JWT per request.
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeHttpRequests(auth -> auth
                        // Registration, login, and health must work without a token.
                        .requestMatchers("/api/auth/**", "/api/health").permitAll()
                        .anyRequest().authenticated()
                )
                // Run JWT parsing before the default username/password authentication filter.
                .addFilterBefore(jwtAuthenticationFilter(), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
