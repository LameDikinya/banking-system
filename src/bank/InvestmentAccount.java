package bank;

import java.math.BigDecimal;

/** Earns 5% monthly interest, allows deposits and withdrawals, needs BWP500.00 to open. */
public class InvestmentAccount extends Account implements InterestBearing, Withdrawable {
    public static final BigDecimal MONTHLY_RATE = new BigDecimal("0.05");
    public static final BigDecimal MINIMUM_OPENING_DEPOSIT = Money.of("500.00");

    public InvestmentAccount(String accountNumber, String branch, Customer owner, BigDecimal initialDeposit) {
        super(accountNumber, branch, owner, checkMinimum(initialDeposit));
    }

    private static BigDecimal checkMinimum(BigDecimal initialDeposit) {
        if (initialDeposit == null || Money.round(initialDeposit).compareTo(MINIMUM_OPENING_DEPOSIT) < 0) {
            throw new IllegalArgumentException(
                    "An Investment account needs an initial deposit of at least BWP" + MINIMUM_OPENING_DEPOSIT + ".");
        }
        return initialDeposit;
    }

    @Override public String getAccountType() { return "Investment"; }
    @Override public BigDecimal getMonthlyRate() { return MONTHLY_RATE; }

    @Override
    public void applyInterest() {
        BigDecimal interest = calculateInterest();
        if (interest.signum() > 0) {
            credit(Transaction.Type.INTEREST, interest, "Monthly interest");
        }
    }

    @Override
    public void withdraw(BigDecimal amount) {
        debit(amount, "Withdrawal");
    }
}
