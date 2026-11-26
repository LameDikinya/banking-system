package bank;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Registers customers, opens accounts and runs the monthly interest cycle. */
public class Bank {
    private final String name;
    private final List<Customer> customers = new ArrayList<>();
    private final List<Account> accounts = new ArrayList<>();
    private int nextCustomerNo = 1;
    private int nextAccountNo = 1001;

    public Bank(String name) { this.name = name; }

    public Customer registerCustomer(String firstName, String surname, String address) {
        Customer c = new Customer(String.format("CUST%04d", nextCustomerNo++), firstName, surname, address);
        customers.add(c);
        return c;
    }

    public SavingsAccount openSavingsAccount(Customer owner, String branch, BigDecimal initialDeposit) {
        SavingsAccount a = new SavingsAccount(newAccountNumber(), branch, owner, initialDeposit);
        accounts.add(a);
        return a;
    }

    public InvestmentAccount openInvestmentAccount(Customer owner, String branch, BigDecimal initialDeposit) {
        InvestmentAccount a = new InvestmentAccount(newAccountNumber(), branch, owner, initialDeposit);
        accounts.add(a);
        return a;
    }

    public ChequeAccount openChequeAccount(Customer owner, String branch, BigDecimal initialDeposit, Employer employer) {
        ChequeAccount a = new ChequeAccount(newAccountNumber(), branch, owner, initialDeposit, employer);
        accounts.add(a);
        return a;
    }

    /** Polymorphism: every InterestBearing account pays interest, whatever its concrete type. */
    public void payMonthlyInterest() {
        for (Account a : accounts) {
            if (a instanceof InterestBearing) {
                ((InterestBearing) a).applyInterest();
            }
        }
    }

    private String newAccountNumber() { return String.format("ACC%06d", nextAccountNo++); }

    public String getName() { return name; }
    public List<Customer> getCustomers() { return Collections.unmodifiableList(customers); }
    public List<Account> getAccounts() { return Collections.unmodifiableList(accounts); }
}
