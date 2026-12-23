package management;

import exceptions.RoomUnavailableException;
import interfaces.ID;
import people.Doctor;
import people.Patient;
import java.io.Serializable;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Objects;
import static storage.Checks.money;
import static storage.Checks.text;

/*
 * Inpatient admission stay record from check-in until discharge.
 * Saves the room's daily rate and doctor's consultation fee as a snapshot
 * at admission time so future price changes never affect an ongoing stay.
 */
public final class Admission implements ID, Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final Patient patient;
    private final Doctor doctor;
    private final Room room;
    private final LocalDateTime admissionDate;
    private final double dailyRoomRate;
    private final double consultationRate;
    private LocalDateTime dischargeDate;

    public Admission(String id, Patient patient, Doctor doctor, Room room, LocalDateTime admissionDate)
            throws RoomUnavailableException {
        this.id = text(id, "id");
        this.patient = Objects.requireNonNull(patient);
        this.doctor = Objects.requireNonNull(doctor);
        this.room = Objects.requireNonNull(room);
        this.admissionDate = Objects.requireNonNull(admissionDate);

        if (admissionDate.isAfter(LocalDateTime.now()) || !doctor.isActive()) {
            throw new IllegalArgumentException("Invalid date or inactive doctor");
        }

        if (!room.isAvailable()) {
            throw new RoomUnavailableException("No beds available");
        }

        // Duplicate and overlapping stay check
        ArrayList<Admission> history = patient.getAdmissionHistory();
        for (int i = 0; i < history.size(); i++) {
            Admission old = history.get(i);
            if (old.isActive() || old.getDischargeDate().isAfter(admissionDate) || old.id.equals(this.id)) {
                throw new IllegalStateException("Duplicate or overlapping admission");
            }
        }

        // Room and consultation rate snapshot at admission
        dailyRoomRate = room.getDailyCharge();
        consultationRate = doctor.getConsultationFee();

        patient.addAdmission(this);
        room.occupy(this);
    }


    @Override
    public String getID() {
        return id;
    }


    public Patient getPatient() {
        return patient;
    }


    public Doctor getDoctor() {
        return doctor;
    }


    public Room getRoom() {
        return room;
    }


    public LocalDateTime getAdmissionDate() {
        return admissionDate;
    }


    public LocalDateTime getDischargeDate() {
        return dischargeDate;
    }


    public double getConsultationRate() {
        return consultationRate;
    }


    public double getDailyRoomRate() {
        return dailyRoomRate;
    }


    public boolean isActive() {
        return dischargeDate == null;
    }


    // Patient discharge and room release
    public void discharge(LocalDateTime when) {
        if (!isActive()) {
            throw new IllegalStateException("Already discharged");
        }

        if (when.isBefore(admissionDate) || when.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Invalid discharge date");
        }

        dischargeDate = when;
        room.release(this);
    }


    /*
     * Stay duration calculation in whole days (minimum 1 day).
     * Any partial extra hour or minute rounds up to the next full day.
     */
    public long calculateStayDuration() {
        LocalDateTime end = isActive() ? LocalDateTime.now() : dischargeDate;
        Duration stay = Duration.between(admissionDate, end);

        long days = stay.toDays();
        if (!stay.minusDays(days).isZero()) {
            days++;
        }

        if (days < 1) {
            return 1;
        }

        return days;
    }


    public double calculateRoomCharge() {
        return money(dailyRoomRate * calculateStayDuration());
    }
}
