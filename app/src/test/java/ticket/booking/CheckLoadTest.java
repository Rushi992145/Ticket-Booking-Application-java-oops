package ticket.booking;

import org.junit.Test;
import ticket.booking.services.UserBookingService;
import ticket.booking.services.TrainService;

import static org.junit.Assert.*;

public class CheckLoadTest {
    @Test
    public void servicesLoad() throws Exception {
        UserBookingService u = new UserBookingService();
        assertNotNull(u.loadUsers());
        TrainService t = new TrainService();
        assertNotNull(t);
    }
}

