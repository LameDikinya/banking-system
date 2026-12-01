package bank.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** A bank customer. One customer can hold many accounts of any type. */
public class Customer {
    private final String customerId;
    private final String firstName;
    private final String surname;
    private String address;
    private final List<Account> accounts = new ArrayList<>();

    public Customer(String customerId, String firstName, String surname, String address) {
        if (isBlank(firstName) || isBlank(surname) || isBlank(address)) {
            throw new IllegalArgumentException("First name, surname and address are required.");
        }
        this.customerId = customerId;
        this.firstName = firstName;
        this.surname = surname;
        this.address = address;
    }

    private static boolean isBlank(String s) { return s == null || s.isBlank(); }

    /** Package-private: accounts register themselves when they are created. */
    void addAccount(Account account) { accounts.add(account); }

    public Optional<Account> findAccount(String accountNumber) {
        for (Account a : accounts) {
            if (a.getAccountNumber().equals(accountNumber)) {
                return Optional.of(a);
            }
        }
        return Optional.empty();
    }

    public BigDecimal getTotalBalance() {
        BigDecimal total = Money.of("0");
        for (Account a : accounts) {
            total = total.add(a.getBalance());
        }
        return total;
    }

    public String getCustomerId() { return customerId; }
    public String getFirstName() { return firstName; }
    public String getSurname() { return surname; }
    public String getAddress() { return address; }

    public void setAddress(String address) {
        if (isBlank(address)) {
            throw new IllegalArgumentException("Address is required.");
        }
        this.address = address;
    }
    public List<Account> getAccounts() { return Collections.unmodifiableList(accounts); }

    @Override
    public String toString() { return firstName + " " + surname + " (" + customerId + ")"; }
}
