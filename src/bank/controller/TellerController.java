package bank.controller;

import bank.model.AuthService;
import bank.model.Bank;
import bank.model.Account;
import bank.model.Customer;
import bank.model.Employer;
import bank.model.Role;
import bank.model.User;
import bank.persistence.BankRepository;
import bank.persistence.PersistenceException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Handles the bank teller's screen: register customers, open accounts, run monthly interest. */
public class TellerController {

    /** What the controller needs from the teller screen. */
    public interface View {
        void showCustomers(List<CustomerRow> rows);
        void showMessage(String message, boolean isError);
        void clearRegisterForm();
        void clearOpenAccountForm();
    }

    private final Bank bank;
    private final AuthService auth;
    private final Navigator navigator;
    private final BankRepository repository;
    private View view;

    public TellerController(Bank bank, AuthService auth, User user, Navigator navigator, BankRepository repository) {
        if (user.getRole() != Role.TELLER) {
            throw new IllegalArgumentException("Only bank tellers can use the teller screen.");
        }
        this.bank = bank;
        this.auth = auth;
        this.navigator = navigator;
        this.repository = repository;
    }

    public void setView(View view) { this.view = view; }

    public void start() { refreshCustomers(); }

    public void refreshCustomers() {
        List<CustomerRow> rows = new ArrayList<>();
        for (Customer c : bank.getCustomers()) {
            rows.add(new CustomerRow(c.getCustomerId(), c.getFirstName() + " " + c.getSurname(),
                    c.getAccounts().size()));
        }
        view.showCustomers(rows);
    }

    public void registerCustomer(String firstName, String surname, String address,
                                 String username, String password) {
        if (InputParser.blank(firstName) || InputParser.blank(surname) || InputParser.blank(address)
                || InputParser.blank(username) || InputParser.blank(password)) {
            view.showMessage("Fill in every field.", true);
            return;
        }
        if (auth.isUsernameTaken(username)) {
            view.showMessage("That username is already taken.", true);
            return;
        }
        if (password.length() < AuthService.MIN_PASSWORD_LENGTH) {
            view.showMessage("Password must be at least " + AuthService.MIN_PASSWORD_LENGTH + " characters.", true);
            return;
        }
        try {
            Customer customer = bank.registerCustomer(firstName.trim(), surname.trim(), address.trim());
            User login = auth.registerUser(username, password, Role.CUSTOMER, customer);
            repository.saveCustomerWithUser(customer, login);
            view.clearRegisterForm();
            refreshCustomers();
            view.showMessage("Registered " + customer + ". They can now log in as '" + username.trim() + "'.", false);
        } catch (IllegalArgumentException e) {
            view.showMessage(e.getMessage(), true);
        } catch (PersistenceException e) {
            view.showMessage("Could not save to the database: " + e.getMessage(), true);
        }
    }

    public void openAccount(CustomerRow customerRow, AccountKind kind, String branch,
                            String initialDepositText, String employerName, String employerAddress) {
        if (customerRow == null) {
            view.showMessage("Select a customer.", true);
            return;
        }
        if (kind == null) {
            view.showMessage("Select an account type.", true);
            return;
        }
        if (InputParser.blank(branch)) {
            view.showMessage("Enter the branch.", true);
            return;
        }
        Optional<Customer> customer = bank.findCustomer(customerRow.id());
        if (customer.isEmpty()) {
            view.showMessage("Customer not found.", true);
            return;
        }
        try {
            BigDecimal initial = InputParser.blank(initialDepositText)
                    ? BigDecimal.ZERO : InputParser.amount(initialDepositText);
            Account created;
            switch (kind) {
                case SAVINGS:
                    created = bank.openSavingsAccount(customer.get(), branch.trim(), initial);
                    break;
                case INVESTMENT:
                    created = bank.openInvestmentAccount(customer.get(), branch.trim(), initial);
                    break;
                default:
                    Employer employer = new Employer(employerName, employerAddress);
                    created = bank.openChequeAccount(customer.get(), branch.trim(), initial, employer);
                    break;
            }
            repository.saveNewAccount(created);
            view.clearOpenAccountForm();
            refreshCustomers();
            view.showMessage(kind + " account " + created.getAccountNumber() + " opened for " + customer.get() + ".", false);
        } catch (IllegalArgumentException e) {
            view.showMessage(e.getMessage(), true);
        } catch (PersistenceException e) {
            view.showMessage("Could not save to the database: " + e.getMessage(), true);
        }
    }

    public void payInterest() {
        try {
            int paid = bank.payMonthlyInterest();
            repository.saveAccounts(bank.getAccounts());
            refreshCustomers();
            view.showMessage("Monthly interest applied to " + paid + " interest-bearing account(s).", false);
        } catch (PersistenceException e) {
            view.showMessage("Could not save to the database: " + e.getMessage(), true);
        }
    }

    public void logout() { navigator.showLogin(); }
}
