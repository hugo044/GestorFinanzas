package com.financetracker.service;

import java.math.BigDecimal;

/** Totales de ingresos y gastos de un conjunto de movimientos. */
public record Summary(BigDecimal income, BigDecimal expense) {

    public static final Summary EMPTY = new Summary(BigDecimal.ZERO.setScale(2), BigDecimal.ZERO.setScale(2));

    public BigDecimal balance() {
        return income.subtract(expense);
    }
}
