package ticket.booking;

import ticket.booking.entities.Train;
import ticket.booking.service.UserBookingService;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class App {

    private static final String RECENT_UPDATE_NOTE = "Recently updated on August 21, 2026";

    public static void main(String[] args) {
        System.out.println("Running Train Booking System");
        System.out.println(RECENT_UPDATE_NOTE);
        Scanner scanner = new Scanner(System.in);
        int option = 0;
        Train trainSelectedForBooking = null;
        String selectedSource = null;
        String selectedDestination = null;
        UserBookingService userBookingService;
        try {
            userBookingService = new UserBookingService();
        } catch (IOException ex) {
            ex.printStackTrace();
            scanner.close();
            return;
        }

        while (option != 7) {
            printMenu();
            option = readInt(scanner);

            switch (option) {
                case 1:
                    System.out.println("Enter the username to signup");
                    String nameToSignUp = scanner.next().trim();
                    System.out.println("Enter the password to signup");
                    String passwordToSignUp = scanner.next().trim();
                    if (userBookingService.signUp(nameToSignUp, passwordToSignUp).equals(Boolean.TRUE)) {
                        System.out.println("Signup successful.");
                    } else {
                        System.out.println("Signup failed. Username may already exist.");
                    }
                    break;
                case 2:
                    System.out.println("Enter the username to Login");
                    String nameToLogin = scanner.next().trim();
                    System.out.println("Enter the password to login");
                    String passwordToLogin = scanner.next().trim();
                    if (userBookingService.loginUser(nameToLogin, passwordToLogin).equals(Boolean.TRUE)) {
                        System.out.println("Login successful.");
                    } else {
                        System.out.println("Invalid username or password.");
                    }
                    break;
                case 3:
                    if (!userBookingService.isLoggedIn()) {
                        System.out.println("Please login first.");
                        break;
                    }
                    System.out.println("Fetching your bookings");
                    userBookingService.fetchBookings();
                    break;
                case 4:
                    System.out.println("Type your source station");
                    String source = scanner.next().trim();
                    System.out.println("Type your destination station");
                    String dest = scanner.next().trim();
                    List<Train> trains = userBookingService.getTrains(source, dest);
                    if (trains.isEmpty()) {
                        System.out.println("No trains found for this route.");
                        trainSelectedForBooking = null;
                        selectedSource = null;
                        selectedDestination = null;
                        break;
                    }

                    printTrainOptions(trains);
                    System.out.println("Select a train by typing 1,2,3...");
                    int selectedTrainOption = readInt(scanner);
                    if (selectedTrainOption < 1 || selectedTrainOption > trains.size()) {
                        System.out.println("Invalid train selection.");
                        break;
                    }

                    trainSelectedForBooking = trains.get(selectedTrainOption - 1);
                    selectedSource = source;
                    selectedDestination = dest;
                    System.out.println("Train selected: " + trainSelectedForBooking.getTrainInfo());
                    break;
                case 5:
                    if (!userBookingService.isLoggedIn()) {
                        System.out.println("Please login first.");
                        break;
                    }
                    if (trainSelectedForBooking == null || selectedSource == null || selectedDestination == null) {
                        System.out.println("Please search and select a train first.");
                        break;
                    }

                    System.out.println("Select a seat out of these seats");
                    List<List<Integer>> seats = userBookingService.fetchSeats(trainSelectedForBooking);
                    if (seats.isEmpty()) {
                        System.out.println("No seats are available for this train right now.");
                        break;
                    }

                    printSeats(seats);
                    System.out.println("Select the seat by typing the row and column");
                    System.out.println("Enter the row");
                    int row = readInt(scanner);
                    System.out.println("Enter the column");
                    int col = readInt(scanner);
                    System.out.println("Enter the travel date (YYYY-MM-DD)");
                    String dateOfTravel = scanner.next().trim();
                    System.out.println("Booking your seat....");
                    Boolean booked = userBookingService.bookTrainSeat(
                            trainSelectedForBooking,
                            row,
                            col,
                            selectedSource,
                            selectedDestination,
                            dateOfTravel
                    );
                    if(booked.equals(Boolean.TRUE)){
                        System.out.println("Booked! Enjoy your journey");
                    }else{
                        System.out.println("Can't book this seat");
                    }
                    break;
                case 6:
                    if (!userBookingService.isLoggedIn()) {
                        System.out.println("Please login first.");
                        break;
                    }
                    System.out.println("Enter the ticket id to cancel");
                    String ticketId = scanner.next().trim();
                    if (userBookingService.cancelBooking(ticketId).equals(Boolean.TRUE)) {
                        System.out.println("Booking cancelled successfully.");
                    } else {
                        System.out.println("No booking found for the given ticket id.");
                    }
                    break;
                case 7:
                    System.out.println("Exiting the App");
                    break;
                default:
                    System.out.println("Please choose a valid option.");
                    break;
            }
        }

        scanner.close();
    }

    private static void printMenu() {
        System.out.println("Choose option");
        System.out.println("1. Sign up");
        System.out.println("2. Login");
        System.out.println("3. Fetch Bookings");
        System.out.println("4. Search Trains");
        System.out.println("5. Book a Seat");
        System.out.println("6. Cancel my Booking");
        System.out.println("7. Exit the App");
    }

    private static int readInt(Scanner scanner) {
        while (!scanner.hasNextInt()) {
            System.out.println("Please enter a valid number.");
            scanner.next();
        }
        return scanner.nextInt();
    }

    private static void printTrainOptions(List<Train> trains) {
        for (int index = 0; index < trains.size(); index++) {
            Train train = trains.get(index);
            System.out.println((index + 1) + ". " + train.getTrainInfo());
            if (train.getStationTimes() == null) {
                continue;
            }
            for (Map.Entry<String, String> entry : train.getStationTimes().entrySet()) {
                System.out.println("station " + entry.getKey() + " time: " + entry.getValue());
            }
        }
    }

    private static void printSeats(List<List<Integer>> seats) {
        for (int rowIndex = 0; rowIndex < seats.size(); rowIndex++) {
            System.out.print("Row " + rowIndex + ": ");
            for (Integer value : seats.get(rowIndex)) {
                System.out.print(value + " ");
            }
            System.out.println();
        }
    }
}
