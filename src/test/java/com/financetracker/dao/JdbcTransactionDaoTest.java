package com.financetracker.dao;

import com.financetracker.db.Database;
import com.financetracker.model.Transaction;
import com.financetracker.model.TransactionType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JdbcTransactionDaoTest {

    private Database database;
    private JdbcTransactionDao dao;

    @BeforeEach
    void setUp() {
        database = Database.inMemory();
        dao = new JdbcTransactionDao(database);
    }

    @AfterEach
    void tearDown() {
        database.close();
    }

    @Test
    void insertAssignsIdAndKeepsExactAmount() {
        Transaction saved = dao.insert(tx("2025-03-10", TransactionType.EXPENSE, "Comida", "12.34"));

        assertThat(saved.id()).isNotNull();
        assertThat(dao.findAll()).singleElement().satisfies(t -> {
            assertThat(t.amount()).isEqualByComparingTo("12.34");
            assertThat(t.category()).isEqualTo("Comida");
            assertThat(t.type()).isEqualTo(TransactionType.EXPENSE);
        });
    }

    @Test
    void findAllOrdersMostRecentFirst() {
        dao.insert(tx("2025-01-01", TransactionType.INCOME, "Nómina", "1000"));
        dao.insert(tx("2025-03-01", TransactionType.EXPENSE, "Ocio", "20"));
        dao.insert(tx("2025-02-01", TransactionType.EXPENSE, "Comida", "30"));

        assertThat(dao.findAll()).extracting(Transaction::date)
                .containsExactly(LocalDate.parse("2025-03-01"), LocalDate.parse("2025-02-01"),
                        LocalDate.parse("2025-01-01"));
    }

    @Test
    void findBetweenIncludesBothLimits() {
        dao.insert(tx("2025-01-31", TransactionType.EXPENSE, "A", "1"));
        dao.insert(tx("2025-02-01", TransactionType.EXPENSE, "B", "1"));
        dao.insert(tx("2025-02-28", TransactionType.EXPENSE, "C", "1"));
        dao.insert(tx("2025-03-01", TransactionType.EXPENSE, "D", "1"));

        List<Transaction> february = dao.findBetween(LocalDate.parse("2025-02-01"), LocalDate.parse("2025-02-28"));

        assertThat(february).extracting(Transaction::category).containsExactlyInAnyOrder("B", "C");
    }

    @Test
    void deleteRemovesOnlyExistingRows() {
        Transaction saved = dao.insert(tx("2025-01-01", TransactionType.INCOME, "Nómina", "1000"));

        assertThat(dao.delete(saved.id())).isTrue();
        assertThat(dao.delete(saved.id())).isFalse();
        assertThat(dao.findAll()).isEmpty();
    }

    @Test
    void categoriesAreDistinctAndSorted() {
        dao.insert(tx("2025-01-01", TransactionType.EXPENSE, "Ocio", "5"));
        dao.insert(tx("2025-01-02", TransactionType.EXPENSE, "comida", "5"));
        dao.insert(tx("2025-01-03", TransactionType.EXPENSE, "Ocio", "5"));

        assertThat(dao.categories()).containsExactly("comida", "Ocio");
    }

    @Test
    void insertAllSavesEverything() {
        List<Transaction> saved = dao.insertAll(List.of(
                tx("2025-01-01", TransactionType.EXPENSE, "Ok", "1"),
                tx("2025-01-02", TransactionType.INCOME, "Ok2", "2")));

        assertThat(saved).hasSize(2).allSatisfy(t -> assertThat(t.id()).isNotNull());
        assertThat(dao.findAll()).hasSize(2);
    }

    @Test
    void insertAllRollsBackWhenOneRowFails() {
        // El segundo importe no cabe en un long de céntimos y hace fallar el lote a mitad.
        List<Transaction> batch = List.of(
                tx("2025-01-01", TransactionType.EXPENSE, "Ok", "1"),
                tx("2025-01-02", TransactionType.EXPENSE, "Enorme", "99999999999999999999"));

        assertThatThrownBy(() -> dao.insertAll(batch)).isInstanceOf(RuntimeException.class);

        assertThat(dao.findAll()).isEmpty();
    }

    @Test
    void invalidTransactionsAreRejectedByTheModel() {
        assertThatThrownBy(() -> tx("2025-01-01", TransactionType.EXPENSE, "X", "0"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> tx("2025-01-01", TransactionType.EXPENSE, " ", "5"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static Transaction tx(String date, TransactionType type, String category, String amount) {
        return new Transaction(null, LocalDate.parse(date), type, category, "", new BigDecimal(amount));
    }
}
