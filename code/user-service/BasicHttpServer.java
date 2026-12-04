import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import java.sql.DriverManager;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import org.mindrot.jbcrypt.BCrypt;

public class BasicHttpServer {

  public static void main(String[] args) throws IOException {

    try {
      Database.initialize();
    } catch (SQLException error) {
      System.err.println("Database initialization failed: " + error.getMessage());
      return;
    }

    HttpServer server = HttpServer.create(
        new InetSocketAddress(8080),
        0);

    server.createContext("/health", BasicHttpServer::handleHealth);
    server.createContext("/login", BasicHttpServer::handleLogin);

    server.start();

    System.out.println("Server running at http://localhost:8080");
  }

  private static void handleHealth(HttpExchange exchange) throws IOException {
    sendResponse(exchange, 200, "Server is healthy!");
  }

  private static void handleLogin(HttpExchange exchange) throws IOException {
    // Login information should be sent using a POST request.
    if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
      sendResponse(exchange, 405, "Please use POST for login.");
      return;
    }

    // Read the data the client sent in the request body.
    InputStream requestBody = exchange.getRequestBody();

    String credentials = new String(
        requestBody.readAllBytes(),
        StandardCharsets.UTF_8);

    requestBody.close();

    /*
     * Temporary format for this first test:
     *
     * username:password
     *
     * Example:
     * ryan:password123
     */
    String[] parts = credentials.split(":", 2);

    if (parts.length != 2) {
      sendResponse(exchange, 400, "Use the format username:password");
      return;
    }

    String username = parts[0];
    String password = parts[1];

    // Temporary test account. We will replace this with MySQL.
    String sql = "SELECT password_hash FROM users WHERE username = ?";

    try (
        Connection connection = Database.connect();
        PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, username);

      try (ResultSet result = statement.executeQuery()) {
        if (result.next()) {
          String storedHash = result.getString("password_hash");

          if (BCrypt.checkpw(password, storedHash)) {
            sendResponse(exchange, 200, "Login successful!");
            return;
          }
        }

        sendResponse(exchange, 401, "Invalid username or password.");
      }

    } catch (SQLException error) {
      System.err.println("Database error: " + error.getMessage());
      sendResponse(exchange, 500, "Database error.");
    }
  }

  private static void sendResponse(
      HttpExchange exchange,
      int statusCode,
      String response) throws IOException {

    byte[] responseBytes = response.getBytes(StandardCharsets.UTF_8);

    exchange.getResponseHeaders().set(
        "Content-Type",
        "text/plain; charset=UTF-8");

    exchange.sendResponseHeaders(statusCode, responseBytes.length);

    try (OutputStream output = exchange.getResponseBody()) {
      output.write(responseBytes);
    }
  }
}