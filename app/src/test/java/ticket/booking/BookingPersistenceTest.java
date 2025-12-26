package ticket.booking;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ticket.booking.entities.Ticket;
import ticket.booking.services.UserBookingService;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.List;

import static org.junit.Assert.*;

public class BookingPersistenceTest {
    private static final String USERS_PATH = "D:\\IRCTC\\app\\src\\main\\java\\ticket\\booking\\localDb\\users.json";
    private File backup;

    @Before
    public void backupFile() throws IOException {
        File users = new File(USERS_PATH);
        backup = new File(users.getAbsolutePath() + ".bak");
        Files.copy(users.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    @After
    public void restoreFile() throws IOException {
        File users = new File(USERS_PATH);
        Files.copy(backup.toPath(), users.toPath(), StandardCopyOption.REPLACE_EXISTING);
        backup.delete();
    }

    @Test
    public void testAddTicketPersists() throws IOException {
        UserBookingService svc = new UserBookingService();
        boolean ok = svc.authenticate("Rushikesh", "abc123");
        assertTrue("authenticate should succeed", ok);

        Ticket t = new Ticket();
        t.setTicketId("test-ticket-1");
        t.setUserId(svc.getUser().getUserId());
        t.setSource("Bangalore");
        t.setDestination("Delhi");
        t.setDateOfTravel("2025-12-20T10:00:00Z");
        t.setTrain(svc.getTrains("Bangalore","Delhi").get(0));

        boolean persisted = svc.addTicketToUser(t);
        assertTrue("ticket should be persisted", persisted);

        // reload file and verify ticket exists for that user
        UserBookingService svc2 = new UserBookingService();
        svc2.authenticate("Rushikesh", "abc123");
        boolean found = svc2.getUser().getTicketsBooked().stream().anyMatch(x -> "test-ticket-1".equals(x.getTicketId()));
        assertTrue("persisted ticket should be found in reloaded user", found);
    }
}

