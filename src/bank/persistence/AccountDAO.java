package bank.persistence;

import bank.model.Account;
import bank.model.ChequeAccount;
import bank.model.Customer;
import bank.model.Employer;
import bank.model.InvestmentAccount;
import bank.model.SavingsAccount;
import bank.model.Transaction;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Data access for accounts. One accounts table holds the common fields of all account types;
 * cheque_accounts holds the extra employer details that only cheque accounts have.
 */
public class AccountDAO {
    private final TransactionDAO transactions;

    public AccountDAO(TransactionDAO transactions) {
        this.transactions = transactions;
    }

    /** Stores the account row (and its employer row for a cheque account). Transactions are saved separately. */
    public void insert(Connection c, Account account) throws SQLException {
        String sql = "INSERT INTO accounts (account_number, account_type, branch, balance, customer_id) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, account.getAccountNumber());
            ps.setString(2, typeOf(account));
            ps.setString(3, account.getBranch());
            ps.setBigDecimal(4, account.getBalance());
            ps.setString(5, account.getOwner().getCustomerId());
            ps.executeUpdate();
        }
        if (account instanceof ChequeAccount) {
            Employer e = ((ChequeAccount) account).getEmployer();
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO cheque_accounts (account_number, employer_name, employer_address) VALUES (?, ?, ?)")) {
                ps.setString(1, account.getAccountNumber());
                ps.setString(2, e.getCompanyName());
                ps.setString(3, e.getCompanyAddress());
                ps.executeUpdate();
            }
        }
    }

    /** All accounts held by one customer, each with its transaction history. */
    public List<Account> findByOwner(Connection c, Customer owner) throws SQLException {
        String sql = SELECT + " WHERE a.customer_id = ? ORDER BY a.account_number";
        List<Row> rows = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, owner.getCustomerId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(Row.read(rs));
                }
            }
        }
        List<Account> accounts = new ArrayList<>();
        for (Row row : rows) {
            accounts.add(build(c, row, owner));
        }
        return accounts;
    }

    /** Finds one account; ownerLookup turns the stored customer ID into a Customer object. */
    public Optional<Account> findByNumber(Connection c, String accountNumber,
                                          Function<String, Customer> ownerLookup) throws SQLException {
        Row row = null;
        try (PreparedStatement ps = c.prepareStatement(SELECT + " WHERE a.account_number = ?")) {
            ps.setString(1, accountNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    row = Row.read(rs);
                }
            }
        }
        if (row == null) {
            return Optional.empty();
        }
        return Optional.of(build(c, row, ownerLookup.apply(row.customerId)));
    }

    /** Saves the account's current balance (and employer details for a cheque account). */
    public boolean update(Connection c, Account account) throws SQLException {
        int changed;
        try (PreparedStatement ps = c.prepareStatement("UPDATE accounts SET balance = ? WHERE account_number = ?")) {
            ps.setBigDecimal(1, account.getBalance());
            ps.setString(2, account.getAccountNumber());
            changed = ps.executeUpdate();
        }
        if (changed > 0 && account instanceof ChequeAccount) {
            Employer e = ((ChequeAccount) account).getEmployer();
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE cheque_accounts SET employer_name = ?, employer_address = ? WHERE account_number = ?")) {
                ps.setString(1, e.getCompanyName());
                ps.setString(2, e.getCompanyAddress());
                ps.setString(3, account.getAccountNumber());
                ps.executeUpdate();
            }
        }
        return changed > 0;
    }

    /** Deletes the account and, by cascade, its transactions and employer row. */
    public boolean delete(Connection c, String accountNumber) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM accounts WHERE account_number = ?")) {
            ps.setString(1, accountNumber);
            return ps.executeUpdate() > 0;
        }
    }

    // ---- helpers ----

    private static final String SELECT =
            "SELECT a.account_number, a.account_type, a.branch, a.balance, a.customer_id, "
            + "ch.employer_name, ch.employer_address "
            + "FROM accounts a LEFT JOIN cheque_accounts ch ON ch.account_number = a.account_number";

    private static String typeOf(Account account) {
        if (account instanceof SavingsAccount) return "SAVINGS";
        if (account instanceof InvestmentAccount) return "INVESTMENT";
        if (account instanceof ChequeAccount) return "CHEQUE";
        throw new IllegalArgumentException("Unknown account type: " + account.getClass().getSimpleName());
    }

    /** One raw database row, read fully before any further query runs. */
    private static final class Row {
        String number, type, branch, customerId, employerName, employerAddress;
        BigDecimal balance;

        static Row read(ResultSet rs) throws SQLException {
            Row r = new Row();
            r.number = rs.getString("account_number");
            r.type = rs.getString("account_type");
            r.branch = rs.getString("branch");
            r.balance = rs.getBigDecimal("balance");
            r.customerId = rs.getString("customer_id");
            r.employerName = rs.getString("employer_name");
            r.employerAddress = rs.getString("employer_address");
            return r;
        }
    }

    private Account build(Connection c, Row r, Customer owner) throws SQLException {
        List<Transaction> history = transactions.findByAccount(c, r.number);
        switch (r.type) {
            case "SAVINGS":
                return SavingsAccount.restore(r.number, r.branch, owner, r.balance, history);
            case "INVESTMENT":
                return InvestmentAccount.restore(r.number, r.branch, owner, r.balance, history);
            case "CHEQUE":
                return ChequeAccount.restore(r.number, r.branch, owner, r.balance, history,
                        new Employer(r.employerName, r.employerAddress));
            default:
                throw new SQLException("Unknown account type in database: " + r.type);
        }
    }
}
