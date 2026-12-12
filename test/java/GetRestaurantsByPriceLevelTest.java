import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import restaurant.common.RestaurantSummary;
import restaurant.common.Inspection;
import restaurant.common.Rating;
import restaurant.common.ZipCode;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;

class GetRestaurantsByPriceLevelTest {
    private final RestaurantProcessor processor = makeProcessor();

    @Test
    void includesExactPrice() {
        List<RestaurantSummary> matches = processor.getRestaurantsByPriceLevel(" hArLeM ", 2);


        assertEquals(List.of("Apple"), restaurantNames(matches));
    }

    @Test
    void sortsHighToLow() {
        List<RestaurantSummary> matches = processor.getRestaurantsByPriceLevel("Harlem", 4);

        assertEquals(List.of("Cedar", "Basil", "Apple"), restaurantNames(matches));
    }

    @Test
    void acceptsMinimum() {


        List<RestaurantSummary> matches = processor.getRestaurantsByPriceLevel("Chelsea", 1);
        assertEquals(List.of("Elm"), restaurantNames(matches));
    }

    @Test
    void acceptsMaximum() {


        List<RestaurantSummary> matches = processor.getRestaurantsByPriceLevel("Chelsea", 4);
        assertEquals(List.of("Dune", "Elm"), restaurantNames(matches));
    }

    @Test
    void noAffordableMatches() {



        List<RestaurantSummary> matches = processor.getRestaurantsByPriceLevel("Harlem", 1);
        assertEquals(List.of(), restaurantNames(matches));
    }

    @Test
    void noMatchesInUnknownArea() {



        List<RestaurantSummary> matches = processor.getRestaurantsByPriceLevel("Atlantis", 4);
        assertEquals(List.of(), restaurantNames(matches));
    }






    @Test
    void rejectsZero() {
        boolean rejected = false;
        try {
            processor.getRestaurantsByPriceLevel("Harlem", 0);
        } catch (IllegalArgumentException e) {
            rejected = true;
        }
        assertEquals(true, rejected);
    }

    @Test

    void rejectsFive() {
        boolean rejected = false;
        try {
            processor.getRestaurantsByPriceLevel("Harlem", 5);
        } catch (IllegalArgumentException e) {
            rejected = true;
        }
        assertEquals(true, rejected);
    }

    @Test
    void rejectsNullArea() {
        
        boolean rejected = false;
        try {
            processor.getRestaurantsByPriceLevel(null, 2);
        } catch (IllegalArgumentException e) {
            rejected = true;


        }
        assertEquals(true, rejected);
    }

    private static List<String> restaurantNames(List<RestaurantSummary> matches) {
        List<String> names = new ArrayList<>();
        for (RestaurantSummary restaurant : matches) {
            names.add(restaurant.restaurant);
        }
        return names;
    }







    private static RestaurantProcessor makeProcessor() {
        RatingReader ratings = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return List.of(
                        new Rating("Apple", "10027", "Pizza", "3.0", "2"),
                        new Rating("Basil", "10030", "Thai", "4.5", "3"),
                        new Rating("Cedar", "10027", "thai", "4.5", "4"),
                        new Rating("Dune", "10001", "Mexican", "5.0", "4"),
                        new Rating("Elm", "10001", "Italian", "4.0", "1"));
            }
        };

        InspectionReader inspections = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return List.of();
            }
        };

        ZipCodeReader zipCodes = new ZipCodeReader("unused.csv") {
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
