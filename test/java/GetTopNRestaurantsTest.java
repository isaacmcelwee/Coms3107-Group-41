import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import restaurant.common.Inspection;
import restaurant.common.Rating;
import restaurant.common.RestaurantSummary;
import restaurant.common.ZipCode;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;

/**
 * Tests for RestaurantProcessor.getTopNRestaurants.
 *
 * Test data (all in Harlem zip 10027):
 *   Apple  - rating 4.5, grade A
 *   Basil  - rating 4.0, grade B
 *   Cedar  - rating 3.0, grade C
 *   Dune   - rating 2.0, grade A
 *   Elm    - rating "bad" (unparseable), grade A
 *   Fig    - rating 4.0, grade Z
 *   Gus    - rating 4.0, no inspection → grade N/A
 *   Halo   - rating 4.0, grade P (unexpected, hits gradeValue default)
 */
class GetTopNRestaurantsTest {

    private final RestaurantProcessor processor = makeProcessor();

    // --- Happy-path tests ---

    @Test
    void returnsRestaurantsMeetingCriteria() {
        // minRating=3.5, minGrade=B → Apple(A,4.5) and Basil(B,4.0) qualify
        List<RestaurantSummary> matches = processor.getTopNRestaurants("Harlem", 3.5, "B", 10);
        assertTrue(restaurantNames(matches).contains("Apple"));
        assertTrue(restaurantNames(matches).contains("Basil"));
        assertEquals(2, matches.size());
    }

    @Test
    void ignoresCaseAndSurroundingSpaces() {
        // " hArLeM " and lowercase grade "b" should work identically to "Harlem" and "B"
        List<RestaurantSummary> matches = processor.getTopNRestaurants(" hArLeM ", 3.5, "b", 10);
        assertEquals(2, matches.size());
        assertTrue(restaurantNames(matches).contains("Apple"));
        assertTrue(restaurantNames(matches).contains("Basil"));
    }

    @Test
    void respectsRatingThreshold() {
        // minRating=4.5 → only Apple(4.5) qualifies; Basil(4.0) and Cedar(3.0) are below
        List<RestaurantSummary> matches = processor.getTopNRestaurants("Harlem", 4.5, "C", 10);
        assertEquals(List.of("Apple"), restaurantNames(matches));
    }

    @Test
    void respectsGradeThreshold() {
        // minGrade=A → only A-graded restaurants qualify (Apple and Dune)
        List<RestaurantSummary> matches = processor.getTopNRestaurants("Harlem", 0.0, "A", 10);
        List<String> names = restaurantNames(matches);
        assertTrue(names.contains("Apple"));
        assertTrue(names.contains("Dune"));
        assertFalse(names.contains("Basil")); // grade B
        assertFalse(names.contains("Cedar")); // grade C
    }

    @Test
    void gradeAIncludesOnlyARestaurants() {
        // minGrade=A, minRating=0 → Basil(B) must not appear
        List<RestaurantSummary> matches = processor.getTopNRestaurants("Harlem", 0.0, "A", 10);
        assertFalse(restaurantNames(matches).contains("Basil"));
    }

    @Test
    void gradeBIncludesAAndBRestaurants() {
        // minGrade=B, minRating=0 → Apple(A) and Basil(B) qualify; Cedar(C) does not
        List<RestaurantSummary> matches = processor.getTopNRestaurants("Harlem", 0.0, "B", 10);
        List<String> names = restaurantNames(matches);
        assertTrue(names.contains("Apple"));
        assertTrue(names.contains("Basil"));
        assertFalse(names.contains("Cedar"));
    }

    @Test
    void gradeCIncludesABAndCRestaurants() {
        // minGrade=C, minRating=0 → Apple(A), Basil(B), Cedar(C) all qualify
        List<RestaurantSummary> matches = processor.getTopNRestaurants("Harlem", 0.0, "C", 10);
        List<String> names = restaurantNames(matches);
        assertTrue(names.contains("Apple"));
        assertTrue(names.contains("Basil"));
        assertTrue(names.contains("Cedar"));
    }

    @Test
    void ignoresGradeZ() {
        // Fig has grade Z and must be excluded regardless of rating
        List<RestaurantSummary> matches = processor.getTopNRestaurants("Harlem", 0.0, "C", 10);
        assertFalse(restaurantNames(matches).contains("Fig"));
    }

    @Test
    void ignoresGradeNA() {
        // Gus has no inspection so grade becomes "N/A"; must be excluded
        List<RestaurantSummary> matches = processor.getTopNRestaurants("Harlem", 0.0, "C", 10);
        assertFalse(restaurantNames(matches).contains("Gus"));
    }

    @Test
    void ignoresUnparseableRating() {
        // Elm has rating "bad"; the NumberFormatException must be caught and Elm skipped
        List<RestaurantSummary> matches = processor.getTopNRestaurants("Harlem", 0.0, "C", 10);
        assertFalse(restaurantNames(matches).contains("Elm"));
    }

    @Test
    void ignoresUnexpectedGrade() {
        // Halo has grade "P", which hits gradeValue's default case (returns 0); must be excluded
        List<RestaurantSummary> matches = processor.getTopNRestaurants("Harlem", 0.0, "C", 10);
        assertFalse(restaurantNames(matches).contains("Halo"));
    }

    @Test
    void limitsToN() {
        // n=1: only the first qualifying restaurant is returned; loop must break after adding it
        List<RestaurantSummary> matches = processor.getTopNRestaurants("Harlem", 0.0, "C", 1);
        assertEquals(1, matches.size());
    }

    @Test
    void returnsEmptyWhenNoCriteriaMet() {
        // minRating=5.0, minGrade=A → no restaurant has rating 5.0 and grade A
        List<RestaurantSummary> matches = processor.getTopNRestaurants("Harlem", 5.0, "A", 10);
        assertTrue(matches.isEmpty());
    }

    @Test
    void returnsEmptyForUnknownNeighborhood() {
        List<RestaurantSummary> matches = processor.getTopNRestaurants("Atlantis", 0.0, "C", 10);
        assertTrue(matches.isEmpty());
    }

    // --- Validation tests ---

    @Test
    void rejectsNegativeRating() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopNRestaurants("Harlem", -0.1, "A", 10));
    }

    @Test
    void rejectsRatingAboveFive() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopNRestaurants("Harlem", 5.1, "A", 10));
    }

    @Test
    void rejectsNaNRating() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopNRestaurants("Harlem", Double.NaN, "A", 10));
    }

    @Test
    void rejectsNullGrade() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopNRestaurants("Harlem", 3.0, null, 10));
    }

    @Test
    void rejectsInvalidGrade() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopNRestaurants("Harlem", 3.0, "D", 10));
    }

    @Test
    void rejectsNonPositiveN() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopNRestaurants("Harlem", 3.0, "A", 0));
    }

    @Test
    void rejectsNegativeN() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopNRestaurants("Harlem", 3.0, "A", -1));
    }

    @Test
    void rejectsBlankNeighborhood() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopNRestaurants("   ", 3.0, "A", 10));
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
                new Rating("Apple", "10027", "Thai", "4.5", "2"),
                new Rating("Basil", "10027", "Thai", "4.0", "2"),
                new Rating("Cedar", "10027", "Thai", "3.0", "2"),
                new Rating("Dune",  "10027", "Thai", "2.0", "2"),
                new Rating("Elm",   "10027", "Thai", "bad", "2"),  // unparseable rating
                new Rating("Fig",   "10027", "Thai", "4.0", "2"),  // grade Z
                new Rating("Gus",   "10027", "Thai", "4.0", "2"),  // no inspection → N/A
                new Rating("Halo",  "10027", "Thai", "4.0", "2")   // grade P (unexpected)
        ));

        when(inspectionReader.readInspections()).thenReturn(List.of(
                new Inspection("Apple", "Manhattan", "1 Main St", "10027", "v", "f", "10", "A", "2024-01-01"),
                new Inspection("Basil", "Manhattan", "2 Main St", "10027", "v", "f", "15", "B", "2024-01-01"),
                new Inspection("Cedar", "Manhattan", "3 Main St", "10027", "v", "f", "20", "C", "2024-01-01"),
                new Inspection("Dune",  "Manhattan", "4 Main St", "10027", "v", "f", "12", "A", "2024-01-01"),
                new Inspection("Elm",   "Manhattan", "5 Main St", "10027", "v", "f", "11", "A", "2024-01-01"),
                new Inspection("Fig",   "Manhattan", "6 Main St", "10027", "v", "f", "14", "Z", "2024-01-01"),
                // Gus intentionally has no inspection entry → grade becomes N/A
                new Inspection("Halo",  "Manhattan", "8 Main St", "10027", "v", "f", "16", "P", "2024-01-01")
        ));

        when(zipCodeReader.readZipCodes()).thenReturn(List.of(
                new ZipCode("Manhattan", "Harlem", "10027")
        ));

        return new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);
    }
}
