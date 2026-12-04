import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class Database {

  private static final String SERVER_URL = "jdbc:mysql://localhost:3306/";

  private static final String DATABASE_URL = "jdbc:mysql://localhost:3306/bookstore";

  private static String getUsername() throws SQLException {
    String username = System.getenv("BOOKSTORE_DB_USER");

    if (username == null || username.isBlank()) {
      throw new SQLException(
          "BOOKSTORE_DB_USER is not set.");
    }

    return username;
  }

  private static String getPassword() throws SQLException {
    String password = System.getenv("BOOKSTORE_DB_PASSWORD");

    if (password == null) {
      throw new SQLException(
          "BOOKSTORE_DB_PASSWORD is not set.");
    }

    return password;
  }

  public static Connection connect() throws SQLException {
    return DriverManager.getConnection(
        DATABASE_URL,
        getUsername(),
        getPassword());
  }

  public static void initialize() throws SQLException {
    /*
     * Connect to the MySQL server without selecting a database.
     * The bookstore database might not exist yet.
     */
    try (
        Connection connection = DriverManager.getConnection(
            SERVER_URL,
            getUsername(),
            getPassword());
        Statement statement = connection.createStatement()) {
      statement.executeUpdate(
          "CREATE DATABASE IF NOT EXISTS bookstore");
    }

    /*
     * Now that the database exists, connect to it and create
     * the users table if needed.
     */
    String createUsersTable = "CREATE TABLE IF NOT EXISTS users (" +
        "id INT AUTO_INCREMENT PRIMARY KEY, " +
        "username VARCHAR(50) NOT NULL UNIQUE, " +
        "email VARCHAR(255) NOT NULL UNIQUE, " +
        "password_hash VARCHAR(255) NOT NULL, " +
        "role ENUM('CUSTOMER', 'MANAGER') " +
        "NOT NULL DEFAULT 'CUSTOMER'" +
        ")";

    try (
        Connection connection = connect();
        Statement statement = connection.createStatement()) {
      statement.executeUpdate(createUsersTable);
    }

    System.out.println("Database and users table are ready.");
  }
}