# Banking System (CSE202, Part B)

A small bank in Java: JavaFX screens built with **FXML and Scene Builder**, controllers, a core model,
and an H2 database accessed through JDBC.

## Layers
| Package / files | Contains | Rule |
|---|---|---|
| `bank.view`: `*.fxml`, `styles.css`, `LoginView`, `AccountView`, `TellerView` | The screens (FXML layout) and their boundary classes | Shows data, passes input to a controller. No business logic. |
| `bank.controller` | `LoginController`, `AccountController`, `TellerController`, `Navigator` | Validates input, calls the model, saves through the repository. No JavaFX. |
| `bank.model` | `Account` (abstract), `SavingsAccount`, `InvestmentAccount`, `ChequeAccount`, `Customer`, `Employer`, `Transaction`, `Bank`, `AuthService`, `User`, interfaces `InterestBearing`, `Withdrawable` | All business rules. No GUI, no SQL. |
| `bank.persistence` | `Database`, `CustomerDAO`, `AccountDAO`, `TransactionDAO`, `UserDAO`, `BankRepository`, `SchemaSql` | All JDBC code. |
| `bank` | `BankingApp` | Entry point: connects all layers. |

More: [database schema and ER diagram](docs/DATABASE_SCHEMA.md), [integration test report](docs/INTEGRATION_TEST_REPORT.md), SQL in `db/schema.sql`.

## Demo logins (created on first run)
| Role | Username | Password |
|---|---|---|
| Bank teller | `teller` | `teller123` |
| Customer | `customer` | `customer123` |

Data is saved in `data/bank.mv.db`, so it is still there next time. Delete the `data` folder to start fresh.

## Run in VS Code (no scripts needed)
1. Install the *Extension Pack for Java* in VS Code and open this folder.
2. If your JavaFX SDK is not at `C:/Users/guestt/Documents/javafx-sdk-26.0.1`, change that path in
   `.vscode/settings.json` and `.vscode/launch.json`.
3. Press **F5** and choose **Banking App**. Choose a **Test: ...** entry to run a test suite.

## Run from Command Prompt
```bat
run.bat "C:\path\to\javafx-sdk\lib"
test.bat "C:\path\to\javafx-sdk\lib"
```
Tip: run `setx PATH_TO_FX "C:\path\to\javafx-sdk\lib"` once, reopen Command Prompt, and then just type `run.bat`.
To save the test results: `test.bat > docs\test-results.txt 2>&1`

## Change the screens in Scene Builder
1. Open Scene Builder, then **File > Open** and choose `src/bank/view/LoginView.fxml` (or `AccountView.fxml`, `TellerView.fxml`).
2. Move things around, change text, sizes and styles, then **File > Save**. Run the app again to see the change.
3. Colours and fonts are in `src/bank/view/styles.css`.
4. Do not rename a control's **fx:id** or its **On Action** name (for example `#onLogin`): the Java boundary class
   uses those names. If you add a new control that needs to do something, give it an fx:id and add a matching
   `@FXML` field or method in the `*View.java` file.
5. The tests find controls by their prompt text and button text (for example "Username", "Log in", "Deposit").
   If you change that wording, update `bank/integration/gui/GuiIntegrationTest.java` too.

## Linux, macOS or a Codespace
The four suites that need no screen:
```bash
mkdir -p out
javac -cp lib/h2.jar -d out src/bank/model/*.java src/bank/controller/*.java src/bank/persistence/*.java src/bank/integration/*.java
for t in bank.model.BankingTests bank.persistence.DaoTests bank.controller.ControllerTests bank.integration.IntegrationTests; do
  java -cp out:lib/h2.jar $t
done
```

`lib/h2.jar` is the H2 database driver (version 2.2.220), included so nothing needs downloading.
