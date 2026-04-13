package internal.common.auth;

/**
 * Request attribute keys used between {@link internal.auth.Utils.JwtAuthenticationFilter} and
 * {@link internal.common.exception.RestAuthenticationEntryPoint}.
 */
public final class JwtAuthRequestAttributes {

    /**
     * Value type: {@link JwtAuthFailureKind}. Set when the filter could classify why authentication was not established.
     */
    public static final String JWT_FAILURE_KIND = JwtAuthRequestAttributes.class.getName() + ".jwtFailureKind";

    private JwtAuthRequestAttributes() {
    }
}
