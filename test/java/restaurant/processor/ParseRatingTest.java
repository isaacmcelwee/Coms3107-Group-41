package restaurant.processor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import restaurant.common.RestaurantSummary;

class ParseRatingTest {

    @Test
    void parsesDecimalRating() {
        assertEquals(4.5, RestaurantProcessor.parseRating(summaryWithRating("4.5")));
    }

    @Test
    void parsesWholeNumberRating() {
        assertEquals(5.0, RestaurantProcessor.parseRating(summaryWithRating("5")));
    }

    @Test
    void rejectsNotANumber() {
        assertThrows(IllegalStateException.class,
                () -> RestaurantProcessor.parseRating(summaryWithRating("N/A")));
    }

    @Test
    void rejectsBlankRating() {
        assertThrows(IllegalStateException.class,
                () -> RestaurantProcessor.parseRating(summaryWithRating("")));
    }

    private static RestaurantSummary summaryWithRating(String rating) {
        return new RestaurantSummary("Apple", "1 Main St", "10027", "Pizza", rating, "2", "A", "10");
    }
}
