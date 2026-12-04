import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import org.mindrot.jbcrypt.BCrypt;

public class CreateTestUser {

  public static void main(String[] args) {
    String username = "ryan";
    String email = "ryan@example.com";
    String password = "password123";

    String passwordHash = BCrypt.hashpw(
        password,
        BCrypt.gensalt(12));

    String sql = "INSERT INTO users (username, email, password_hash, role) " +
        "VALUES (?, ?, ?, ?)";

    try (
        Connection connection = Database.connect();
        PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, username);
      statement.setString(2, email);
      statement.setString(3, passwordHash);
      statement.setString(4, "CUSTOMER");

      statement.executeUpdate();
      System.out.println("Test user created!");

    } catch (SQLException error) {
      System.err.println(
          "Could not create test user: " + error.getMessage());
    }
  }
}