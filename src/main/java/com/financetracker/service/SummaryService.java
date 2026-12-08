package com.financetracker.service;

import com.financetracker.model.Transaction;
import com.financetracker.model.TransactionType;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Cálculos agregados sobre una lista de movimientos. No toca la base de datos. */
public final class SummaryService {

    private SummaryService() {
    }

    public static Summary summarize(List<Transaction> transactions) {
        BigDecimal income = BigDecimal.ZERO;
        BigDecimal expense = BigDecimal.ZERO;
        for (Transaction t : transactions) {
            if (t.type() == TransactionType.INCOME) {
                income = income.add(t.amount());
            } else {
                expense = expense.add(t.amount());
            }
        }
        return new Summary(income.setScale(2), expense.setScale(2));
    }

    /** Gasto total por categoría, de mayor a menor. */
    public static Map<String, BigDecimal> expensesByCategory(List<Transaction> transactions) {
        Map<String, BigDecimal> totals = new LinkedHashMap<>();
        transactions.stream()
                .filter(t -> t.type() == TransactionType.EXPENSE)
                .forEach(t -> totals.merge(t.category(), t.amount(), BigDecimal::add));

        Map<String, BigDecimal> sorted = new LinkedHashMap<>();
        totals.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .forEach(e -> sorted.put(e.getKey(), e.getValue()));
        return sorted;
    }

    /** Totales por mes, en orden cronológico. */
    public static Map<YearMonth, Summary> byMonth(List<Transaction> transactions) {
        Map<YearMonth, List<Transaction>> grouped = new TreeMap<>();
        for (Transaction t : transactions) {
            grouped.computeIfAbsent(YearMonth.from(t.date()), k -> new java.util.ArrayList<>()).add(t);
        }
        Map<YearMonth, Summary> result = new TreeMap<>();
        grouped.forEach((month, list) -> result.put(month, summarize(list)));
        return result;
    }
}
