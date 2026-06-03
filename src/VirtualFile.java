import java.io.Serializable;
import java.time.Instant;

public class VirtualFile implements Serializable {
    private static final long serialVersionUID = 1L;

    private String name;
    private String content;
    private final Instant createdAt;
    private Instant updatedAt;

    public VirtualFile(String name) {
        this.name = name;
        this.content = "";
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public VirtualFile copyAs(String newName) {
        VirtualFile copy = new VirtualFile(newName);
        copy.content = this.content;
        copy.updatedAt = Instant.now();
        return copy;
    }

    public String getName() {
        return name;
    }

    public void rename(String newName) {
        this.name = newName;
        this.updatedAt = Instant.now();
    }

    public String getContent() {
        return content;
    }

    public void write(String content) {
        this.content = content;
        this.updatedAt = Instant.now();
    }

    public long getSize() {
        return content.length();
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
