package ticket.booking;

import ticket.booking.services.UserBookingService;
import ticket.booking.services.TrainService;

public class CheckLoad {
    public static void main(String[] args) {
        try {
            UserBookingService uSvc = new UserBookingService();
            int users = (uSvc == null || uSvc.loadUsers() == null) ? 0 : uSvc.loadUsers().size();
            System.out.println("Users loaded: " + users);
        } catch (Exception e) {
            System.out.println("UserBookingService init failed: " + e.getMessage());
            e.printStackTrace(System.out);
        }

        try {
            TrainService tSvc = new TrainService();
            System.out.println("Trains loaded: " + (tSvc == null ? 0 : tSvc.searchTrains("bangalore","delhi").size()));
        } catch (Exception e) {
            System.out.println("TrainService init failed: " + e.getMessage());
            e.printStackTrace(System.out);
        }
    }
}

