package ru.teamscore.dao;

import ru.teamscore.db.DatabaseConnection;
import ru.teamscore.model.FlightInfo;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO-класс для работы с электронным табло аэропорта
 */
public class FlightBoardDao {

    /**
     * Получает табло вылетов из указанного аэропорта на заданную дату
     *
     * @param airportCode код аэропорта
     * @param date        дата для отображения рейсов
     * @return массив отформатированных строк с информацией о вылетах
     */
    public String[] getDepartureBoard(String airportCode, LocalDate date) throws SQLException {
        String sql = """
            SELECT
                t.scheduled_departure_local AS scheduled_time,
                t.arrival_airport AS airport_code,
                a.airport_name->>'ru' AS airport_name,
                a.city->>'ru' AS city,
                ap.model->>'ru' AS aircraft_model,
                t.status
            FROM timetable t
            JOIN airports_data a ON t.arrival_airport = a.airport_code
            JOIN airplanes_data ap ON t.airplane_code = ap.airplane_code
            WHERE t.departure_airport = ?
              AND DATE(t.scheduled_departure_local) = ?
            ORDER BY t.scheduled_departure_local
            """;

        return executeFlightQuery(sql, airportCode, date, "ТАБЛО ВЫЛЕТОВ", "В аэропорт");
    }

    /**
     * Получает табло прилетов в указанный аэропорт на заданную дату
     *
     * @param airportCode код аэропорта
     * @param date        дата для отображения рейсов
     * @return массив отформатированных строк с информацией о прилетах
     */
    public String[] getArrivalBoard(String airportCode, LocalDate date) throws SQLException {
        String sql = """
            SELECT
                t.scheduled_arrival_local AS scheduled_time,
                t.departure_airport AS airport_code,
                a.airport_name->>'ru' AS airport_name,
                a.city->>'ru' AS city,
                ap.model->>'ru' AS aircraft_model,
                t.status
            FROM timetable t
            JOIN airports_data a ON t.departure_airport = a.airport_code
            JOIN airplanes_data ap ON t.airplane_code = ap.airplane_code
            WHERE t.arrival_airport = ?
              AND DATE(t.scheduled_arrival_local) = ?
            ORDER BY t.scheduled_arrival_local
            """;

        return executeFlightQuery(sql, airportCode, date, "ТАБЛО ПРИЛЁТОВ", "Из аэропорта");
    }

    /**
     * Выполняет запрос и формирует отформатированный вывод
     */
    private String[] executeFlightQuery(String sql, String airportCode, LocalDate date,
                                        String boardTitle, String directionLabel) throws SQLException {
        List<String> result = new ArrayList<>();
        List<FlightInfo> flights = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, airportCode.toUpperCase());
            statement.setDate(2, Date.valueOf(date));

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    FlightInfo info = new FlightInfo(
                            rs.getString("scheduled_time"),
                            rs.getString("airport_code"),
                            rs.getString("airport_name"),
                            rs.getString("city"),
                            rs.getString("aircraft_model"),
                            rs.getString("status")
                    );
                    flights.add(info);
                }
            }
        }

        String separator = "+" + "-".repeat(21) + "+" + "-".repeat(5) + "+" + "-".repeat(32) +
                          "+" + "-".repeat(22) + "+" + "-".repeat(27) + "+" + "-".repeat(17) + "+";

        result.add("");
        result.add("═".repeat(131));
        result.add(String.format("  %s аэропорта %s на %s", boardTitle, airportCode.toUpperCase(), date));
        result.add("═".repeat(131));
        result.add(separator);
        result.add(String.format("| %-19s | %-3s | %-30s | %-20s | %-25s | %-15s |",
                "Время", "Код", directionLabel, "Город", "Самолёт", "Статус"));
        result.add(separator);

        if (flights.isEmpty()) {
            result.add(String.format("|%-129s|", "Рейсов не найдено"));
        } else {
            for (FlightInfo flight : flights) {
                result.add(flight.toTableRow());
            }
        }
        result.add(separator);
        result.add(String.format("Всего рейсов: %d", flights.size()));
        result.add("");

        return result.toArray(new String[0]);
    }
}