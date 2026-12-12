import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import restaurant.common.Rating;
import restaurant.common.RestaurantSummary;
import restaurant.common.ZipCode;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;

class GetBestRestaurantsByCuisineTest {
    private final RestaurantProcessor processor = makeProcessor(List.of(
            new Rating("Apple", "10027", "Pizza", "3.0", "2"),
            new Rating("Basil", "10030", "Thai", "3.0", "3"),
            new Rating("Cedar", "10027", "thai", "4.5", "4"),
            new Rating("Fig", "10027", "Thai", "4.5", "2"),
            new Rating("Gus", "10030", "Thai", "4.0", "2"),
            new Rating("Gyro", "10030", "Greek", "3.5", "2"),
            new Rating("Halo", "10027", "Greek", "4.0", "2"),
            new Rating("Dune", "10001", "Mexican", "5.0", "4"),
            new Rating("Elm", "10001", "Italian", "4.0", "1")));

    @Test
    void groupsOneEntryPerCuisine() {
        Map<String, List<RestaurantSummary>> best = processor.getBestRestaurantsByCuisine("Harlem");

        assertEquals(List.of("Greek", "Pizza", "Thai"), List.copyOf(best.keySet()));
    }

    @Test
    void picksHighestRatedRestaurant() {
        Map<String, List<RestaurantSummary>> best = processor.getBestRestaurantsByCuisine("Harlem");

        assertEquals(List.of("Apple"), restaurantNames(best.get("Pizza")));
    }

    @Test
    void replacesEarlierLowerRatedRestaurant() {
        Map<String, List<RestaurantSummary>> best = processor.getBestRestaurantsByCuisine("Harlem");

        assertEquals(List.of("Halo"), restaurantNames(best.get("Greek")));
    }

    @Test
    void showsEveryRestaurantTiedForHighestRating() {
        Map<String, List<RestaurantSummary>> best = processor.getBestRestaurantsByCuisine("Harlem");

        assertEquals(List.of("Cedar", "Fig"), restaurantNames(best.get("Thai")));
    }

    @Test
    void mergesCuisinesDifferingOnlyByCase() {
        Map<String, List<RestaurantSummary>> best = processor.getBestRestaurantsByCuisine("Harlem");

        assertEquals(3, best.size());
        assertEquals(List.of("Cedar", "Fig"), restaurantNames(best.get("THAI")));
    }

    @Test
    void ignoresCaseAndSurroundingSpaces() {
        Map<String, List<RestaurantSummary>> best = processor.getBestRestaurantsByCuisine(" hArLeM ");

        assertEquals(List.of("Apple"), restaurantNames(best.get("pizza")));
    }

    @Test
    void oneBestPerCuisineInChelsea() {
        Map<String, List<RestaurantSummary>> best = processor.getBestRestaurantsByCuisine("Chelsea");

        assertEquals(List.of("Italian", "Mexican"), List.copyOf(best.keySet()));
        assertEquals(List.of("Dune"), restaurantNames(best.get("Mexican")));
    }

    @Test
    void returnsEmptyForUnknownNeighborhood() {
        Map<String, List<RestaurantSummary>> best = processor.getBestRestaurantsByCuisine("Atlantis");

        assertTrue(best.isEmpty());
    }

    @Test
    void rejectsBlankNeighborhood() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getBestRestaurantsByCuisine("  "));
    }

    private static List<String> restaurantNames(List<RestaurantSummary> matches) {
        List<String> names = new ArrayList<>();
        for (RestaurantSummary restaurant : matches) {
            names.add(restaurant.restaurant);
        }
        return names;
    }

    private static RestaurantProcessor makeProcessor(List<Rating> ratings) {
        RatingReader ratingReader = mock(RatingReader.class);
        InspectionReader inspectionReader = mock(InspectionReader.class);
        ZipCodeReader zipCodeReader = mock(ZipCodeReader.class);

        when(ratingReader.readRatings()).thenReturn(ratings);
        when(inspectionReader.readInspections()).thenReturn(List.of());
        when(zipCodeReader.readZipCodes()).thenReturn(List.of(
                new ZipCode("Manhattan", "Harlem", "10027"),
                new ZipCode("Manhattan", "Harlem", "10030"),
                new ZipCode("Manhattan", "Chelsea", "10001")));

        return new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);
    }
}
