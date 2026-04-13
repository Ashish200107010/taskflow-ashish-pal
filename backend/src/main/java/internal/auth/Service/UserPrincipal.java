package internal.auth.Service;

import internal.user.User;
import lombok.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.UUID;

/**
 * Spring Security's view of a logged-in user: wraps domain {@link User} id, email, and password hash.
 * <p>
 * The JWT filter sets this as the {@link org.springframework.security.core.Authentication#getPrincipal() principal};
 * {@link internal.common.auth.AuthUtil#getCurrentUserId()} reads the id for owner/creator checks in services.
 */
@Getter
@AllArgsConstructor
public class UserPrincipal implements UserDetails {
    private final UUID id;
    private final String email;
    private final String passwordHash;

    public static UserPrincipal fromUser(User u) {
        return new UserPrincipal(u.getId(), u.getEmail(), u.getPasswordHash());
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() { return java.util.List.of(); }

    @Override
    public String getPassword() { return passwordHash; }

    @Override
    public String getUsername() { return email; }

    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return true; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    @Override
    public boolean isEnabled() { return true; }
}
