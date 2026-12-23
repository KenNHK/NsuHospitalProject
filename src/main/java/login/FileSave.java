package login;

import management.Hospital;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InvalidObjectException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/*
 * File persistence manager using all 4 Java I/O stream pairs:
 * 1. ObjectOutputStream / ObjectInputStream  -> hospital.bin (full object graph)
 * 2. DataOutputStream / DataInputStream      -> stats.bin (4 primitive int counts)
 * 3. BufferedOutputStream / BufferedInputStream -> summary/receipt .txt files
 * 4. FileOutputStream (append) / FileInputStream -> activity.log
 */
public final class FileSave {

    private static final DateTimeFormatter LOG_TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss");

    private final Path file;


    public FileSave(Path file) {
        this.file = file.toAbsolutePath();
    }


    private File folder() {
        return file.toFile().getParentFile();
    }


    private File markerFile() {
        return new File(folder(), file.getFileName().toString() + ".initialized");
    }


    private File statsFile() {
        return new File(folder(), "stats.bin");
    }


    private File logFile() {
        return new File(folder(), "activity.log");
    }


    /*
     * 1. ObjectOutputStream / ObjectInputStream + Buffered streams (hospital.bin).
     * Writes to a temporary file first and reads that temp file back to confirm
     * it opens cleanly before replacing hospital.bin. If saving crashes midway,
     * the previous good hospital.bin file remains safe and untouched.
     */
    public void save(Hospital hospital) throws IOException {
        if (hospital == null) {
            throw new IllegalArgumentException("Hospital required");
        }

        Files.createDirectories(file.getParent());
        Path temp = Files.createTempFile(file.getParent(), "hospital-", ".tmp");

        try {
            // Temporary file write for safe saving
            ObjectOutputStream out = new ObjectOutputStream(
                    new BufferedOutputStream(new FileOutputStream(temp.toFile())));
            try {
                out.writeObject(hospital);
                out.flush();
            } finally {
                out.close();
            }

            // Temporary file read-back check
            try {
                loadFromFile(temp.toFile());
            } catch (IOException e) {
                throw new IOException("The new save could not be reopened. The last saved data was kept.", e);
            }

            File marker = markerFile();
            boolean newMarker = marker.createNewFile();

            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                if (newMarker) {
                    marker.delete();
                }

                throw e;
            }

            // Binary summary stats update
            saveStats(hospital);
        } finally {
            Files.deleteIfExists(temp);
        }
    }


    public Hospital load() throws IOException {
        File dataFile = file.toFile();
        File marker = markerFile();

        if (marker.exists() && !dataFile.exists()) {
            throw new IOException("Hospital data is missing. Restore hospital.bin before opening this hospital.");
        }

        if (!dataFile.exists()) {
            throw new NoSuchFileException(dataFile.getAbsolutePath());
        }

        return loadFromFile(dataFile);
    }


    private Hospital loadFromFile(File target) throws IOException {
        ObjectInputStream in = null;
        try {
            in = new ObjectInputStream(new BufferedInputStream(new FileInputStream(target)));
            Object value = in.readObject();

            if (value instanceof Hospital) {
                return (Hospital) value;
            }

            throw new InvalidObjectException("Expected hospital data");
        } catch (EOFException e) {
            throw new IOException("Hospital data file is empty or corrupted.", e);
        } catch (ClassNotFoundException e) {
            throw new IOException("Incompatible save file format.", e);
        } finally {
            if (in != null) {
                in.close();
            }
        }
    }


    // 2. DataOutputStream / DataInputStream (stats.bin)

    public void saveStats(Hospital hospital) throws IOException {
        Files.createDirectories(file.getParent());
        DataOutputStream out = new DataOutputStream(new FileOutputStream(statsFile()));

        try {
            out.writeInt(hospital.getPatients().size());
            out.writeInt(hospital.getStaffMembers().size());
            out.writeInt(hospital.getDepartments().size());
            out.writeInt(hospital.getBills().size());
            out.flush();
        } finally {
            out.close();
        }
    }


    public int[] readStats() throws IOException {
        File target = statsFile();
        if (!target.exists()) {
            return new int[]{0, 0, 0, 0};
        }

        DataInputStream in = new DataInputStream(new FileInputStream(target));
        try {
            return new int[]{in.readInt(), in.readInt(), in.readInt(), in.readInt()};
        } catch (EOFException e) {
            return new int[]{0, 0, 0, 0};
        } finally {
            in.close();
        }
    }


    // 3. BufferedOutputStream / BufferedInputStream (summary and receipt text files)

    public String writeReport(String content, boolean receipt) throws IOException {
        Files.createDirectories(file.getParent());
        String prefix = receipt ? "receipt-" : "summary-";
        File dir = folder();
        int number = 1;
        File report = new File(dir, prefix + number + ".txt");

        // Next unused report filename lookup
        while (!report.createNewFile()) {
            number++;
            report = new File(dir, prefix + number + ".txt");
        }

        BufferedOutputStream out = new BufferedOutputStream(new FileOutputStream(report));
        try {
            out.write(content.getBytes(StandardCharsets.UTF_8));
            out.flush();
        } finally {
            out.close();
        }

        return report.getAbsolutePath();
    }


    public String readReport(String path) throws IOException {
        BufferedInputStream in = new BufferedInputStream(new FileInputStream(path));
        try {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } finally {
            in.close();
        }
    }


    // 4. FileOutputStream / FileInputStream (activity.log)

    public void appendLog(String message) {
        try {
            Files.createDirectories(file.getParent());
            String line = LocalDateTime.now().format(LOG_TIME) + " | " + message + System.lineSeparator();

            FileOutputStream out = new FileOutputStream(logFile(), true);
            try {
                out.write(line.getBytes(StandardCharsets.UTF_8));
                out.flush();
            } finally {
                out.close();
            }
        } catch (IOException e) {
            // Ignored logging failure (non-fatal)
        }
    }


    public String readLog() throws IOException {
        File target = logFile();
        if (!target.exists()) {
            return "No activity logged yet.";
        }

        FileInputStream in = new FileInputStream(target);
        try {
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            if (text.isBlank()) {
                return "No activity logged yet.";
            }

            return text;
        } finally {
            in.close();
        }
    }


    // First-time setup helpers

    public boolean isFirstSetup() {
        File data = file.toFile();
        File parent = data.getParentFile();
        if (parent == null || !parent.exists()) {
            return true;
        }

        String[] names = parent.list();
        if (names == null) {
            return false;
        }

        for (int i = 0; i < names.length; i++) {
            String name = names[i];
            if (name.equalsIgnoreCase(data.getName())
                    || name.equalsIgnoreCase(data.getName() + ".initialized")) {
                return false;
            }
        }

        return true;
    }


    public void saveFirst(Hospital hospital) throws IOException {
        if (!isFirstSetup()) {
            throw new IOException("Hospital files already exist. Restart to load them.");
        }

        save(hospital);
    }
}
