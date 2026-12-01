package bank.view;

import bank.controller.LoginController;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * Boundary class for LoginView.fxml (open that file in Scene Builder to change the layout).
 * It only shows messages and passes what the user typed to the controller.
 */
public class LoginView implements LoginController.View {
    @FXML private Parent root;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;

    private LoginController controller;

    /** Loads the FXML and connects it to its controller. */
    public static LoginView create(LoginController controller) {
        LoginView view = ViewLoader.load("LoginView.fxml");
        view.controller = controller;
        return view;
    }

    public Parent getRoot() { return root; }

    @FXML
    private void onLogin() {
        controller.login(usernameField.getText(), passwordField.getText());
    }

    @Override
    public void showError(String message) { errorLabel.setText(message); }

    @Override
    public void clearPassword() { passwordField.clear(); }
}
