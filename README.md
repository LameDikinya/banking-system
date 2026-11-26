# Banking System (CSE202, Part B: Core Model)

Core business logic for a simple bank, written in Java. No GUI or database yet.

## Structure
| Class / interface | Role |
|---|---|
| `Account` (abstract) | Account number, balance, branch, owner; deposit (overloaded); transaction log |
| `SavingsAccount` | Deposits only, 0.05% monthly interest |
| `InvestmentAccount` | Deposits and withdrawals, 5% monthly interest, BWP500.00 minimum to open |
| `ChequeAccount` | Deposits and withdrawals, no interest, needs employer details |
| `InterestBearing` (interface) | Savings and Investment |
| `Withdrawable` (interface) | Investment and Cheque |
| `Customer` | Holds one or more accounts; an account cannot exist without a customer |
| `Employer`, `Transaction`, `Money`, `Bank` | Supporting classes |

## Run (terminal in Codespaces)
```bash
javac -d out src/bank/*.java
java -cp out bank.Main          # demo
java -cp out bank.BankingTests  # tests
```
