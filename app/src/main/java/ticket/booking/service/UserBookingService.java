package ticket.booking.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import ticket.booking.entities.Ticket;
import ticket.booking.entities.Train;
import ticket.booking.entities.User;
import ticket.booking.util.LocalDbUtil;
import ticket.booking.util.UserServiceUtil;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class UserBookingService{

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final File userFile;
    private List<User> userList;
    private User user;

    public UserBookingService() throws IOException {
        userFile = LocalDbUtil.resolveDbFile("users.json");
        loadUserListFromFile();
    }

    private void loadUserListFromFile() throws IOException {
        if (!userFile.exists()) {
            userList = new ArrayList<>();
            saveUserListToFile();
            return;
        }

        userList = objectMapper.readValue(userFile, new TypeReference<List<User>>() {});
        if (userList == null) {
            userList = new ArrayList<>();
        }
    }

    public Boolean loginUser(String username, String password){
        Optional<User> foundUser = userList.stream()
                .filter(existingUser -> existingUser.getName().equalsIgnoreCase(username)
                        && UserServiceUtil.checkPassword(password, existingUser.getHashedPassword()))
                .findFirst();

        if (foundUser.isPresent()) {
            user = foundUser.get();
            return Boolean.TRUE;
        }

        user = null;
        return Boolean.FALSE;
    }

    public Boolean isLoggedIn() {
        return user != null;
    }

    public Boolean signUp(String username, String password){
        if (username == null || username.trim().isEmpty() || password == null || password.trim().isEmpty()) {
            return Boolean.FALSE;
        }

        boolean userExists = userList.stream()
                .anyMatch(existingUser -> existingUser.getName().equalsIgnoreCase(username));
        if (userExists) {
            return Boolean.FALSE;
        }

        User userToSave = new User(
                username,
                null,
                UserServiceUtil.hashPassword(password),
                new ArrayList<Ticket>(),
                UUID.randomUUID().toString()
        );

        try{
            userList.add(userToSave);
            saveUserListToFile();
            return Boolean.TRUE;
        }catch (IOException ex){
            return Boolean.FALSE;
        }
    }

    private void saveUserListToFile() throws IOException {
        objectMapper.writeValue(userFile, userList);
    }

    public void fetchBookings(){
        if (user == null) {
            System.out.println("Please login first.");
            return;
        }
        user.printTickets();
    }

    public Boolean cancelBooking(String ticketId){
        if (user == null || ticketId == null || ticketId.trim().isEmpty()) {
            return Boolean.FALSE;
        }

        Optional<Ticket> ticketToCancel = user.getTicketsBooked().stream()
                .filter(ticket -> ticketId.equals(ticket.getTicketId()))
                .findFirst();
        if (!ticketToCancel.isPresent()) {
            return Boolean.FALSE;
        }

        releaseSeat(ticketToCancel.get());
        boolean removed = user.getTicketsBooked().removeIf(ticket -> ticketId.equals(ticket.getTicketId()));
        if (!removed) {
            return Boolean.FALSE;
        }

        try {
            saveUserListToFile();
            return Boolean.TRUE;
        } catch (IOException ex) {
            return Boolean.FALSE;
        }
    }

    public List<Train> getTrains(String source, String destination){
        try{
            TrainService trainService = new TrainService();
            return trainService.searchTrains(source, destination);
        }catch(IOException ex){
            return new ArrayList<>();
        }
    }

    public List<List<Integer>> fetchSeats(Train train){
            if (train == null || train.getSeats() == null) {
                return Collections.emptyList();
            }
            return train.getSeats();
    }

    public Boolean bookTrainSeat(Train train, int row, int seat, String source, String destination, String dateOfTravel) {
        if (user == null || train == null) {
            return Boolean.FALSE;
        }

        try{
            TrainService trainService = new TrainService();
            Optional<Train> trainFromDb = trainService.findTrainById(train.getTrainId());
            if (!trainFromDb.isPresent()) {
                return Boolean.FALSE;
            }

            Train latestTrain = trainFromDb.get();
            List<List<Integer>> seats = latestTrain.getSeats();
            if (seats == null) {
                return Boolean.FALSE;
            }

            if (row >= 0 && row < seats.size() && seat >= 0 && seat < seats.get(row).size()) {
                if (seats.get(row).get(seat) == 0) {
                    seats.get(row).set(seat, 1);
                    latestTrain.setSeats(seats);
                    trainService.updateTrain(latestTrain);

                    Ticket bookedTicket = new Ticket(
                            UUID.randomUUID().toString(),
                            user.getUserId(),
                            source,
                            destination,
                            dateOfTravel,
                            latestTrain,
                            row,
                            seat
                    );
                    user.getTicketsBooked().add(bookedTicket);
                    try {
                        saveUserListToFile();
                    } catch (IOException ex) {
                        user.getTicketsBooked().remove(bookedTicket);
                        seats.get(row).set(seat, 0);
                        latestTrain.setSeats(seats);
                        trainService.updateTrain(latestTrain);
                        return Boolean.FALSE;
                    }

                    train.setSeats(seats);
                    return true; // Booking successful
                } else {
                    return false; // Seat is already booked
                }
            } else {
                return false; // Invalid row or seat index
            }
        }catch (IOException ex){
            return Boolean.FALSE;
        }
    }

    private void releaseSeat(Ticket ticket) {
        if (ticket.getTrain() == null || ticket.getSeatRow() == null || ticket.getSeatColumn() == null) {
            return;
        }

        try {
            TrainService trainService = new TrainService();
            Optional<Train> trainToUpdate = trainService.findTrainById(ticket.getTrain().getTrainId());
            if (!trainToUpdate.isPresent()) {
                return;
            }

            Train persistedTrain = trainToUpdate.get();
            List<List<Integer>> seats = persistedTrain.getSeats();
            int seatRow = ticket.getSeatRow();
            int seatColumn = ticket.getSeatColumn();

            if (seats != null
                    && seatRow >= 0
                    && seatRow < seats.size()
                    && seatColumn >= 0
                    && seatColumn < seats.get(seatRow).size()) {
                seats.get(seatRow).set(seatColumn, 0);
                persistedTrain.setSeats(seats);
                trainService.updateTrain(persistedTrain);
            }
        } catch (IOException ex) {
            // Best effort rollback for the train seat; the booking removal still continues.
        }
    }
}
