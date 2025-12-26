package ticket.booking;

import ticket.booking.entities.Train;
import ticket.booking.entities.User;
import ticket.booking.entities.Ticket;
import ticket.booking.services.UserBookingService;
import ticket.booking.util.UserServiceUtil;

import java.io.IOException;
import java.util.*;

public class App {
    public static void main(String[] args) {
        System.out.println("Welcome to Train Ticket Booking System");
        Scanner scanner = new Scanner(System.in);
        int option =0;
        UserBookingService userBookingService;
        try{
            userBookingService = new UserBookingService();
        } catch (IOException e){
            System.out.println("Error initializing the booking service: " + e.getMessage());
            return;
        }

        Train trainSelectedForBooking = null;
        String lastSearchSource = null;
        String lastSearchDestination = null;
        while(option!=7) {
            System.out.println("Choose option");
            System.out.println("1. Sign up");
            System.out.println("2. Login");
            System.out.println("3. Fetch Bookings");
            System.out.println("4. Search Trains");
            System.out.println("5. Book a Seat");
            System.out.println("6. Cancel my Booking");
            System.out.println("7. Exit the App");
            option = scanner.nextInt();
            switch (option) {
                case 1:
                    System.out.println("Signing Up a new User");
                    System.out.println("Enter username:");
                    String username = scanner.next();
                    System.out.println("Enter password:");
                    String password = scanner.next();
                    User userToSignup = new User(username, password, UserServiceUtil.hashPassword(password), new ArrayList<>(), UUID.randomUUID().toString());
                    userBookingService.signUp(userToSignup);
                    break;
                case 2:
                    System.out.println("Logging In");
                    System.out.println("Enter username:");
                    String loginUsername = scanner.next();
                    System.out.println("Enter password:");
                    String loginPassword = scanner.next();
                    try {
                        boolean ok = userBookingService.authenticate(loginUsername, loginPassword);
                        if (!ok) {
                            System.out.println("Login failed: invalid credentials");
                        } else {
                            System.out.println("Login successful for " + userBookingService.getUser().getName());
                        }
                    } catch (Exception e) {
                        System.out.println("Login error: " + e.getMessage());
                    }
                    break;
                case 3:
                    if (userBookingService.getUser() == null) {
                        System.out.println("Please login first (option 2) to fetch your bookings.");
                        break;
                    }
                    System.out.println("Fetching Bookings");
                    userBookingService.fetchBooking();
                    break;
                case 4:
                    if (userBookingService.getUser() == null) {
                        System.out.println("Please login first (option 2) to search trains.");
                        break;
                    }
                    System.out.println("Enter source station:");
                    String source = scanner.next();
                    System.out.println("Enter destination station:");
                    String destination = scanner.next();
                    List<Train> trains = userBookingService.getTrains(source, destination);
                    if (trains == null || trains.isEmpty()) {
                        System.out.println("No trains found for the given route.");
                        break;
                    }
                    int index = 1;
                    for (Train T : trains) {
                        System.out.println(index + ". Train ID : " + T.getTrainId());
                        for (Map.Entry<String, String> entry : T.getStationTimes().entrySet()) {
                            System.out.println("station " + entry.getKey() + " time " + entry.getValue());
                        }
                        index++;
                    }
                    System.out.println("Select train by number:");
                    int trainChoice = scanner.nextInt();
                    if (trainChoice < 1 || trainChoice > trains.size()) {
                        System.out.println("Invalid selection.");
                        break;
                    }
                    trainSelectedForBooking = trains.get(trainChoice - 1);
                    // store last searched route to use when creating the ticket
                    lastSearchSource = source;
                    lastSearchDestination = destination;
                    break;
                case 5:
                    if (trainSelectedForBooking == null || trainSelectedForBooking.getTrainId() == null) {
                        System.out.println("No train selected. Please search and select a train first (option 4).");
                        break;
                    }
                    System.out.println("Booking a seat on selected train: " + trainSelectedForBooking.getTrainId());
                    List<List<Integer>> seats = userBookingService.fetchSeats(trainSelectedForBooking);
                    if (seats == null || seats.isEmpty()) {
                        System.out.println("No seats available or seat map not loaded.");
                        break;
                    }
                    for (List<Integer> row : seats) {
                        for (Integer seat : row) {
                            System.out.print(seat + " ");
                        }
                        System.out.println();
                    }
                    System.out.println("Select seat row:");
                    int seatRow = scanner.nextInt();
                    System.out.println("Select seat column:");
                    int seatCol = scanner.nextInt();
                    Boolean booked = userBookingService.bookTrainSeat(trainSelectedForBooking, seatRow, seatCol);
                    System.out.println(booked ? "Seat booked." : "Booking failed.");
                    if (booked) {
                        if (userBookingService.getUser() == null) {
                            System.out.println("No user logged in. Booking not persisted to DB.");
                        } else {
                            Ticket ticket = new Ticket();
                            ticket.setTicketId(UUID.randomUUID().toString());
                            ticket.setUserId(userBookingService.getUser().getUserId());
                            ticket.setSource(lastSearchSource != null ? lastSearchSource : "");
                            ticket.setDestination(lastSearchDestination != null ? lastSearchDestination : "");
                            ticket.setDateOfTravel(new Date().toString());
                            ticket.setTrain(trainSelectedForBooking);
                            // set train_info and ticket_info fields for JSON
                            try {
                                trainSelectedForBooking.setTrainInfo(trainSelectedForBooking.getTicketInfo());
                            } catch (Exception ignore) {}
                            try {
                                ticket.setTicketInfo(ticket.getTicketInfo());
                            } catch (Exception ignore) {}
                            boolean persisted = userBookingService.addTicketToUser(ticket);
                            System.out.println(persisted ? "Booking persisted to DB." : "Failed to persist booking.");
                        }
                    }
                    break;
                case 6:
                    // Cancel my Booking logic
                    break;
                case 7:
                    System.out.println("Exiting the App. Goodbye!");
                    break;
                default:
                    System.out.println("Invalid option. Please try again.");
            }
        }
    }
}