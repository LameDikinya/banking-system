package bank.view;

import bank.controller.AccountController;
import bank.controller.AccountRow;
import bank.controller.TransactionRow;
import java.util.List;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/**
 * Boundary class for AccountView.fxml: the customer's accounts screen.
 * It displays what the controller gives it and passes clicks and typed text back; the controller decides.
 */
public class AccountView implements AccountController.View {
    @FXML private Parent root;
    @FXML private Label welcomeLabel;
    @FXML private TableView<AccountRow> accountTable;
    @FXML private TableColumn<AccountRow, String> numberColumn;
    @FXML private TableColumn<AccountRow, String> typeColumn;
    @FXML private TableColumn<AccountRow, String> branchColumn;
    @FXML private TableColumn<AccountRow, String> balanceColumn;
    @FXML private TextField amountField;
    @FXML private Button depositButton;
    @FXML private Button withdrawButton;
    @FXML private Label messageLabel;
    @FXML private TableView<TransactionRow> transactionTable;
    @FXML private TableColumn<TransactionRow, String> timeColumn;
    @FXML private TableColumn<TransactionRow, String> txTypeColumn;
    @FXML private TableColumn<TransactionRow, String> txAmountColumn;
    @FXML private TableColumn<TransactionRow, String> balanceAfterColumn;
    @FXML private TableColumn<TransactionRow, String> noteColumn;

    private AccountController controller;

    public static AccountView create(AccountController controller) {
        AccountView view = ViewLoader.load("AccountView.fxml");
        view.controller = controller;
        return view;
    }

    public Parent getRoot() { return root; }

    /** Called by JavaFX once the FXML is loaded: tells each column which text to show. */
    @FXML
    private void initialize() {
        numberColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().number()));
        typeColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().type()));
        branchColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().branch()));
        balanceColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().balance()));
        timeColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().time()));
        txTypeColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().type()));
        txAmountColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().amount()));
        balanceAfterColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().balanceAfter()));
        noteColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().note()));

        accountTable.getSelectionModel().selectedItemProperty().addListener(
                (obs, old, row) -> controller.selectAccount(row == null ? null : row.number()));
    }

    @FXML private void onDeposit() { controller.deposit(selectedNumber(), amountField.getText()); }
    @FXML private void onWithdraw() { controller.withdraw(selectedNumber(), amountField.getText()); }
    @FXML private void onLogout() { controller.logout(); }

    private String selectedNumber() {
        AccountRow row = accountTable.getSelectionModel().getSelectedItem();
        return row == null ? null : row.number();
    }

    // ---- AccountController.View ----

    @Override public void showWelcome(String customerName) { welcomeLabel.setText("Welcome, " + customerName); }

    @Override
    public void showAccounts(List<AccountRow> rows) {
        String keep = selectedNumber();                       // keep the same account selected after a refresh
        accountTable.getItems().setAll(rows);
        if (keep != null) {
            rows.stream().filter(r -> r.number().equals(keep)).findFirst()
                    .ifPresent(r -> accountTable.getSelectionModel().select(r));
        }
    }

    @Override public void showTransactions(List<TransactionRow> rows) { transactionTable.getItems().setAll(rows); }

    @Override public void setWithdrawEnabled(boolean enabled) { withdrawButton.setDisable(!enabled); }

    @Override
    public void showMessage(String message, boolean isError) {
        messageLabel.setText(message);
        messageLabel.getStyleClass().setAll("label", isError ? "error" : "success");
    }

    @Override public void clearAmount() { amountField.clear(); }
}
