package com.defensepoint.keycloak.audit;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.keycloak.models.*;
import org.keycloak.representations.AccessToken;
import org.keycloak.services.managers.AppAuthManager;
import org.keycloak.services.resource.RealmResourceProvider;

import java.util.List;

/**
 * Path: /realms/{realm}/audit-logs/latest
 * Access allowed if the caller (subject user) has one of:
 *  - realm role "admin", or
 *  - client role realm-management:view-events | manage-events | realm-admin
 * We check both token claims (if present) and authoritative role mappings in Keycloak.
 */
public class AuditRealmResourceProvider implements RealmResourceProvider {

    private final KeycloakSession session;
    private final java.nio.file.Path logDir;
    private volatile RollingFileAuditLogger logger;
    private volatile boolean loggerInitAttempted = false;

    public AuditRealmResourceProvider(KeycloakSession session, java.nio.file.Path dir) {
        this.session = session;
        this.logDir = dir;
    }

    @Override
    public Object getResource() {
        return this;
    }

    private RollingFileAuditLogger getLoggerOrNull() {
        if (logger != null || loggerInitAttempted) return logger;
        synchronized (this) {
            if (logger != null || loggerInitAttempted) return logger;
            loggerInitAttempted = true;
            try {
                logger = new RollingFileAuditLogger(logDir);
            } catch (RuntimeException e) {
                logger = null;
            }
            return logger;
        }
    }

    @GET
    @Path("latest")
    @Produces(MediaType.APPLICATION_JSON)
    public Response latest() {
        AccessToken token = authenticateBearer();
        if (token == null) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity("{\"error\":\"unauthorized\",\"message\":\"Bearer token required\"}")
                    .type(MediaType.APPLICATION_JSON).build();
        }
        if (!isAllowed(token)) {
            return Response.status(Response.Status.FORBIDDEN)
                    .entity("{\"error\":\"forbidden\",\"message\":\"insufficient permissions\"}")
                    .type(MediaType.APPLICATION_JSON).build();
        }

        RollingFileAuditLogger lg = getLoggerOrNull();
        if (lg == null) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\":\"server_error\",\"message\":\"audit logger not available\"}")
                    .type(MediaType.APPLICATION_JSON).build();
        }

        try {
            List<String> lines = lg.tailLast100();
            return Response.ok(lines).type(MediaType.APPLICATION_JSON).build();
        } catch (Exception e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\":\"server_error\",\"message\":\"unable to read audit logs\"}")
                    .type(MediaType.APPLICATION_JSON).build();
        }
    }

    private AccessToken authenticateBearer() {
        try {
            var ctx = session.getContext();
            var headers = ctx.getRequestHeaders();
            String authz = headers != null ? headers.getHeaderString(HttpHeaders.AUTHORIZATION) : null;
            if (authz == null || !authz.regionMatches(true, 0, "Bearer ", 0, 7)) return null;

            var authenticator = new AppAuthManager.BearerTokenAuthenticator(session)
                    .setRealm(ctx.getRealm())
                    .setConnection(ctx.getConnection())
                    .setHeaders(headers);
            var auth = authenticator.authenticate();
            return auth != null ? auth.getToken() : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    private boolean isAllowed(AccessToken token) {
        if (token.getRealmAccess() != null && token.getRealmAccess().isUserInRole("admin")) return true;
        var rmClaims = token.getResourceAccess("realm-management");
        if (rmClaims != null &&
                (rmClaims.isUserInRole("view-events")
                        || rmClaims.isUserInRole("manage-events")
                        || rmClaims.isUserInRole("realm-admin"))) return true;

        RealmModel realm = session.getContext().getRealm();
        if (realm == null) return false;

        String userId = token.getSubject();
        if (userId == null) return false;

        UserModel user = session.users().getUserById(realm, userId);
        if (user == null) return false;

        RoleModel adminRealmRole = realm.getRole("admin");
        if (adminRealmRole != null && user.hasRole(adminRealmRole)) return true;

        ClientModel rmClient = realm.getClientByClientId("realm-management");
        if (rmClient != null) {
            RoleModel view   = rmClient.getRole("view-events");
            RoleModel manage = rmClient.getRole("manage-events");
            RoleModel rAdmin = rmClient.getRole("realm-admin");
            if ((view != null && user.hasRole(view))
                    || (manage != null && user.hasRole(manage))
                    || (rAdmin != null && user.hasRole(rAdmin))) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void close() { }
}
