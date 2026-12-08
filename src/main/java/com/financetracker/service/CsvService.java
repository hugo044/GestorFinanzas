package com.financetracker.service;

import com.financetracker.model.Transaction;
import com.financetracker.model.TransactionType;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Importación y exportación en CSV con el formato {@code date,type,category,description,amount}.
 * Fecha ISO (2025-01-31), tipo INCOME/EXPENSE e importe con punto decimal. Los campos con comas,
 * comillas o saltos de línea se entrecomillan siguiendo RFC 4180.
 */
public class CsvService {

    static final String HEADER = "date,type,category,description,amount";

    public String toCsv(List<Transaction> transactions) {
        StringBuilder sb = new StringBuilder(HEADER).append('\n');
        for (Transaction t : transactions) {
            sb.append(t.date()).append(',')
                    .append(t.type().name()).append(',')
                    .append(escape(t.category())).append(',')
                    .append(escape(t.description())).append(',')
                    .append(t.amount().toPlainString()).append('\n');
        }
        return sb.toString();
    }

    public List<Transaction> fromCsv(String csv) {
        List<List<String>> rows = parse(csv);
        List<Transaction> result = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            int line = i + 1;
            if (i == 0 && !row.isEmpty() && row.get(0).trim().equalsIgnoreCase("date")) {
                continue; // cabecera
            }
            if (row.size() == 1 && row.get(0).isBlank()) {
                continue; // línea vacía
            }
            if (row.size() != 5) {
                throw new CsvFormatException(line, "se esperaban 5 columnas y hay " + row.size());
            }
            result.add(toTransaction(row, line));
        }
        return result;
    }

    public void export(Path file, List<Transaction> transactions) throws IOException {
        Files.writeString(file, toCsv(transactions), StandardCharsets.UTF_8);
    }

    public List<Transaction> importFrom(Path file) throws IOException {
        return fromCsv(Files.readString(file, StandardCharsets.UTF_8));
    }

    private Transaction toTransaction(List<String> row, int line) {
        try {
            return new Transaction(
                    null,
                    LocalDate.parse(row.get(0).trim()),
                    TransactionType.valueOf(row.get(1).trim().toUpperCase()),
                    row.get(2),
                    row.get(3),
                    new BigDecimal(row.get(4).trim()));
        } catch (DateTimeParseException e) {
            throw new CsvFormatException(line, "fecha no válida '" + row.get(0) + "' (usa AAAA-MM-DD)");
        } catch (NumberFormatException e) {
            throw new CsvFormatException(line, "importe no válido '" + row.get(4) + "'");
        } catch (IllegalArgumentException e) {
            throw new CsvFormatException(line, e.getMessage());
        }
    }

    private static String escape(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return '"' + value.replace("\"", "\"\"") + '"';
        }
        return value;
    }

    /** Parser CSV mínimo con soporte de comillas y saltos de línea dentro de campos. */
    private static List<List<String>> parse(String text) {
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    field.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                row.add(field.toString());
                field.setLength(0);
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                    i++;
                }
                row.add(field.toString());
                field.setLength(0);
                rows.add(row);
                row = new ArrayList<>();
            } else {
                field.append(c);
            }
        }
        if (quoted) {
            throw new CsvFormatException(rows.size() + 1, "comillas sin cerrar");
        }
        if (field.length() > 0 || !row.isEmpty()) {
            row.add(field.toString());
            rows.add(row);
        }
        return rows;
    }
}
