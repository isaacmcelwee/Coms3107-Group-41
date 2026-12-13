package restaurant.processor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import restaurant.common.Inspection;
import restaurant.common.NeighborhoodReport;
import restaurant.common.Rating;
import restaurant.common.RestaurantSummary;
import restaurant.common.ZipCode;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;

class RestaurantProcessorEdgeTest {
    @Test
    void ignoresEntriesWithMissingMatchingFields() {
        RatingReader ratings = mock(RatingReader.class);
        InspectionReader inspections = mock(InspectionReader.class);
        ZipCodeReader zipCodes = mock(ZipCodeReader.class);
        when(ratings.readRatings()).thenReturn(List.of(new Rating("Alpha", "10001", "Pizza", "4", "2")));
        when(inspections.readInspections()).thenReturn(List.of(
                new Inspection(null, "Manhattan", "Main", "10001", "", "", "10", "A", "")));
        when(zipCodes.readZipCodes()).thenReturn(List.of(
                new ZipCode("Manhattan", "Village", null),
                new ZipCode("Manhattan", "Village", "10001")));

        RestaurantProcessor processor = new RestaurantProcessor(ratings, inspections, zipCodes);
        RestaurantSummary result = processor.getRestaurantsInNeighborhood("Village").get(0);
        assertEquals("Alpha", result.restaurant);
        assertEquals("N/A", result.inspectionScore);
        assertFalse(RestaurantProcessor.sameText(null, "Village"));
        assertFalse(RestaurantProcessor.sameText("Village", null));
    }

    @Test
    void neighborhoodReportIgnoresNullAndBlankInspectionScores() {
        RatingReader ratings = mock(RatingReader.class);
        InspectionReader inspections = mock(InspectionReader.class);
        ZipCodeReader zipCodes = mock(ZipCodeReader.class);
        RestaurantProcessor processor = spy(new RestaurantProcessor(ratings, inspections, zipCodes));
        doReturn(List.of(
                new RestaurantSummary("A", "Main", "10001", "Pizza", "4", "2", "A", null),
                new RestaurantSummary("B", "Main", "10001", "Pizza", "4", "2", "A", " "),
                new RestaurantSummary("C", "Main", "10001", "Pizza", "4", "2", "A", "12")))
                .when(processor).getRestaurantsInNeighborhood("Village");

        NeighborhoodReport report = processor.getNeighborhoodReport("Village");
        assertEquals(3, report.restaurantCount);
        assertEquals(1, report.inspectionCount);
        assertEquals(12, report.averageInspectionScore);
    }
}
