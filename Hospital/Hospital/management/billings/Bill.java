package management.billings;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import interfaces.ID;
import static storage.Checks.*;
import people.Patient;
import exceptions.InvalidPaymentException;

public class Bill implements ID, Serializable {
    private static final long serialVersionUID = 1L;
    private final String id;
    private final Patient patient;
    private final BigDecimal consultationCharge;
    private final BigDecimal roomCharge;
    private final BigDecimal otherCharges;

    public Bill(String id, Patient patient, BigDecimal consultationCharge, BigDecimal roomCharge, BigDecimal otherCharges) {
        this.id = text(id, "id");
        this.patient = Objects.requireNonNull(patient);
        this.consultationCharge = money(consultationCharge);
        this.roomCharge = money(roomCharge);
        this.otherCharges = money(otherCharges);
    }

    public String getID() { return id; }
    public Patient getPatient() { return patient; }
    public BigDecimal getConsultationCharge() { return consultationCharge; }
    public BigDecimal getRoomCharge() { return roomCharge; }
    public BigDecimal getOtherCharges() { return otherCharges; }

    public enum Status { UNPAID, PARTIALLY_PAID, PAID }
    private final LocalDateTime issuedAt = LocalDateTime.now();
    private final LinkedHashMap<String, Payment> payments = new LinkedHashMap<>();
    private BigDecimal discount = BigDecimal.ZERO;

    public LocalDateTime getIssuedAt() { return issuedAt; }
    public List<Payment> getPayments() { return List.copyOf(payments.values()); }
    public BigDecimal getDiscount() { return discount; }

    private BigDecimal subtotal() { return consultationCharge.add(roomCharge).add(otherCharges); }
    public BigDecimal calculateTotal() { return subtotal().subtract(discount); }
    public BigDecimal calculatePaidAmount() {
        return payments.values().stream().map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal calculateDueAmount() { return calculateTotal().subtract(calculatePaidAmount()); }
    public boolean isFullyPaid() { return calculateDueAmount().signum() == 0; }
    public Status getStatus() {
        if (isFullyPaid()) return Status.PAID;
        return payments.isEmpty() ? Status.UNPAID : Status.PARTIALLY_PAID;
    }

    public void applyDiscount(BigDecimal value) throws InvalidPaymentException {
        BigDecimal amount = money(value);
        if (amount.add(calculatePaidAmount()).compareTo(subtotal()) > 0)
            throw new InvalidPaymentException("Discount exceeds remaining charges");
        discount = amount;
    }

    public void addPayment(Payment payment) throws InvalidPaymentException {
        if (!id.equals(payment.getBillId()) || payments.containsKey(payment.getID())
                || payment.getAmount().compareTo(calculateDueAmount()) > 0)
            throw new InvalidPaymentException("Wrong bill, duplicate payment or overpayment");
        payments.put(payment.getID(), payment);
    }
}
