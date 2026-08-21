package ticket.booking.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import ticket.booking.entities.Train;
import ticket.booking.util.LocalDbUtil;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.IntStream;

public class TrainService {

    private final List<Train> trainList;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final File trainDbFile;

    public TrainService() throws IOException {
        trainDbFile = LocalDbUtil.resolveDbFile("trains.json");
        if (!trainDbFile.exists()) {
            trainList = new ArrayList<>();
            saveTrainListToFile();
            return;
        }

        List<Train> trains = objectMapper.readValue(trainDbFile, new TypeReference<List<Train>>() {});
        trainList = trains == null ? new ArrayList<Train>() : trains;
    }

    public List<Train> searchTrains(String source, String destination) {
        String normalizedSource = normalizeStation(source);
        String normalizedDestination = normalizeStation(destination);
        if (normalizedSource.isEmpty() || normalizedDestination.isEmpty()) {
            return new ArrayList<>();
        }

        Map<String, Train> matchingTrains = new LinkedHashMap<>();
        for (Train train : trainList) {
            if (validTrain(train, normalizedSource, normalizedDestination)) {
                String key = train.getTrainId() == null
                        ? Integer.toString(matchingTrains.size())
                        : train.getTrainId().toLowerCase(Locale.ROOT);
                matchingTrains.putIfAbsent(key, train);
            }
        }

        return new ArrayList<>(matchingTrains.values());
    }

    public Optional<Train> findTrainById(String trainId) {
        if (trainId == null) {
            return Optional.empty();
        }

        return trainList.stream()
                .filter(train -> trainId.equalsIgnoreCase(train.getTrainId()))
                .findFirst();
    }

    public void addTrain(Train newTrain) throws IOException {
        // Check if a train with the same trainId already exists
        Optional<Train> existingTrain = findTrainById(newTrain.getTrainId());

        if (existingTrain.isPresent()) {
            // If a train with the same trainId exists, update it instead of adding a new one
            updateTrain(newTrain);
        } else {
            // Otherwise, add the new train to the list
            trainList.add(newTrain);
            saveTrainListToFile();
        }
    }

    public void updateTrain(Train updatedTrain) throws IOException {
        // Find the index of the train with the same trainId
        OptionalInt index = IntStream.range(0, trainList.size())
                .filter(i -> trainList.get(i).getTrainId() != null
                        && trainList.get(i).getTrainId().equalsIgnoreCase(updatedTrain.getTrainId()))
                .findFirst();

        if (index.isPresent()) {
            // If found, replace the existing train with the updated one
            trainList.set(index.getAsInt(), updatedTrain);
            saveTrainListToFile();
        } else {
            // If not found, treat it as adding a new train
            addTrain(updatedTrain);
        }
    }

    private void saveTrainListToFile() throws IOException {
        objectMapper.writeValue(trainDbFile, trainList);
    }

    private boolean validTrain(Train train, String source, String destination) {
        List<String> stationOrder = train.getStations();
        if (stationOrder == null || stationOrder.isEmpty()) {
            return false;
        }

        int sourceIndex = stationOrder.indexOf(source);
        int destinationIndex = stationOrder.indexOf(destination);

        return sourceIndex != -1 && destinationIndex != -1 && sourceIndex < destinationIndex;
    }

    private String normalizeStation(String station) {
        if (station == null) {
            return "";
        }
        return station.trim().toLowerCase(Locale.ROOT);
    }
}
