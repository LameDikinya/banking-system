package bank.model;

import java.math.BigDecimal;
import java.util.List;

/** Salary account for employed customers. Deposits and withdrawals, no interest. */
public class ChequeAccount extends Account implements Withdrawable {
    private final Employer employer;

    public ChequeAccount(String accountNumber, String branch, Customer owner,
                         BigDecimal initialDeposit, Employer employer) {
        super(accountNumber, branch, owner, requireEmployer(employer, initialDeposit));
        this.employer = employer;
    }

    private ChequeAccount(String number, String branch, Customer owner, BigDecimal balance,
                          List<Transaction> history, Employer employer) {
        super(number, branch, owner, balance, history);
        this.employer = employer;
    }

    /** Rebuilds a stored cheque account (used by the persistence layer). */
    public static ChequeAccount restore(String number, String branch, Customer owner, BigDecimal balance,
                                        List<Transaction> history, Employer employer) {
        return new ChequeAccount(number, branch, owner, balance, history, employer);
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
