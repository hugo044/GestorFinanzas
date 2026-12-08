package com.financetracker.service;

import com.financetracker.model.Transaction;
import com.financetracker.model.TransactionType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SummaryServiceTest {

    private final List<Transaction> data = List.of(
            tx("2025-01-05", TransactionType.INCOME, "Nómina", "1500.00"),
            tx("2025-01-10", TransactionType.EXPENSE, "Alquiler", "600.00"),
            tx("2025-01-15", TransactionType.EXPENSE, "Comida", "120.50"),
            tx("2025-02-05", TransactionType.INCOME, "Nómina", "1500.00"),
            tx("2025-02-20", TransactionType.EXPENSE, "Comida", "99.50"));

    @Test
    void summarizeComputesTotalsAndBalance() {
        Summary summary = SummaryService.summarize(data);

        assertThat(summary.income()).isEqualByComparingTo("3000.00");
        assertThat(summary.expense()).isEqualByComparingTo("820.00");
        assertThat(summary.balance()).isEqualByComparingTo("2180.00");
    }

    @Test
    void summarizeOfNothingIsZero() {
        Summary summary = SummaryService.summarize(List.of());

        assertThat(summary.balance()).isEqualByComparingTo("0");
    }

    @Test
    void expensesByCategoryAreGroupedAndSortedDescending() {
        Map<String, BigDecimal> result = SummaryService.expensesByCategory(data);

        assertThat(result.keySet()).containsExactly("Alquiler", "Comida");
        assertThat(result.get("Comida")).isEqualByComparingTo("220.00");
    }

    @Test
    void byMonthIsChronological() {
        Map<YearMonth, Summary> months = SummaryService.byMonth(data);

        assertThat(months.keySet()).containsExactly(YearMonth.of(2025, 1), YearMonth.of(2025, 2));
        assertThat(months.get(YearMonth.of(2025, 1)).balance()).isEqualByComparingTo("779.50");
        assertThat(months.get(YearMonth.of(2025, 2)).balance()).isEqualByComparingTo("1400.50");
    }

    @Test
    void signedAmountIsNegativeForExpenses() {
        assertThat(data.get(1).signedAmount()).isEqualByComparingTo("-600.00");
        assertThat(data.get(0).signedAmount()).isEqualByComparingTo("1500.00");
    }

    private static Transaction tx(String date, TransactionType type, String category, String amount) {
        return new Transaction(null, LocalDate.parse(date), type, category, "", new BigDecimal(amount));
    }
}
