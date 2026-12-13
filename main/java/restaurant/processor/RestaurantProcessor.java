package restaurant.processor;
import java.util.*;

import restaurant.common.Inspection;
import restaurant.common.Rating;
import restaurant.common.RestaurantSummary;
import restaurant.common.ZipCode;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;

import restaurant.common.NeighborhoodReport;


public class RestaurantProcessor {

    protected final List<Rating> ratings;
    protected final List<Inspection> inspections;
    protected final List<ZipCode> zipCodes;

    public RestaurantProcessor(RatingReader ratingReader,
                               InspectionReader inspectionReader,
                               ZipCodeReader zipCodeReader) {
        Objects.requireNonNull(ratingReader, "ratingReader must not be null");
        Objects.requireNonNull(inspectionReader, "inspectionReader must not be null");
        Objects.requireNonNull(zipCodeReader, "zipCodeReader must not be null");

        // Load each file once; unmodifiable so callers can't change our data.
        this.ratings = Collections.unmodifiableList(ratingReader.readRatings());
        this.inspections = Collections.unmodifiableList(inspectionReader.readInspections());
        this.zipCodes = Collections.unmodifiableList(zipCodeReader.readZipCodes());
    }



    public Optional<Inspection> getInspectionForRestaurant(String dba) {
        requireNonBlank(dba, "Restaurant name");
        for (Inspection inspection : inspections) {
            if (sameText(inspection.restaurant, dba)) {
                return Optional.of(inspection);
            }
        }
        return Optional.empty();
    }

    public Optional<RestaurantSummary> getRestaurantInfo(String dba) {
        requireNonBlank(dba, "Restaurant name");
        for (Rating rating : ratings) {
            if (sameText(rating.restaurant, dba)) {
                return Optional.of(buildSummary(rating));
            }
        }
        return Optional.empty();
    }


    public List<RestaurantSummary> getRestaurantsInNeighborhood(String neighborhood) {
        requireNonBlank(neighborhood, "Neighborhood");

        Set<String> zipsInNeighborhood = new HashSet<>();
        for (ZipCode z : zipCodes) {
            if (sameText(z.neighborhood, neighborhood) && z.zip != null) {
                zipsInNeighborhood.add(z.zip.trim());
            }
        }

        List<RestaurantSummary> results = new ArrayList<>();
        for (Rating r : ratings) {
            if (r.zip != null && zipsInNeighborhood.contains(r.zip.trim())) {
                results.add(buildSummary(r));
            }
        }



        // PART 1.3 DONE BY NWH2112, the commented out code is the previos code 
        results.sort((a,b) -> a.restaurant.compareToIgnoreCase(b.restaurant));
        return results;

        /*
        results.sort(new Comparator<RestaurantSummary>() {
            @Override
            public int compare(RestaurantSummary a, RestaurantSummary b) {
                return a.restaurant.compareToIgnoreCase(b.restaurant);
            }
        });
        return results;
        */
    }

    // NWH2112 New Feature 2.3

    public NeighborhoodReport getNeighborhoodReport(String neighborhood) {


        List<RestaurantSummary> restaurants = getRestaurantsInNeighborhood(neighborhood);

        int restaurantCount = restaurants.size();

        if (restaurantCount == 0) {
            return null;
        }

        double ratingTotal = 0;
        double priceTotal = 0;
        int inspectionTotal = 0;
        int inspectionCount = 0;
        Map<String, Integer> cuisineCounts = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);


        // Gather totals for computing averages

        for (RestaurantSummary r : restaurants) {
            ratingTotal += Double.parseDouble(r.rating);
            priceTotal += Integer.parseInt(r.priceLevel);

            String score = r.inspectionScore;
            if (score != null && !score.isBlank() && !score.equalsIgnoreCase("N/A")) {
                inspectionTotal += Integer.parseInt(score.trim());
                inspectionCount++;
            }

            String cuisine = r.cuisine.trim();
            cuisineCounts.put(cuisine, cuisineCounts.getOrDefault(cuisine, 0) + 1);
        }





        //Computing Averages


        double averageRating = ratingTotal / restaurantCount;

        double averagePriceLevel = (double) priceTotal / restaurantCount;

        double averageInspectionScore = 0;
        if (inspectionCount > 0) {
            averageInspectionScore = (double)  inspectionTotal / inspectionCount;
        }


        // Finding Most Commonn Cuisine

        int highestCount = 0;

        for (String cuisine : cuisineCounts.keySet()) {

            int count = cuisineCounts.get(cuisine);

            if (count > highestCount) {
                highestCount = count;
            }
        }

        // Handles multiple most common cuisines

        List<String> mostCommonCuisines = new ArrayList<>();

        for (String cuisine : cuisineCounts.keySet()) {

            if (cuisineCounts.get(cuisine) == highestCount) {

                mostCommonCuisines.add(cuisine);
            }
        }

        return new NeighborhoodReport(restaurantCount, averageRating, averagePriceLevel, inspectionCount, averageInspectionScore, mostCommonCuisines);
    }



    // NEW FEATURE 2.4 DONE NWH2112

    public List<RestaurantSummary> getRestaurantsByPriceLevel(String neighborhood, int maxPrice) {

        if (maxPrice < 1 || maxPrice > 4) {
            throw new IllegalArgumentException("Price level must be between 1 and 4.");
        }

        List<RestaurantSummary> restaurants = getRestaurantsInNeighborhood(neighborhood);

        List<RestaurantSummary> matches = new ArrayList<>();

        for (RestaurantSummary r : restaurants) {
            int price = Integer.parseInt(r.priceLevel);

            if (price <= maxPrice) {
                matches.add(r);
            }
        }

        matches.sort((a, b) -> {

            int priceA = Integer.parseInt(a.priceLevel);

            int priceB = Integer.parseInt(b.priceLevel);

            return Integer.compare(priceB, priceA);
        });

        return matches;
    }

    public List<RestaurantSummary> getRestaurantsByNeighborhoodAndCuisine(String neighborhood, String cuisine) {
        requireNonBlank(cuisine, "Cuisine");

        List<RestaurantSummary> matches = new ArrayList<>();

        // getRestaurantsInNeighborhood already returns results sorted by name.
        for (RestaurantSummary r : getRestaurantsInNeighborhood(neighborhood)) {
            if (sameText(r.cuisine, cuisine)) {
                matches.add(r);
            }
        }
        return matches;
    }

    // Maps each cuisine to every restaurant tied for its highest review rating.
    public Map<String, List<RestaurantSummary>> getBestRestaurantsByCuisine(String neighborhood) {
        Map<String, List<RestaurantSummary>> best = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        for (RestaurantSummary r : getRestaurantsInNeighborhood(neighborhood)) {
            List<RestaurantSummary> top = best.computeIfAbsent(r.cuisine, c -> new ArrayList<>());
            double rating = parseRating(r);
            int comparison = top.isEmpty() ? 1 : Double.compare(rating, parseRating(top.get(0)));

            if (comparison > 0) {
                top.clear();
                top.add(r);
            } else if (comparison == 0) {
                top.add(r);
            }
        }
        return best;
    }

    /** Every neighborhood in nyc-zip-codes.csv, sorted, so the GUI can offer them as choices. */
    public List<String> getNeighborhoods() {
        Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (ZipCode z : zipCodes) {
            names.add(z.neighborhood.trim());
        }
        names.remove("");
        return new ArrayList<>(names);
    }

    /** Every cuisine in ratings.csv, sorted, so the GUI can offer them as choices. */
    public List<String> getCuisines() {
        Set<String> cuisines = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Rating r : ratings) {
            cuisines.add(r.cuisine.trim());
        }
        cuisines.remove("");
        return new ArrayList<>(cuisines);
    }

    // Feature 5: Top N restaurants in a neighborhood meeting minimum rating and grade thresholds.
    public List<RestaurantSummary> getTopNRestaurants(String neighborhood, double minRating,
                                                      String minGrade, int n) {
        // Written so that NaN fails the check too, since NaN compares false against every number.
        if (!(minRating >= 0.0 && minRating <= 5.0)) {
            throw new IllegalArgumentException("Review rating must be between 0 and 5.0.");
        }
        if (minGrade == null) {
            throw new IllegalArgumentException("Inspection grade must be A, B, or C.");
        }
        String grade = minGrade.trim().toUpperCase();
        if (!grade.equals("A") && !grade.equals("B") && !grade.equals("C")) {
            throw new IllegalArgumentException("Inspection grade must be A, B, or C.");
        }
        if (n <= 0) {
            throw new IllegalArgumentException("Number of restaurants must be a positive integer.");
        }

        List<RestaurantSummary> matches = new ArrayList<>();
        for (RestaurantSummary r : getRestaurantsInNeighborhood(neighborhood)) {
            double rating;
            try {
                rating = Double.parseDouble(r.rating);
            } catch (NumberFormatException e) {
                continue;
            }
            if (rating < minRating) continue;
            String rGrade = r.inspectionGrade.trim().toUpperCase();
            if (rGrade.equals("Z") || rGrade.equals("N/A")) continue;
            if (gradeValue(rGrade) >= gradeValue(grade)) {
                matches.add(r);
                if (matches.size() == n) break;
            }
        }
        return matches;
    }

    private static int gradeValue(String grade) {
        return switch (grade) {
            case "A" -> 3;
            case "B" -> 2;
            case "C" -> 1;
            default -> 0;
        };
    }

    // Feature 6: All restaurants of a given cuisine, grouped by neighborhood.
    public Map<String, List<RestaurantSummary>> getRestaurantsByCuisine(String cuisine) {
        requireNonBlank(cuisine, "Cuisine");
        Map<String, List<RestaurantSummary>> result = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (String neighborhood : getNeighborhoods()) {
            List<RestaurantSummary> matching = getRestaurantsByNeighborhoodAndCuisine(neighborhood, cuisine);
            if (!matching.isEmpty()) {
                result.put(neighborhood, matching);
            }
        }
        return result;
    }




    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    /** Joins a rating with its inspection (matched by restaurant name). */
    RestaurantSummary buildSummary(Rating r) {
        Optional<Inspection> inspection = Optional.empty();
        for (Inspection in : inspections) {
            if (in.restaurant != null && in.restaurant.equals(r.restaurant)) {
                inspection = Optional.of(in);
                break;
            }
        }

        // A restaurant in ratings.csv might still be missing from inspections.csv.
        String street = inspection.map(i -> i.street).orElse("N/A");
        String grade = inspection.map(i -> i.grade).orElse("N/A");
        String score = inspection.map(i -> i.score).orElse("N/A");

        return new RestaurantSummary(
                r.restaurant, street, r.zip, r.cuisine, r.rating, r.priceLevel, grade, score);
    }

    static double parseRating(RestaurantSummary r) {
        try {
            return Double.parseDouble(r.rating);
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Review rating for " + r.restaurant + " is not a number: " + r.rating, e);
        }
    }

    static boolean sameText(String a, String b) {
        return a != null && b != null && a.trim().equalsIgnoreCase(b.trim());
    }

    private static void requireNonBlank(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be empty.");
        }
    }
}
