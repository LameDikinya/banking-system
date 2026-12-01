package bank.controller;

/** The account types a teller can open, with the help text shown next to the choice. */
public enum AccountKind {
    SAVINGS("Savings", "Earns interest. Deposits only: no withdrawals."),
    INVESTMENT("Investment", "Earns higher interest. Deposits and withdrawals. Minimum opening deposit BWP500.00."),
    CHEQUE("Cheque", "For salaries. Deposits and withdrawals, no interest. Employed customers only.");

    private final String label;
    private final String description;

    AccountKind(String label, String description) {
        this.label = label;
        this.description = description;
    }

    public String getDescription() { return description; }

    @Override
    public String toString() { return label; }
}
