package restaurant.data;

import java.util.Arrays;

final class CsvLineParser {

    private CsvLineParser() {
    }

    static String[] split(String line) {
        return split(line, true);
    }

    static String[] split(String line, boolean preserveTrailingEmptyFields) {
        String[] parts = line.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)", -1);
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i].trim();
            if (part.length() >= 2 && part.startsWith("\"") && part.endsWith("\"")) {
                part = part.substring(1, part.length() - 1).replace("\"\"", "\"").trim();
            }
            parts[i] = part;
        }
        if (preserveTrailingEmptyFields) {
            return parts;
        }

        int end = parts.length;
        while (end > 0 && parts[end - 1].isEmpty()) {
            end--;
        }
        return Arrays.copyOf(parts, end);
    }
}
