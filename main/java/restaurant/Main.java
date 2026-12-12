package restaurant;

import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import restaurant.data.InspectionReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;
import restaurant.ui.UI;
import restaurant.data.RatingReader;

public class Main {
    public static void main(String[] args){
        Path dataDir = findDataDirectory();

        InspectionReader ir = new InspectionReader(dataDir.resolve("inspections.csv").toString());
        RatingReader rr = new RatingReader(dataDir.resolve("ratings.csv").toString());
        ZipCodeReader zcr = new ZipCodeReader(dataDir.resolve("nyc-zip-codes.csv").toString());

        RestaurantProcessor processor = new RestaurantProcessor(rr, ir, zcr);

        UI ui = new UI(processor);
        ui.start();
    }

    // Searches upward from the compiled classes for the folder holding the CSV files,
    // so the program runs no matter which folder it is started from.
    private static Path findDataDirectory() {
        try {
            Path dir = Paths.get(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            for (; dir != null; dir = dir.getParent()) {
                if (Files.exists(dir.resolve("ratings.csv"))) {
                    return dir;
                }
            }
        } catch (URISyntaxException e) {
            // fall back to the current directory below
        }
        return Paths.get("");
    }
}
