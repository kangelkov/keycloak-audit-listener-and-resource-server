package com.defensepoint.keycloak.audit;

import org.keycloak.events.Event;
import org.keycloak.events.EventListenerProvider;
import org.keycloak.events.EventType;
import org.keycloak.events.admin.AdminEvent;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.UserModel;

import java.time.Instant;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class AuditEventListenerProvider implements EventListenerProvider {

    public enum Level { INFO, WARN, DEBUG }

    private final KeycloakSession session;
    private final java.nio.file.Path logDir;
    private volatile RollingFileAuditLogger logger;
    private volatile boolean loggerInitAttempted = false;

    private final boolean enabled;
    private final Level level;
    private final boolean webhookEnabled;
    private final WebhookClient webhookClient;

    private static final Set<EventType> INTERESTING = EnumSet.of(
            EventType.LOGIN, EventType.LOGIN_ERROR,
            EventType.LOGOUT,
            EventType.REGISTER, EventType.REGISTER_ERROR,
            EventType.UPDATE_PASSWORD, EventType.UPDATE_PASSWORD_ERROR
    );

    public AuditEventListenerProvider(KeycloakSession session,
                                      java.nio.file.Path logDir,
                                      boolean enabled,
                                      Level level,
                                      boolean webhookEnabled,
                                      String webhookUrl,
                                      int webhookTimeout,
                                      String webhookSecret) {
        this.session = session;
        this.logDir = logDir;
        this.enabled = enabled;
        this.level = level;
        this.webhookEnabled = webhookEnabled;
        this.webhookClient = webhookEnabled ? new WebhookClient(webhookUrl, webhookTimeout, webhookSecret) : null;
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

    @Override
    public void onEvent(Event event) {
        if (!enabled) return;

        RollingFileAuditLogger lg = getLoggerOrNull();

        if (!INTERESTING.contains(event.getType())) {
            if (level == Level.DEBUG && lg != null) write(lg, event, resolveUsername(event.getUserId()));
            return;
        }

        boolean success = event.getError() == null;

        if (level == Level.INFO && !success) return;

        String username = resolveUsername(event.getUserId());
        if (lg != null) write(lg, event, username);

        if (webhookEnabled && !success &&
                (event.getType() == EventType.LOGIN || event.getType() == EventType.LOGIN_ERROR)) {
            Map<String, Object> payload = new HashMap<>();
            payload.put("event", event.getType().toString());
            payload.put("realm", session.getContext().getRealm().getName());
            payload.put("userId", event.getUserId());
            payload.put("username", username);
            payload.put("ip", event.getIpAddress());
            payload.put("error", event.getError());
            payload.put("time", Instant.ofEpochMilli(event.getTime()));
            webhookClient.send(payload);
        }
    }

    @Override
    public void onEvent(AdminEvent event, boolean includeRepresentation) {
        if (!enabled || level != Level.DEBUG) return;
        RollingFileAuditLogger lg = getLoggerOrNull();
        if (lg == null) return;

        Map<String,String> details = new HashMap<>();
        details.put("resourceType", String.valueOf(event.getResourceType()));
        details.put("operationType", String.valueOf(event.getOperationType()));
        details.put("resourcePath", event.getResourcePath());

        var entry = new LogEntry(
                Instant.ofEpochMilli(event.getTime()),
                "ADMIN_" + event.getOperationType(),
                event.getAuthDetails() != null ? event.getAuthDetails().getUserId() : "-",
                "-",
                event.getAuthDetails() != null ? event.getAuthDetails().getIpAddress() : "-",
                details
        );
        lg.write(entry);
    }

    private void write(RollingFileAuditLogger lg, Event event, String username) {
        Map<String,String> details = event.getDetails() != null ? new HashMap<>(event.getDetails()) : new HashMap<>();
        details.remove("password");
        details.remove("client_secret");
        details.remove("refresh_token");
        details.remove("access_token");

        var entry = new LogEntry(
                Instant.ofEpochMilli(event.getTime()),
                event.getType().toString(),
                event.getUserId(),
                username,
                event.getIpAddress(),
                details
        );
        lg.write(entry);
    }

    private String resolveUsername(String userId) {
        try {
            if (userId == null) return "-";
            UserModel user = session.users().getUserById(session.getContext().getRealm(), userId);
            return user != null ? user.getUsername() : "-";
        } catch (Exception ignored) {
            return "-";
        }
    }

    @Override
    public void close() {
        if (webhookClient != null) {
            webhookClient.close();
        }
    }
}
