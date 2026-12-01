package bank.model;

import java.math.BigDecimal;

/** Implemented by accounts that earn monthly interest (Savings, Investment). */
public interface InterestBearing {
    BigDecimal getBalance();          // satisfied by Account.getBalance()
    BigDecimal getMonthlyRate();      // e.g. 0.05 means 5%
    void applyInterest();

    /** Default behaviour shared by all interest-bearing accounts. */
    default BigDecimal calculateInterest() {
        return Money.round(getBalance().multiply(getMonthlyRate()));
    }
}
