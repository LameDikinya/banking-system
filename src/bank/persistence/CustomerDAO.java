package bank.persistence;

import bank.model.Customer;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Data access for the customers table (create, read, update, delete). */
public class CustomerDAO {

    public void insert(Connection c, Customer customer) throws SQLException {
        String sql = "INSERT INTO customers (customer_id, first_name, surname, address) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, customer.getCustomerId());
            ps.setString(2, customer.getFirstName());
            ps.setString(3, customer.getSurname());
            ps.setString(4, customer.getAddress());
            ps.executeUpdate();
        }
    }

    public Optional<Customer> findById(Connection c, String customerId) throws SQLException {
        String sql = "SELECT customer_id, first_name, surname, address FROM customers WHERE customer_id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(read(rs)) : Optional.empty();
            }
        }
    }

    public List<Customer> findAll(Connection c) throws SQLException {
        String sql = "SELECT customer_id, first_name, surname, address FROM customers ORDER BY customer_id";
        List<Customer> list = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(read(rs));
            }
        }
        return list;
    }

    /** Saves the customer's current details. Returns false if no such customer exists. */
    public boolean update(Connection c, Customer customer) throws SQLException {
        String sql = "UPDATE customers SET first_name = ?, surname = ?, address = ? WHERE customer_id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, customer.getFirstName());
            ps.setString(2, customer.getSurname());
            ps.setString(3, customer.getAddress());
            ps.setString(4, customer.getCustomerId());
            return ps.executeUpdate() > 0;
        }
    }

    /** Deletes the customer and, by cascade, their accounts, transactions and login. */
    public boolean delete(Connection c, String customerId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM customers WHERE customer_id = ?")) {
            ps.setString(1, customerId);
            return ps.executeUpdate() > 0;
        }
    }

    private static Customer read(ResultSet rs) throws SQLException {
        return new Customer(rs.getString("customer_id"), rs.getString("first_name"),
                rs.getString("surname"), rs.getString("address"));
    }
}
