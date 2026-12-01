package bank.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Abstract base class for all accounts. An account cannot exist without an owner. */
public abstract class Account {
    private final String accountNumber;
    private final String branch;
    private final Customer owner;
    private BigDecimal balance = Money.of("0");
    private final List<Transaction> transactions = new ArrayList<>();

    protected Account(String accountNumber, String branch, Customer owner, BigDecimal initialDeposit) {
        if (owner == null) {
            throw new IllegalArgumentException("An account must be held by a customer.");
        }
        if (initialDeposit == null || initialDeposit.signum() < 0) {
            throw new IllegalArgumentException("Initial deposit cannot be negative.");
        }
        this.accountNumber = accountNumber;
        this.branch = branch;
        this.owner = owner;
        owner.addAccount(this);
        if (initialDeposit.signum() > 0) {
            credit(Transaction.Type.DEPOSIT, Money.round(initialDeposit), "Initial deposit");
        }
    }

    /** Rebuilds a stored account with its saved balance and history (used by the persistence layer). */
    protected Account(String accountNumber, String branch, Customer owner,
                      BigDecimal balance, List<Transaction> history) {
        if (owner == null) {
            throw new IllegalArgumentException("An account must be held by a customer.");
        }
        if (balance == null || balance.signum() < 0) {
            throw new IllegalArgumentException("Stored balance cannot be negative.");
        }
        this.accountNumber = accountNumber;
        this.branch = branch;
        this.owner = owner;
        this.balance = Money.round(balance);
        this.transactions.addAll(history);
        owner.addAccount(this);
    }

    /** Abstract: each account type names itself (overridden in every subclass). */
    public abstract String getAccountType();

    /** Deposit (overload 1). */
    public void deposit(BigDecimal amount) {
        deposit(amount, "Deposit");
    }

    /** Deposit with a note (overload 2). */
    public void deposit(BigDecimal amount, String note) {
        requirePositive(amount);
        credit(Transaction.Type.DEPOSIT, Money.round(amount), note);
    }

    // ---- helpers for subclasses (encapsulation: balance is only changed here) ----

    protected void credit(Transaction.Type type, BigDecimal amount, String note) {
        balance = balance.add(amount);
        transactions.add(new Transaction(type, amount, balance, note));
    }

    protected void debit(BigDecimal amount, String note) {
        requirePositive(amount);
        BigDecimal value = Money.round(amount);
        if (value.compareTo(balance) > 0) {
            throw new IllegalArgumentException("Insufficient funds: balance is BWP" + balance
                    + ", requested BWP" + value + ".");
        }
        balance = balance.subtract(value);
        transactions.add(new Transaction(Transaction.Type.WITHDRAWAL, value, balance, note));
    }

    private static void requirePositive(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
    }

    public String getAccountNumber() { return accountNumber; }
    public String getBranch() { return branch; }
    public Customer getOwner() { return owner; }
    public BigDecimal getBalance() { return balance; }

    public List<Transaction> getTransactions() {
        return Collections.unmodifiableList(transactions);
    }

    @Override
    public String toString() {
        return String.format("%s %s (%s) balance BWP%s", getAccountType(), accountNumber, branch, balance);
    }
}
