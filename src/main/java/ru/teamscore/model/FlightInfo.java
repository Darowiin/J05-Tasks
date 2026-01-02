package ru.teamscore.model;

/**
 * Модель для представления информации о рейсе на табло
 */
public record FlightInfo(String scheduledTime, String airportCode, String airportName, String city,
                         String aircraftModel, String status) {
    /**
     * Форматирует информацию о рейсе в строку таблицы
     */
    public String toTableRow() {
        return String.format("| %-19s | %-3s | %-30s | %-20s | %-25s | %-15s |",
                scheduledTime != null ? scheduledTime : "N/A",
                airportCode != null ? airportCode : "N/A",
                truncate(airportName, 30),
                truncate(city, 20),
                truncate(aircraftModel, 25),
                status != null ? status : "N/A");
    }

    private String truncate(String s, int maxLength) {
        if (s == null) return "N/A";
        return s.length() <= maxLength ? s : s.substring(0, maxLength - 3) + "...";
    }
}