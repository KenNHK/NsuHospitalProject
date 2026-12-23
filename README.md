# Hospital Management System

A Java 21 + JavaFX 21 desktop application (`1260x720` window) with an optional console mode (`app.Main`), written with simple CSE215/CSE215L Java syntax.

## Run in IntelliJ IDEA (Windows)

1. Open the `Hospital` folder (the folder containing `pom.xml`) as a Maven project.
2. Set Project SDK to JDK 21 (or newer) and allow Maven to load dependencies.
3. Run inside `Hospital`:

   ```powershell
   .\mvnw.cmd clean javafx:run
   ```

## Screens & features

- **First menu (`1260x720`):** purple gradient screen with a large hospital **+** icon and two options: **Browse** and **Sign in**.
- **Sign in popup:** clicking **Sign in** opens a modal login/sign-up window for all roles (Administrator, Receptionist, Doctor, Nurse, Patient/User).
- **Browse mode:** clicking **Browse** shows 3 options:
  1. **Check available doctors**
  2. **Order medicines**
  3. **Book an appointment**
  Selecting any option assigns a **Patient/User ID** (starting at `50000`), asks you to set up a password, signs you in, and opens that section.
- **First launch setup:** press **Sign in** -> **Request admin** (console option `4`) to create the first administrator (`40001`), then sign in and name the hospital.
- **IDs & room types:**
  - Patient/User IDs start at `50000` (`50000`, `50001`, ...).
  - Department IDs are automatic (`D-01`, `D-02`, ...).
  - Room IDs default to `RM-01`, `RM-02`, ... with custom room types supported via **+ Add type**.
- **Blood group search:** filter patients by blood group directly on the **Patients** page (and console desk option `19`).

## Local files created in `data/`

- `hospital.bin` — serialized `Hospital` object (`ObjectOutputStream` / `ObjectInputStream` + `BufferedOutputStream` / `BufferedInputStream`).
- `stats.bin` — binary counts (`DataOutputStream` / `DataInputStream`).
- `activity.log` — append-only activity log (`FileOutputStream` / `FileInputStream`).
- `summary-N.txt` / `receipt-N.txt` — exported summaries and receipts (`BufferedOutputStream` / `BufferedInputStream`).
- `hospital.lock` — prevents two windows from editing the same folder at once.

## Notes

- Login accounts lock after 5 failed attempts until an administrator resets the password or the app restarts.
- Educational project using local unencrypted files; use fictional data only.
