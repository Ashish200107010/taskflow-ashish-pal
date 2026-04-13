package internal.auth.Service;

import internal.auth.Repository.UserRepository;
import internal.user.User;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

/**
 * Bridge between Spring Security and the {@code users} table: loads {@link UserPrincipal} by email (used as
 * {@code username} for {@link org.springframework.security.authentication.AuthenticationManager} at login and
 * for JWT-backed requests after the filter resolves the email claim).
 */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private static final Logger log = LoggerFactory.getLogger(CustomUserDetailsService.class);

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User u = userRepository.findByEmail(email)
                .orElseThrow(() -> {
                    log.debug("Auth: no user for username lookup (email)");
                    return new UsernameNotFoundException("User not found");
                });
        log.debug("Auth: loaded user principal userId={}", u.getId());
        return UserPrincipal.fromUser(u);
    }
}
