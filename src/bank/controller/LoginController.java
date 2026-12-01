package bank.controller;

import bank.model.AuthService;
import bank.model.Role;
import bank.model.User;
import java.util.Optional;

/** Handles the login screen: validates input, checks credentials, then opens the right screen. */
public class LoginController {

    /** What the controller needs from the login screen. */
    public interface View {
        void showError(String message);
        void clearPassword();
    }

    private final AuthService auth;
    private final Navigator navigator;
    private View view;

    public LoginController(AuthService auth, Navigator navigator) {
        this.auth = auth;
        this.navigator = navigator;
    }

    public void setView(View view) { this.view = view; }

    public void login(String username, String password) {
        if (InputParser.blank(username) || password == null || password.isEmpty()) {
            view.showError("Enter your username and password.");
            return;
        }
        Optional<User> user = auth.authenticate(username, password);
        if (user.isEmpty()) {
            view.showError("Incorrect username or password.");
            view.clearPassword();
            return;
        }
        if (user.get().getRole() == Role.TELLER) {
            navigator.showTellerScreen(user.get());
        } else {
            navigator.showCustomerScreen(user.get());
        }
    }
}
