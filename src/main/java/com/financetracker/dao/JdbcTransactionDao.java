package com.financetracker.dao;

import com.financetracker.db.DataAccessException;
import com.financetracker.db.Database;
import com.financetracker.model.Transaction;
import com.financetracker.model.TransactionType;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Implementación JDBC. El importe se guarda en céntimos (entero) para evitar errores de redondeo. */
public class JdbcTransactionDao implements TransactionDao {

    private static final String COLUMNS = "id, date, type, category, description, amount_cents";

    private final Connection connection;

    public JdbcTransactionDao(Database database) {
        this.connection = database.connection();
    }

    @Override
    public Transaction insert(Transaction t) {
        String sql = "INSERT INTO transactions (date, type, category, description, amount_cents) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, t.date().toString());
            ps.setString(2, t.type().name());
            ps.setString(3, t.category());
            ps.setString(4, t.description());
            ps.setLong(5, t.amount().movePointRight(2).longValueExact());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return t.withId(keys.getLong(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException("No se pudo guardar el movimiento", e);
        }
    }

    @Override
    public List<Transaction> insertAll(List<Transaction> transactions) {
        List<Transaction> saved = new ArrayList<>();
        try {
            connection.setAutoCommit(false);
            try {
                for (Transaction t : transactions) {
                    saved.add(insert(t));
                }
                connection.commit();
            } catch (RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
            return saved;
        } catch (SQLException e) {
            throw new DataAccessException("No se pudieron guardar los movimientos", e);
        }
    }

    @Override
    public boolean delete(long id) {
        try (PreparedStatement ps = connection.prepareStatement("DELETE FROM transactions WHERE id = ?")) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("No se pudo borrar el movimiento", e);
        }
    }

    @Override
    public List<Transaction> findAll() {
        return query("SELECT " + COLUMNS + " FROM transactions ORDER BY date DESC, id DESC");
    }

    @Override
    public List<Transaction> findBetween(LocalDate from, LocalDate to) {
        return query("SELECT " + COLUMNS + " FROM transactions WHERE date BETWEEN ? AND ? ORDER BY date DESC, id DESC",
                from.toString(), to.toString());
    }

    @Override
    public List<String> categories() {
        List<String> result = new ArrayList<>();
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery("SELECT DISTINCT category FROM transactions ORDER BY category COLLATE NOCASE")) {
            while (rs.next()) {
                result.add(rs.getString(1));
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("No se pudieron leer las categorías", e);
        }
    }

    private List<Transaction> query(String sql, String... params) {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setString(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Transaction> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(map(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new DataAccessException("No se pudieron leer los movimientos", e);
        }
    }

    private Transaction map(ResultSet rs) throws SQLException {
        return new Transaction(
                rs.getLong("id"),
                LocalDate.parse(rs.getString("date")),
                TransactionType.valueOf(rs.getString("type")),
                rs.getString("category"),
                rs.getString("description"),
                BigDecimal.valueOf(rs.getLong("amount_cents"), 2));
    }
}
