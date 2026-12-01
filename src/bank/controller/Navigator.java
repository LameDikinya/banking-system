package bank.controller;

import bank.model.User;

/** Lets controllers switch screens without knowing anything about JavaFX. */
public interface Navigator {
    void showLogin();
    void showCustomerScreen(User user);
    void showTellerScreen(User user);
}
