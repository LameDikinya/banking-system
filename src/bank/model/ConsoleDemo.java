package bank.model;

/** Console demo of the core model (no GUI or database yet). */
public class ConsoleDemo {
    public static void main(String[] args) {
        Bank bank = new Bank("Demo Bank");

        Customer lame = bank.registerCustomer("Lame", "Dikinya", "Plot 123, Gaborone");
        Employer employer = new Employer("Acme Ltd", "Main Mall, Gaborone");

        SavingsAccount savings = bank.openSavingsAccount(lame, "Gaborone Main", Money.of("1000.00"));
        InvestmentAccount investment = bank.openInvestmentAccount(lame, "Gaborone Main", Money.of("500.00"));
        ChequeAccount cheque = bank.openChequeAccount(lame, "Gaborone Main", Money.of("0"), employer);

        cheque.deposit(Money.of("8500.00"), "Salary");
        cheque.withdraw(Money.of("1200.00"));
        investment.deposit(Money.of("500.00"));

        System.out.println("--- Before interest ---");
        lame.getAccounts().forEach(System.out::println);

        bank.payMonthlyInterest();

        System.out.println("\n--- After monthly interest ---");
        lame.getAccounts().forEach(System.out::println);

        System.out.println("\n--- Investment history ---");
        investment.getTransactions().forEach(System.out::println);

        System.out.println("\nTotal across all accounts: BWP" + lame.getTotalBalance());

        // Business rules being enforced:
        tryIt("Investment below BWP500", () -> bank.openInvestmentAccount(lame, "Gaborone Main", Money.of("499.99")));
        tryIt("Cheque without employer", () -> bank.openChequeAccount(lame, "Gaborone Main", Money.of("0"), null));
        tryIt("Overdraw cheque", () -> cheque.withdraw(Money.of("999999")));
        System.out.println("Savings can withdraw? " + (savings instanceof Withdrawable));
    }

    private static void tryIt(String label, Runnable action) {
        try {
            action.run();
            System.out.println(label + ": allowed (unexpected)");
        } catch (IllegalArgumentException e) {
            System.out.println(label + ": rejected -> " + e.getMessage());
        }
    }
}
