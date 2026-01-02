package ru.teamscore.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Класс для управления подключением к базе данных
 */
public class DatabaseConnection {
    private static final String URL = "jdbc:postgresql://localhost:5432/demo";
    private static final String USER = "flight_admin";
    private static final String PASSWORD = "1234";

    private static Connection connection;

    /**
     * Получает соединение с базой данных
     */
    public static Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            try {
                Class.forName("org.postgresql.Driver");
                connection = DriverManager.getConnection(URL, USER, PASSWORD);
            } catch (ClassNotFoundException e) {
                throw new SQLException("PostgreSQL JDBC драйвер не найден", e);
            }
        }
        return connection;
    }

    /**
     * Закрывает соединение с базой данных
     */
    public static void closeConnection() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException e) {
                System.err.println("Ошибка при закрытии соединения: " + e.getMessage());
            }
        }
    }
}