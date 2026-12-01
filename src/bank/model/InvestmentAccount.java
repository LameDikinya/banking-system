package bank.model;

import java.math.BigDecimal;
import java.util.List;

/** Earns 5% monthly interest, allows deposits and withdrawals, needs BWP500.00 to open. */
public class InvestmentAccount extends Account implements InterestBearing, Withdrawable {
    public static final BigDecimal MONTHLY_RATE = new BigDecimal("0.05");
    public static final BigDecimal MINIMUM_OPENING_DEPOSIT = Money.of("500.00");

    public InvestmentAccount(String accountNumber, String branch, Customer owner, BigDecimal initialDeposit) {
        super(accountNumber, branch, owner, checkMinimum(initialDeposit));
    }

    private InvestmentAccount(String number, String branch, Customer owner, BigDecimal balance, List<Transaction> history) {
        super(number, branch, owner, balance, history);
    }

    /** Rebuilds a stored investment account (used by the persistence layer). */
    public static InvestmentAccount restore(String number, String branch, Customer owner,
                                            BigDecimal balance, List<Transaction> history) {
        return new InvestmentAccount(number, branch, owner, balance, history);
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
