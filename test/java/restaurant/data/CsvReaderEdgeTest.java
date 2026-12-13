package restaurant.data;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CsvReaderEdgeTest {
    @TempDir
    Path directory;

    @Test
    void readersRejectEachMissingRequiredColumnAndSkipEachTruncatedColumn() throws IOException {
        checkColumns(List.of("DBA", "BORO", "STREET", "ZIPCODE", "VIOLATION DESCRIPTION",
                        "CRITICAL FLAG", "SCORE", "GRADE", "GRADE DATE"),
                path -> new InspectionReader(path.toString()).readInspections());
        checkColumns(List.of("DBA", "ZIPCODE", "CUISINE DESCRIPTION", "RATING", "PRICE LEVEL"),
                path -> new RatingReader(path.toString()).readRatings());
        checkColumns(List.of("Borough", "Neighborhood", "ZipCode"),
                path -> new ZipCodeReader(path.toString()).readZipCodes());
        checkColumns(List.of("restaurant", "cuisine", "rating"),
                path -> new ReviewReader(path.toString()).readReviews());
    }

    private void checkColumns(List<String> columns, Function<Path, List<?>> read) throws IOException {
        Path csv = directory.resolve("data.csv");
        for (String column : columns) {
            List<String> incompleteHeader = new ArrayList<>(columns);
            incompleteHeader.remove(column);
            Files.writeString(csv, String.join(",", incompleteHeader) + "\n");
            assertThrows(IllegalStateException.class, () -> read.apply(csv), "Missing header: " + column);

            List<String> reordered = new ArrayList<>(columns);
            reordered.remove(column);
            reordered.add(column);
            String complete = String.join(",", Collections.nCopies(columns.size(), "value"));
            String truncated = String.join(",", Collections.nCopies(columns.size() - 1, "value"));
            Files.writeString(csv, String.join(",", reordered) + "\n" + complete + "\n" + truncated + "\n");
            assertEquals(1, read.apply(csv).size(), "Truncated column: " + column);
        }
    }

    @Test
    void reviewReaderIgnoresUnrecognizedColumns() throws IOException {
        Path csv = directory.resolve("reviews.csv");
        Files.writeString(csv, "extra,restaurant,cuisine,rating\nignored,Alpha,Pizza,5\n");
        assertEquals("Alpha", new ReviewReader(csv.toString()).readReviews().get(0).restaurant);
    }

    @Test
    void parserPreservesAnUnterminatedQuotedField() {
        assertArrayEquals(new String[] {"\"unterminated"}, CsvLineParser.split("\"unterminated"));
    }
}
