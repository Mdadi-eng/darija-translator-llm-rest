package ma.aui.translator.security;

import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.ext.Provider;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.Principal;
import java.util.Base64;
import ma.aui.translator.Config;
import ma.aui.translator.model.ErrorResponse;

/**
 * HTTP Basic authentication. Validates the Authorization header and installs a
 * SecurityContext carrying the role "translator", which is then enforced by
 * {@code @RolesAllowed} through Jersey's RolesAllowedDynamicFeature.
 */
@Provider
@Priority(Priorities.AUTHENTICATION)
public class BasicAuthFilter implements ContainerRequestFilter {
    public static final String ROLE = "translator";

    @Override
    public void filter(ContainerRequestContext ctx) {
        String path = ctx.getUriInfo().getPath();
        if ("OPTIONS".equals(ctx.getMethod()) || path.equals("health") || path.equals("/health")) {
            return; // CORS pre-flight and public health check
        }
        String[] creds = parseCredentials(ctx.getHeaderString(HttpHeaders.AUTHORIZATION));
        if (creds == null || !valid(creds[0], creds[1])) {
            ctx.abortWith(Response.status(Response.Status.UNAUTHORIZED)
                    .header(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"Darija Translator\", charset=\"UTF-8\"")
                    .type(MediaType.APPLICATION_JSON)
                    .entity(new ErrorResponse("Authentication required: invalid or missing credentials"))
                    .build());
            return;
        }
        final String user = creds[0];
        final boolean secure = ctx.getSecurityContext().isSecure();
        ctx.setSecurityContext(new SecurityContext() {
            @Override public Principal getUserPrincipal() { return () -> user; }
            @Override public boolean isUserInRole(String role) { return ROLE.equals(role); }
            @Override public boolean isSecure() { return secure; }
            @Override public String getAuthenticationScheme() { return BASIC_AUTH; }
        });
    }

    /** Returns {user, password} from a "Basic base64(user:password)" header, or null. */
    public static String[] parseCredentials(String header) {
        if (header == null || !header.regionMatches(true, 0, "Basic ", 0, 6)) return null;
        try {
            String decoded = new String(Base64.getDecoder().decode(header.substring(6).trim()),
                    StandardCharsets.UTF_8);
            int i = decoded.indexOf(':');
            if (i < 0) return null;
            return new String[] {decoded.substring(0, i), decoded.substring(i + 1)};
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static boolean valid(String user, String password) {
        // constant-time comparison to avoid timing attacks
        boolean u = MessageDigest.isEqual(user.getBytes(StandardCharsets.UTF_8),
                Config.authUser().getBytes(StandardCharsets.UTF_8));
        boolean p = MessageDigest.isEqual(password.getBytes(StandardCharsets.UTF_8),
                Config.authPassword().getBytes(StandardCharsets.UTF_8));
        return u && p;
    }
}
