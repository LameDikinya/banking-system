package bank.persistence;

import java.sql.Connection;
import java.sql.SQLException;

/** A unit of database work that runs inside one transaction. */
@FunctionalInterface
public interface SqlWork<T> {
    T run(Connection connection) throws SQLException;
}
