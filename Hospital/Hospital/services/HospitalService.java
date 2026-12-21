package services;

import management.*;
import management.billings.Bill;
import management.records.Appointment;
import people.*;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.*;
import exceptions.*;

public final class HospitalService {
    private final Hospital hospital;

    public HospitalService(Hospital hospital) {
        this.hospital = Objects.requireNonNull(hospital);
    }

    private void requireRegistered(Person person) {
        if (hospital.findPerson(person.getID()) != person)
            throw new IllegalArgumentException("Register " + person.getID() + " first");
    }

    public Appointment bookAppointment(Patient patient, Doctor doctor, LocalDateTime start,
                                       int minutes, String reason) throws AppointmentConflictException {
        requireRegistered(patient);
        requireRegistered(doctor);
        return new Appointment(UUID.randomUUID().toString(), patient, doctor, start, minutes, reason);
    }

    public Admission admitPatient(Patient patient, Doctor doctor, Room room) throws RoomUnavailableException {
        requireRegistered(patient);
        requireRegistered(doctor);
        if (hospital.getDepartments().stream().noneMatch(d -> d.findRoom(room.getID()) == room))
            throw new IllegalArgumentException("Room does not belong to this hospital");
        return new Admission(UUID.randomUUID().toString(), patient, doctor, room, LocalDateTime.now());
    }

    public Bill dischargeAndBill(Admission stay, BigDecimal extras) throws DuplicateIdException {
        requireRegistered(stay.getPatient());
        requireRegistered(stay.getDoctor());
        String id = "B-" + stay.getID();
        if (hospital.findBill(id) != null) throw new DuplicateIdException("Stay already billed");
        BigDecimal checked = storage.Checks.money(extras);
        stay.discharge(LocalDateTime.now());
        Bill bill = new Bill(id, stay.getPatient(), stay.getDoctor().getConsultationFee(),
                stay.calculateRoomCharge(), checked);
        hospital.addBill(bill);
        return bill;
    }
}
