package ticket.booking.services;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.DeserializationFeature;
import ticket.booking.entities.Train;
import ticket.booking.entities.User;
import ticket.booking.util.UserServiceUtil;
import ticket.booking.entities.Ticket;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Optional;

public class UserBookingService
{
    private User user;

    private List<User> userList;

    // Use module-relative path (user.dir is the module root when running Gradle)
    private static final String USERS_PATH =  "D:\\IRCTC\\app\\src\\main\\java\\ticket\\booking\\localDb\\users.json";

    private ObjectMapper objectMapper = new  ObjectMapper();

    // configure mapper to read snake_case JSON (e.g. user_id) into camelCase POJOs and ignore extra fields
    {
        objectMapper.setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);
        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    public UserBookingService(User user) throws IOException
    {
        this.user = user;
        loadUsers();
    }
    public UserBookingService() throws IOException{
        loadUsers();
    }

    public List<User> loadUsers() throws IOException {
        File users = new File(USERS_PATH);
        File parent = users.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        if (!users.exists()) {
            // create empty users file
            objectMapper.writeValue(users, new java.util.ArrayList<User>());
            this.userList = new java.util.ArrayList<>();
            return this.userList;
        }

        userList = objectMapper.readValue(users, new TypeReference<List<User>>() {});
        // if we have a currently set user (e.g., after authenticate), update reference to the persisted instance
        if (this.user != null) {
            Optional<User> persisted = userList.stream()
                    .filter(u -> (this.user.getUserId() != null && this.user.getUserId().equals(u.getUserId())) || u.getName().equals(this.user.getName()))
                    .findFirst();
            persisted.ifPresent(u -> this.user = u);
        }
        return userList;
    }

    public Boolean loginUser() {
        Optional<User> foundUser = userList.stream().filter(user1 -> {
            return user1.getName().equals(user.getName()) && UserServiceUtil.checkPassword(user.getPassword(),user1.getPassword());
        }).findFirst();
        return foundUser.isPresent();
    }

    public Boolean signUp(User user1) {
        try {
            userList.add(user1);
            saveUserListToFile();
            return  Boolean.TRUE;
        }
        catch (IOException ex) {
            return Boolean.FALSE;
        }
    }

    // Add a ticket to the persisted user's tickets and save to users.json
    public Boolean addTicketToUser(Ticket ticket) {
        try {
            // reload users to ensure we operate on the latest data
            loadUsers();
            Optional<User> persistedOpt = userList.stream()
                    .filter(u -> (user != null && user.getUserId() != null && user.getUserId().equals(u.getUserId())) || (user != null && u.getName().equals(user.getName())))
                    .findFirst();

            if (!persistedOpt.isPresent()) {
                return Boolean.FALSE;
            }

            User persisted = persistedOpt.get();
            List<Ticket> tickets = persisted.getTicketsBooked();
            if (tickets == null) {
                tickets = new java.util.ArrayList<>();
            }
            tickets.add(ticket);
            persisted.setTicketsBooked(tickets);

            saveUserListToFile();
            // reload so service.user references the latest persisted object
            loadUsers();
            return Boolean.TRUE;
        } catch (IOException ex) {
            return Boolean.FALSE;
        }
    }

    // Authenticate by username and plaintext password; sets this.user to persisted user on success
    public Boolean authenticate(String username, String plainPassword) {
        if (username == null || plainPassword == null) return Boolean.FALSE;
        Optional<User> found = userList.stream().filter(u -> {
            if (!u.getName().equals(username)) return false;
            String storedHashed = u.getHashedPassword();
            if (storedHashed != null && !storedHashed.isEmpty()) {
                return UserServiceUtil.checkPassword(plainPassword, storedHashed);
            } else {
                return plainPassword.equals(u.getPassword());
            }
        }).findFirst();
        if (found.isPresent()) {
            this.user = found.get();
            return Boolean.TRUE;
        }
        return Boolean.FALSE;
    }

    // Expose the currently authenticated/persisted user (may be null if nobody logged in)
    public User getUser() {
        return this.user;
    }

    private void saveUserListToFile() throws  IOException{
        File usersFile = new File(USERS_PATH);
        objectMapper.writeValue(usersFile, userList);
    }

    public void fetchBooking() {
        try {
            // refresh users and get the latest persisted tickets for the logged-in user
            loadUsers();
        } catch (IOException ignore) {}
        if (user == null) {
            System.out.println("No user logged in");
            return;
        }
        // find the persisted user in case loadUsers changed references
        Optional<User> persistedOpt = userList.stream()
                .filter(u -> (user.getUserId() != null && user.getUserId().equals(u.getUserId())) || u.getName().equals(user.getName()))
                .findFirst();
        if (!persistedOpt.isPresent()) {
            System.out.println("No bookings found for user: " + user.getName());
            return;
        }
        User persisted = persistedOpt.get();
        if (persisted.getTicketsBooked() == null || persisted.getTicketsBooked().isEmpty()) {
            System.out.println("No bookings found for user: " + persisted.getName());
            return;
        }
        for (int i = 0; i < persisted.getTicketsBooked().size(); i++) {
            System.out.println(persisted.getTicketsBooked().get(i).getTicketInfo());
        }
    }

    public Boolean cancelBooking(String BookingId) {
        // find persisted user in list (by userId if present otherwise by name)
        try {
            Optional<User> persistedOpt = userList.stream()
                    .filter(u -> (user.getUserId() != null && user.getUserId().equals(u.getUserId())) || u.getName().equals(user.getName()))
                    .findFirst();

            if (!persistedOpt.isPresent()) {
                return Boolean.FALSE;
            }

            User persisted = persistedOpt.get();
            List<Ticket> tickets = persisted.getTicketsBooked();
            if (tickets == null || tickets.isEmpty()) {
                return Boolean.FALSE;
            }

            boolean removed = tickets.removeIf(t -> BookingId != null && BookingId.equals(t.getTicketId()));
            if (!removed) {
                return Boolean.FALSE;
            }

            // update persisted user's tickets and also this.user's tickets if available
            persisted.setTicketsBooked(tickets);
            try {
                this.user.setTicketsBooked(tickets);
            } catch (Exception ignore) {}

            saveUserListToFile();
            return Boolean.TRUE;
        } catch (IOException ex) {
            return Boolean.FALSE;
        }
    }

    public  List <Train> getTrains(String source , String destination) {
        try {
            TrainService trainService = new TrainService();
            return trainService.searchTrains(source,destination);
        } catch (Exception e) {
            return null;
        }
    }

    public List<List<Integer>> fetchSeats(Train train){
        return train.getSeats();
    }

    public Boolean bookTrainSeat(Train train, int seatRow, int seatCol){
        try{
            TrainService trainService = new TrainService();
            List<List<Integer>> seats = train.getSeats();
            if(seatRow >=0 && seatRow < seats.size() && seatCol >= 0 && seatCol < seats.get(seatRow).size()) {
                if(seats.get(seatRow).get(seatCol) == 0) {
                    seats.get(seatRow).set(seatCol,1);
                    train.setSeats(seats);
                    trainService.addTrain(train);
                    return true;
                }
                else{
                    return false;
                }
            } else {
                return false;
            }
        } catch (IOException e) {
            return Boolean.FALSE;
        }
    }
}
