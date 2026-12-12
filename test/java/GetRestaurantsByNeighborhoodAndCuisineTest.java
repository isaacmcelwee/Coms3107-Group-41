import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import restaurant.common.Rating;
import restaurant.common.RestaurantSummary;
import restaurant.common.ZipCode;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;

class GetRestaurantsByNeighborhoodAndCuisineTest {
    private final RestaurantProcessor processor = makeProcessor(List.of(
            new Rating("Fig", "10027", "Thai", "4.0", "2"),
            new Rating("Cedar", "10027", "thai", "4.5", "4"),
            new Rating("Basil", "10030", "Thai", "4.5", "3"),
            new Rating("Apple", "10027", "Pizza", "3.0", "2"),
            new Rating("Dune", "10001", "Mexican", "5.0", "4"),
            new Rating("Elm", "10001", "Italian", "4.0", "1")));

    @Test
    void returnsMatchingRestaurantsSortedByName() {
        List<RestaurantSummary> matches = processor.getRestaurantsByNeighborhoodAndCuisine("Harlem", "Thai");

        assertEquals(List.of("Basil", "Cedar", "Fig"), restaurantNames(matches));
    }

    @Test
    void ignoresCaseAndSurroundingSpaces() {
        List<RestaurantSummary> matches = processor.getRestaurantsByNeighborhoodAndCuisine(" hArLeM ", " tHAI ");

        assertEquals(List.of("Basil", "Cedar", "Fig"), restaurantNames(matches));
    }

    @Test
    void excludesOtherCuisines() {
        List<RestaurantSummary> matches = processor.getRestaurantsByNeighborhoodAndCuisine("Harlem", "Pizza");

        assertEquals(List.of("Apple"), restaurantNames(matches));
    }

    @Test
    void returnsEmptyWhenCuisineOnlyExistsElsewhere() {
        List<RestaurantSummary> matches = processor.getRestaurantsByNeighborhoodAndCuisine("Chelsea", "Thai");

        assertEquals(List.of(), restaurantNames(matches));
    }

    @Test
    void returnsEmptyForUnknownNeighborhood() {
        List<RestaurantSummary> matches = processor.getRestaurantsByNeighborhoodAndCuisine("Atlantis", "Thai");

        assertEquals(List.of(), restaurantNames(matches));
    }

    @Test
    void rejectsBlankCuisine() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getRestaurantsByNeighborhoodAndCuisine("Harlem", "   "));
    }

    @Test
    void rejectsNullCuisine() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getRestaurantsByNeighborhoodAndCuisine("Harlem", null));
    }

    @Test
    void rejectsBlankNeighborhood() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getRestaurantsByNeighborhoodAndCuisine("", "Thai"));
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
