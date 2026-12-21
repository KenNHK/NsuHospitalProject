package app;

import exceptions.HospitalException;
import login.FileSave;
import management.*;
import management.billings.*;
import people.*;
import services.HospitalService;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.LocalDateTime;

public class Main {
    public static void main(String[] args) {
        Path path = Path.of("data", "demo.bin");
        FileSave file = new FileSave(path);
        try {
            if (Files.notExists(path)) {
                file.save(createDemo());
                System.out.println("Saved fictional demo data.");
            }
            Hospital hospital = file.load();
            System.out.println(hospital.getName());
            for (Patient patient : hospital.getPatients()) {
                System.out.println(patient);
                patient.getAppointments().forEach(a -> System.out.println(a.getSummary()));
            }
            for (Bill bill : hospital.getBills()) {
                System.out.println(bill.getStatus() + " | Due BDT " + bill.calculateDueAmount());
            }
        } catch (HospitalException | IOException e) {
            System.err.println("Demo failed at " + path.toAbsolutePath() + " - " + e.getMessage());
        }
    }

    private static Hospital createDemo() throws HospitalException {
        Hospital h = new Hospital("H1", "Campus Demo Hospital");
        HospitalService service = new HospitalService(h);
        Department department = new Department("D1", "General");
        Room room = new Room("R1", "101", 2, new BigDecimal("2500"));
        department.addRoom(room);
        h.addDepartment(department);

        Doctor doctor = new Doctor(h.nextID(Doctor.class), "Dr. Demo", "General", new BigDecimal("1000"));
        doctor.setDepartment(department);
        Patient patient = new Patient(h.nextID(Patient.class), "Example Patient", "Demo contact");
        h.register(doctor, "demo-doctor".toCharArray());
        h.register(patient, "demo-patient".toCharArray());

        Admission stay = service.admitPatient(patient, doctor, room);
        Bill bill = service.dischargeAndBill(stay, BigDecimal.ZERO);
        bill.addPayment(new Payment("P1", bill.getID(), new BigDecimal("500"), Payment.Method.CASH));
        service.bookAppointment(patient, doctor, LocalDateTime.now().plusDays(7).withNano(0), 30, "Follow-up");
        return h;
    }
}
