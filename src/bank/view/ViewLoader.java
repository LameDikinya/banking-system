package bank.view;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import javafx.fxml.FXMLLoader;

/** Loads a screen from its .fxml file and returns the boundary class the file names in fx:controller. */
final class ViewLoader {
    private ViewLoader() { }

    static <T> T load(String fxmlFile) {
        URL url = ViewLoader.class.getResource(fxmlFile);        // normal case: the .fxml sits next to the classes
        if (url == null) {                                       // fallback when the IDE did not copy it: read from src
            File file = new File("src/bank/view/" + fxmlFile);
            if (!file.exists()) {
                throw new IllegalStateException("Cannot find " + fxmlFile + ". Run the program from the project folder.");
            }
            try {
                url = file.toURI().toURL();
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }
        try {
            FXMLLoader loader = new FXMLLoader(url);
            loader.load();
            return loader.getController();
        } catch (IOException e) {
            throw new IllegalStateException("Could not load " + fxmlFile + ": " + e.getMessage(), e);
        }
    }
}
