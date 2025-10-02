package com.defensepoint.keycloak.audit;

import java.time.Instant;
import java.util.Map;

public record LogEntry(
        Instant timestamp,
        String eventType,
        String userId,
        String username,
        String ipAddress,
        Map<String, String> details
) {}
