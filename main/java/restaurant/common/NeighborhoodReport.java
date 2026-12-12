package restaurant.common;

import java.util.List;




public class NeighborhoodReport {
    public final int restaurantCount;

    public final double averageRating;
    public final double averagePriceLevel;

    public final int inspectionCount;
    public final double averageInspectionScore;

    public final List<String> mostCommonCuisines;

    public NeighborhoodReport(int restaurantCount, double averageRating, double averagePriceLevel, int inspectionCount, double averageInspectionScore, List<String> mostCommonCuisines) {


        this.restaurantCount = restaurantCount;
        this.averageRating = averageRating;

        this.averagePriceLevel = averagePriceLevel;

        this.inspectionCount = inspectionCount;

        this.averageInspectionScore = averageInspectionScore;

        this.mostCommonCuisines = mostCommonCuisines;
    }
}