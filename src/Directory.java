import java.io.Serializable;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

public class Directory implements Serializable {
    private static final long serialVersionUID = 1L;

    private String name;
    private transient Directory parent;
    private final Map<String, Directory> directories;
    private final Map<String, VirtualFile> files;
    private final Instant createdAt;
    private Instant updatedAt;

    public Directory(String name, Directory parent) {
        this.name = name;
        this.parent = parent;
        this.directories = new LinkedHashMap<>();
        this.files = new LinkedHashMap<>();
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public String getName() {
        return name;
    }

    public void rename(String newName) {
        this.name = newName;
        touch();
    }

    public Directory getParent() {
        return parent;
    }

    public void setParent(Directory parent) {
        this.parent = parent;
    }

    public boolean isRoot() {
        return parent == null;
    }

    public boolean isEmpty() {
        return directories.isEmpty() && files.isEmpty();
    }

    public boolean containsDirectory(String name) {
        return directories.containsKey(name);
    }

    public boolean containsFile(String name) {
        return files.containsKey(name);
    }

    public Directory getDirectory(String name) {
        return directories.get(name);
    }

    public VirtualFile getFile(String name) {
        return files.get(name);
    }

    public void addDirectory(Directory directory) {
        directories.put(directory.getName(), directory);
        directory.setParent(this);
        touch();
    }

    public Directory removeDirectory(String name) {
        Directory removed = directories.remove(name);
        if (removed != null) {
            removed.setParent(null);
            touch();
        }
        return removed;
    }

    public void addFile(VirtualFile file) {
        files.put(file.getName(), file);
        touch();
    }

    public VirtualFile removeFile(String name) {
        VirtualFile removed = files.remove(name);
        if (removed != null) {
            touch();
        }
        return removed;
    }

    public Collection<Directory> getDirectories() {
        return directories.values();
    }

    public Collection<VirtualFile> getFiles() {
        return files.values();
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void reconnectParents(Directory parent) {
        this.parent = parent;
        for (Directory child : directories.values()) {
            child.reconnectParents(this);
        }
    }

    private void touch() {
        this.updatedAt = Instant.now();
    }
}
