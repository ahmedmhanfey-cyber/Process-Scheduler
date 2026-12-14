package io;

import model.PCB;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class ProcessFileParser {
    private ProcessFileParser() {}

    public static List<PCB> parse(String filePath) throws IOException {
        if (filePath == null || filePath.trim().isEmpty()) {
            throw new IllegalArgumentException("Input file path cannot be empty.");
        }
        Path path = Paths.get(filePath);
        if (!Files.isRegularFile(path)) {
            throw new IOException("Input file not found or not a regular file: " + filePath);
        }

        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        List<PCB> processes = new ArrayList<>();
        Set<String> seenPids = new HashSet<>();

        for (int i = 0; i < lines.size(); i++) {
            int lineNum = i + 1;
            String trimmed = lines.get(i).trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;

            String[] parts = trimmed.split("\\s+");
            if (parts.length != 4) {
                throw new IllegalArgumentException("Line " + lineNum + ": expected 4 columns (PID Arrival Burst Priority), got " + parts.length);
            }

            String pid = parts[0];
            if ("IDLE".equalsIgnoreCase(pid)) {
                throw new IllegalArgumentException("Line " + lineNum + ": PID cannot be 'IDLE'.");
            }
            if (!seenPids.add(pid)) {
                throw new IllegalArgumentException("Line " + lineNum + ": duplicate PID '" + pid + "'.");
            }

            int arrival = parseInt(parts[1], "Arrival", lineNum, pid);
            int burst = parseInt(parts[2], "Burst", lineNum, pid);
            int priority = parseInt(parts[3], "Priority", lineNum, pid);
            if (arrival < 0) {
                throw new IllegalArgumentException("Line " + lineNum + " (" + pid + "): negative arrival time " + arrival);
            }
            if (burst <= 0) {
                throw new IllegalArgumentException("Line " + lineNum + " (" + pid + "): burst time must be > 0, got " + burst);
            }

            processes.add(new PCB(pid, arrival, burst, priority, processes.size()));
        }

        if (processes.isEmpty()) {
            throw new IllegalArgumentException("Input file contains no processes: " + filePath);
        }
        return processes;
    }

    private static int parseInt(String value, String field, int lineNum, String pid) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Line " + lineNum + " (" + pid + "): invalid " + field + " integer '" + value + "'");
        }
    }
}
