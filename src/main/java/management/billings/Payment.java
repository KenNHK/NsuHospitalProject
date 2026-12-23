package management.billings;

import interfaces.ID;
import storage.Checks;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;
import static storage.Checks.money;
import static storage.Checks.text;

// Single bill payment record
public class Payment implements ID, Serializable {
    private static final long serialVersionUID = 1L;

    public enum Method {
        CASH, CARD, BKASH, NAGAD
    }


    private final String id;
    private final String billId;
    private final double amount;
    private final Method method;
    private final LocalDateTime paymentDate = LocalDateTime.now();

    public Payment(String id, String billId, double amount, Method method) {
        this.id = text(id, "id");
        this.billId = text(billId, "billId");
        this.amount = money(amount);

        if (this.amount <= 0.0) {
            throw new IllegalArgumentException("Zero payment");
        }

        this.method = Objects.requireNonNull(method);
    }


    @Override
    public String getID() {
        return id;
    }


    public String getBillId() {
        return billId;
    }


    public double getAmount() {
        return amount;
    }


    public Method getMethod() {
        return method;
    }


    public LocalDateTime getPaymentDate() {
        return paymentDate;
    }


    // Short payment receipt line
    public String getReceiptSummary() {
        return id + " " + method + " BDT " + Checks.formatMoney(amount);
    }
}
