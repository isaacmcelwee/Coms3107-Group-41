import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import restaurant.common.NeighborhoodReport;
import restaurant.common.Inspection;
import restaurant.common.Rating;
import restaurant.common.ZipCode;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;

class GetNeighborhoodReportTest {
    private final RestaurantProcessor processor = makeProcessor();

    @Test
    void countsHarlemRestaurants() {

        NeighborhoodReport report = processor.getNeighborhoodReport(" hArLeM ");

        assertEquals(3, report.restaurantCount);
    }




    @Test
    void averagesReviewRatings() {
        NeighborhoodReport report = processor.getNeighborhoodReport("Harlem");


        assertEquals(4.0, report.averageRating);
    }

    @Test
    void averagesPrices() {

        NeighborhoodReport report = processor.getNeighborhoodReport("Harlem");


        assertEquals(7.0 / 3.0, report.averagePriceLevel, 0.0001);
    }

    @Test
    void averagesAvailableScores() {
        NeighborhoodReport report = processor.getNeighborhoodReport("Harlem");
        assertEquals(10.5, report.averageInspectionScore, 0.0001);
    }

    @Test
    void findsMostCommonCuisine() {

        NeighborhoodReport report = processor.getNeighborhoodReport("Harlem");
        assertEquals(List.of("Thai"), report.mostCommonCuisines);

    }

    @Test
    void keepsTiedCuisines() {
        NeighborhoodReport report = processor.getNeighborhoodReport("Chelsea");

        assertEquals(Set.of("Italian", "Mexican"), Set.copyOf(report.mostCommonCuisines));
    }

    @Test
    void countsZeroInspections() {
        NeighborhoodReport report = processor.getNeighborhoodReport("Chelsea");

        assertEquals(0, report.inspectionCount);
    }

    @Test
    void unknownAreaHasNoReport() {
        assertEquals(null, processor.getNeighborhoodReport("Atlantis"));

    }

    @Test
    void rejectsBlankArea() {
        boolean rejected = false;
        try {
            processor.getNeighborhoodReport(" ");


        } catch (IllegalArgumentException e) {
            rejected = true;
        }
        assertEquals(true, rejected);


    }






    

    private static RestaurantProcessor makeProcessor() {
        RatingReader ratings = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return List.of(
                        new Rating("Apple", "10027", "Pizza", "3.0", "2"),
                        new Rating("Basil", "10030", "Thai", "4.5", "3"),
                        new Rating("Cedar", "10027", "thai", "4.5", "2"),
                        new Rating("Dune", "10001", "Mexican", "5.0", "4"),
                        new Rating("Elm", "10001", "Italian", "4.0", "1"));
            }
        };

        InspectionReader inspections = new InspectionReader("testing.csv") {
            @Override
            public List<Inspection> readInspections() {
                return List.of(
                        new Inspection("Apple", "Manhattan", "Broadway", "10027",
                                "", "", "9", "A", "2026-01-01"),
                        new Inspection("Basil", "Manhattan", "Lenox", "10030",
                                "", "", "12", "A", "2026-01-01"));
            }
        };

        ZipCodeReader zipCodes = new ZipCodeReader("testing.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return List.of(
                        new ZipCode("Manhattan", "Harlem", "10027"),
                        new ZipCode("Manhattan", "Harlem", "10030"),
                        new ZipCode("Manhattan", "Chelsea", "10001"));
            }
        };

        return new RestaurantProcessor(ratings, inspections, zipCodes);
    }
}