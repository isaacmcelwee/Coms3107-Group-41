import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import restaurant.common.Inspection;
import restaurant.common.Rating;
import restaurant.common.ZipCode;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;

class GetNeighborhoodsAndCuisinesTest {
    private final RestaurantProcessor processor = makeProcessor();

    @Test
    void neighborhoodsAreSortedAndUnique() {
        assertEquals(List.of("Chelsea", "Harlem"), processor.getNeighborhoods());
    }

    @Test
    void cuisinesAreSortedAndIgnoreCase() {
        assertEquals(List.of("Italian", "Mexican", "Pizza", "Thai"), processor.getCuisines());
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
