package bank.persistence;

/**
 * The database schema (H2 SQL). The same statements are kept in db/schema.sql for reference.
 *
 * Mapping from the class diagram:
 *   Customer               -> customers
 *   Account (abstract)     -> accounts      (account_type says Savings, Investment or Cheque)
 *   ChequeAccount.employer -> cheque_accounts (one row per cheque account)
 *   Transaction            -> transactions  (many per account)
 *   User (login)           -> users
 */
public final class SchemaSql {
    private SchemaSql() { }

    public static final String[] STATEMENTS = {
        "CREATE TABLE IF NOT EXISTS customers ("
            + " customer_id VARCHAR(20) PRIMARY KEY,"
            + " first_name  VARCHAR(100) NOT NULL,"
            + " surname     VARCHAR(100) NOT NULL,"
            + " address     VARCHAR(255) NOT NULL)",

        "CREATE TABLE IF NOT EXISTS users ("
            + " username      VARCHAR_IGNORECASE(50) PRIMARY KEY,"
            + " password_salt VARBINARY(32) NOT NULL,"
            + " password_hash VARBINARY(64) NOT NULL,"
            + " role          VARCHAR(10) NOT NULL CHECK (role IN ('CUSTOMER','TELLER')),"
            + " customer_id   VARCHAR(20) REFERENCES customers(customer_id) ON DELETE CASCADE,"
            + " CHECK ((role = 'CUSTOMER' AND customer_id IS NOT NULL)"
            + "     OR (role = 'TELLER'   AND customer_id IS NULL)))",

        "CREATE TABLE IF NOT EXISTS accounts ("
            + " account_number VARCHAR(20) PRIMARY KEY,"
            + " account_type   VARCHAR(12) NOT NULL CHECK (account_type IN ('SAVINGS','INVESTMENT','CHEQUE')),"
            + " branch         VARCHAR(100) NOT NULL,"
            + " balance        DECIMAL(15,2) NOT NULL CHECK (balance >= 0),"
            + " customer_id    VARCHAR(20) NOT NULL REFERENCES customers(customer_id) ON DELETE CASCADE)",

        "CREATE TABLE IF NOT EXISTS cheque_accounts ("
            + " account_number   VARCHAR(20) PRIMARY KEY REFERENCES accounts(account_number) ON DELETE CASCADE,"
            + " employer_name    VARCHAR(150) NOT NULL,"
            + " employer_address VARCHAR(255) NOT NULL)",

        "CREATE TABLE IF NOT EXISTS transactions ("
            + " transaction_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,"
            + " account_number VARCHAR(20) NOT NULL REFERENCES accounts(account_number) ON DELETE CASCADE,"
            + " tx_time        TIMESTAMP NOT NULL,"
            + " tx_type        VARCHAR(12) NOT NULL CHECK (tx_type IN ('DEPOSIT','WITHDRAWAL','INTEREST')),"
            + " amount         DECIMAL(15,2) NOT NULL CHECK (amount > 0),"
            + " balance_after  DECIMAL(15,2) NOT NULL CHECK (balance_after >= 0),"
            + " note           VARCHAR(255))",

        "CREATE INDEX IF NOT EXISTS idx_accounts_customer ON accounts(customer_id)",
        "CREATE INDEX IF NOT EXISTS idx_transactions_account ON transactions(account_number)"
    };
}
