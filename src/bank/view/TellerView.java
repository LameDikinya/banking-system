package bank.view;

import bank.controller.AccountKind;
import bank.controller.CustomerRow;
import bank.controller.TellerController;
import java.util.List;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/** Boundary class for TellerView.fxml: register customers, open accounts, run monthly interest. */
public class TellerView implements TellerController.View {
    @FXML private Parent root;
    @FXML private Label messageLabel;

    // register customer tab
    @FXML private TextField firstName;
    @FXML private TextField surname;
    @FXML private TextField address;
    @FXML private TextField username;
    @FXML private PasswordField password;

    // open account tab
    @FXML private ComboBox<CustomerRow> customerBox;
    @FXML private ComboBox<AccountKind> kindBox;
    @FXML private Label kindHint;
    @FXML private TextField branch;
    @FXML private TextField initialDeposit;
    @FXML private Label employerNameLabel;
    @FXML private TextField employerName;
    @FXML private Label employerAddressLabel;
    @FXML private TextField employerAddress;

    // customers tab
    @FXML private TableView<CustomerRow> customerTable;
    @FXML private TableColumn<CustomerRow, String> idColumn;
    @FXML private TableColumn<CustomerRow, String> nameColumn;
    @FXML private TableColumn<CustomerRow, String> countColumn;

    private TellerController controller;

    public static TellerView create(TellerController controller) {
        TellerView view = ViewLoader.load("TellerView.fxml");
        view.controller = controller;
        return view;
    }

    public Parent getRoot() { return root; }

    @FXML
    private void initialize() {
        idColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().id()));
        nameColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().name()));
        countColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(String.valueOf(c.getValue().accountCount())));

        kindBox.getItems().setAll(AccountKind.values());
        kindBox.valueProperty().addListener((obs, old, kind) ->
                kindHint.setText(kind == null ? "" : kind.getDescription()));

        // Show the employer fields only for Cheque accounts (presentation only; the rule itself lives in the model).
        for (Node n : new Node[]{employerNameLabel, employerName, employerAddressLabel, employerAddress}) {
            n.visibleProperty().bind(kindBox.valueProperty().isEqualTo(AccountKind.CHEQUE));
            n.managedProperty().bind(n.visibleProperty());
        }
    }

    @FXML
    private void onRegister() {
        controller.registerCustomer(firstName.getText(), surname.getText(), address.getText(),
                username.getText(), password.getText());
    }

    @FXML
    private void onOpenAccount() {
        controller.openAccount(customerBox.getValue(), kindBox.getValue(), branch.getText(),
                initialDeposit.getText(), employerName.getText(), employerAddress.getText());
    }

    @FXML private void onPayInterest() { controller.payInterest(); }
    @FXML private void onLogout() { controller.logout(); }

    // ---- TellerController.View ----

    @Override
    public void showCustomers(List<CustomerRow> rows) {
        customerTable.getItems().setAll(rows);
        customerBox.getItems().setAll(rows);
    }

    @Override
    public void showMessage(String message, boolean isError) {
        messageLabel.setText(message);
        messageLabel.getStyleClass().setAll("label", isError ? "error" : "success");
    }

    @Override
    public void clearRegisterForm() {
        firstName.clear(); surname.clear(); address.clear(); username.clear(); password.clear();
    }

    @Override
    public void clearOpenAccountForm() {
        customerBox.getSelectionModel().clearSelection();
        kindBox.getSelectionModel().clearSelection();
        branch.clear(); initialDeposit.clear(); employerName.clear(); employerAddress.clear();
    }
}
