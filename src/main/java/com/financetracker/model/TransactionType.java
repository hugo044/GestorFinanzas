package com.financetracker.model;

public enum TransactionType {
    INCOME("Ingreso"),
    EXPENSE("Gasto");

    private final String label;

    TransactionType(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
