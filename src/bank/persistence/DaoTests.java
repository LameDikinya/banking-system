package bank.persistence;

import bank.model.*;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Tests the schema and the DAOs (create, read, update, delete) against an in-memory H2 database. */
public class DaoTests {
    private static int passed = 0;
    private static int failed = 0;

    interface Check { boolean run() throws Exception; }
    interface SqlAction { void run() throws Exception; }

    public static void main(String[] args) throws Exception {
        Database db = Database.inMemory("daotests");
        db.initSchema();
        db.initSchema();                                   // running it twice must be harmless
        Connection c = db.connection();
        CustomerDAO customers = new CustomerDAO();
        TransactionDAO txs = new TransactionDAO();
        AccountDAO accounts = new AccountDAO(txs);
        UserDAO users = new UserDAO();

        // ---------- schema ----------
        check("schema: all 5 tables exist", () -> {
            int n = 0;
            for (String t : new String[]{"CUSTOMERS", "USERS", "ACCOUNTS", "CHEQUE_ACCOUNTS", "TRANSACTIONS"}) {
                try (ResultSet rs = c.getMetaData().getTables(null, null, t, null)) { if (rs.next()) n++; }
            }
            return n == 5;
        });

        // ---------- CustomerDAO ----------
        Customer thabo = new Customer("CUST0001", "Thabo", "Molefe", "Plot 5, Gaborone");
        customers.insert(c, thabo);
        check("customer: insert + findById", () -> {
            Customer got = customers.findById(c, "CUST0001").orElseThrow();
            return got.getFirstName().equals("Thabo") && got.getSurname().equals("Molefe")
                    && got.getAddress().equals("Plot 5, Gaborone");
        });
        check("customer: findById unknown is empty", () -> customers.findById(c, "NOPE").isEmpty());
        Customer neo = new Customer("CUST0002", "Neo", "Kgosi", "Francistown");
        customers.insert(c, neo);
        check("customer: findAll returns both in order", () -> {
            List<Customer> all = customers.findAll(c);
            return all.size() == 2 && all.get(0).getCustomerId().equals("CUST0001");
        });
        thabo.setAddress("Plot 99, Maun");
        check("customer: update saves new address", () ->
                customers.update(c, thabo) && customers.findById(c, "CUST0001").orElseThrow().getAddress().equals("Plot 99, Maun"));
        expectSql("customer: duplicate id rejected", () -> customers.insert(c, thabo));

        // ---------- AccountDAO + TransactionDAO ----------
        SavingsAccount sav = new SavingsAccount("ACC001001", "Main", thabo, Money.of("1000.00"));
        accounts.insert(c, sav);
        txs.insert(c, sav.getAccountNumber(), sav.getTransactions().get(0));
        Employer emp = new Employer("Acme Ltd", "Main Mall");
        ChequeAccount chq = new ChequeAccount("ACC001002", "Main", thabo, Money.of("0"), emp);
        chq.deposit(Money.of("2500.00"), "Salary");
        chq.withdraw(Money.of("300.50"));
        accounts.insert(c, chq);
        for (Transaction t : chq.getTransactions()) txs.insert(c, chq.getAccountNumber(), t);
        InvestmentAccount inv = new InvestmentAccount("ACC001003", "Main", neo, Money.of("500.00"));
        accounts.insert(c, inv);
        txs.insert(c, inv.getAccountNumber(), inv.getTransactions().get(0));

        check("account: findByOwner loads the right accounts", () ->
                accounts.findByOwner(c, thabo).size() == 2 && accounts.findByOwner(c, neo).size() == 1);
        check("account: savings round-trips with balance", () -> {
            Account a = accounts.findByNumber(c, "ACC001001", id -> thabo).orElseThrow();
            return a instanceof SavingsAccount && a.getBalance().equals(Money.of("1000.00"));
        });
        check("account: cheque round-trips with employer", () -> {
            Account a = accounts.findByNumber(c, "ACC001002", id -> thabo).orElseThrow();
            return a instanceof ChequeAccount && ((ChequeAccount) a).getEmployer().getCompanyName().equals("Acme Ltd")
                    && a.getBalance().equals(Money.of("2199.50"));
        });
        check("account: investment loads as InvestmentAccount", () ->
                accounts.findByNumber(c, "ACC001003", id -> neo).orElseThrow() instanceof InvestmentAccount);
        check("account: findByNumber unknown is empty", () -> accounts.findByNumber(c, "ZZZ", id -> thabo).isEmpty());
        check("transaction: history keeps order, types and notes", () -> {
            List<Transaction> h = txs.findByAccount(c, "ACC001002");
            return h.size() == 2 && h.get(0).getType() == Transaction.Type.DEPOSIT && h.get(0).getNote().equals("Salary")
                    && h.get(1).getType() == Transaction.Type.WITHDRAWAL && h.get(1).getBalanceAfter().equals(Money.of("2199.50"));
        });
        check("transaction: count matches", () -> txs.countByAccount(c, "ACC001002") == 2);
        check("account: loaded account has its history", () ->
                accounts.findByNumber(c, "ACC001002", id -> thabo).orElseThrow().getTransactions().size() == 2);

        sav.deposit(Money.of("50.00"));
        check("account: update saves new balance", () ->
                accounts.update(c, sav) && accounts.findByNumber(c, "ACC001001", id -> thabo).orElseThrow()
                        .getBalance().equals(Money.of("1050.00")));
        expectSql("schema: negative balance rejected", () -> exec(c, "UPDATE accounts SET balance = -1 WHERE account_number = 'ACC001001'"));
        expectSql("schema: account without a customer rejected (foreign key)", () ->
                exec(c, "INSERT INTO accounts VALUES ('ACC999', 'SAVINGS', 'Main', 10.00, 'NO-SUCH-CUSTOMER')"));
        expectSql("schema: unknown account type rejected", () ->
                exec(c, "INSERT INTO accounts VALUES ('ACC998', 'GOLD', 'Main', 10.00, 'CUST0001')"));
        expectSql("schema: zero-amount transaction rejected", () ->
                exec(c, "INSERT INTO transactions (account_number, tx_time, tx_type, amount, balance_after) "
                        + "VALUES ('ACC001001', NOW(), 'DEPOSIT', 0, 10)"));

        // ---------- UserDAO ----------
        AuthService auth = new AuthService();
        User teller = auth.registerUser("teller", "teller123", Role.TELLER, null);
        User thaboLogin = auth.registerUser("Thabo", "secret99", Role.CUSTOMER, thabo);
        users.insert(c, teller);
        users.insert(c, thaboLogin);
        check("user: count", () -> users.count(c) == 2);
        check("user: findByUsername is case-insensitive", () -> users.findByUsername(c, "THABO", id -> thabo).isPresent());
        check("user: stored hash is not the password", () -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT password_hash FROM users WHERE username = 'teller'");
                 ResultSet rs = ps.executeQuery()) {
                rs.next();
                return !new String(rs.getBytes(1)).contains("teller123") && rs.getBytes(1).length == 32;
            }
        });
        check("user: login still works after reload", () -> {
            AuthService reloaded = new AuthService();
            for (User u : users.findAll(c, id -> thabo)) reloaded.restoreUser(u);
            return reloaded.authenticate("thabo", "secret99").isPresent()
                    && reloaded.authenticate("thabo", "wrong").isEmpty()
                    && reloaded.authenticate("teller", "teller123").get().getRole() == Role.TELLER;
        });
        expectSql("schema: customer login without customer rejected", () ->
                exec(c, "INSERT INTO users VALUES ('x', X'00', X'00', 'CUSTOMER', NULL)"));
        expectSql("schema: duplicate username (any case) rejected", () -> users.insert(c, thaboLogin));
        check("user: delete", () -> users.delete(c, "teller") && users.findByUsername(c, "teller", id -> null).isEmpty());

        // ---------- delete + cascade ----------
        check("account: delete removes account and its transactions", () ->
                accounts.delete(c, "ACC001002") && accounts.findByNumber(c, "ACC001002", id -> thabo).isEmpty()
                        && txs.countByAccount(c, "ACC001002") == 0 && count(c, "cheque_accounts") == 0);
        check("customer: delete cascades to accounts, transactions and login", () ->
                customers.delete(c, "CUST0001") && customers.findById(c, "CUST0001").isEmpty()
                        && accounts.findByNumber(c, "ACC001001", id -> thabo).isEmpty()
                        && txs.countByAccount(c, "ACC001001") == 0 && users.findByUsername(c, "thabo", id -> null).isEmpty());
        check("customer: delete unknown returns false", () -> !customers.delete(c, "CUST0001"));

        // ---------- transaction handling ----------
        expectSql("database: failed transaction rolls everything back", () ->
                db.inTransaction(conn -> {
                    customers.insert(conn, new Customer("CUST0777", "Roll", "Back", "Nowhere"));
                    throw new SQLException("simulated failure");
                }));
        check("database: rolled-back customer is not stored", () -> customers.findById(c, "CUST0777").isEmpty());

        System.out.println("\n" + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    private static void exec(Connection c, String sql) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) { ps.executeUpdate(); }
    }

    private static int count(Connection c, String table) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM " + table); ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private static void check(String name, Check test) {
        boolean ok;
        try { ok = test.run(); } catch (Exception e) { ok = false; System.out.println("   (" + e + ")"); }
        report(name, ok);
    }

    /** Passes when the database refuses the action. */
    private static void expectSql(String name, SqlAction action) {
        boolean refused = false;
        try { action.run(); } catch (SQLException | PersistenceException e) { refused = true; } catch (Exception e) { refused = false; }
        report(name, refused);
    }

    private static void report(String name, boolean ok) {
        if (ok) passed++; else failed++;
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
    }
}
