package bank.persistence;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Owns the JDBC connection and runs groups of statements as one all-or-nothing transaction. */
public class Database {
    private final String url;
    private Connection connection;

    public Database(String url) { this.url = url; }

    /** A throw-away database that lives only while the program runs (used by tests). */
    public static Database inMemory(String name) {
        return new Database("jdbc:h2:mem:" + name + ";DB_CLOSE_DELAY=-1");
    }

    /** A database stored in a file, e.g. "./data/bank" creates ./data/bank.mv.db. */
    public static Database file(String path) {
        return new Database("jdbc:h2:" + path);
    }

    public String getUrl() { return url; }

    public synchronized Connection connection() {
        try {
            if (connection == null || connection.isClosed()) {
                connection = DriverManager.getConnection(url, "sa", "");
            }
            return connection;
        } catch (SQLException e) {
            throw new PersistenceException("Could not connect to the database: " + e.getMessage(), e);
        }
    }

    /** Creates the tables if they do not exist yet. */
    public void initSchema() {
        try (Statement st = connection().createStatement()) {
            for (String sql : SchemaSql.STATEMENTS) {
                st.execute(sql);
            }
        } catch (SQLException e) {
            throw new PersistenceException("Could not create the database tables: " + e.getMessage(), e);
        }
    }

    /** Runs the work as one transaction: commit if it succeeds, roll everything back if it fails. */
    public <T> T inTransaction(SqlWork<T> work) {
        Connection c = connection();
        try {
            c.setAutoCommit(false);
            T result = work.run(c);
            c.commit();
            return result;
        } catch (SQLException e) {
            rollback(c);
            throw new PersistenceException("Database error: " + e.getMessage(), e);
        } catch (RuntimeException e) {
            rollback(c);
            throw e;
        } finally {
            try { c.setAutoCommit(true); } catch (SQLException ignored) { }
        }
    }

    private static void rollback(Connection c) {
        try { c.rollback(); } catch (SQLException ignored) { }
    }

    public synchronized void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException ignored) { }
    }
}
