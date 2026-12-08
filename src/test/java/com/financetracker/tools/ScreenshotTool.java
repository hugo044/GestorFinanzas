package com.financetracker.tools;

import com.financetracker.dao.JdbcTransactionDao;
import com.financetracker.db.Database;
import com.financetracker.service.CsvService;
import com.financetracker.ui.MainController;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import javafx.util.Duration;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;

/**
 * Herramienta de desarrollo (no forma parte de la aplicación) que genera la captura del README
 * a partir de {@code samples/demo.csv}.
 *
 * <p>Uso: {@code ScreenshotTool <fichero.csv> <salida.png>}, con el classpath del proyecto.
 */
public final class ScreenshotTool {

    private ScreenshotTool() {
    }

    public static void main(String[] args) throws Exception {
        Path csvFile = Path.of(args[0]);
        Path output = Path.of(args[1]);

        CountDownLatch started = new CountDownLatch(1);
        Platform.startup(started::countDown);
        started.await();

        CompletableFuture<Void> done = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                Database database = Database.inMemory();
                JdbcTransactionDao dao = new JdbcTransactionDao(database);
                CsvService csv = new CsvService();
                dao.insertAll(csv.importFrom(csvFile));

                FXMLLoader loader = new FXMLLoader(ScreenshotTool.class.getResource("/com/financetracker/ui/main.fxml"));
                Region root = loader.load();
                MainController controller = loader.getController();
                controller.init(dao, csv);

                Scene scene = new Scene(root, 1150, 720);
                scene.getStylesheets().add(
                        ScreenshotTool.class.getResource("/com/financetracker/ui/styles.css").toExternalForm());
                Stage stage = new Stage();
                stage.setScene(scene);
                stage.show();

                PauseTransition wait = new PauseTransition(Duration.millis(1000));
                wait.setOnFinished(e -> {
                    try {
                        save(scene.snapshot(null), output);
                        stage.close();
                        done.complete(null);
                    } catch (Exception ex) {
                        done.completeExceptionally(ex);
                    }
                });
                wait.play();
            } catch (Exception ex) {
                done.completeExceptionally(ex);
            }
        });

        try {
            done.get();
        } finally {
            Platform.exit();
        }
    }

    private static void save(WritableImage image, Path output) throws Exception {
        int width = (int) image.getWidth();
        int height = (int) image.getHeight();
        PixelReader reader = image.getPixelReader();
        BufferedImage buffered = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                buffered.setRGB(x, y, reader.getArgb(x, y));
            }
        }
        Files.createDirectories(output.toAbsolutePath().getParent());
        ImageIO.write(buffered, "png", output.toFile());
        System.out.println("Captura guardada en " + output.toAbsolutePath());
    }
}
