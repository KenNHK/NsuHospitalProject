package tests;

import exceptions.*;
import login.FileSave;
import management.*;
import management.billings.*;
import management.records.*;
import people.*;
import services.HospitalService;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.LocalDateTime;

public final class BackendTest {
    private static int count;
    private interface Action { void run() throws Exception; }

    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
        count++;
    }

    private static void rejects(Class<? extends Exception> type, Action action) throws Exception {
        try {
            action.run();
        } catch (Exception e) {
            if (!type.isInstance(e)) throw e;
            count++;
            return;
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }

    public static void main(String[] args) throws Exception {
        Hospital h = new Hospital("H", "Example");
        HospitalService service = new HospitalService(h);
        Doctor d = new Doctor("10001", "Test Doctor", "General", BigDecimal.TEN);
        Patient p = new Patient("50001", "Example A", "Contact");
        Patient q = new Patient("50002", "Example B", "Contact");
        Nurse n = new Nurse("20001", "Test Nurse", "Degree", "N1");
        Receptionist r = new Receptionist("30001", "Test Receptionist", "Desk 1");
        char[] pass = "test-password".toCharArray();
        for (Person person : new Person[]{d, p, q, n, r}) h.register(person, pass);
        rejects(DuplicateIdException.class, () -> h.register(p, pass));
        rejects(LoginException.class, () -> h.login(p.getID(), "wrong".toCharArray()));
        rejects(IllegalArgumentException.class, () -> d.updateSalary(BigDecimal.ONE.negate()));
        check(h.nextID(Patient.class).equals("50003"), "ID generator");
        n.assignPatient(p);
        rejects(IllegalStateException.class, () -> n.assignPatient(p));
        n.removePatient(p);
        check(n.getPatientCount() == 0, "Remove assignment");

        LocalDateTime time = LocalDateTime.now().plusDays(1);
        Appointment a = service.bookAppointment(p, d, time, 30, "Visit");
        rejects(AppointmentConflictException.class, () -> service.bookAppointment(q, d, time.minusMinutes(5), 10, "Overlap"));
        rejects(AppointmentConflictException.class, () -> service.bookAppointment(q, d, time.minusDays(2), 10, "Past"));
        Appointment b = service.bookAppointment(q, d, time.plusMinutes(30), 30, "Adjacent");
        rejects(AppointmentConflictException.class, () -> a.reschedule(b.getStart()));
        check(a.getStart().equals(time), "No partial reschedule");
        b.cancel();
        rejects(IllegalStateException.class, b::cancel);
        a.reschedule(b.getStart());
        d.setStatus(EmploymentStatus.ON_LEAVE);
        check(!d.isAvailable(time), "Inactive doctor");
        d.setStatus(EmploymentStatus.ACTIVE);

        Department dep = new Department("D", "Test department");
        h.addDepartment(dep);
        Room room = new Room("R", "101", 1, BigDecimal.TEN);
        dep.addRoom(room);
        room.setUnderMaintenance(true);
        rejects(RoomUnavailableException.class, () -> service.admitPatient(p, d, room));
        room.setUnderMaintenance(false);
        Admission stay = service.admitPatient(p, d, room);
        rejects(RoomUnavailableException.class, () -> service.admitPatient(q, d, room));
        check(!q.isAdmitted(), "Failed admission left no history");
        room.setDailyCharge(BigDecimal.ONE);
        rejects(IllegalArgumentException.class, () -> service.dischargeAndBill(stay, BigDecimal.ONE.negate()));
        check(p.isAdmitted(), "Invalid charges leave stay open");
        Bill bill = service.dischargeAndBill(stay, BigDecimal.ZERO);
        check(room.isAvailable() && !p.isAdmitted(), "Discharge releases bed");
        rejects(IllegalStateException.class, () -> stay.discharge(LocalDateTime.now()));
        check(bill.calculateTotal().equals(new BigDecimal("20.00")), "Original rate");
        Payment payment = new Payment("1", bill.getID(), BigDecimal.TEN, Payment.Method.CASH);
        bill.addPayment(payment);
        rejects(InvalidPaymentException.class, () -> bill.addPayment(payment));
        rejects(InvalidPaymentException.class, () -> bill.applyDiscount(new BigDecimal("11")));
        rejects(InvalidPaymentException.class, () -> bill.addPayment(new Payment("2", bill.getID(), new BigDecimal("11"), Payment.Method.CARD)));
        check(bill.getStatus() == Bill.Status.PARTIALLY_PAID, "Partial payment");
        bill.addPayment(new Payment("2", bill.getID(), BigDecimal.TEN, Payment.Method.CARD));
        check(bill.isFullyPaid(), "Fully paid");

        Prescription rx = new Prescription("RX", p, d, "Example");
        rx.addItem(new PrescriptionItem("I", "Placeholder", "Example", "Example", 1, "Example"));
        rejects(IllegalArgumentException.class, () -> q.getMedicalRecord().addPrescription(rx));
        p.getMedicalRecord().addPrescription(rx);
        char[] updated = "replacement".toCharArray();
        h.resetPassword(p.getID(), pass, updated);
        Path dir = Files.createTempDirectory("hospital-test");
        Path path = dir.resolve("snapshot.bin");
        try {
            FileSave file = new FileSave(path);
            rejects(NoSuchFileException.class, file::load);
            file.save(h);
            file.save(h);
            Hospital loaded = file.load();
            rejects(LoginException.class, () -> loaded.login(p.getID(), pass));
            Patient restored = (Patient) loaded.login(p.getID(), updated);
            Doctor doctor = (Doctor) loaded.login(d.getID(), pass);
            check(restored.getAppointments().get(0) == doctor.getAppointments().get(0), "Shared appointment");
            check(loaded.findBill(bill.getID()).getPatient() == restored, "Shared patient");
            check(restored.getMedicalRecord().getPrescriptions().get(0).getItemCount() == 1, "Prescription");
            Files.writeString(path, "damaged");
            rejects(IOException.class, file::load);
            check(Files.readString(path).equals("damaged"), "Preserve corrupted file");
        } finally {
            Files.deleteIfExists(path);
            Files.deleteIfExists(dir);
        }
        System.out.println(count + " checks passed.");
    }
}
