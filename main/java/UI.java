import java.util.List;
import java.util.Optional;
import java.util.Scanner;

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
            System.out.println("Restaurant name must not be empty.");
            return;
        }
        Optional<Inspection> inspection = processor.getInspectionForRestaurant(name);
        if (inspection.isPresent()) {
            System.out.println(inspection.get());
        } else {
            System.out.println("No inspection found for that restaurant.");
        }
    }

    public void doRestaurantInfo(Scanner scanner){
        System.out.println("Enter a restaurant name: ");
        if (!scanner.hasNextLine()) {
            return;
        }
        String name = scanner.nextLine().trim();
        if (name.isBlank()) {
            System.out.println("Restaurant name must not be empty.");
            return;
        }
        Optional<RestaurantSummary> summary = Optional.empty();
        for (Rating r : processor.ratings) {
            if (RestaurantProcessor.sameText(r.restaurant, name)) {
                summary = Optional.of(processor.buildSummary(r));
                break;
            }
        }
        if (summary.isPresent()) {
            System.out.println(summary.get());
        } else {
            System.out.println("No information found for that restaurant.");
        }
    }

    public void doRestaurantsInNeighborhood(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        if (!scanner.hasNextLine()) {
            return;
        }
        String name = scanner.nextLine().trim();
        if (name.isBlank()) {
            System.out.println("Neighborhood must not be empty.");
            return;
        }
        List<RestaurantSummary> list = processor.getRestaurantsInNeighborhood(name);
        if (list.isEmpty()) {
            System.out.println("No restaurants found in that neighborhood.");
        } else {
            list.forEach(r -> System.out.println(r));
        }
    }

    public void showMenu(){
        System.out.println("1: Show inspection for restaurant\n2: Show restaurant info\n3: Get restaurants in neighborhood\n0: Exit");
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
                System.out.println("Please select a valid option.");
                continue;
            }
            if (option == 1){
                doInspectionForRestaurant(scanner);
            } else if (option == 2){
                doRestaurantInfo(scanner);
            } else if (option == 3){
                doRestaurantsInNeighborhood(scanner);
            } else if (option == 0){
                break;
            } else {
                System.out.println("Please select a valid option.");
            }
        }

    }
}

