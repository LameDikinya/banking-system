package bank.integration;

import bank.controller.*;
import bank.model.*;
import bank.persistence.BankRepository;
import bank.persistence.Database;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

/**
 * Integration tests: controller -> core model -> JDBC -> H2 database, working together.
 * Every database check uses a SEPARATE JDBC connection, so it only sees data that was really committed.
 * (The same flow through the real JavaFX screens is in bank.integration.gui.GuiIntegrationTest.)
 */
public class IntegrationTests {
    private static int passed = 0;
    private static int failed = 0;
    private static final String URL = "jdbc:h2:mem:integration;DB_CLOSE_DELAY=-1";

    // ---- minimal stand-ins for the screens ----
    static class Nav implements Navigator {
        String screen = ""; User user;
        public void showLogin() { screen = "login"; }
        public void showCustomerScreen(User u) { screen = "customer"; user = u; }
        public void showTellerScreen(User u) { screen = "teller"; user = u; }
    }
    static class LoginScreen implements LoginController.View {
        String error = "";
        public void showError(String m) { error = m; }
        public void clearPassword() { }
    }
    static class AccountScreen implements AccountController.View {
        List<AccountRow> accounts = new ArrayList<>(); String message = ""; boolean isError;
        public void showWelcome(String n) { }
        public void showAccounts(List<AccountRow> r) { accounts = r; }
        public void showTransactions(List<TransactionRow> r) { }
        public void setWithdrawEnabled(boolean e) { }
        public void showMessage(String m, boolean err) { message = m; isError = err; }
        public void clearAmount() { }
    }
    static class TellerScreen implements TellerController.View {
        List<CustomerRow> customers = new ArrayList<>(); String message = ""; boolean isError;
        public void showCustomers(List<CustomerRow> r) { customers = r; }
        public void showMessage(String m, boolean err) { message = m; isError = err; }
        public void clearRegisterForm() { }
        public void clearOpenAccountForm() { }
    }

    /** One running copy of the application, as BankingApp would build it at start-up. */
    static class App {
        final Database db = new Database(URL);
        final BankRepository repo = new BankRepository(db);
        Bank bank; AuthService auth;
        final Nav nav = new Nav();

        App start() {
            db.initSchema();
            boolean first = repo.isEmpty();
            bank = repo.loadBank("Test Bank");
            auth = repo.loadAuth(bank);
            if (first) { DemoData.load(bank, auth); repo.saveAll(bank, auth); }
            return this;
        }
        LoginScreen login(String user, String pass) {
            LoginController lc = new LoginController(auth, nav);
            LoginScreen v = new LoginScreen();
            lc.setView(v);
            lc.login(user, pass);
            return v;
        }
        AccountController accountController(AccountScreen v) {
            AccountController c = new AccountController(nav.user, nav, repo);
            c.setView(v); c.start(); return c;
        }
        TellerController tellerController(TellerScreen v) {
            TellerController c = new TellerController(bank, auth, nav.user, nav, repo);
            c.setView(v); c.start(); return c;
        }
    }

    public static void main(String[] args) throws Exception {
        // =====================================================================
        // IT-1  First start-up: empty database is created and seeded
        // =====================================================================
        App app = new App().start();
        check("IT-1  schema created and demo data seeded", () ->
                count("customers") == 1 && count("accounts") == 3 && count("users") == 2 && count("cheque_accounts") == 1);
        check("IT-1  opening balances stored with their transactions", () ->
                balance("ACC001001").equals("1000.00") && count("transactions") == 4);   // 3 openings + 1 withdrawal on cheque

        // =====================================================================
        // IT-2  Customer flow: login -> controller -> model -> database
        // =====================================================================
        LoginScreen bad = app.login("customer", "wrong");
        check("IT-2a wrong password is refused and no screen opens", bad.error.startsWith("Incorrect") && app.nav.screen.isEmpty());

        app.login("customer", "customer123");
        check("IT-2b correct login opens the customer screen", app.nav.screen.equals("customer"));

        AccountScreen cs = new AccountScreen();
        AccountController customer = app.accountController(cs);
        String savings = cs.accounts.get(0).number(), investment = cs.accounts.get(1).number();

        customer.deposit(savings, "250.00");
        check("IT-2c deposit changes the model", app.bank.getAccounts().get(0).getBalance().equals(Money.of("1250.00")));
        check("IT-2d deposit is committed to the database", balance(savings).equals("1250.00"));
        check("IT-2e deposit is recorded as a transaction row", lastTransaction(savings).equals("DEPOSIT 250.00 1250.00"));

        customer.withdraw(savings, "10.00");
        check("IT-2f savings withdrawal refused; database unchanged", cs.isError && balance(savings).equals("1250.00"));

        customer.withdraw(investment, "100.00");
        check("IT-2g investment withdrawal committed", balance(investment).equals("400.00")
                && lastTransaction(investment).equals("WITHDRAWAL 100.00 400.00"));

        int txBefore = count("transactions");
        customer.withdraw(investment, "9999.00");
        check("IT-2h overdraw refused; no balance change or transaction row", cs.isError
                && balance(investment).equals("400.00") && count("transactions") == txBefore);

        // =====================================================================
        // IT-3  Teller flow: register, open accounts, pay interest
        // =====================================================================
        app.login("teller", "teller123");
        check("IT-3a teller login opens the teller screen", app.nav.screen.equals("teller"));
        TellerScreen ts = new TellerScreen();
        TellerController teller = app.tellerController(ts);

        teller.registerCustomer("Neo", "Kgosi", "Francistown", "neo", "pass1234");
        check("IT-3b new customer and login stored", count("customers") == 2 && count("users") == 3);
        check("IT-3c password is stored only as a salted hash", !hashContains("neo", "pass1234") && hashLength("neo") == 32);

        CustomerRow neo = ts.customers.get(1);
        teller.openAccount(neo, AccountKind.INVESTMENT, "Francistown", "499.99", "", "");
        check("IT-3d investment under BWP500 refused; nothing stored", ts.isError && count("accounts") == 3);
        teller.openAccount(neo, AccountKind.INVESTMENT, "Francistown", "1000.00", "", "");
        teller.openAccount(neo, AccountKind.CHEQUE, "Francistown", "0", "Acme Ltd", "Main Mall");
        check("IT-3e investment and cheque accounts stored with employer row",
                count("accounts") == 5 && count("cheque_accounts") == 2);

        teller.payInterest();
        check("IT-3f interest paid: investment 1000.00 -> 1050.00 in the database", balance("ACC001004").equals("1050.00"));
        check("IT-3g interest paid: savings 1250.00 -> 1250.63 (0.05%, rounded)", balance("ACC001001").equals("1250.63"));
        check("IT-3h interest recorded as INTEREST transactions", lastTransaction("ACC001004").equals("INTEREST 50.00 1050.00"));
        check("IT-3i cheque account earns no interest", balance("ACC001005").equals("0.00"));

        // =====================================================================
        // IT-4  Restart: everything survives a fresh start from the database
        // =====================================================================
        App restarted = new App().start();
        check("IT-4a restart does not re-seed the demo data", count("customers") == 2 && count("users") == 3);
        check("IT-4b restarted bank has the same accounts and balances", restarted.bank.getAccounts().size() == 5
                && restarted.bank.getAccounts().get(0).getBalance().equals(Money.of("1250.63")));
        check("IT-4c transaction history reloaded", restarted.bank.getAccounts().get(1).getTransactions().size() == 3);
        check("IT-4d customer created before the restart can log in", restarted.login("neo", "pass1234").error.isEmpty()
                && restarted.nav.screen.equals("customer"));
        check("IT-4e wrong password still refused after restart", !restarted.login("neo", "nope").error.isEmpty());

        AccountScreen cs2 = new AccountScreen();
        AccountController neoController = restarted.accountController(cs2);
        neoController.deposit(cs2.accounts.get(0).number(), "25.00");
        check("IT-4f deposit after restart reaches the database", balance("ACC001004").equals("1075.00"));

        restarted.nav.screen = "";
        restarted.login("teller", "teller123");
        TellerScreen ts2 = new TellerScreen();
        TellerController teller2 = restarted.tellerController(ts2);
        teller2.openAccount(ts2.customers.get(0), AccountKind.SAVINGS, "Main", "10.00", "", "");
        check("IT-4g new account number continues after the restart (no clash)", count("accounts") == 6 && balance("ACC001006").equals("10.00"));

        System.out.println("\n" + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    // ---- independent JDBC checks (a new connection each time: sees committed data only) ----
    private static String scalar(String sql) {
        try (Connection c = DriverManager.getConnection(URL, "sa", "");
             PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getString(1) : null;
        } catch (java.sql.SQLException e) {
            throw new IllegalStateException(e);
        }
    }
    private static int count(String table) { return Integer.parseInt(scalar("SELECT COUNT(*) FROM " + table)); }
    private static String balance(String acct) {
        return scalar("SELECT balance FROM accounts WHERE account_number = '" + acct + "'");
    }
    private static String lastTransaction(String acct) {
        return scalar("SELECT tx_type || ' ' || amount || ' ' || balance_after FROM transactions WHERE account_number = '"
                + acct + "' ORDER BY transaction_id DESC LIMIT 1");
    }
    private static boolean hashContains(String user, String plain) {
        return new String(scalarBytes(user)).contains(plain);
    }
    private static int hashLength(String user) { return scalarBytes(user).length; }
    private static byte[] scalarBytes(String user) {
        try (Connection c = DriverManager.getConnection(URL, "sa", "");
             PreparedStatement ps = c.prepareStatement("SELECT password_hash FROM users WHERE username = ?")) {
            ps.setString(1, user);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getBytes(1); }
        } catch (java.sql.SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    interface Check { boolean run() throws Exception; }

    private static void check(String name, Check test) {
        boolean ok;
        try { ok = test.run(); } catch (Exception e) { ok = false; System.out.println("   (" + e + ")"); }
        check(name, ok);
    }

    private static void check(String name, boolean ok) {
        if (ok) passed++; else failed++;
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
    }
}
