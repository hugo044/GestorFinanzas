package com.financetracker.ui;

import com.financetracker.dao.TransactionDao;
import com.financetracker.db.DataAccessException;
import com.financetracker.model.Transaction;
import com.financetracker.model.TransactionType;
import com.financetracker.service.CsvFormatException;
import com.financetracker.service.CsvService;
import com.financetracker.service.Summary;
import com.financetracker.service.SummaryService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

public class MainController {

    private static final String ALL_PERIODS = "Todos";
    private static final NumberFormat MONEY = NumberFormat.getCurrencyInstance(Locale.of("es", "ES"));

    @FXML private TableView<Transaction> table;
    @FXML private ComboBox<String> periodBox;
    @FXML private DatePicker datePicker;
    @FXML private ComboBox<TransactionType> typeBox;
    @FXML private ComboBox<String> categoryBox;
    @FXML private TextField descriptionField;
    @FXML private TextField amountField;
    @FXML private Label incomeLabel;
    @FXML private Label expenseLabel;
    @FXML private Label balanceLabel;
    @FXML private Label statusLabel;
    @FXML private PieChart pieChart;
    @FXML private BarChart<String, Number> barChart;

    private TransactionDao dao;
    private CsvService csv;
    private List<Transaction> all = List.of();
    private boolean updatingPeriods;

    @FXML
    private void initialize() {
        datePicker.setValue(LocalDate.now());
        typeBox.setItems(FXCollections.observableArrayList(TransactionType.values()));
        typeBox.setValue(TransactionType.EXPENSE);
        periodBox.getItems().add(ALL_PERIODS);
        periodBox.setValue(ALL_PERIODS);
        periodBox.valueProperty().addListener((obs, old, value) -> {
            if (!updatingPeriods && dao != null) {
                render();
            }
        });
        barChart.setAnimated(false);
        pieChart.setAnimated(false);
        setupTable();
    }

    /** Recibe las dependencias desde {@code App} y carga los datos. */
    public void init(TransactionDao dao, CsvService csv) {
        this.dao = dao;
        this.csv = csv;
        reload();
    }

    // ---- Acciones ----

    @FXML
    private void onAdd() {
        Transaction transaction;
        try {
            String category = categoryBox.getEditor().getText();
            transaction = new Transaction(null, datePicker.getValue(), typeBox.getValue(), category,
                    descriptionField.getText(), parseAmount(amountField.getText()));
        } catch (IllegalArgumentException | NullPointerException e) {
            showStatus("No se pudo añadir: " + friendly(e), true);
            return;
        }
        try {
            dao.insert(transaction);
        } catch (DataAccessException e) {
            showStatus(e.getMessage(), true);
            return;
        }
        descriptionField.clear();
        amountField.clear();
        reload();
        showStatus("Movimiento añadido", false);
    }

    @FXML
    private void onDelete() {
        Transaction selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showStatus("Selecciona un movimiento de la tabla", true);
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "¿Borrar «" + selected.category() + "» de " + MONEY.format(selected.amount()) + "?",
                ButtonType.OK, ButtonType.CANCEL);
        confirm.setHeaderText("Borrar movimiento");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            dao.delete(selected.id());
            reload();
            showStatus("Movimiento borrado", false);
        }
    }

    /** Exporta lo que se ve en la tabla (el periodo seleccionado). */
    @FXML
    private void onExport() {
        FileChooser chooser = csvChooser("Exportar movimientos");
        chooser.setInitialFileName("movimientos.csv");
        File file = chooser.showSaveDialog(table.getScene().getWindow());
        if (file == null) {
            return;
        }
        try {
            csv.export(file.toPath(), table.getItems());
            showStatus(table.getItems().size() + " movimientos exportados a " + file.getName(), false);
        } catch (IOException e) {
            showStatus("No se pudo exportar: " + e.getMessage(), true);
        }
    }

    @FXML
    private void onImport() {
        File file = csvChooser("Importar movimientos").showOpenDialog(table.getScene().getWindow());
        if (file == null) {
            return;
        }
        try {
            List<Transaction> imported = csv.importFrom(file.toPath());
            dao.insertAll(imported);
            reload();
            showStatus(imported.size() + " movimientos importados de " + file.getName(), false);
        } catch (CsvFormatException | IOException | DataAccessException e) {
            showStatus("No se pudo importar: " + e.getMessage(), true);
        }
    }

    // ---- Carga y pintado ----

    private void reload() {
        all = dao.findAll();

        String typedCategory = categoryBox.getEditor().getText();
        categoryBox.setItems(FXCollections.observableArrayList(dao.categories()));
        categoryBox.getEditor().setText(typedCategory);

        updatingPeriods = true;
        String selected = periodBox.getValue();
        List<String> months = all.stream()
                .map(t -> YearMonth.from(t.date()))
                .distinct()
                .sorted(Comparator.reverseOrder())
                .map(YearMonth::toString)
                .toList();
        ObservableList<String> items = FXCollections.observableArrayList(ALL_PERIODS);
        items.addAll(months);
        periodBox.setItems(items);
        periodBox.setValue(items.contains(selected) ? selected : ALL_PERIODS);
        updatingPeriods = false;

        render();
    }

    private void render() {
        List<Transaction> shown = filtered();
        table.setItems(FXCollections.observableArrayList(shown));

        Summary summary = SummaryService.summarize(shown);
        incomeLabel.setText(MONEY.format(summary.income()));
        expenseLabel.setText(MONEY.format(summary.expense()));
        balanceLabel.setText(MONEY.format(summary.balance()));
        balanceLabel.getStyleClass().removeAll("positive", "negative");
        balanceLabel.getStyleClass().add(summary.balance().signum() < 0 ? "negative" : "positive");

        ObservableList<PieChart.Data> slices = FXCollections.observableArrayList();
        SummaryService.expensesByCategory(shown).forEach(
                (category, total) -> slices.add(new PieChart.Data(category + " (" + MONEY.format(total) + ")",
                        total.doubleValue())));
        pieChart.setData(slices);

        XYChart.Series<String, Number> income = new XYChart.Series<>();
        income.setName("Ingresos");
        XYChart.Series<String, Number> expense = new XYChart.Series<>();
        expense.setName("Gastos");
        for (Map.Entry<YearMonth, Summary> e : SummaryService.byMonth(all).entrySet()) {
            income.getData().add(new XYChart.Data<>(e.getKey().toString(), e.getValue().income()));
            expense.getData().add(new XYChart.Data<>(e.getKey().toString(), e.getValue().expense()));
        }
        barChart.getData().setAll(List.of(income, expense));
    }

    private List<Transaction> filtered() {
        String period = periodBox.getValue();
        if (period == null || ALL_PERIODS.equals(period)) {
            return all;
        }
        YearMonth month = YearMonth.parse(period);
        return all.stream().filter(t -> YearMonth.from(t.date()).equals(month)).toList();
    }

    // ---- Tabla ----

    private void setupTable() {
        table.getColumns().add(column("Fecha", 100, t -> t.date().toString()));
        table.getColumns().add(column("Tipo", 80, t -> t.type().toString()));
        table.getColumns().add(column("Categoría", 130, Transaction::category));
        table.getColumns().add(column("Descripción", 200, Transaction::description));

        TableColumn<Transaction, BigDecimal> amount = new TableColumn<>("Importe");
        amount.setPrefWidth(110);
        amount.setCellValueFactory(cell -> new javafx.beans.property.ReadOnlyObjectWrapper<>(cell.getValue().signedAmount()));
        amount.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal value, boolean empty) {
                super.updateItem(value, empty);
                getStyleClass().removeAll("income", "expense");
                if (empty || value == null) {
                    setText(null);
                } else {
                    setText(MONEY.format(value));
                    getStyleClass().add(value.signum() < 0 ? "expense" : "income");
                    setStyle("-fx-alignment: CENTER-RIGHT;");
                }
            }
        });
        table.getColumns().add(amount);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Sin movimientos"));
    }

    private static TableColumn<Transaction, String> column(String title, double width,
                                                           Function<Transaction, String> getter) {
        TableColumn<Transaction, String> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setCellValueFactory(cell -> new javafx.beans.property.ReadOnlyObjectWrapper<>(getter.apply(cell.getValue())));
        return column;
    }

    // ---- Utilidades ----

    private static BigDecimal parseAmount(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("El importe es obligatorio");
        }
        try {
            return new BigDecimal(text.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("El importe no es un número válido");
        }
    }

    private static String friendly(RuntimeException e) {
        return e instanceof NullPointerException ? "faltan datos (fecha, tipo o categoría)" : e.getMessage();
    }

    private static FileChooser csvChooser(String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Archivos CSV", "*.csv"));
        return chooser;
    }

    private void showStatus(String message, boolean error) {
        statusLabel.setText(message);
        statusLabel.setStyle(error ? "-fx-text-fill: #cf222e;" : "");
    }
}
