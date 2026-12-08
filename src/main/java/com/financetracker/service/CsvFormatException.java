package com.financetracker.service;

public class CsvFormatException extends RuntimeException {

    public CsvFormatException(int line, String message) {
        super("Línea " + line + ": " + message);
    }
}
