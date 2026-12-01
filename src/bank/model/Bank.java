package bank.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** Registers customers, opens accounts and runs the monthly interest cycle. */
public class Bank {
    private final String name;
    private final List<Customer> customers = new ArrayList<>();
    private final List<Account> accounts = new ArrayList<>();
    private int nextCustomerNo = 1;
    private int nextAccountNo = 1001;

    public Bank(String name) { this.name = name; }

    public Customer registerCustomer(String firstName, String surname, String address) {
        Customer c = new Customer(String.format("CUST%04d", nextCustomerNo), firstName, surname, address);
        nextCustomerNo++;                      // only used up once the customer was really created
        customers.add(c);
        return c;
    }

    public SavingsAccount openSavingsAccount(Customer owner, String branch, BigDecimal initialDeposit) {
        SavingsAccount a = new SavingsAccount(nextAccountNumber(), branch, owner, initialDeposit);
        return register(a);
    }

    public InvestmentAccount openInvestmentAccount(Customer owner, String branch, BigDecimal initialDeposit) {
        InvestmentAccount a = new InvestmentAccount(nextAccountNumber(), branch, owner, initialDeposit);
        return register(a);
    }

    public ChequeAccount openChequeAccount(Customer owner, String branch, BigDecimal initialDeposit, Employer employer) {
        ChequeAccount a = new ChequeAccount(nextAccountNumber(), branch, owner, initialDeposit, employer);
        return register(a);
    }

    /** Polymorphism: every InterestBearing account pays interest. Returns how many accounts were processed. */
    public int payMonthlyInterest() {
        int paid = 0;
        for (Account a : accounts) {
            if (a instanceof InterestBearing) {
                ((InterestBearing) a).applyInterest();
                paid++;
            }
        }
        return paid;
    }

    /** Adds a customer loaded from storage, keeping new IDs ahead of existing ones. */
    public void restoreCustomer(Customer customer) {
        customers.add(customer);
        nextCustomerNo = Math.max(nextCustomerNo, numberPart(customer.getCustomerId(), "CUST") + 1);
    }

    /** Adds an account loaded from storage, keeping new account numbers ahead of existing ones. */
    public void restoreAccount(Account account) {
        accounts.add(account);
        nextAccountNo = Math.max(nextAccountNo, numberPart(account.getAccountNumber(), "ACC") + 1);
    }

    private static int numberPart(String id, String prefix) {
        try {
            return Integer.parseInt(id.substring(prefix.length()));
        } catch (RuntimeException e) {
            return 0;
        }
    }

    public Optional<Customer> findCustomer(String customerId) {
        for (Customer c : customers) {
            if (c.getCustomerId().equals(customerId)) {
                return Optional.of(c);
            }
        }
        return Optional.empty();
    }

    /** The number the next account will get. It is only used up once an account is really opened. */
    private String nextAccountNumber() { return String.format("ACC%06d", nextAccountNo); }

    private <A extends Account> A register(A account) {
        accounts.add(account);
        nextAccountNo++;
        return account;
    }

    public String getName() { return name; }
    public List<Customer> getCustomers() { return Collections.unmodifiableList(customers); }
    public List<Account> getAccounts() { return Collections.unmodifiableList(accounts); }
}
