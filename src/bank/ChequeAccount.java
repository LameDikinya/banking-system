package bank;

import java.math.BigDecimal;

/** Salary account for employed customers. Deposits and withdrawals, no interest. */
public class ChequeAccount extends Account implements Withdrawable {
    private final Employer employer;

    public ChequeAccount(String accountNumber, String branch, Customer owner,
                         BigDecimal initialDeposit, Employer employer) {
        super(accountNumber, branch, owner, requireEmployer(employer, initialDeposit));
        this.employer = employer;
    }

    private static BigDecimal requireEmployer(Employer employer, BigDecimal initialDeposit) {
        if (employer == null) {
            throw new IllegalArgumentException("A Cheque account is only for employed customers: employer details are required.");
        }
        return initialDeposit;
    }

    @Override public String getAccountType() { return "Cheque"; }
    public Employer getEmployer() { return employer; }

    @Override
    public void withdraw(BigDecimal amount) {
        debit(amount, "Withdrawal");
    }
}
