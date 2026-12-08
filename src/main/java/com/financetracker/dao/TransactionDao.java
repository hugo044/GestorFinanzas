package com.financetracker.dao;

import com.financetracker.model.Transaction;

import java.time.LocalDate;
import java.util.List;

public interface TransactionDao {

    /** Guarda el movimiento y lo devuelve con su id asignado. */
    Transaction insert(Transaction transaction);

    /** Guarda todos los movimientos en una sola transacción: o entran todos o ninguno. */
    List<Transaction> insertAll(List<Transaction> transactions);

    /** Devuelve {@code true} si existía y se ha borrado. */
    boolean delete(long id);

    /** Todos los movimientos, del más reciente al más antiguo. */
    List<Transaction> findAll();

    /** Movimientos con fecha entre {@code from} y {@code to}, ambas incluidas. */
    List<Transaction> findBetween(LocalDate from, LocalDate to);

    /** Categorías ya usadas, ordenadas alfabéticamente. */
    List<String> categories();
}
