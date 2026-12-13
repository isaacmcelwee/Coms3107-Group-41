package restaurant.processor;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import restaurant.common.Review;
import restaurant.common.Rating;
import restaurant.common.ZipCode;
import restaurant.data.ReviewReader;

class RatingAnalyzerTest {
    @TempDir
    Path directory;

    @Test
    void readerHandlesReorderedColumnsAndMalformedRows() throws Exception {
        Path csv = directory.resolve("reviews.csv");
        Files.writeString(csv, " rating , cuisine , restaurant \n4.5, Pizza , Zeta \ninvalid,row\n3,Pizza,Alpha\ninvalid\n");
        List<Review> reviews = new ReviewReader(csv.toString()).readReviews();
        assertEquals(List.of(new Review("Zeta", "Pizza", "4.5"), new Review("Alpha", "Pizza", "3")), reviews);
        assertEquals("restaurant: Zeta, cuisine: Pizza, rating: 4.5", reviews.get(0).toString());

        Files.writeString(csv, "restaurant,cuisine,rating\nAlpha,Pizza,5\nMissing,Pizza\n");
        assertEquals(List.of(new Review("Alpha", "Pizza", "5")), new ReviewReader(csv.toString()).readReviews());
        Files.writeString(csv, "restaurant,cuisine\nName,Pizza\n");
        assertThrows(IllegalStateException.class, () -> new ReviewReader(csv.toString()).readReviews());
        assertThrows(IllegalStateException.class, () -> new ReviewReader(directory.resolve("missing").toString()).readReviews());
        assertThrows(IllegalArgumentException.class, () -> new ReviewReader(" ").readReviews());
        assertThrows(IllegalArgumentException.class, () -> new ReviewReader(null).readReviews());
    }

    @Test
    void reviewsCompareByAllFieldsAndHandleNulls() {
        Review original = new Review("A", "Pizza", "4");
        assertEquals(original, new Review("A", "Pizza", "4"));
        assertEquals(original.hashCode(), new Review("A", "Pizza", "4").hashCode());
        assertNotEquals(original, null);
        assertNotEquals(original, "A");
        assertNotEquals(original, new Review(null, "Pizza", "4"));
        assertNotEquals(original, new Review("A", null, "4"));
        assertNotEquals(original, new Review("A", "Pizza", null));
        assertNotEquals(original, new Review("B", "Pizza", "4"));
        assertNotEquals(original, new Review("A", "Thai", "4"));
        assertNotEquals(original, new Review("A", "Pizza", "3"));
        assertEquals(0, new Review().hashCode());
        assertEquals("Village, Manhattan (10001)", new ZipCode("Manhattan", "Village", "10001").toString());
        assertEquals("restaurant: A | zip: 10001 | cuisine: Pizza | rating: 5 | price level:2",
                new Rating("A", "10001", "Pizza", "5", "2").toString());
    }

    @Test
    void analyzerLoadsDeduplicatesSortsAndIgnoresInvalidRatings() throws Exception {
        Path first = directory.resolve("one.csv");
        Path second = directory.resolve("two.csv");
        Files.writeString(first, "restaurant,cuisine,rating\nZeta,Pizza,4\nAlpha,Pizza,5\n");
        Files.writeString(second, "restaurant,cuisine,rating\nAlpha,Pizza,5\nBeta,Pizza,5\nBad,Pizza,oops\nZero,Pizza,0\n");
        RatingAnalyzer single = new RatingAnalyzer(first.toString());
        RatingAnalyzer multiple = new RatingAnalyzer(new String[] {first.toString(), second.toString()});
        assertEquals(4.5, single.averageRating("Pizza"));
        assertEquals(14.0 / 3, multiple.averageRating("Pizza"), 0.00001);
        assertEquals(0, multiple.averageRating(null));
        assertEquals(0, multiple.averageRating(" "));
        assertEquals(0, multiple.averageRating("Missing"));
        assertEquals(List.of("Alpha", "Bad", "Beta", "Zero", "Zeta"),
                multiple.getRestaurantsByCuisine("Pizza").stream().map(r -> r.restaurant).toList());
        String output = capture("", () -> {
            multiple.printRestaurantsByCuisine("Missing");
            multiple.printRestaurantsByCuisine("Pizza");
            multiple.topRated("Missing");
            multiple.topRated("Pizza");
        });
        assertTrue(output.contains("No restaurants found for cuisine: Missing"));
        assertTrue(output.contains("No Missing restaurants found."));
        assertTrue(output.contains("Top-rated Pizza restaurant(s):"));
        assertTrue(output.indexOf("Alpha: 5", output.indexOf("Top-rated")) < output.indexOf("Beta: 5", output.indexOf("Top-rated")));
    }

    @Test
    void analyzerHandlesNullAndBlankReviewFields() {
        RatingAnalyzer analyzer = new RatingAnalyzer();
        assertEquals(0, analyzer.averageRating("Pizza"));
        analyzer.reviews = new LinkedHashSet<>();
        assertEquals(0, analyzer.averageRating("Pizza"));
        analyzer.reviews.add(null);
        analyzer.reviews.add(new Review("A", null, "5"));
        analyzer.reviews.add(new Review("B", "Pizza", null));
        analyzer.reviews.add(new Review("C", "Pizza", " "));
        assertEquals(0, analyzer.averageRating("Pizza"));
    }

    @Test
    void topRatedSkipsUnusableRatingsAndOtherCuisines() {
        RatingAnalyzer analyzer = new RatingAnalyzer();
        analyzer.reviews = new LinkedHashSet<>(List.of(
                new Review("Other", "Thai", "5"),
                new Review("NoCuisine", null, "4"),
                new Review("NoRating", "Pizza", null),
                new Review("Blank", "Pizza", " "),
                new Review("Valid", "Pizza", "4")));
        assertEquals(3, analyzer.getRestaurantsByCuisine("Pizza").size());
        String output = capture("", () -> analyzer.topRated("Pizza"));
        assertTrue(output.contains("Valid: 4"));
        assertFalse(output.contains("NoRating"));
    }

    @Test
    void topRatedSortsTiesByName() {
        RatingAnalyzer analyzer = new RatingAnalyzer();
        analyzer.reviews = new LinkedHashSet<>(List.of(
                new Review("Zeta", "Pizza", "5"), new Review("Alpha", "Pizza", "5")));
        String output = capture("", () -> analyzer.topRated("Pizza"));
        assertTrue(output.indexOf("Alpha: 5") < output.indexOf("Zeta: 5"));
    }

    @Test
    void commandLineReportsMatchesAndMissingCuisines() throws Exception {
        Path csv = directory.resolve("reviews.csv");
        Files.writeString(csv, "restaurant,cuisine,rating\nAlpha,Pizza,5\n");
        assertTrue(capture("", () -> RatingAnalyzer.main(new String[0])).contains("please provide"));
        String output = capture("Pizza Missing quit\n", () -> RatingAnalyzer.main(new String[] {csv.toString()}));
        assertTrue(output.contains("Alpha: 5"));
        assertTrue(output.contains("Avg rating: 5.0"));
        assertTrue(output.contains("No restaurants found for cuisine: Missing"));
        assertTrue(output.contains("Good bye"));
    }

    private static String capture(String input, Runnable action) {
        InputStream oldIn = System.in;
        PrintStream oldOut = System.out;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try {
            System.setIn(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));
            System.setOut(new PrintStream(bytes, true, StandardCharsets.UTF_8));
            action.run();
            return bytes.toString(StandardCharsets.UTF_8);
        } finally {
            System.setIn(oldIn);
            System.setOut(oldOut);
        }
    }
}
