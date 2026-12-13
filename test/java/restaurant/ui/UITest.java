package restaurant.ui;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;
import java.util.function.Consumer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import restaurant.common.Inspection;
import restaurant.common.NeighborhoodReport;
import restaurant.common.RestaurantSummary;
import restaurant.processor.RestaurantProcessor;

class UITest {
    private final RestaurantProcessor processor = mock(RestaurantProcessor.class);
    private final UI ui = new UI(processor);
    private final RestaurantSummary summary = new RestaurantSummary("Alpha", "Main", "10001", "Pizza", "4.5", "2", "A", "10");
    private final Inspection inspection = new Inspection("Alpha", "Manhattan", "Main", "10001", "None", "N", "10", "A", "today");
    private final ByteArrayOutputStream output = new ByteArrayOutputStream();
    private InputStream originalIn;
    private PrintStream originalOut;

    @BeforeEach
    void captureOutput() {
        originalIn = System.in;
        originalOut = System.out;
        System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));
    }

    @AfterEach
    void restoreStreams() {
        System.setIn(originalIn);
        System.setOut(originalOut);
    }

    private void run(Consumer<Scanner> action, String input) {
        action.accept(new Scanner(input));
    }

    private String output() {
        return output.toString(StandardCharsets.UTF_8);
    }

    @Test
    void restaurantLookupsHandleInputAndResults() {
        when(processor.getInspectionForRestaurant("Alpha")).thenReturn(Optional.of(inspection));
        when(processor.getRestaurantInfo("Alpha")).thenReturn(Optional.of(summary));
        when(processor.getRestaurantsInNeighborhood("Village")).thenReturn(List.of(summary));
        when(processor.getRestaurantsInNeighborhood("Null")).thenReturn(null);

        for (Consumer<Scanner> action : List.<Consumer<Scanner>>of(
                ui::doInspectionForRestaurant, ui::doRestaurantInfo, ui::doRestaurantsInNeighborhood)) {
            run(action, "");
            run(action, "  \n");
            run(action, "Missing\n");
        }
        run(ui::doInspectionForRestaurant, " Alpha \n");
        run(ui::doRestaurantInfo, " Alpha \n");
        run(ui::doRestaurantsInNeighborhood, " Village \n");
        run(ui::doRestaurantsInNeighborhood, "Null\n");
        assertTrue(output().contains("No data found"));
        assertTrue(output().contains(inspection.toString()));
        assertTrue(output().contains(summary.toString()));
    }

    @Test
    void neighborhoodReportDisplaysAvailableAndMissingScores() {
        when(processor.getNeighborhoodReport("Village")).thenReturn(
                new NeighborhoodReport(2, 4.5, 2, 0, 0, List.of("Pizza")),
                new NeighborhoodReport(2, 4.5, 2, 1, 10, List.of("Pizza")));
        run(ui::doNeighborhoodReport, "");
        run(ui::doNeighborhoodReport, " \n");
        run(ui::doNeighborhoodReport, "Missing\n");
        run(ui::doNeighborhoodReport, "Village\n");
        run(ui::doNeighborhoodReport, "Village\n");
        assertTrue(output().contains("No restaurants found"));
        assertTrue(output().contains("Average inspection score: N/A"));
        assertTrue(output().contains("Average inspection score: 10.00"));
        assertTrue(output().contains("Most common cuisine(s): Pizza"));
    }

    @Test
    void searchesValidateInputsAndShowResults() {
        when(processor.getRestaurantsByPriceLevel("Village", 2)).thenReturn(List.of(summary));
        when(processor.getRestaurantsByNeighborhoodAndCuisine("Village", "Pizza")).thenReturn(List.of(summary));
        when(processor.getBestRestaurantsByCuisine("Village")).thenReturn(Map.of("Pizza", List.of(summary)));
        when(processor.getRestaurantsByCuisine("Pizza")).thenReturn(Map.of("Village", List.of(summary)));
        when(processor.getTopNRestaurants("Village", 4.0, "A", 2)).thenReturn(List.of(summary));

        for (Consumer<Scanner> action : List.<Consumer<Scanner>>of(ui::doRestaurantsByPriceLevel,
                ui::doRestaurantsByNeighborhoodAndCuisine, ui::doBestRestaurantsByCuisine,
                ui::doRestaurantsByCuisine, ui::doTopNRestaurants)) {
            run(action, "");
            run(action, " \n");
        }
        run(ui::doRestaurantsByPriceLevel, "Village\n");
        run(ui::doRestaurantsByPriceLevel, "Missing\n1\n");
        run(ui::doRestaurantsByPriceLevel, "Village\nbad\n0\n5\n2\n");
        run(ui::doRestaurantsByNeighborhoodAndCuisine, "Village\n");
        run(ui::doRestaurantsByNeighborhoodAndCuisine, "Village\n \n");
        run(ui::doRestaurantsByNeighborhoodAndCuisine, "Missing\nPizza\n");
        run(ui::doRestaurantsByNeighborhoodAndCuisine, "Village\nPizza\n");
        run(ui::doBestRestaurantsByCuisine, "Missing\n");
        run(ui::doBestRestaurantsByCuisine, "Village\n");
        run(ui::doRestaurantsByCuisine, "Missing\n");
        run(ui::doRestaurantsByCuisine, "Pizza\n");
        run(ui::doTopNRestaurants, "Village\n");
        run(ui::doTopNRestaurants, "Village\n4\n");
        run(ui::doTopNRestaurants, "Village\n4\nA\n");
        run(ui::doTopNRestaurants, "Missing\n4\nA\n2\n");
        run(ui::doTopNRestaurants, "Village\nbad\n-1\n6\n4\nD\na\nbad\n0\n2\n");
        run(ui::doTopNRestaurants, "Missing\n4\nB\n2\n");
        run(ui::doTopNRestaurants, "Missing\n4\nC\n2\n");
        assertTrue(output().contains("Invalid selection"));
        assertTrue(output().contains("No restaurants found"));
        assertTrue(output().contains(summary.toString()));
        verify(processor).getTopNRestaurants("Village", 4.0, "A", 2);
    }

    @Test
    void menuDispatchesEveryOptionAndExits() {
        String input = "bad\n99\n1\n \n2\n \n3\n \n4\n \n \n5\n \n6\n \n7\n \n8\n \n9\n \n0\n";
        System.setIn(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));
        ui.start();
        assertTrue(output().contains("Invalid selection"));
        assertTrue(output().contains("1: Show inspection"));
        assertTrue(output().contains("No data found"));
        assertTrue(output().contains("No restaurants found"));
    }

    @Test
    void menuExitsAtEndOfInput() {
        System.setIn(new ByteArrayInputStream(new byte[0]));
        ui.start();
        assertTrue(output().contains("Please select an option"));
    }
}
