# Hospital Management System

Open the extracted Hospital folder in IntelliJ IDEA. Under File → Project Structure, choose an installed JDK 21 or newer if the original temurin-27 entry is unresolved. The project root is the source folder. No external dependencies are needed.

1. Run app.Main for a fictional admission, payment and follow-up appointment. On first launch it saves data/demo.bin relative to the working directory. Subsequent runs load the same file. Expected balance is BDT 3000.00.
2. Run tests.BackendTest for 33 checks in a temporary folder. Tests do not touch demo data.
3. For the future GUI, keep one Hospital instance and pass it to HospitalService. Use the service to book visits, admit patients and discharge with billing. Save the hospital with FileSave.save after successful changes. Report failures to the user and allow retry. Do not replace a damaged file with an empty hospital.

## Design notes

- Person owns the immutable String ID. Call hospital.nextID(role) just before registration. getRole() takes no argument. Staff holds salary, shift, department and employment status. Department belongs to Hospital. Use hospital.getStaffIn(department) to list its staff.
- Appointment and Admission constructors link the new object to both parties. Do not add it again. Appointment intervals can touch. Availability checks cover active employment and bookings only. Shift is descriptive.
- Each started 24-hour stay costs one day minimum. The rate is captured at admission. Discharge adds one consultation at the current fee and any specified extras. Payments are local records only.
- StoreItem implements interfaces.Record. Prescription contains items and Bill contains payments. EmploymentStatus is an enum. HospitalException replaces Error. Catch its specific subclasses for business failures, IllegalArgumentException for input, IllegalStateException for invalid transitions and IOException for file errors.
- AccountStore and FileSave replace ClassLoder, IDPassswordlist and the old login files. Password replaces password. This changes the old API and save format. One snapshot retains shared references. No migration from previous files is included.
- Single-user coursework demo. Only open trusted snapshots created by this app. Passwords are hashed, but the snapshot itself is unencrypted. No access-control system or GUI is included. Use fictional data only. Saving requires a filesystem supporting atomic replacement.

## Windows PowerShell

Run from the extracted Hospital folder with a JDK on PATH.

```powershell
$sources = (Get-ChildItem -Recurse -Filter *.java).FullName
javac -d out $sources
java -cp out app.Main
java -cp out tests.BackendTest
```
