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

/**
 * Tests for RestaurantProcessor.getRestaurantsByCuisine.
 *
 * Test data:
 *   Harlem (10027): Apple(Thai), Cedar(Thai), Basil(Pizza)
 *   Chelsea (10001): Dune(Thai), Elm(Italian)
 *   Restaurant "Fig" has zip "99999" (no matching neighborhood) → excluded
 *   Restaurant "Gus" has zip null → excluded
 */
class GetRestaurantsByCuisineTest {

    private final RestaurantProcessor processor = makeProcessor();

    @Test
    void returnsRestaurantsSortedByNeighborhoodThenName() {
        // Thai: Chelsea→[Dune], Harlem→[Apple, Cedar] (alphabetical within neighborhood)
        Map<String, List<RestaurantSummary>> result = processor.getRestaurantsByCuisine("Thai");

        List<String> neighborhoods = new ArrayList<>(result.keySet());
        assertEquals("Chelsea", neighborhoods.get(0));
        assertEquals("Harlem", neighborhoods.get(1));

        assertEquals(List.of("Dune"), restaurantNames(result.get("Chelsea")));
        assertEquals(List.of("Apple", "Cedar"), restaurantNames(result.get("Harlem")));
    }

    @Test
    void ignoresCaseAndSurroundingSpaces() {
        // " tHaI " should produce the same result as "Thai"
        Map<String, List<RestaurantSummary>> result = processor.getRestaurantsByCuisine(" tHaI ");
        assertEquals(2, result.size());
        assertTrue(result.containsKey("Harlem"));
        assertTrue(result.containsKey("Chelsea"));
    }

    @Test
    void excludesOtherCuisines() {
        // Only Pizza restaurants returned when querying "Pizza"
        Map<String, List<RestaurantSummary>> result = processor.getRestaurantsByCuisine("Pizza");
        assertEquals(1, result.size());
        assertEquals(List.of("Basil"), restaurantNames(result.get("Harlem")));
    }

    @Test
    void returnsEmptyMapForUnknownCuisine() {
        Map<String, List<RestaurantSummary>> result = processor.getRestaurantsByCuisine("Greek");
        assertTrue(result.isEmpty());
    }

    @Test
    void skipsRestaurantsWithNoMatchingNeighborhood() {
        // "Fig" has zip "99999" which is not in any ZipCode entry; must not appear in results
        Map<String, List<RestaurantSummary>> result = processor.getRestaurantsByCuisine("Thai");
        for (List<RestaurantSummary> restaurants : result.values()) {
            for (RestaurantSummary r : restaurants) {
                assertTrue(!r.restaurant.equals("Fig"),
                        "Fig should not appear: its zip has no matching neighborhood");
            }
        }
    }

    @Test
    void skipsRestaurantsWithNullZip() {
        // "Gus" has null zip; getRestaurantsInNeighborhood won't match it; must not appear
        Map<String, List<RestaurantSummary>> result = processor.getRestaurantsByCuisine("Thai");
        for (List<RestaurantSummary> restaurants : result.values()) {
            for (RestaurantSummary r : restaurants) {
                assertTrue(!r.restaurant.equals("Gus"),
                        "Gus should not appear: its zip is null");
            }
        }
    }

    @Test
    void neighborhoodsWithoutMatchingCuisineAreExcluded() {
        // Italian only exists in Chelsea; Harlem must not appear in the result
        Map<String, List<RestaurantSummary>> result = processor.getRestaurantsByCuisine("Italian");
        assertTrue(result.containsKey("Chelsea"));
        assertTrue(!result.containsKey("Harlem"));
    }

    @Test
    void rejectsBlankCuisine() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getRestaurantsByCuisine("   "));
    }

    @Test
    void rejectsNullCuisine() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getRestaurantsByCuisine(null));
    }

    // --- Helpers ---

    private static List<String> restaurantNames(List<RestaurantSummary> matches) {
        List<String> names = new ArrayList<>();
        for (RestaurantSummary r : matches) {
            names.add(r.restaurant);
        }
        return names;
    }

    private static RestaurantProcessor makeProcessor() {
        RatingReader ratingReader = mock(RatingReader.class);
        InspectionReader inspectionReader = mock(InspectionReader.class);
        ZipCodeReader zipCodeReader = mock(ZipCodeReader.class);

        when(ratingReader.readRatings()).thenReturn(List.of(
                new Rating("Apple", "10027", "Thai",    "4.5", "2"),
                new Rating("Cedar", "10027", "Thai",    "4.0", "2"),
                new Rating("Basil", "10027", "Pizza",   "3.5", "2"),
                new Rating("Dune",  "10001", "Thai",    "4.5", "3"),
                new Rating("Elm",   "10001", "Italian", "4.0", "1"),
                new Rating("Fig",   "99999", "Thai",    "4.0", "2"),  // unknown zip
                new Rating("Gus",   null,    "Thai",    "4.0", "2")   // null zip
        ));

        when(inspectionReader.readInspections()).thenReturn(List.of());

        when(zipCodeReader.readZipCodes()).thenReturn(List.of(
                new ZipCode("Manhattan", "Harlem",  "10027"),
                new ZipCode("Manhattan", "Chelsea", "10001")
        ));

        return new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);
    }
}
