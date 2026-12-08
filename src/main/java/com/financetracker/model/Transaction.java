package com.financetracker.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Movimiento económico. El importe siempre es positivo; el signo lo da el {@link TransactionType}.
 * El {@code id} es {@code null} mientras el movimiento no se ha guardado.
 */
public record Transaction(
        Long id,
        LocalDate date,
        TransactionType type,
        String category,
        String description,
        BigDecimal amount) {

    public Transaction {
        Objects.requireNonNull(date, "La fecha es obligatoria");
        Objects.requireNonNull(type, "El tipo es obligatorio");
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("La categoría es obligatoria");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("El importe debe ser mayor que cero");
        }
        category = category.trim();
        description = description == null ? "" : description.trim();
        amount = amount.setScale(2, java.math.RoundingMode.HALF_UP);
    }

    public Transaction withId(Long newId) {
        return new Transaction(newId, date, type, category, description, amount);
    }

    /** Importe con signo: positivo para ingresos y negativo para gastos. */
    public BigDecimal signedAmount() {
        return type == TransactionType.INCOME ? amount : amount.negate();
    }
}
