package ru.teamscore;

import ru.teamscore.dao.FlightBoardDao;
import ru.teamscore.db.DatabaseConnection;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

public class Main {
    private static final Scanner scanner = new Scanner(System.in);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final FlightBoardDao flightBoardDao = new FlightBoardDao();

    public static void main(String[] args) {
        boolean running = true;
        while (running) {
            printMenu();
            String choice = readLine("Выберите опцию: ");

            switch (choice) {
                case "1" -> showFlightBoard();
                case "0" -> {
                    running = false;
                    System.out.println("\nДо свидания!");
                }
                default -> System.out.println("\nНеверный выбор, попробуйте снова");
            }
        }

        DatabaseConnection.closeConnection();
        scanner.close();
    }

    /**
     * Выводит главное меню
     */
    private static void printMenu() {
        System.out.println();
        System.out.println("┌──────────────────────────────────────┐");
        System.out.println("│            ГЛАВНОЕ МЕНЮ              │");
        System.out.println("├──────────────────────────────────────┤");
        System.out.println("│  1. Электронное табло аэропорта      │");
        System.out.println("│  0. Выход                            │");
        System.out.println("└──────────────────────────────────────┘");
    }

    /**
     * Отображает электронное табло аэропорта
     */
    private static void showFlightBoard() {
        System.out.println();
        System.out.println("╔═══════════════════════════════════════════════════╗");
        System.out.println("║            ЭЛЕКТРОННОЕ ТАБЛО АЭРОПОРТА            ║");
        System.out.println("╚═══════════════════════════════════════════════════╝");

        String airportCode = readLine("Введите код аэропорта (например, VKO, DME, SVO): ");
        if (airportCode.length() != 3) {
            System.out.println("Код аэропорта должен состоять из 3 символов");
            return;
        }

        LocalDate date = readDate("Введите дату (YYYY-MM-DD): ");
        if (date == null) {
            return;
        }

        try {
            System.out.println("\nЗагрузка табло вылетов...");
            String[] departures = flightBoardDao.getDepartureBoard(airportCode, date);
            for (String line : departures) {
                System.out.println(line);
            }

            System.out.println("\nЗагрузка табло прилётов...");
            String[] arrivals = flightBoardDao.getArrivalBoard(airportCode, date);
            for (String line : arrivals) {
                System.out.println(line);
            }

        } catch (SQLException e) {
            System.out.println("\nОшибка при получении данных: " + e.getMessage());
        }
    }

    /**
     * Читает строку с консоли
     */
    private static String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    /**
     * Читает дату с консоли
     */
    private static LocalDate readDate(String prompt) {
        String input = readLine(prompt);
        try {
            return LocalDate.parse(input, DATE_FORMAT);
        } catch (DateTimeParseException e) {
            System.out.println("Неверный формат даты. Используйте формат YYYY-MM-DD.");
            return null;
        }
    }
}