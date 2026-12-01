package bank.persistence;

import bank.model.Transaction;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Data access for the transactions table.
 * Transactions are an audit trail, so they are created and read but never edited.
 * (They are removed only when their account is deleted, by cascade.)
 */
public class TransactionDAO {

    public void insert(Connection c, String accountNumber, Transaction t) throws SQLException {
        String sql = "INSERT INTO transactions (account_number, tx_time, tx_type, amount, balance_after, note) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, accountNumber);
            ps.setTimestamp(2, Timestamp.valueOf(t.getTimestamp()));
            ps.setString(3, t.getType().name());
            ps.setBigDecimal(4, t.getAmount());
            ps.setBigDecimal(5, t.getBalanceAfter());
            ps.setString(6, t.getNote());
            ps.executeUpdate();
        }
    }

    /** Oldest first, the same order they were made. */
    public List<Transaction> findByAccount(Connection c, String accountNumber) throws SQLException {
        String sql = "SELECT tx_time, tx_type, amount, balance_after, note FROM transactions "
                + "WHERE account_number = ? ORDER BY transaction_id";
        List<Transaction> list = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, accountNumber);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Transaction(rs.getTimestamp("tx_time").toLocalDateTime(),
                            Transaction.Type.valueOf(rs.getString("tx_type")),
                            rs.getBigDecimal("amount"), rs.getBigDecimal("balance_after"), rs.getString("note")));
                }
            }
        }
        return list;
    }

    public int countByAccount(Connection c, String accountNumber) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM transactions WHERE account_number = ?")) {
            ps.setString(1, accountNumber);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }
}
