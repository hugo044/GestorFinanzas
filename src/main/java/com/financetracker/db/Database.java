package com.financetracker.db;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Conexión SQLite única y creación del esquema. Al ser una aplicación de escritorio de un solo
 * usuario basta una conexión compartida; con {@code :memory:} cada conexión sería una base distinta.
 */
public final class Database implements AutoCloseable {

    private static final String SCHEMA = """
            CREATE TABLE IF NOT EXISTS transactions (
                id           INTEGER PRIMARY KEY AUTOINCREMENT,
                date         TEXT    NOT NULL,
                type         TEXT    NOT NULL CHECK (type IN ('INCOME', 'EXPENSE')),
                category     TEXT    NOT NULL,
                description  TEXT    NOT NULL DEFAULT '',
                amount_cents INTEGER NOT NULL CHECK (amount_cents > 0)
            )""";

    private static final String INDEX = "CREATE INDEX IF NOT EXISTS idx_transactions_date ON transactions(date)";

    private final Connection connection;

    private Database(Connection connection) {
        this.connection = connection;
    }

    /** Base de datos en memoria: se pierde al cerrar. Útil para tests. */
    public static Database inMemory() {
        return open("jdbc:sqlite::memory:");
    }

    /** Base de datos en un fichero; crea la carpeta si no existe. */
    public static Database file(Path path) {
        try {
            Path parent = path.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
        } catch (IOException e) {
            throw new DataAccessException("No se puede crear la carpeta de datos", e);
        }
        return open("jdbc:sqlite:" + path.toAbsolutePath());
    }

    private static Database open(String url) {
        try {
            Connection connection = DriverManager.getConnection(url);
            try (Statement st = connection.createStatement()) {
                st.execute(SCHEMA);
                st.execute(INDEX);
            }
            return new Database(connection);
        } catch (SQLException e) {
            throw new DataAccessException("No se puede abrir la base de datos", e);
        }
    }

    public Connection connection() {
        return connection;
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException e) {
            throw new DataAccessException("Error al cerrar la base de datos", e);
        }
    }
}
