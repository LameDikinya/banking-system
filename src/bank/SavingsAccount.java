package bank;

import java.math.BigDecimal;

/** Earns 0.05% monthly interest. Deposits only: it does NOT implement Withdrawable. */
public class SavingsAccount extends Account implements InterestBearing {
    public static final BigDecimal MONTHLY_RATE = new BigDecimal("0.0005");

    public SavingsAccount(String accountNumber, String branch, Customer owner, BigDecimal initialDeposit) {
        super(accountNumber, branch, owner, initialDeposit);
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
