package bank.persistence;

import bank.model.Account;
import bank.model.AuthService;
import bank.model.Bank;
import bank.model.Customer;
import bank.model.Transaction;
import bank.model.User;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Collection;
import java.util.List;

/**
 * Loads the bank from the database at start-up and saves every change as it happens (write-through).
 * Each save is one database transaction, so a balance change and its transaction record
 * are stored together or not at all.
 */
public class BankRepository {
    private final Database database;
    private final CustomerDAO customerDao = new CustomerDAO();
    private final TransactionDAO transactionDao = new TransactionDAO();
    private final AccountDAO accountDao = new AccountDAO(transactionDao);
    private final UserDAO userDao = new UserDAO();

    public BankRepository(Database database) {
        this.database = database;
    }

    // ---- loading ----

    public boolean isEmpty() {
        return database.inTransaction(c -> userDao.count(c) == 0);
    }

    public Bank loadBank(String bankName) {
        return database.inTransaction(c -> {
            Bank bank = new Bank(bankName);
            for (Customer customer : customerDao.findAll(c)) {
                bank.restoreCustomer(customer);
                for (Account account : accountDao.findByOwner(c, customer)) {
                    bank.restoreAccount(account);
                }
            }
            return bank;
        });
    }

    public AuthService loadAuth(Bank bank) {
        return database.inTransaction(c -> {
            AuthService auth = new AuthService();
            for (User user : userDao.findAll(c, id -> bank.findCustomer(id).orElseThrow(
                    () -> new IllegalStateException("Login refers to unknown customer " + id)))) {
                auth.restoreUser(user);
            }
            return auth;
        });
    }

    // ---- saving ----

    /** Stores everything in memory (used once, to put the demo data into an empty database). */
    public void saveAll(Bank bank, AuthService auth) {
        database.inTransaction(c -> {
            for (Customer customer : bank.getCustomers()) {
                customerDao.insert(c, customer);
            }
            for (Account account : bank.getAccounts()) {
                insertAccount(c, account);
            }
            for (User user : auth.getUsers()) {
                userDao.insert(c, user);
            }
            return null;
        });
    }

    public void saveCustomerWithUser(Customer customer, User user) {
        database.inTransaction(c -> {
            customerDao.insert(c, customer);
            userDao.insert(c, user);
            return null;
        });
    }

    public void saveNewAccount(Account account) {
        database.inTransaction(c -> {
            insertAccount(c, account);
            return null;
        });
    }

    public void saveAccountChanges(Account account) {
        database.inTransaction(c -> {
            syncAccount(c, account);
            return null;
        });
    }

    /** Saves several accounts at once (for example after monthly interest), all in one transaction. */
    public void saveAccounts(Collection<? extends Account> accounts) {
        database.inTransaction(c -> {
            for (Account account : accounts) {
                syncAccount(c, account);
            }
            return null;
        });
    }

    // ---- helpers ----

    private void insertAccount(Connection c, Account account) throws SQLException {
        accountDao.insert(c, account);
        for (Transaction t : account.getTransactions()) {
            transactionDao.insert(c, account.getAccountNumber(), t);
        }
    }

    /** Writes the current balance and any transactions the database does not have yet. */
    private void syncAccount(Connection c, Account account) throws SQLException {
        accountDao.update(c, account);
        List<Transaction> history = account.getTransactions();
        int stored = transactionDao.countByAccount(c, account.getAccountNumber());
        for (int i = stored; i < history.size(); i++) {
            transactionDao.insert(c, account.getAccountNumber(), history.get(i));
        }
    }
}
