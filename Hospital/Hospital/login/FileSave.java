package login;

import management.Hospital;
import java.io.*;
import java.nio.file.*;

public final class FileSave {
    private final Path file;

    public FileSave(Path file) {
        this.file = file.toAbsolutePath();
    }

    public void save(Hospital hospital) throws IOException {
        if (hospital == null) throw new IllegalArgumentException("Hospital required");
        Files.createDirectories(file.getParent());
        Path temp = Files.createTempFile(file.getParent(), "hospital-", ".tmp");
        try {
            try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(temp))) {
                out.writeObject(hospital);
            }
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    public Hospital load() throws IOException {
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(file))) {
            in.setObjectInputFilter(ObjectInputFilter.Config.createFilter(
                    "maxdepth=100;maxrefs=100000;maxbytes=20000000;maxarray=100000;"
                    + "people.*;management.**;storage.*;login.*;java.lang.*;java.util.*;"
                    + "java.math.*;java.time.*;!*"));
            if (in.readObject() instanceof Hospital hospital) return hospital;
            throw new InvalidObjectException("Expected hospital data");
        } catch (ClassNotFoundException e) {
            throw new IOException("Incompatible save file", e);
        }
    }
}
