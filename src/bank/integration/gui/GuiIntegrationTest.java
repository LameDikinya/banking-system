package bank.integration.gui;

import bank.BankingApp;
import bank.controller.AccountKind;
import bank.controller.AccountRow;
import bank.controller.CustomerRow;
import bank.model.Bank;
import bank.model.Money;
import bank.persistence.BankRepository;
import bank.persistence.Database;
import java.awt.image.BufferedImage;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.stage.Stage;
import javax.imageio.ImageIO;

/**
 * End-to-end test through the REAL JavaFX screens: it types into the text fields and clicks the buttons,
 * then checks the database with a separate JDBC connection.
 * Needs a display (on a headless machine run it under xvfb). Add -Dgui.screenshots=docs/screenshots to save pictures.
 */
public class GuiIntegrationTest {
    private static final String URL = "jdbc:h2:mem:guitest;DB_CLOSE_DELAY=-1";
    private static int passed = 0;
    private static int failed = 0;
    private static Stage stage;

    public static void main(String[] args) throws Exception {
        System.setProperty("bank.db.url", URL);
        Platform.startup(() -> { });
        BankingApp app = new BankingApp();
        fx(() -> { stage = new Stage(); app.start(stage); stage.show(); return null; });

        // ---------- GUI-1: login screen ----------
        check("GUI-1  application starts on the login screen", hasButton("Log in"));
        shot("1_login");

        // ---------- GUI-2: wrong password ----------
        type("Username", "customer");
        type("Password", "wrong-password");
        click("Log in");
        check("GUI-2  wrong password: error shown, still on login screen", hasLabelStarting("Incorrect") && hasButton("Log in"));
        shot("2_login_error");

        // ---------- GUI-3: customer logs in ----------
        type("Password", "customer123");
        click("Log in");
        check("GUI-3  customer login opens 'My Accounts'", hasLabelStarting("My Accounts"));
        check("GUI-3b accounts table lists the 3 stored accounts", accountRows().size() == 3);

        // ---------- GUI-4: deposit ----------
        select(accountTable(), 0);                                  // savings
        check("GUI-4a savings selected: Withdraw button is disabled", button("Withdraw").isDisable());
        type("Amount (BWP)", "250.00");
        click("Deposit");
        check("GUI-4b deposit confirmation shown", hasLabelStarting("Deposited BWP250.00"));
        check("GUI-4c GUI table shows new balance 1250.00", accountRows().get(0).balance().equals("1250.00"));
        check("GUI-4d database holds balance 1250.00", sql("SELECT balance FROM accounts WHERE account_number='ACC001001'").equals("1250.00"));
        check("GUI-4e database has the DEPOSIT transaction row", sql(
                "SELECT tx_type || ' ' || amount FROM transactions WHERE account_number='ACC001001' ORDER BY transaction_id DESC LIMIT 1")
                .equals("DEPOSIT 250.00"));
        shot("3_customer_after_deposit");

        // ---------- GUI-5: withdraw ----------
        select(accountTable(), 1);                                  // investment
        check("GUI-5a investment selected: Withdraw button enabled", !button("Withdraw").isDisable());
        type("Amount (BWP)", "100.00");
        click("Withdraw");
        check("GUI-5b database holds balance 400.00", sql("SELECT balance FROM accounts WHERE account_number='ACC001002'").equals("400.00"));
        type("Amount (BWP)", "99999");
        click("Withdraw");
        check("GUI-5c overdraw refused with message; database unchanged", hasLabelStarting("Insufficient")
                && sql("SELECT balance FROM accounts WHERE account_number='ACC001002'").equals("400.00"));
        type("Amount (BWP)", "abc");
        click("Withdraw");
        check("GUI-5d invalid amount refused with message", hasLabelStarting("Enter a valid amount"));

        // ---------- GUI-6: teller ----------
        click("Log out");
        check("GUI-6a log out returns to the login screen", hasButton("Log in"));
        type("Username", "teller");
        type("Password", "teller123");
        click("Log in");
        check("GUI-6b teller login opens 'Teller Desk'", hasLabelStarting("Teller Desk"));

        type("First name", "Neo");
        type("Surname", "Kgosi");
        type("Physical address", "Francistown");
        type("Login username", "neo");
        type("At least 6 characters", "pass1234");
        click("Register customer");
        check("GUI-6c customer registered (message shown)", hasLabelStarting("Registered"));
        check("GUI-6d database has the new customer and login", sql("SELECT COUNT(*) FROM customers").equals("2")
                && sql("SELECT COUNT(*) FROM users WHERE username='neo'").equals("1"));
        shot("4_teller_registered");

        // open an account for Neo
        selectTab(1);
        pickCustomer("CUST0002");
        pickKind(AccountKind.INVESTMENT);
        type("e.g. Gaborone Main", "Francistown");
        type("0.00", "499.99");
        click("Open account");
        check("GUI-6e investment under BWP500 refused; nothing stored", hasLabelStarting("An Investment account needs")
                && sql("SELECT COUNT(*) FROM accounts").equals("3"));
        shot("5_teller_rule_refused");
        type("0.00", "600.00");
        click("Open account");
        check("GUI-6f investment of BWP600 opened and stored", hasLabelStarting("Investment account ACC001004")
                && sql("SELECT balance FROM accounts WHERE account_number='ACC001004'").equals("600.00"));

        // monthly interest
        selectTab(2);
        click("Pay monthly interest");
        check("GUI-6g interest message shown", hasLabelStarting("Monthly interest applied"));
        check("GUI-6h interest in database: Neo 600.00 -> 630.00", sql("SELECT balance FROM accounts WHERE account_number='ACC001004'").equals("630.00"));
        check("GUI-6i interest in database: savings 1250.00 -> 1250.63", sql("SELECT balance FROM accounts WHERE account_number='ACC001001'").equals("1250.63"));
        check("GUI-6j interest recorded as INTEREST transaction", sql(
                "SELECT tx_type FROM transactions WHERE account_number='ACC001004' ORDER BY transaction_id DESC LIMIT 1").equals("INTEREST"));
        shot("6_teller_customers");

        // ---------- GUI-7: the new customer logs in through the GUI ----------
        click("Log out");
        type("Username", "neo");
        type("Password", "pass1234");
        click("Log in");
        check("GUI-7a new customer can log in and sees their own account only",
                hasLabelStarting("My Accounts") && accountRows().size() == 1 && accountRows().get(0).number().equals("ACC001004"));
        check("GUI-7b their balance on screen matches the database", accountRows().get(0).balance().equals("630.00"));
        shot("7_new_customer");

        // ---------- GUI-8: nothing lost on restart ----------
        Database fresh = new Database(URL);
        Bank reloaded = new BankRepository(fresh).loadBank("Reloaded");
        check("GUI-8a a fresh load from the database matches what the GUI showed", reloaded.getAccounts().size() == 4
                && reloaded.getAccounts().get(0).getBalance().equals(Money.of("1250.63"))
                && reloaded.getAccounts().get(3).getBalance().equals(Money.of("630.00")));
        fresh.close();

        fx(() -> { app.stop(); return null; });
        System.out.println("\n" + passed + " passed, " + failed + " failed");
        Platform.exit();
        System.exit(failed > 0 ? 1 : 0);
    }

    // ===================== helpers: run on the JavaFX thread, find and drive real controls =====================

    private static <T> T fx(Callable<T> work) throws Exception {
        FutureTask<T> task = new FutureTask<>(work);
        Platform.runLater(task);
        return task.get();
    }

    private static Parent root() { return stage.getScene().getRoot(); }

    private static void walk(Node n, Consumer<Node> visit) {
        visit.accept(n);
        if (n instanceof TabPane) {
            for (Tab t : ((TabPane) n).getTabs()) walk(t.getContent(), visit);
        }
        if (n instanceof Parent) {
            for (Node child : ((Parent) n).getChildrenUnmodifiable()) walk(child, visit);
        }
    }

    private static <T extends Node> List<T> all(Class<T> type) throws Exception {
        return fx(() -> {
            List<T> found = new ArrayList<>();
            walk(root(), n -> { if (type.isInstance(n)) found.add(type.cast(n)); });
            return found;
        });
    }

    private static Button button(String text) throws Exception {
        for (Button b : all(Button.class)) if (text.equals(b.getText())) return b;
        throw new IllegalStateException("No button '" + text + "' on screen");
    }

    private static boolean hasButton(String text) throws Exception {
        for (Button b : all(Button.class)) if (text.equals(b.getText())) return true;
        return false;
    }

    private static void click(String text) throws Exception {
        Button b = button(text);
        fx(() -> { b.fire(); return null; });
    }

    /** Types into the text field (or password field) whose prompt text matches. */
    private static void type(String prompt, String value) throws Exception {
        for (TextField f : all(TextField.class)) {
            if (prompt.equals(f.getPromptText())) {
                fx(() -> { f.setText(value); return null; });
                return;
            }
        }
        throw new IllegalStateException("No field with prompt '" + prompt + "'");
    }

    private static boolean hasLabelStarting(String prefix) throws Exception {
        for (Label l : all(Label.class)) if (l.getText() != null && l.getText().startsWith(prefix)) return true;
        return false;
    }

    private static TableView<?> accountTable() throws Exception { return all(TableView.class).get(0); }

    private static void select(TableView<?> table, int row) throws Exception {
        fx(() -> { table.getSelectionModel().select(row); return null; });
    }

    private static List<AccountRow> accountRows() throws Exception {
        TableView<?> t = accountTable();
        return fx(() -> {
            List<AccountRow> rows = new ArrayList<>();
            for (Object o : t.getItems()) rows.add((AccountRow) o);
            return rows;
        });
    }

    private static void selectTab(int index) throws Exception {
        TabPane pane = all(TabPane.class).get(0);       // look up first, then switch on the FX thread
        fx(() -> { pane.getSelectionModel().select(index); return null; });
    }

    @SuppressWarnings("unchecked")
    private static void pickCustomer(String customerId) throws Exception {
        for (ComboBox<?> box : all(ComboBox.class)) {
            if ("Select a customer".equals(box.getPromptText())) {
                for (Object item : box.getItems()) {
                    if (((CustomerRow) item).id().equals(customerId)) {
                        fx(() -> { ((ComboBox<Object>) box).setValue(item); return null; });
                        return;
                    }
                }
            }
        }
        throw new IllegalStateException("Customer " + customerId + " not offered");
    }

    @SuppressWarnings("unchecked")
    private static void pickKind(AccountKind kind) throws Exception {
        for (ComboBox<?> box : all(ComboBox.class)) {
            if ("Select an account type".equals(box.getPromptText())) {
                fx(() -> { ((ComboBox<Object>) box).setValue(kind); return null; });
                return;
            }
        }
    }

    /** Independent JDBC connection: sees only data that was really committed. */
    private static String sql(String query) throws Exception {
        try (Connection c = DriverManager.getConnection(URL, "sa", "");
             PreparedStatement ps = c.prepareStatement(query); ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getString(1) : "";
        }
    }

    private static void shot(String name) throws Exception {
        String dir = System.getProperty("gui.screenshots");
        if (dir == null) return;
        new File(dir).mkdirs();
        BufferedImage image = fx(() -> {
            root().applyCss();
            root().layout();
            WritableImage img = stage.getScene().snapshot(null);
            PixelReader pr = img.getPixelReader();
            BufferedImage bi = new BufferedImage((int) img.getWidth(), (int) img.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < bi.getHeight(); y++)
                for (int x = 0; x < bi.getWidth(); x++) bi.setRGB(x, y, pr.getArgb(x, y));
            return bi;
        });
        ImageIO.write(image, "png", new File(dir, name + ".png"));
    }

    private static void check(String name, boolean ok) {
        if (ok) passed++; else failed++;
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
    }
}
