package bank.model;

import java.math.BigDecimal;
import java.util.List;

/** Earns 0.05% monthly interest. Deposits only: it does NOT implement Withdrawable. */
public class SavingsAccount extends Account implements InterestBearing {
    public static final BigDecimal MONTHLY_RATE = new BigDecimal("0.0005");

    public SavingsAccount(String accountNumber, String branch, Customer owner, BigDecimal initialDeposit) {
        super(accountNumber, branch, owner, initialDeposit);
    }

    private SavingsAccount(String number, String branch, Customer owner, BigDecimal balance, List<Transaction> history) {
        super(number, branch, owner, balance, history);
    }

    /** Rebuilds a stored savings account (used by the persistence layer). */
    public static SavingsAccount restore(String number, String branch, Customer owner,
                                         BigDecimal balance, List<Transaction> history) {
        return new SavingsAccount(number, branch, owner, balance, history);
    }

    @Override public String getAccountType() { return "Savings"; }
    @Override public BigDecimal getMonthlyRate() { return MONTHLY_RATE; }

    @Override
    public void applyInterest() {
        BigDecimal interest = calculateInterest();
        if (interest.signum() > 0) {
            credit(Transaction.Type.INTEREST, interest, "Monthly interest");
        }
    }
}
