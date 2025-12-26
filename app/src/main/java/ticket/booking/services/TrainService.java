package ticket.booking.services;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import ticket.booking.entities.Train;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class TrainService {
    private List<Train> trainList;
    private ObjectMapper objectMapper = new ObjectMapper();

    // configure mapper to read snake_case JSON keys and ignore unknown properties
    {
        objectMapper.setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);
        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }
    // point to localDb/trans.json and build absolute path from user.dir
    private static final String TRAIN_DB_PATH =   "D:\\IRCTC\\app\\src\\main\\java\\ticket\\booking\\localDb\\trains.json";

    public TrainService() throws IOException {
        File trains = new File(TRAIN_DB_PATH);
        trainList = objectMapper.readValue(trains, new TypeReference<List<Train>>() {});
    }

    public  List<Train>  searchTrains(String source, String destination){
        // Logic to search trains between source and destination
        return trainList.stream().filter(train -> validTrain(train, source, destination)).collect(Collectors.toList());
    }

    public void addTrain(Train train) throws IOException {
//        trainList.add(train);
        Optional<Train> existingTrain = trainList.stream().filter(t -> t.getTrainId().equals(train.getTrainId())).findFirst();
        if (existingTrain.isPresent()) {
            updateTrain(train);
        } else {
            trainList.add(train);
            saveTrainListToFile();
        }
    }

    public void updateTrain(Train train) throws IOException {
        OptionalInt indexOpt = IntStream.range(0, trainList.size())
                .filter(i -> trainList.get(i).getTrainId().equalsIgnoreCase(train.getTrainId()))
                .findFirst();
        if(indexOpt.isPresent()) {
            int index = indexOpt.getAsInt();
            trainList.set(index, train);
            saveTrainListToFile();
        }
        else {
            addTrain(train);
        }
    }

    private void saveTrainListToFile() throws IOException {
        try{
            File trainsFile = new File(TRAIN_DB_PATH);
            objectMapper.writeValue(trainsFile, trainList);
        }
        catch (IOException ex) {
            throw new IOException("Error saving train list to file", ex);
        }
    }

    private boolean validTrain(Train train, String source, String destination) {
        List<String> stations = train.getStations();
        return stations.indexOf(source) != -1 && stations.indexOf(destination) != -1
                && stations.indexOf(source) < stations.indexOf(destination);
    }

}
