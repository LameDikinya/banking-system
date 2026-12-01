package bank.controller;

import bank.model.AuthService;
import bank.model.Bank;
import bank.model.DemoData;
import bank.model.User;
import bank.persistence.BankRepository;
import bank.persistence.Database;
import java.util.ArrayList;
import java.util.List;

/** Tests the controllers with fake screens: proves they work with no GUI at all. */
public class ControllerTests {
    private static int passed = 0;
    private static int failed = 0;

    // ---- fake screens and navigator ----
    static class FakeNav implements Navigator {
        String last = "";
        User user;
        public void showLogin() { last = "login"; }
        public void showCustomerScreen(User u) { last = "customer"; user = u; }
        public void showTellerScreen(User u) { last = "teller"; user = u; }
    }

    static class FakeLoginView implements LoginController.View {
        String error = "";
        public void showError(String m) { error = m; }
        public void clearPassword() { }
    }

    static class FakeAccountView implements AccountController.View {
        List<AccountRow> accounts = new ArrayList<>();
        List<TransactionRow> transactions = new ArrayList<>();
        boolean withdrawEnabled;
        String message = "";
        boolean isError;
        public void showWelcome(String n) { }
        public void showAccounts(List<AccountRow> r) { accounts = r; }
        public void showTransactions(List<TransactionRow> r) { transactions = r; }
        public void setWithdrawEnabled(boolean e) { withdrawEnabled = e; }
        public void showMessage(String m, boolean err) { message = m; isError = err; }
        public void clearAmount() { }
    }

    static class FakeTellerView implements TellerController.View {
        List<CustomerRow> customers = new ArrayList<>();
        String message = "";
        boolean isError;
        public void showCustomers(List<CustomerRow> r) { customers = r; }
        public void showMessage(String m, boolean err) { message = m; isError = err; }
        public void clearRegisterForm() { }
        public void clearOpenAccountForm() { }
    }

    public static void main(String[] args) {
        Bank bank = new Bank("Test Bank");
        AuthService auth = new AuthService();
        DemoData.load(bank, auth);
        Database db = Database.inMemory("controllertests");
        db.initSchema();
        BankRepository repo = new BankRepository(db);
        repo.saveAll(bank, auth);

        // ---- LoginController ----
        FakeNav nav = new FakeNav();
        FakeLoginView lv = new FakeLoginView();
        LoginController login = new LoginController(auth, nav);
        login.setView(lv);

        login.login("", "");
        check("login: blank input shows error", !lv.error.isEmpty() && nav.last.isEmpty());
        login.login("customer", "wrong-password");
        check("login: wrong password rejected", lv.error.startsWith("Incorrect") && nav.last.isEmpty());
        login.login("customer", "customer123");
        check("login: customer goes to customer screen", nav.last.equals("customer"));
        User customerUser = nav.user;
        login.login("teller", "teller123");
        check("login: teller goes to teller screen", nav.last.equals("teller"));
        User tellerUser = nav.user;

        // ---- AccountController ----
        FakeAccountView av = new FakeAccountView();
        AccountController acc = new AccountController(customerUser, nav, repo);
        acc.setView(av);
        acc.start();
        check("account: shows the 3 demo accounts", av.accounts.size() == 3);
        String savings = av.accounts.get(0).number();
        String investment = av.accounts.get(1).number();
        String cheque = av.accounts.get(2).number();

        acc.selectAccount(savings);
        check("account: savings disables withdraw", !av.withdrawEnabled);
        acc.selectAccount(cheque);
        check("account: cheque enables withdraw", av.withdrawEnabled);

        acc.deposit(savings, "100.00");
        check("account: deposit works", !av.isError && av.accounts.get(0).balance().equals("1100.00"));
        acc.deposit(savings, "abc");
        check("account: bad amount rejected", av.isError);
        acc.deposit(savings, "-5");
        check("account: negative deposit rejected", av.isError);
        acc.deposit(savings, "1.234");
        check("account: 3 decimals rejected", av.isError);
        acc.deposit(null, "10");
        check("account: no selection rejected", av.isError && av.message.startsWith("Select"));
        acc.withdraw(savings, "10");
        check("account: savings withdrawal refused", av.isError && av.message.contains("do not allow"));
        acc.withdraw(investment, "100.00");
        check("account: investment withdrawal works", !av.isError && av.accounts.get(1).balance().equals("400.00"));
        acc.withdraw(cheque, "999999");
        check("account: overdraw refused", av.isError && av.message.startsWith("Insufficient"));
        acc.deposit("ACC999999", "10");
        check("account: other people's accounts unreachable", av.isError);
        acc.selectAccount(investment);
        check("account: history shows newest first", av.transactions.get(0).type().equals("WITHDRAWAL"));

        boolean blocked = false;
        try { new AccountController(tellerUser, nav, repo); } catch (IllegalArgumentException e) { blocked = true; }
        check("account: teller cannot open customer screen", blocked);

        // ---- TellerController ----
        FakeTellerView tv = new FakeTellerView();
        TellerController teller = new TellerController(bank, auth, tellerUser, nav, repo);
        teller.setView(tv);
        teller.start();
        check("teller: lists existing customer", tv.customers.size() == 1);

        teller.registerCustomer("Neo", "Kgosi", "Francistown", "neo", "pass123");
        check("teller: registers customer + login", !tv.isError && tv.customers.size() == 2
                && auth.authenticate("neo", "pass123").isPresent());
        teller.registerCustomer("A", "B", "C", "neo", "pass123");
        check("teller: duplicate username rejected, no orphan customer", tv.isError && tv.customers.size() == 2);
        teller.registerCustomer("A", "B", "C", "abc", "123");
        check("teller: short password rejected", tv.isError && tv.customers.size() == 2);
        teller.registerCustomer("", "B", "C", "abc", "pass123");
        check("teller: blank field rejected", tv.isError);

        CustomerRow neo = tv.customers.get(1);
        teller.openAccount(neo, AccountKind.INVESTMENT, "Main", "499.99", "", "");
        check("teller: investment under 500 rejected", tv.isError && tv.message.contains("500.00"));
        teller.openAccount(neo, AccountKind.INVESTMENT, "Main", "500", "", "");
        check("teller: investment at 500 opens", !tv.isError && tv.customers.get(1).accountCount() == 1);
        teller.openAccount(neo, AccountKind.CHEQUE, "Main", "0", "", "");
        check("teller: cheque without employer rejected", tv.isError);
        teller.openAccount(neo, AccountKind.CHEQUE, "Main", "0", "Acme", "Main Mall");
        check("teller: cheque with employer opens", !tv.isError && tv.customers.get(1).accountCount() == 2);
        teller.openAccount(neo, AccountKind.SAVINGS, "Main", "", "", "");
        check("teller: savings with blank deposit opens", !tv.isError && tv.customers.get(1).accountCount() == 3);
        teller.openAccount(null, AccountKind.SAVINGS, "Main", "10", "", "");
        check("teller: no customer selected rejected", tv.isError);

        teller.payInterest();
        check("teller: pay interest reports accounts", !tv.isError && tv.message.contains("interest-bearing"));

        blocked = false;
        try { new TellerController(bank, auth, customerUser, nav, repo); } catch (IllegalArgumentException e) { blocked = true; }
        check("teller: customer cannot open teller screen", blocked);

        System.out.println("\n" + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    private static void check(String name, boolean ok) {
        if (ok) passed++; else failed++;
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
    }
}
