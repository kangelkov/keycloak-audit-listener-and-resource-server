package com.defensepoint.keycloak.audit;

import org.keycloak.Config;
import org.keycloak.events.EventListenerProvider;
import org.keycloak.events.EventListenerProviderFactory;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;

import java.nio.file.Path;

/**
 * Factory for the audit event listener.
 * Configuration sources (precedence low → high):
 *  1) Defaults in this class
 *  2) keycloak.conf: spi-events-listener-audit-listener-<key>=...
 *  3) Realm Attributes (Admin Console → Realm Settings → Attributes), keys:
 *     enabled, logDir, level, webhookEnabled, webhookUrl, webhookTimeoutMs, webhookSecret
 */
public class AuditEventListenerProviderFactory implements EventListenerProviderFactory {

    public static final String ID = "audit-listener";

    private boolean defaultEnabled = true;
    private String  defaultLogDir  = System.getProperty("jboss.server.log.dir", "data/log") + "/audit";
    private AuditEventListenerProvider.Level defaultLevel = AuditEventListenerProvider.Level.INFO;
    private boolean defaultWebhookEnabled = false;
    private String  defaultWebhookUrl = null;
    private int     defaultWebhookTimeoutMs = 2000;
    private String  defaultWebhookSecret = null;

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public EventListenerProvider create(KeycloakSession session) {
        var realm = session.getContext().getRealm();

        boolean enabled = getBooleanAttr(realm.getAttribute("enabled"), defaultEnabled);
        String  logDir  = getStringAttr(realm.getAttribute("logDir"), defaultLogDir);
        String  levelStr = getStringAttr(realm.getAttribute("level"), defaultLevel.name());
        AuditEventListenerProvider.Level level;
        try {
            level = AuditEventListenerProvider.Level.valueOf(levelStr.toUpperCase());
        } catch (Exception e) {
            level = defaultLevel;
        }

        boolean webhookEnabled = getBooleanAttr(realm.getAttribute("webhookEnabled"), defaultWebhookEnabled);
        String  webhookUrl     = getStringAttr(realm.getAttribute("webhookUrl"), defaultWebhookUrl);
        int     webhookTimeout = getIntAttr(realm.getAttribute("webhookTimeoutMs"), defaultWebhookTimeoutMs);
        String  webhookSecret  = getStringAttr(realm.getAttribute("webhookSecret"), defaultWebhookSecret);

        return new AuditEventListenerProvider(
                session,
                Path.of(logDir),
                enabled,
                level,
                webhookEnabled,
                webhookUrl,
                webhookTimeout,
                webhookSecret
        );
    }

    @Override
    public void init(Config.Scope config) {
        if (config == null) return;
        defaultEnabled = config.getBoolean("enabled", defaultEnabled);
        defaultLogDir  = config.get("logDir", defaultLogDir);
        String lvl = config.get("level", defaultLevel.name());
        try {
            defaultLevel = AuditEventListenerProvider.Level.valueOf(lvl.toUpperCase());
        } catch (Exception ignored) { /* keep default */ }
        defaultWebhookEnabled   = config.getBoolean("webhookEnabled", defaultWebhookEnabled);
        defaultWebhookUrl       = config.get("webhookUrl", defaultWebhookUrl);
        defaultWebhookTimeoutMs = config.getInt("webhookTimeoutMs", defaultWebhookTimeoutMs);
        defaultWebhookSecret    = config.get("webhookSecret", defaultWebhookSecret);
    }

    @Override
    public void postInit(KeycloakSessionFactory factory) {
    }

    @Override
    public void close() {
    }

    private static boolean getBooleanAttr(String v, boolean def) {
        return v == null ? def : Boolean.parseBoolean(v);
    }
    private static int getIntAttr(String v, int def) {
        try { return v == null ? def : Integer.parseInt(v); }
        catch (Exception e) { return def; }
    }
    private static String getStringAttr(String v, String def) {
        return v == null || v.isBlank() ? def : v;
    }
}
