package com.financetracker.service;

import com.financetracker.model.Transaction;
import com.financetracker.model.TransactionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CsvServiceTest {

    private final CsvService csv = new CsvService();

    @Test
    void roundTripKeepsAllFieldsIncludingSpecialCharacters() {
        List<Transaction> original = List.of(
                new Transaction(1L, LocalDate.parse("2025-04-01"), TransactionType.EXPENSE, "Ocio",
                        "Cine, palomitas y \"extras\"", new BigDecimal("18.90")),
                new Transaction(2L, LocalDate.parse("2025-04-02"), TransactionType.INCOME, "Nómina",
                        "", new BigDecimal("1500")));

        List<Transaction> back = csv.fromCsv(csv.toCsv(original));

        assertThat(back).hasSize(2);
        assertThat(back.get(0).description()).isEqualTo("Cine, palomitas y \"extras\"");
        assertThat(back.get(0).amount()).isEqualByComparingTo("18.90");
        assertThat(back.get(1).type()).isEqualTo(TransactionType.INCOME);
        assertThat(back.get(1).amount()).isEqualByComparingTo("1500.00");
        assertThat(back).allSatisfy(t -> assertThat(t.id()).isNull());
    }

    @Test
    void headerAndBlankLinesAreIgnored() {
        String text = "date,type,category,description,amount\r\n\r\n2025-01-01,expense,Comida,Pan,1.20\r\n";

        assertThat(csv.fromCsv(text)).singleElement()
                .satisfies(t -> assertThat(t.type()).isEqualTo(TransactionType.EXPENSE));
    }

    @Test
    void invalidRowsReportTheLineNumber() {
        String text = "date,type,category,description,amount\n"
                + "2025-01-01,EXPENSE,Comida,Pan,1.20\n"
                + "2025-13-45,EXPENSE,Comida,Pan,1.20\n";

        assertThatThrownBy(() -> csv.fromCsv(text))
                .isInstanceOf(CsvFormatException.class)
                .hasMessageContaining("Línea 3")
                .hasMessageContaining("fecha");
    }

    @Test
    void wrongColumnCountAndBadAmountAreRejected() {
        assertThatThrownBy(() -> csv.fromCsv("2025-01-01,EXPENSE,Comida\n"))
                .isInstanceOf(CsvFormatException.class).hasMessageContaining("5 columnas");
        assertThatThrownBy(() -> csv.fromCsv("2025-01-01,EXPENSE,Comida,Pan,abc\n"))
                .isInstanceOf(CsvFormatException.class).hasMessageContaining("importe");
        assertThatThrownBy(() -> csv.fromCsv("2025-01-01,EXPENSE,Comida,Pan,-5\n"))
                .isInstanceOf(CsvFormatException.class).hasMessageContaining("mayor que cero");
    }

    @Test
    void unclosedQuoteIsRejected() {
        assertThatThrownBy(() -> csv.fromCsv("2025-01-01,EXPENSE,Comida,\"Pan,1.20\n"))
                .isInstanceOf(CsvFormatException.class).hasMessageContaining("comillas");
    }

    @Test
    void exportAndImportThroughAFile(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("movimientos.csv");
        List<Transaction> original = List.of(
                new Transaction(null, LocalDate.parse("2025-05-05"), TransactionType.EXPENSE, "Café", "Ñandú", new BigDecimal("2.5")));

        csv.export(file, original);

        assertThat(csv.importFrom(file)).singleElement()
                .satisfies(t -> assertThat(t.description()).isEqualTo("Ñandú"));
    }
}
