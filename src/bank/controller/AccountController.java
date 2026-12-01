package bank.controller;

import bank.model.Account;
import bank.model.Customer;
import bank.model.Role;
import bank.model.Transaction;
import bank.model.User;
import bank.model.Withdrawable;
import bank.persistence.BankRepository;
import bank.persistence.PersistenceException;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Handles the customer's account screen. A customer can only reach their own accounts. */
public class AccountController {

    /** What the controller needs from the account screen. */
    public interface View {
        void showWelcome(String customerName);
        void showAccounts(List<AccountRow> rows);
        void showTransactions(List<TransactionRow> rows);
        void setWithdrawEnabled(boolean enabled);
        void showMessage(String message, boolean isError);
        void clearAmount();
    }

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Customer customer;
    private final Navigator navigator;
    private final BankRepository repository;
    private View view;

    public AccountController(User user, Navigator navigator, BankRepository repository) {
        if (user.getRole() != Role.CUSTOMER || user.getCustomer() == null) {
            throw new IllegalArgumentException("Only customers can use the account screen.");
        }
        this.customer = user.getCustomer();
        this.navigator = navigator;
        this.repository = repository;
    }

    public void setView(View view) { this.view = view; }

    public void start() {
        view.showWelcome(customer.getFirstName() + " " + customer.getSurname());
        view.setWithdrawEnabled(false);
        refreshAccounts();
    }

    public void refreshAccounts() {
        List<AccountRow> rows = new ArrayList<>();
        for (Account a : customer.getAccounts()) {
            rows.add(new AccountRow(a.getAccountNumber(), a.getAccountType(), a.getBranch(),
                    a.getBalance().toPlainString()));
        }
        view.showAccounts(rows);
    }

    /** Called when the customer picks an account (or clears the selection with null). */
    public void selectAccount(String accountNumber) {
        Optional<Account> account = accountNumber == null ? Optional.empty() : customer.findAccount(accountNumber);
        if (account.isEmpty()) {
            view.showTransactions(List.of());
            view.setWithdrawEnabled(false);
            return;
        }
        List<TransactionRow> rows = new ArrayList<>();
        List<Transaction> history = account.get().getTransactions();
        for (int i = history.size() - 1; i >= 0; i--) {          // newest first
            Transaction t = history.get(i);
            rows.add(new TransactionRow(t.getTimestamp().format(TIME), t.getType().name(),
                    t.getAmount().toPlainString(), t.getBalanceAfter().toPlainString(), t.getNote()));
        }
        view.showTransactions(rows);
        view.setWithdrawEnabled(account.get() instanceof Withdrawable);
    }

    public void deposit(String accountNumber, String amountText) {
        Account account = requireAccount(accountNumber);
        if (account == null) return;
        try {
            BigDecimal amount = InputParser.amount(amountText);
            account.deposit(amount);
            repository.saveAccountChanges(account);
            finish("Deposited BWP" + amount.setScale(2) + " into " + accountNumber + ".");
        } catch (IllegalArgumentException e) {
            view.showMessage(e.getMessage(), true);
        } catch (PersistenceException e) {
            view.showMessage("Could not save to the database: " + e.getMessage(), true);
        }
    }

    public void withdraw(String accountNumber, String amountText) {
        Account account = requireAccount(accountNumber);
        if (account == null) return;
        if (!(account instanceof Withdrawable)) {
            view.showMessage(account.getAccountType() + " accounts do not allow withdrawals.", true);
            return;
        }
        try {
            BigDecimal amount = InputParser.amount(amountText);
            ((Withdrawable) account).withdraw(amount);
            repository.saveAccountChanges(account);
            finish("Withdrew BWP" + amount.setScale(2) + " from " + accountNumber + ".");
        } catch (IllegalArgumentException e) {
            view.showMessage(e.getMessage(), true);
        } catch (PersistenceException e) {
            view.showMessage("Could not save to the database: " + e.getMessage(), true);
        }
    }

    public void logout() { navigator.showLogin(); }

    private Account requireAccount(String accountNumber) {
        if (accountNumber == null) {
            view.showMessage("Select an account first.", true);
            return null;
        }
        Optional<Account> account = customer.findAccount(accountNumber);
        if (account.isEmpty()) {
            view.showMessage("That account does not belong to you.", true);
            return null;
        }
        return account.get();
    }

    private void finish(String message) {
        view.clearAmount();
        refreshAccounts();
        view.showMessage(message, false);
    }
}
