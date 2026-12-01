package bank.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** One recorded balance change: the audit trail for an account. */
public class Transaction {
    public enum Type { DEPOSIT, WITHDRAWAL, INTEREST }

    private final LocalDateTime timestamp;
    private final Type type;
    private final BigDecimal amount;
    private final BigDecimal balanceAfter;
    private final String note;

    public Transaction(Type type, BigDecimal amount, BigDecimal balanceAfter, String note) {
        this(LocalDateTime.now(), type, amount, balanceAfter, note);
    }

    /** Rebuilds a stored transaction (used by the persistence layer). */
    public Transaction(LocalDateTime timestamp, Type type, BigDecimal amount, BigDecimal balanceAfter, String note) {
        this.timestamp = timestamp;
        this.type = type;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.note = note;
    }

    public LocalDateTime getTimestamp() { return timestamp; }
    public Type getType() { return type; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
    public String getNote() { return note; }

    @Override
    public String toString() {
        return String.format("%s  %-10s BWP%10s  balance BWP%10s  %s",
                timestamp.withNano(0), type, amount, balanceAfter, note);
    }
}
