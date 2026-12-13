package restaurant.ui;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;

import restaurant.common.Inspection;
import restaurant.common.RestaurantSummary;
import restaurant.processor.RestaurantProcessor;

import restaurant.common.NeighborhoodReport;

public class UI {
    private RestaurantProcessor processor;

    public UI(RestaurantProcessor rp){
        this.processor = rp;
    }

    public void doInspectionForRestaurant(Scanner scanner){
        System.out.println("Enter a restaurant name: ");
        if (!scanner.hasNextLine()) {
            return;
        }
        String name = scanner.nextLine().trim();
        if (name.isBlank()) {
            System.out.println("No data found");
            return;
        }
        Optional<Inspection> inspection = processor.getInspectionForRestaurant(name);
        if (inspection.isPresent()) {
            System.out.println(inspection.get());
        } else {
            System.out.println("No data found");
        }
    }

    public void doRestaurantInfo(Scanner scanner){
        System.out.println("Enter a restaurant name: ");
        if (!scanner.hasNextLine()) {
            return;
        }
        String name = scanner.nextLine().trim();
        if (name.isBlank()) {
            System.out.println("No data found");
            return;
        }
        Optional<RestaurantSummary> summary = processor.getRestaurantInfo(name);
        if (summary.isPresent()) {
            System.out.println(summary.get());
        } else {
            System.out.println("No data found");
        }
    }


    public void doRestaurantsInNeighborhood(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        if (!scanner.hasNextLine()) {
            return;
        }
        String name = scanner.nextLine().trim();
        if (name.isBlank()) {
            System.out.println("No data found");
            return;
        }
        List<RestaurantSummary> list = processor.getRestaurantsInNeighborhood(name);
        if (list == null || list.isEmpty()) {
            System.out.println("No data found");
        } else {
            list.forEach(r -> System.out.println(r));
        }
    }

    // New Feature 3
    public void doNeighborhoodReport(Scanner scanner) {
        System.out.println("Enter a neighborhood name:");
        if (!scanner.hasNextLine()) {
            return;
        }

        String neighborhood = scanner.nextLine().trim();
        if (neighborhood.isEmpty()) {
         System.out.println("No restaurants found");
            return;
        }

        NeighborhoodReport report = processor.getNeighborhoodReport(neighborhood);

        if (report == null) {
            System.out.println("No restaurants found");
            return;
        }

        System.out.println("Number of restaurants: " + report.restaurantCount);
        System.out.printf("Average review rating: %.2f%n", report.averageRating);

        if (report.inspectionCount == 0) {
            System.out.println("Average inspection score: N/A");
        } else {
            System.out.printf("Average inspection score: %.2f%n", report.averageInspectionScore);
        }

        System.out.printf("Average price level: %.2f%n", report.averagePriceLevel);
        System.out.println("Most common cuisine(s): " + String.join(", ", report.mostCommonCuisines));
    }

    // New Feature 4
    public void doRestaurantsByPriceLevel(Scanner scanner) {
        System.out.println("Enter a neighborhood name:");
        if (!scanner.hasNextLine()) {
            return;
        }

        String neighborhood = scanner.nextLine().trim();
        if (neighborhood.isEmpty()) {
            System.out.println("No restaurants found");
            return;
        }

        int maxPrice;

        while (true) {
            System.out.println("Enter a price level (1-4):");
            if (!scanner.hasNextLine()) {
                return;
            }

        try {
            maxPrice = Integer.parseInt(scanner.nextLine().trim());

            if (maxPrice >= 1 && maxPrice <= 4) {
                break;
            }
        } catch (NumberFormatException e) {
        }

            System.out.println("Invalid selection");
        }

        List<RestaurantSummary> matches = processor.getRestaurantsByPriceLevel(neighborhood, maxPrice);

        if (matches.isEmpty()) {
            System.out.println("No restaurants found");
        } else {
            for (RestaurantSummary restaurant : matches) {
                System.out.println(restaurant);
            }
        }
    }

    public void doRestaurantsByNeighborhoodAndCuisine(Scanner scanner) {
        System.out.println("Enter a neighborhood name:");
        if (!scanner.hasNextLine()) {
            return;
        }
        String neighborhood = scanner.nextLine().trim();

        System.out.println("Enter a cuisine type:");
        if (!scanner.hasNextLine()) {
            return;
        }
        String cuisine = scanner.nextLine().trim();

        if (neighborhood.isEmpty() || cuisine.isEmpty()) {
            System.out.println("No restaurants found");
            return;
        }

        List<RestaurantSummary> matches = processor.getRestaurantsByNeighborhoodAndCuisine(neighborhood, cuisine);

        if (matches.isEmpty()) {
            System.out.println("No restaurants found");
        } else {
            for (RestaurantSummary restaurant : matches) {
                System.out.println(restaurant);
            }
        }
    }

    public void doBestRestaurantsByCuisine(Scanner scanner) {
        System.out.println("Enter a neighborhood name:");
        if (!scanner.hasNextLine()) {
            return;
        }

        String neighborhood = scanner.nextLine().trim();
        if (neighborhood.isEmpty()) {
            System.out.println("No restaurants found");
            return;
        }

        Map<String, List<RestaurantSummary>> best = processor.getBestRestaurantsByCuisine(neighborhood);

        if (best.isEmpty()) {
            System.out.println("No restaurants found");
            return;
        }

        for (List<RestaurantSummary> top : best.values()) {
            for (RestaurantSummary restaurant : top) {
                System.out.println(restaurant);
            }
        }
    }

    // Feature 5: Top N restaurants by inspection grade and rating
    public void doTopNRestaurants(Scanner scanner) {
        System.out.println("Enter a neighborhood name:");
        if (!scanner.hasNextLine()) return;
        String neighborhood = scanner.nextLine().trim();
        if (neighborhood.isEmpty()) {
            System.out.println("No restaurants found");
            return;
        }

        double minRating;
        while (true) {
            System.out.println("Enter a minimum review rating (0-5.0):");
            if (!scanner.hasNextLine()) return;
            String input = scanner.nextLine().trim();
            try {
                minRating = Double.parseDouble(input);
                if (minRating >= 0.0 && minRating <= 5.0) break;
            } catch (NumberFormatException e) {}
            System.out.println("Invalid selection");
        }

        String minGrade;
        while (true) {
            System.out.println("Enter a minimum inspection grade (A, B, or C):");
            if (!scanner.hasNextLine()) return;
            String input = scanner.nextLine().trim().toUpperCase();
            if (input.equals("A") || input.equals("B") || input.equals("C")) {
                minGrade = input;
                break;
            }
            System.out.println("Invalid selection");
        }

        int n;
        while (true) {
            System.out.println("Enter the number of restaurants to display:");
            if (!scanner.hasNextLine()) return;
            String input = scanner.nextLine().trim();
            try {
                n = Integer.parseInt(input);
                if (n > 0) break;
            } catch (NumberFormatException e) {}
            System.out.println("Invalid selection");
        }

        List<RestaurantSummary> matches = processor.getTopNRestaurants(neighborhood, minRating, minGrade, n);
        if (matches.isEmpty()) {
            System.out.println("No restaurants found");
        } else {
            for (RestaurantSummary r : matches) {
                System.out.println(r);
            }
        }
    }

    // Feature 6: Restaurants by cuisine, grouped by neighborhood
    public void doRestaurantsByCuisine(Scanner scanner) {
        System.out.println("Enter a cuisine type:");
        if (!scanner.hasNextLine()) return;
        String cuisine = scanner.nextLine().trim();
        if (cuisine.isEmpty()) {
            System.out.println("No restaurants found");
            return;
        }

        Map<String, List<RestaurantSummary>> result = processor.getRestaurantsByCuisine(cuisine);
        if (result.isEmpty()) {
            System.out.println("No restaurants found");
            return;
        }

        for (Map.Entry<String, List<RestaurantSummary>> entry : result.entrySet()) {
            System.out.println(entry.getKey());
            for (RestaurantSummary r : entry.getValue()) {
                System.out.println(r);
            }
        }
    }

    public void showMenu(){
        System.out.println("1: Show inspection for restaurant\n2: Show restaurant info\n3: Get restaurants in neighborhood\n4: Search restaurants by neighborhood and cuisine\n5: Best restaurants by cuisine in neighborhood\n 6: Show neighborhood report\n 7: Get restaurants by price level\n8: Top N restaurants by inspection grade and rating\n9: Restaurants by cuisine\n 0: Exit");
    }

    public void start() {
        Scanner scanner = new Scanner(System.in);
        while (true){
            showMenu();
            System.out.println("Hello! Please select an option: ");
            if (!scanner.hasNextLine()) {
                break;
            }
            int option;
            try {
                option = Integer.parseInt(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Invalid selection");
                continue;
            }
            // Added option for new feature 3 and 4
            if (option == 1){
                doInspectionForRestaurant(scanner);
            } else if (option == 2){
                doRestaurantInfo(scanner);
            } else if (option == 3){
                doRestaurantsInNeighborhood(scanner);
            } else if (option == 4){
                doRestaurantsByNeighborhoodAndCuisine(scanner);
            } else if (option == 5){
                doBestRestaurantsByCuisine(scanner);
            } else if (option == 6){
                doNeighborhoodReport(scanner);
            } else if (option == 7){
                doRestaurantsByPriceLevel(scanner);
            } else if (option == 8){
                doTopNRestaurants(scanner);
            } else if (option == 9){
                doRestaurantsByCuisine(scanner);
            } else if (option == 0){
                break;
            } else {
                System.out.println("Invalid selection");
            }
        }
    }
}