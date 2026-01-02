package ru.teamscore.dao;

import ru.teamscore.db.DatabaseConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * DAO-класс для изменения цен билетов
 */
public class PriceUpdateDao {

    /**
     * Обновляет стоимость билетов для указанного номера маршрута и класса обслуживания
     * за указанную дату бронирования и пересчитывает суммарную стоимость бронирований
     * @param routeNo        номер маршрута (route_no)
     * @param fareConditions класс обслуживания (Economy, Business, Comfort)
     * @param bookDate       дата бронирования
     * @param newPrice       новая стоимость
     * @return результат операции в виде отформатированных строк
     */
    public String[] updateTicketPrices(String routeNo, String fareConditions,
                                       LocalDate bookDate, BigDecimal newPrice) throws SQLException {
        List<String> result = new ArrayList<>();
        Connection connection = null;
        boolean isAutoCommit = true;

        try {
            connection = DatabaseConnection.getConnection();
            isAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);

            String findTicketsSql = """
                SELECT
                    s.ticket_no,
                    s.flight_id,
                    t.book_ref
                FROM segments s
                JOIN flights f ON s.flight_id = f.flight_id
                JOIN tickets t ON s.ticket_no = t.ticket_no
                JOIN bookings b ON t.book_ref = b.book_ref
                WHERE f.route_no = ?
                  AND s.fare_conditions = ?
                  AND b.book_date::date = ?
            """;

            List<String> ticketNos = new ArrayList<>();
            List<Integer> flightIds = new ArrayList<>();
            Set<String> affectedBookingRefs = new HashSet<>();

            try (PreparedStatement statement = connection.prepareStatement(findTicketsSql)) {
                statement.setString(1, routeNo);
                statement.setString(2, fareConditions);
                statement.setDate(3, Date.valueOf(bookDate));

                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        ticketNos.add(rs.getString("ticket_no"));
                        flightIds.add(rs.getInt("flight_id"));
                        affectedBookingRefs.add(rs.getString("book_ref"));
                    }
                }
            }

            if (ticketNos.isEmpty()) {
                connection.rollback();
                result.add("Билеты, соответствующие критериям, не найдены");
                return result.toArray(new String[0]);
            }

            String updateSegmentsSql = "UPDATE segments SET price = ? WHERE ticket_no = ? AND flight_id = ?";
            int ticketsUpdatedCount = 0;

            try (PreparedStatement updateStatement = connection.prepareStatement(updateSegmentsSql)) {
                for (int i = 0; i < ticketNos.size(); i++) {
                    updateStatement.setBigDecimal(1, newPrice);
                    updateStatement.setString(2, ticketNos.get(i));
                    updateStatement.setInt(3, flightIds.get(i));
                    updateStatement.addBatch();
                }

                int[] batchResults = updateStatement.executeBatch();
                for (int res : batchResults) {
                    ticketsUpdatedCount += res;
                }
            }

            result.add(String.format("Обновлено билетов (сегментов): %d", ticketsUpdatedCount));
            result.add(String.format("Затронуто бронирований: %d", affectedBookingRefs.size()));

            if (!affectedBookingRefs.isEmpty()) {
                int bookingsUpdated = updateBookingTotals(connection, affectedBookingRefs);
                result.add(String.format("Пересчитано сумм бронирований: %d", bookingsUpdated));
            }

            connection.commit();
            result.add("");
            result.add("Транзакция успешно выполнена!");
            result.add("");

        } catch (SQLException e) {
            if (connection != null) {
                try {
                    connection.rollback();
                    connection.setAutoCommit(isAutoCommit);
                    result.add("ОШИБКА: Транзакция отменена!");
                    result.add("Причина: " + e.getMessage());
                } catch (SQLException ex) {
                    result.add("Ошибка при откате транзакции: " + ex.getMessage());
                }
            }
            throw e;
        } finally {
            if (connection != null) {
                try {
                    connection.setAutoCommit(isAutoCommit);
                    connection.close();
                } catch (SQLException ignored) {}
            }
        }

        return result.toArray(new String[0]);
    }

    /**
     * Пересчитывает и обновляет total_amount для указанных бронирований
     */
    private int updateBookingTotals(Connection connection, Set<String> bookingRefs) throws SQLException {
        String updateSql = """
            UPDATE bookings b
            SET total_amount = (
                SELECT COALESCE(SUM(s.price), 0)
                FROM tickets t
                JOIN segments s ON t.ticket_no = s.ticket_no
                WHERE t.book_ref = b.book_ref
            )
            WHERE b.book_ref = ?
        """;

        int totalUpdated = 0;
        try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
            for (String bookRef : bookingRefs) {
                statement.setString(1, bookRef);
                statement.addBatch();
            }

            int[] results = statement.executeBatch();
            for (int res : results) {
                totalUpdated += (res >= 0 ? res : 1);
            }
        }
        return totalUpdated;
    }
}