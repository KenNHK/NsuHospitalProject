package management.billings;

import exceptions.InvalidPaymentException;
import interfaces.ID;
import people.Patient;
import storage.Checks;
import storage.RecordList;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Objects;
import static storage.Checks.money;
import static storage.Checks.text;

/*
 * Patient bill holding consultation, room, and other charges (including
 * medicine orders), discounts, and payments.
 * Once a bill is fully paid with recorded payments, nobody can reopen it
 * by lowering the discount. Only an administrator can fully waive a bill.
 */
public class Bill implements ID, Serializable {
    private static final long serialVersionUID = 1L;

    public enum Status {
        UNPAID, PARTIALLY_PAID, PAID
    }


    private final String id;
    private final Patient patient;
    private final double consultationCharge;
    private final double roomCharge;
    private final double otherCharges;
    private final LocalDateTime issuedAt = LocalDateTime.now();
    private final RecordList<Payment> payments = new RecordList<Payment>();
    private ArrayList<String> changes = new ArrayList<String>();
    private double discount = 0.0;
    private String description = "";

    public Bill(String id, Patient patient, double consultationCharge, double roomCharge, double otherCharges) {
        this.id = text(id, "id");
        this.patient = Objects.requireNonNull(patient);
        this.consultationCharge = money(consultationCharge);
        this.roomCharge = money(roomCharge);
        this.otherCharges = money(otherCharges);
    }


    @Override
    public String getID() {
        return id;
    }


    public Patient getPatient() {
        return patient;
    }


    public double getConsultationCharge() {
        return consultationCharge;
    }


    public double getRoomCharge() {
        return roomCharge;
    }


    public double getOtherCharges() {
        return otherCharges;
    }


    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }


    public ArrayList<Payment> getPayments() {
        return payments.getAll();
    }


    public double getDiscount() {
        return discount;
    }


    public String getDescription() {
        return description == null ? "" : description;
    }


    public void setDescription(String note) {
        description = note == null ? "" : note.strip();
    }


    // Subtotal before discount
    private double subtotal() {
        return money(consultationCharge + roomCharge + otherCharges);
    }


    // Final total after discount
    public double calculateTotal() {
        return money(Math.max(0.0, subtotal() - discount));
    }


    // Total paid amount calculation
    public double calculatePaidAmount() {
        double sum = 0.0;
        ArrayList<Payment> all = payments.getAll();

        for (int i = 0; i < all.size(); i++) {
            sum += all.get(i).getAmount();
        }

        return money(sum);
    }


    public double calculateDueAmount() {
        double due = calculateTotal() - calculatePaidAmount();
        if (due <= 0.001) {
            return 0.0;
        }

        return money(due);
    }


    public boolean isFullyPaid() {
        return calculateDueAmount() <= 0.001;
    }


    public Status getStatus() {
        if (isFullyPaid()) {
            return Status.PAID;
        }

        if (payments.isEmpty()) {
            return Status.UNPAID;
        }

        return Status.PARTIALLY_PAID;
    }


    // Display status label
    public String statusLabel() {
        if (isFullyPaid() && payments.isEmpty() && discount > 0.0) {
            return "WAIVED";
        }

        if (subtotal() <= 0.001) {
            return "NO CHARGE";
        }

        return getStatus().name();
    }


    public void applyDiscount(double value) throws InvalidPaymentException {
        double amount = money(value);

        if (isFullyPaid() && !payments.isEmpty()) {
            throw new InvalidPaymentException("Paid bills cannot be changed");
        }

        if (amount + calculatePaidAmount() > subtotal() + 0.001) {
            throw new InvalidPaymentException("Discount exceeds remaining charges");
        }

        discount = amount;
    }


    public void addPayment(Payment payment) throws InvalidPaymentException {
        if (payment == null) {
            throw new InvalidPaymentException("Payment is required");
        }

        if (!id.equals(payment.getBillId())) {
            throw new InvalidPaymentException("Payment does not belong to this bill");
        }

        if (payments.containsId(payment.getID())) {
            throw new InvalidPaymentException("Duplicate payment ID");
        }

        if (payment.getAmount() > calculateDueAmount() + 0.001) {
            throw new InvalidPaymentException("Payment exceeds the remaining due amount");
        }

        payments.add(payment);
    }


    // Role-checked discount update with history entry
    public void applyDiscount(double value, String actor, boolean administrator) throws InvalidPaymentException {
        String account = text(actor, "Account ID");
        double amount = money(value);

        if (isFullyPaid() && !payments.isEmpty()) {
            throw new InvalidPaymentException("Paid bills cannot be changed");
        }

        if (!administrator && (Math.abs((amount + calculatePaidAmount()) - subtotal()) <= 0.001 || isFullyPaid())) {
            throw new InvalidPaymentException("Only an administrator can waive a bill or change a settled discount");
        }

        double old = discount;
        applyDiscount(amount);

        if (Math.abs(old - discount) > 0.001) {
            logChange("Discount " + Checks.formatMoney(old) + " to " + Checks.formatMoney(discount) + " BDT by " + account);
        }
    }


    public void addPayment(Payment payment, String actor) throws InvalidPaymentException {
        String account = text(actor, "Account ID");
        addPayment(payment);
        logChange("Payment " + payment.getID() + " BDT " + Checks.formatMoney(payment.getAmount()) + " by " + account);
    }


    private void logChange(String entry) {
        if (changes == null) {
            changes = new ArrayList<String>();
        }

        changes.add(entry);
    }


    public String changeHistory() {
        String result = "";
        if (changes != null) {
            for (int i = 0; i < changes.size(); i++) {
                result += changes.get(i) + "\n";
            }
        }

        return result;
    }
}
