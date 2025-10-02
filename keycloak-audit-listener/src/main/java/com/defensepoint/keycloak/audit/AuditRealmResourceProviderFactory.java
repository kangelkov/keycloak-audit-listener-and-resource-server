package com.defensepoint.keycloak.audit;

import org.keycloak.Config;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;
import org.keycloak.services.resource.RealmResourceProvider;
import org.keycloak.services.resource.RealmResourceProviderFactory;

public class AuditRealmResourceProviderFactory implements RealmResourceProviderFactory {

    public static final String ID = "audit-logs";

    private String logDirStr = System.getProperty("jboss.server.log.dir", "data/log") + "/audit";

    @Override
    public RealmResourceProvider create(KeycloakSession session) {
        return new AuditRealmResourceProvider(session, java.nio.file.Path.of(logDirStr));
    }

    @Override
    public void init(Config.Scope config) {
        if (config != null) {
            logDirStr = config.get("logDir", logDirStr);
        }
    }

    @Override
    public void postInit(KeycloakSessionFactory factory) {
    }

    @Override
    public void close() {
    }

    @Override
    public String getId() {
        return ID;
    }
}
