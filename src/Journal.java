import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class Journal {
    private final Path journalPath;

    public Journal(Path journalPath) {
        this.journalPath = journalPath;
    }

    public String begin(String operation, String details) throws IOException {
        String transactionId = UUID.randomUUID().toString();
        append(transactionId, "BEGIN", operation, details);
        return transactionId;
    }

    public void commit(String transactionId, String operation, String details) throws IOException {
        append(transactionId, "COMMIT", operation, details);
    }

    public void abort(String transactionId, String operation, String details) throws IOException {
        append(transactionId, "ABORT", operation, details);
    }

    public List<String> findIncompleteTransactions() throws IOException {
        if (!Files.exists(journalPath)) {
            return List.of();
        }

        Set<String> began = new HashSet<>();
        Set<String> committed = new HashSet<>();
        for (String line : Files.readAllLines(journalPath, StandardCharsets.UTF_8)) {
            String[] parts = line.split("\\|", 5);
            if (parts.length < 3) {
                continue;
            }

            if ("BEGIN".equals(parts[2])) {
                began.add(parts[0]);
            } else if ("COMMIT".equals(parts[2]) || "ABORT".equals(parts[2])) {
                committed.add(parts[0]);
            }
        }

        began.removeAll(committed);
        return began.stream().sorted().toList();
    }

    public void markRecovery(List<String> incompleteTransactions) throws IOException {
        if (incompleteTransactions.isEmpty()) {
            return;
        }

        String details = "Incomplete transactions ignored on startup: "
                + String.join(",", incompleteTransactions);
        append("RECOVERY", "ABORT", "RECOVERY", details);
    }

    private void append(String transactionId, String status, String operation, String details) throws IOException {
        Files.createDirectories(journalPath.toAbsolutePath().getParent());
        try (BufferedWriter writer = Files.newBufferedWriter(
                journalPath,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND
        )) {
            writer.write(String.join(
                    "|",
                    transactionId,
                    Instant.now().toString(),
                    status,
                    operation,
                    sanitize(details)
            ));
            writer.newLine();
        }
    }

    private String sanitize(String value) {
        return value.replace("|", "/").replace(System.lineSeparator(), " ");
    }
}
