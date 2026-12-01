package bank.model;

import java.math.BigDecimal;

/** Plain-Java tests (no libraries needed). Run: java -cp out bank.model.BankingTests */
public class BankingTests {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        Bank bank = new Bank("Test Bank");
        Customer c = bank.registerCustomer("Test", "User", "Gaborone");
        Employer emp = new Employer("Acme", "Main Mall");

        // Account / customer rules
        expectThrows("account without owner", () -> new SavingsAccount("X1", "B", null, BigDecimal.ZERO));
        check("customer can hold multiple accounts", () -> {
            bank.openSavingsAccount(c, "B", Money.of("100"));
            bank.openInvestmentAccount(c, "B", Money.of("500"));
            bank.openChequeAccount(c, "B", Money.of("0"), emp);
            return c.getAccounts().size() == 3;
        });

        // Opening rules
        expectThrows("investment below 500", () -> bank.openInvestmentAccount(c, "B", Money.of("499.99")));
        check("investment at exactly 500", () -> bank.openInvestmentAccount(c, "B", Money.of("500.00")) != null);
        expectThrows("cheque without employer", () -> bank.openChequeAccount(c, "B", Money.of("0"), null));
        expectThrows("failed account is not left on customer", () -> {
            int before = c.getAccounts().size();
            try { bank.openInvestmentAccount(c, "B", Money.of("10")); }
            finally { if (c.getAccounts().size() != before) throw new IllegalStateException("orphan"); }
            throw new IllegalArgumentException("expected");
        });

        // Deposits and withdrawals
        SavingsAccount sav = bank.openSavingsAccount(c, "B", Money.of("1000.00"));
        InvestmentAccount inv = bank.openInvestmentAccount(c, "B", Money.of("1000.00"));
        ChequeAccount chq = bank.openChequeAccount(c, "B", Money.of("0"), emp);

        check("deposit increases balance", () -> { chq.deposit(Money.of("250.50")); return chq.getBalance().equals(Money.of("250.50")); });
        check("withdraw decreases balance", () -> { chq.withdraw(Money.of("50.50")); return chq.getBalance().equals(Money.of("200.00")); });
        expectThrows("overdraw", () -> chq.withdraw(Money.of("200.01")));
        expectThrows("negative deposit", () -> chq.deposit(Money.of("-5")));
        expectThrows("zero deposit", () -> inv.deposit(Money.of("0")));
        check("savings is not withdrawable", () -> !(((Object) sav) instanceof Withdrawable));

        // Interest
        BigDecimal chqBefore = chq.getBalance();
        bank.payMonthlyInterest();
        check("investment pays 5%", () -> inv.getBalance().equals(Money.of("1050.00")));
        check("savings pays 0.05%", () -> sav.getBalance().equals(Money.of("1000.50")));
        check("cheque pays no interest", () -> chq.getBalance().equals(chqBefore));

        // Audit trail
        check("every balance change is recorded", () -> inv.getTransactions().size() == 2
                && inv.getTransactions().get(1).getType() == Transaction.Type.INTEREST);

        // Numbers are not wasted by refused attempts
        Bank numbering = new Bank("N");
        Customer nc = numbering.registerCustomer("A", "B", "C");
        try { numbering.openInvestmentAccount(nc, "B", Money.of("10")); } catch (IllegalArgumentException ignored) { }
        try { numbering.registerCustomer("", "B", "C"); } catch (IllegalArgumentException ignored) { }
        check("refused attempts do not use up account or customer numbers", () ->
                numbering.openSavingsAccount(nc, "B", Money.of("1")).getAccountNumber().equals("ACC001001")
                        && numbering.registerCustomer("D", "E", "F").getCustomerId().equals("CUST0002"));

        // Authentication
        AuthService auth = new AuthService();
        auth.registerUser("sam", "secret1", Role.CUSTOMER, c);
        check("correct login works", () -> auth.authenticate("sam", "secret1").isPresent());
        check("username is case-insensitive", () -> auth.authenticate("SAM", "secret1").isPresent());
        check("wrong password fails", () -> auth.authenticate("sam", "nope").isEmpty());
        check("unknown user fails", () -> auth.authenticate("ghost", "secret1").isEmpty());
        expectThrows("duplicate username", () -> auth.registerUser("Sam", "secret2", Role.CUSTOMER, c));
        expectThrows("short password", () -> auth.registerUser("kim", "123", Role.CUSTOMER, c));
        expectThrows("customer login without customer", () -> auth.registerUser("lee", "secret1", Role.CUSTOMER, null));

        System.out.println("\n" + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    private static void check(String name, java.util.function.BooleanSupplier test) {
        boolean ok;
        try { ok = test.getAsBoolean(); } catch (Exception e) { ok = false; }
        report(name, ok);
    }

    private static void expectThrows(String name, Runnable action) {
        boolean threw = false;
        try { action.run(); } catch (IllegalArgumentException e) { threw = true; }
        report("rejects: " + name, threw);
    }

    private static void report(String name, boolean ok) {
        if (ok) passed++; else failed++;
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
    }
}
