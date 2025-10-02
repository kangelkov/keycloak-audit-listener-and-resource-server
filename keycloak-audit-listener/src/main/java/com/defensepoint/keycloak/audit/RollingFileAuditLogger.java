package com.defensepoint.keycloak.audit;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Stream;

public final class RollingFileAuditLogger {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final Path dir;
    private final ZoneId zoneId;
    private final ReentrantLock lock = new ReentrantLock();

    private LocalDate currentDate;
    private Path currentFile;

    public RollingFileAuditLogger(Path directory) {
        this.dir = directory;
        this.zoneId = ZoneId.systemDefault();
        ensureDir();
        rotateIfNeeded();
    }

    private void ensureDir() {
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create log dir: " + dir, e);
        }
    }

    private void rotateIfNeeded() {
        LocalDate now = LocalDate.now(zoneId);
        if (!now.equals(currentDate)) {
            currentDate = now;
            currentFile = dir.resolve("audit-" + DATE_FMT.format(now) + ".log");
            try {
                if (!Files.exists(currentFile)) {
                    Files.createFile(currentFile);
                    try {
                        Files.setPosixFilePermissions(currentFile,
                                PosixFilePermissions.fromString("rw-------"));
                    } catch (UnsupportedOperationException ignored) {
                    }
                }
            } catch (IOException e) {
                throw new UncheckedIOException("Cannot create log file: " + currentFile, e);
            }
        }
    }

    public void write(LogEntry entry) {
        String line = format(entry);
        lock.lock();
        try {
            rotateIfNeeded();
            Files.writeString(currentFile, line + System.lineSeparator(),
                    StandardCharsets.UTF_8,
                    StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            lock.unlock();
        }
    }

    public List<String> tailLast100() {
        lock.lock();
        try {
            rotateIfNeeded();
            if (!Files.exists(currentFile)) return List.of();
            try (Stream<String> lines = Files.lines(currentFile, StandardCharsets.UTF_8)) {
                return lines.skip(Math.max(0, Files.lines(currentFile).count() - 100)).toList();
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            lock.unlock();
        }
    }

    private static String format(LogEntry e) {
        String details = sanitizeDetails(e.details());
        return String.format("[%s] [%s] [%s] [%s] [%s] [%s]",
                e.timestamp().toString(),
                safe(e.eventType()),
                safe(e.userId()),
                safe(e.username()),
                safe(e.ipAddress()),
                details);
    }

    private static String sanitizeDetails(Map<String, String> details) {
        if (details == null || details.isEmpty()) return "-";
        return details.entrySet().stream()
                .filter(en -> {
                    String k = en.getKey() == null ? "" : en.getKey().toLowerCase();
                    return !(k.contains("password") || k.contains("credential") ||
                            k.contains("token") || k.contains("secret"));
                })
                .sorted(Comparator.comparing(Map.Entry::getKey))
                .map(en -> en.getKey() + "=" + safe(en.getValue()))
                .reduce((a,b) -> a + "," + b).orElse("-");
    }

    private static String safe(Object o) {
        return String.valueOf(o).replaceAll("[\\r\\n]", " ").trim();
    }
}
