package bank;

import bank.controller.AccountController;
import bank.controller.LoginController;
import bank.controller.Navigator;
import bank.controller.TellerController;
import bank.model.AuthService;
import bank.model.Bank;
import bank.model.DemoData;
import bank.model.User;
import bank.persistence.BankRepository;
import bank.persistence.Database;
import bank.view.AccountView;
import bank.view.LoginView;
import bank.view.TellerView;
import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Application entry point and the ONLY class that knows all three layers.
 * It opens the database, loads the model from it, builds each controller with its view, and switches screens.
 */
public class BankingApp extends Application implements Navigator {
    /** Where the data lives. Override with -Dbank.db.url=... (the tests use an in-memory database). */
    public static final String DEFAULT_DB_URL = "jdbc:h2:./data/bank";

    private Database database;
    private BankRepository repository;
    private Bank bank;
    private AuthService auth;
    private Stage stage;

    @Override
    public void start(Stage primaryStage) {
        stage = primaryStage;

        // Persistence: open the database, create the tables if needed, then load everything saved so far.
        database = new Database(System.getProperty("bank.db.url", DEFAULT_DB_URL));
        database.initSchema();
        repository = new BankRepository(database);
        boolean firstRun = repository.isEmpty();
        bank = repository.loadBank("Demo Bank");
        auth = repository.loadAuth(bank);
        if (firstRun) {                                   // empty database: add the demo teller and customer
            DemoData.load(bank, auth);
            repository.saveAll(bank, auth);
        }

        stage.setTitle("Banking System");
        showLogin();
        stage.show();
    }

    @Override
    public void showLogin() {
        LoginController controller = new LoginController(auth, this);
        LoginView view = LoginView.create(controller);
        controller.setView(view);
        show(view.getRoot(), 460, 400);
    }

    @Override
    public void showCustomerScreen(User user) {
        AccountController controller = new AccountController(user, this, repository);
        AccountView view = AccountView.create(controller);
        controller.setView(view);
        controller.start();
        show(view.getRoot(), 820, 680);
    }

    @Override
    public void showTellerScreen(User user) {
        TellerController controller = new TellerController(bank, auth, user, this, repository);
        TellerView view = TellerView.create(controller);
        controller.setView(view);
        controller.start();
        show(view.getRoot(), 820, 560);
    }

    @Override
    public void stop() {
        if (database != null) {
            database.close();
        }
    }

    private void show(Parent root, double width, double height) {
        stage.setScene(new Scene(root, width, height));
        stage.sizeToScene();
        stage.centerOnScreen();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
