import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class FileSystemSimulator {
    private final Path imagePath;
    private final Journal journal;
    private Directory root;

    public FileSystemSimulator(Path imagePath, Path journalPath) throws IOException {
        this.imagePath = imagePath;
        this.journal = new Journal(journalPath);
        this.root = load();
        List<String> incompleteTransactions = journal.findIncompleteTransactions();
        journal.markRecovery(incompleteTransactions);
    }

    public void createFile(String path) throws IOException {
        runJournaled("CREATE_FILE", path, () -> {
            PathInfo info = parsePath(path);
            Directory parent = resolveDirectory(info.parentPath());
            ensureNameAvailable(parent, info.name());
            parent.addFile(new VirtualFile(info.name()));
        });
    }

    public void writeFile(String path, String content) throws IOException {
        runJournaled("WRITE_FILE", path, () -> {
            VirtualFile file = resolveFile(path);
            file.write(content);
        });
    }

    public void copyFile(String source, String target) throws IOException {
        runJournaled("COPY_FILE", source + " -> " + target, () -> {
            VirtualFile sourceFile = resolveFile(source);
            PathInfo targetInfo = parsePath(target);
            Directory targetParent = resolveDirectory(targetInfo.parentPath());
            ensureNameAvailable(targetParent, targetInfo.name());
            targetParent.addFile(sourceFile.copyAs(targetInfo.name()));
        });
    }

    public void deleteFile(String path) throws IOException {
        runJournaled("DELETE_FILE", path, () -> {
            PathInfo info = parsePath(path);
            Directory parent = resolveDirectory(info.parentPath());
            if (parent.removeFile(info.name()) == null) {
                throw new IllegalArgumentException("Arquivo nao encontrado: " + path);
            }
        });
    }

    public void renameFile(String source, String newName) throws IOException {
        runJournaled("RENAME_FILE", source + " -> " + newName, () -> {
            validateSimpleName(newName);
            PathInfo info = parsePath(source);
            Directory parent = resolveDirectory(info.parentPath());
            VirtualFile file = parent.removeFile(info.name());
            if (file == null) {
                throw new IllegalArgumentException("Arquivo nao encontrado: " + source);
            }

            try {
                ensureNameAvailable(parent, newName);
                file.rename(newName);
                parent.addFile(file);
            } catch (RuntimeException exception) {
                file.rename(info.name());
                parent.addFile(file);
                throw exception;
            }
        });
    }

    public void createDirectory(String path) throws IOException {
        runJournaled("CREATE_DIRECTORY", path, () -> {
            PathInfo info = parsePath(path);
            Directory parent = resolveDirectory(info.parentPath());
            ensureNameAvailable(parent, info.name());
            parent.addDirectory(new Directory(info.name(), parent));
        });
    }

    public void deleteDirectory(String path) throws IOException {
        runJournaled("DELETE_DIRECTORY", path, () -> {
            PathInfo info = parsePath(path);
            Directory parent = resolveDirectory(info.parentPath());
            Directory directory = parent.getDirectory(info.name());
            if (directory == null) {
                throw new IllegalArgumentException("Diretorio nao encontrado: " + path);
            }
            if (!directory.isEmpty()) {
                throw new IllegalArgumentException("Diretorio nao esta vazio: " + path);
            }
            parent.removeDirectory(info.name());
        });
    }

    public void renameDirectory(String source, String newName) throws IOException {
        runJournaled("RENAME_DIRECTORY", source + " -> " + newName, () -> {
            validateSimpleName(newName);
            PathInfo info = parsePath(source);
            Directory parent = resolveDirectory(info.parentPath());
            Directory directory = parent.removeDirectory(info.name());
            if (directory == null) {
                throw new IllegalArgumentException("Diretorio nao encontrado: " + source);
            }

            try {
                ensureNameAvailable(parent, newName);
                directory.rename(newName);
                parent.addDirectory(directory);
            } catch (RuntimeException exception) {
                directory.rename(info.name());
                parent.addDirectory(directory);
                throw exception;
            }
        });
    }

    public List<String> listDirectory(String path) {
        Directory directory = resolveDirectory(path);
        List<String> entries = new ArrayList<>();

        directory.getDirectories().stream()
                .sorted(Comparator.comparing(Directory::getName))
                .forEach(child -> entries.add("[DIR]  " + child.getName()));

        directory.getFiles().stream()
                .sorted(Comparator.comparing(VirtualFile::getName))
                .forEach(file -> entries.add("[FILE] " + file.getName() + " (" + file.getSize() + " bytes)"));

        return entries;
    }

    public String readFile(String path) {
        return resolveFile(path).getContent();
    }

    public boolean isFile(String path) {
        try {
            resolveFile(path);
            return true;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    public boolean isDirectory(String path) {
        try {
            resolveDirectory(path);
            return true;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private void runJournaled(String operation, String details, FileSystemOperation operationBody) throws IOException {
        String transactionId = journal.begin(operation, details);
        try {
            operationBody.run();
            save();
            journal.commit(transactionId, operation, details);
        } catch (IOException | RuntimeException exception) {
            journal.abort(transactionId, operation, details);
            throw exception;
        }
    }

    private Directory load() throws IOException {
        if (!Files.exists(imagePath)) {
            return new Directory("", null);
        }

        try (ObjectInputStream input = new ObjectInputStream(Files.newInputStream(imagePath))) {
            Directory loadedRoot = (Directory) input.readObject();
            loadedRoot.reconnectParents(null);
            return loadedRoot;
        } catch (ClassNotFoundException exception) {
            throw new IOException("Nao foi possivel carregar o sistema de arquivos.", exception);
        }
    }

    private void save() throws IOException {
        Files.createDirectories(imagePath.toAbsolutePath().getParent());
        try (ObjectOutputStream output = new ObjectOutputStream(Files.newOutputStream(imagePath))) {
            output.writeObject(root);
        }
    }

    private Directory resolveDirectory(String path) {
        String normalized = normalizePath(path);
        if ("/".equals(normalized)) {
            return root;
        }

        Directory current = root;
        for (String part : parts(normalized)) {
            current = current.getDirectory(part);
            if (current == null) {
                throw new IllegalArgumentException("Diretorio nao encontrado: " + path);
            }
        }
        return current;
    }

    private VirtualFile resolveFile(String path) {
        PathInfo info = parsePath(path);
        Directory parent = resolveDirectory(info.parentPath());
        VirtualFile file = parent.getFile(info.name());
        if (file == null) {
            throw new IllegalArgumentException("Arquivo nao encontrado: " + path);
        }
        return file;
    }

    private PathInfo parsePath(String path) {
        String normalized = normalizePath(path);
        if ("/".equals(normalized)) {
            throw new IllegalArgumentException("Caminho invalido para esta operacao: /");
        }

        int lastSlash = normalized.lastIndexOf('/');
        String parentPath = lastSlash == 0 ? "/" : normalized.substring(0, lastSlash);
        String name = normalized.substring(lastSlash + 1);
        validateSimpleName(name);
        return new PathInfo(parentPath, name);
    }

    private String normalizePath(String path) {
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("Caminho vazio.");
        }
        if (!path.startsWith("/")) {
            throw new IllegalArgumentException("Use caminhos absolutos iniciados por '/': " + path);
        }

        String normalized = path.replaceAll("/{2,}", "/");
        if (normalized.length() > 1 && normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    private List<String> parts(String normalizedPath) {
        if ("/".equals(normalizedPath)) {
            return List.of();
        }
        return List.of(normalizedPath.substring(1).split("/"));
    }

    private void ensureNameAvailable(Directory parent, String name) {
        if (parent.containsDirectory(name) || parent.containsFile(name)) {
            throw new IllegalArgumentException("Ja existe arquivo ou diretorio com o nome: " + name);
        }
    }

    private void validateSimpleName(String name) {
        if (name == null || name.isBlank() || name.contains("/")) {
            throw new IllegalArgumentException("Nome invalido: " + name);
        }
    }

    private record PathInfo(String parentPath, String name) {
    }

    @FunctionalInterface
    private interface FileSystemOperation {
        void run() throws IOException;
    }
}
