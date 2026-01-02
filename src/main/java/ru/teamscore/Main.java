package ru.teamscore;

import ru.teamscore.dao.FlightBoardDao;
import ru.teamscore.dao.PriceUpdateDao;
import ru.teamscore.db.DatabaseConnection;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

public class Main {
    private static final Scanner scanner = new Scanner(System.in);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final FlightBoardDao flightBoardDao = new FlightBoardDao();
    private static final PriceUpdateDao priceUpdateDao = new PriceUpdateDao();

    public static void main(String[] args) {
        boolean running = true;
        while (running) {
            printMenu();
            String choice = readLine("Выберите опцию: ");

            switch (choice) {
                case "1" -> showFlightBoard();
                case "2" -> updatePrices();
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
        System.out.println("│  2. Изменение цены билетов           │");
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
     * Обновляет цены билетов
     */
    private static void updatePrices() {
        System.out.println();
        System.out.println("╔═══════════════════════════════════════════════════╗");
        System.out.println("║               ИЗМЕНЕНИЕ ЦЕНЫ БИЛЕТОВ              ║");
        System.out.println("╚═══════════════════════════════════════════════════╝");

        String routeNo = readLine("Введите номер маршрута (например, PG0001): ");
        if (routeNo.isEmpty()) {
            System.out.println("Номер маршрута не может быть пустым");
            return;
        }

        System.out.println("\nКлассы обслуживания: Economy, Business, Comfort");
        String fareConditions = readLine("Введите класс обслуживания: ");
        if (fareConditions.isEmpty()) {
            System.out.println("Класс обслуживания не может быть пустым");
            return;
        }

        fareConditions = normalizeFareConditions(fareConditions);
        if (fareConditions == null) {
            System.out.println("Неверный класс обслуживания, используйте: Economy, Business или Comfort");
            return;
        }

        LocalDate bookDate = readDate("Введите дату бронирования (YYYY-MM-DD): ");
        if (bookDate == null) {
            return;
        }

        BigDecimal newPrice = readPrice("Введите новую стоимость: ");
        if (newPrice == null) {
            return;
        }

        System.out.println();
        System.out.println("┌────────────────────────────────────────┐");
        System.out.println("│         ПОДТВЕРЖДЕНИЕ ОПЕРАЦИИ         │");
        System.out.println("├────────────────────────────────────────┤");
        System.out.printf("│  Номер маршрута: %-21s │%n", routeNo);
        System.out.printf("│  Класс: %-30s │%n", fareConditions);
        System.out.printf("│  Дата бронирования: %-18s │%n", bookDate);
        System.out.printf("│  Новая цена: %-25.2f │%n", newPrice);
        System.out.println("└────────────────────────────────────────┘");

        String confirm = readLine("Выполнить обновление? (да/нет): ");
        if (!confirm.equalsIgnoreCase("да")
                && !confirm.equalsIgnoreCase("y")
                && !confirm.equalsIgnoreCase("yes")) {
            System.out.println("Операция отменена");
            return;
        }

        try {
            System.out.println("\nПроисходит обновление данных...");
            String[] result = priceUpdateDao.updateTicketPrices(routeNo, fareConditions, bookDate, newPrice);
            for (String line : result) {
                System.out.println(line);
            }
        } catch (SQLException e) {
            System.out.println("\nОшибка при обновлении данных: " + e.getMessage());
        }
    }

    /**
     * Нормализует класс обслуживания
     */
    private static String normalizeFareConditions(String input) {
        String normalized = input.trim().toLowerCase();
        return switch (normalized) {
            case "economy", "эконом" -> "Economy";
            case "business", "бизнес" -> "Business";
            case "comfort", "комфорт" -> "Comfort";
            default -> null;
        };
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
            System.out.println("Неверный формат даты. Используйте формат YYYY-MM-DD");
            return null;
        }
    }

    /**
     * Читает цену с консоли
     */
    private static BigDecimal readPrice(String prompt) {
        String input = readLine(prompt);
        try {
            BigDecimal price = new BigDecimal(input.replace(",", "."));
            if (price.compareTo(BigDecimal.ZERO) < 0) {
                System.out.println("Цена не может быть отрицательной");
                return null;
            }
            return price;
        } catch (NumberFormatException e) {
            System.out.println("Неверный формат цены");
            return null;
        }
    }
}