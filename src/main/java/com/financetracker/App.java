package com.financetracker;

import com.financetracker.dao.JdbcTransactionDao;
import com.financetracker.db.Database;
import com.financetracker.service.CsvService;
import com.financetracker.ui.MainController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.layout.Region;
import javafx.stage.Stage;

import java.io.IOException;
import java.nio.file.Path;

public class App extends Application {

    private Database database;

    @Override
    public void start(Stage stage) throws IOException {
        database = Database.file(databasePath());

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/financetracker/ui/main.fxml"));
        Region root = loader.load();
        MainController controller = loader.getController();
        controller.init(new JdbcTransactionDao(database), new CsvService());

        Scene scene = new Scene(root);
        scene.getStylesheets().add(getClass().getResource("/com/financetracker/ui/styles.css").toExternalForm());
        stage.setTitle("FinanceTracker");
        stage.setScene(scene);
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.show();
    }

    @Override
    public void stop() {
        if (database != null) {
            database.close();
        }
    }

    /** Por defecto {@code ~/.finance-tracker/finance.db}; se puede cambiar con la variable FINANCE_DB. */
    static Path databasePath() {
        String custom = System.getenv("FINANCE_DB");
        if (custom != null && !custom.isBlank()) {
            return Path.of(custom);
        }
        return Path.of(System.getProperty("user.home"), ".finance-tracker", "finance.db");
    }
}
