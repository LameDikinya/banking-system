package bank.model;

/** Sample data so the application has something to show on first run (there is no database yet). */
public final class DemoData {
    private DemoData() { }

    public static void load(Bank bank, AuthService auth) {
        auth.registerUser("teller", "teller123", Role.TELLER, null);

        Customer demo = bank.registerCustomer("Demo", "Customer", "Plot 1, Gaborone");
        auth.registerUser("customer", "customer123", Role.CUSTOMER, demo);

        bank.openSavingsAccount(demo, "Gaborone Main", Money.of("1000.00"));
        bank.openInvestmentAccount(demo, "Gaborone Main", Money.of("500.00"));
        ChequeAccount cheque = bank.openChequeAccount(demo, "Gaborone Main", Money.of("2500.00"),
                new Employer("Acme Ltd", "Main Mall, Gaborone"));
        cheque.withdraw(Money.of("300.00"));
    }
}
