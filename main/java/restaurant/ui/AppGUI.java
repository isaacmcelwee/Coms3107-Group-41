package restaurant.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import javax.swing.Box;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import javax.swing.border.Border;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableRowSorter;

import restaurant.common.Inspection;
import restaurant.common.NeighborhoodReport;
import restaurant.common.RestaurantSummary;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;

public class AppGUI {
    // Palette: navy and blue for brand, neutral greys for surfaces.
    private static final Color NAVY = new Color(0x0B2545);
    private static final Color SIDEBAR = new Color(0x13315C);
    private static final Color SIDEBAR_TEXT = new Color(0xC9D7EA);
    private static final Color SIDEBAR_HEADING = new Color(0x8FA8C8);
    private static final Color ACCENT = new Color(0x1F6FD6);
    private static final Color PAGE = new Color(0xF2F4F8);
    private static final Color CARD = Color.WHITE;
    private static final Color STRIPE = new Color(0xF7F9FC);
    private static final Color HEADER = new Color(0xEEF2F7);
    private static final Color SELECTED = new Color(0xDCE9FB);
    private static final Color BORDER = new Color(0xD5DCE6);
    private static final Color HINT = new Color(0x9AA4B2);
    private static final Color TEXT = new Color(0x1B2633);
    private static final Color MUTED = new Color(0x667282);
    private static final Color GOOD = new Color(0x1E7B43);
    private static final Color WARN = new Color(0xB36B00);
    private static final Color BAD = new Color(0xB42318);

    private static final Font BODY = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font BOLD = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font SMALL_BOLD = new Font("Segoe UI", Font.BOLD, 11);
    private static final Font HEADING = new Font("Segoe UI", Font.BOLD, 22);
    private static final Font STAT = new Font("Segoe UI", Font.BOLD, 26);

    // Column indexes for the restaurant table.
    private static final int NAME = 0;
    private static final int ADDRESS = 1;
    private static final int ZIP = 2;
    private static final int CUISINE = 3;
    private static final int RATING = 4;
    private static final int PRICE = 5;
    private static final int GRADE = 6;
    private static final int SCORE = 7;
    private static final String[] COLUMNS = {"Restaurant", "Address", "ZIP", "Cuisine", "Rating", "Price", "Grade", "Score"};
    private static final int[] WIDTHS = {280, 230, 70, 180, 80, 80, 70, 70};

    private static final List<String> PRICE_LABELS = List.of("$", "$$", "$$$", "$$$$");
    private static final Comparator<String> BY_NUMBER = Comparator.comparingDouble(AppGUI::number);

    private final RestaurantProcessor processor;
    private final JFrame frame = new JFrame("Restaurant Explorer");
    private final CardLayout pages = new CardLayout();
    private final JPanel pageArea = new JPanel(pages);
    private final List<FlatButton> navItems = new ArrayList<>();

    public AppGUI(RestaurantProcessor processor) {
        this.processor = processor;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                installLookAndFeel();
                Path dataDir = findDataDirectory();
                RestaurantProcessor processor = new RestaurantProcessor(
                        new RatingReader(dataDir.resolve("ratings.csv").toString()),
                        new InspectionReader(dataDir.resolve("inspections.csv").toString()),
                        new ZipCodeReader(dataDir.resolve("nyc-zip-codes.csv").toString()));
                new AppGUI(processor).show();
            } catch (IllegalStateException e) {
                JOptionPane.showMessageDialog(null, e.getMessage(), "Could not load data", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    public void show() {
        addPages();
        frame.add(header(), BorderLayout.NORTH);
        frame.add(sidebar(), BorderLayout.WEST);
        frame.add(pageArea, BorderLayout.CENTER);
        frame.getContentPane().setBackground(PAGE);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(1000, 640));
        frame.setSize(1240, 780);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private static JComponent header() {
        JLabel title = new JLabel("Restaurant Explorer");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("NYC restaurant ratings, inspections and neighborhood insights");
        subtitle.setFont(BODY);
        subtitle.setForeground(SIDEBAR_TEXT);

        JPanel text = new JPanel(new GridLayout(2, 1, 0, 2));
        text.setOpaque(false);
        text.add(title);
        text.add(subtitle);

        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(NAVY);
        bar.setBorder(BorderFactory.createEmptyBorder(16, 24, 16, 24));
        bar.add(text, BorderLayout.CENTER);
        return bar;
    }

    private JComponent sidebar() {
        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(SIDEBAR);
        side.setBorder(BorderFactory.createEmptyBorder(20, 14, 20, 14));
        side.setPreferredSize(new Dimension(230, 0));
        section(side, "Restaurants", "Inspection", "Restaurant details", "Browse by cuisine");
        section(side, "Neighborhoods", "Neighborhood directory", "Neighborhood report", "Price levels",
                "Top rated by cuisine", "Search by cuisine", "Top N by grade & rating");
        select(navItems.get(0));
        return side;
    }

    private void section(JPanel side, String heading, String... titles) {
        if (!navItems.isEmpty()) {
            side.add(Box.createVerticalStrut(18));
        }
        JLabel label = new JLabel(heading.toUpperCase());
        label.setFont(SMALL_BOLD);
        label.setForeground(SIDEBAR_HEADING);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(label);
        side.add(Box.createVerticalStrut(8));
        for (String title : titles) {
            side.add(navItem(title));
            side.add(Box.createVerticalStrut(4));
        }
    }

    private FlatButton navItem(String title) {
        FlatButton item = new FlatButton(title, SIDEBAR);
        item.setFont(BODY);
        item.setForeground(SIDEBAR_TEXT);
        item.setHorizontalAlignment(SwingConstants.LEFT);
        item.setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 14));
        item.setAlignmentX(Component.LEFT_ALIGNMENT);
        item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        item.addActionListener(e -> select(item));
        navItems.add(item);
        return item;
    }

    private void select(FlatButton chosen) {
        for (FlatButton item : navItems) {
            boolean active = item == chosen;
            item.setBackground(active ? ACCENT : SIDEBAR);
            item.setForeground(active ? Color.WHITE : SIDEBAR_TEXT);
        }
        pages.show(pageArea, chosen.getText());
    }

    private void addPages() {
        pageArea.setBackground(PAGE);
        pageArea.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        JTextField inspectionName = hintField("e.g. MORRIS PARK BAKE SHOP");
        Results inspectionResults = new Results("Enter a restaurant name and press Search.");
        FlatButton inspectionSearch = searchButton();
        inspectionSearch.addActionListener(e -> guard(() -> {
            String name = text(inspectionName);
            if (name.isEmpty()) {
                inspectionResults.display("", emptyState("Enter a restaurant name and press Search."));
                return;
            }
            Inspection found = processor.getInspectionForRestaurant(name).orElse(null);
            if (found == null) {
                inspectionResults.display("", emptyState("No inspection found for \"" + name + "\"."));
            } else {
                inspectionResults.display("Inspection record", details(inspectionRows(found)));
            }
        }));
        addPage("Inspection", "Health inspection grade and violation for one restaurant.",
                toolbar(new String[] {"Restaurant name"}, new JComponent[] {inspectionName}, inspectionSearch),
                inspectionResults);

        JTextField detailsName = hintField("e.g. MORRIS PARK BAKE SHOP");
        Results detailsResults = new Results("Enter a restaurant name and press Search.");
        FlatButton detailsSearch = searchButton();
        detailsSearch.addActionListener(e -> guard(() -> {
            String name = text(detailsName);
            if (name.isEmpty()) {
                detailsResults.display("", emptyState("Enter a restaurant name and press Search."));
                return;
            }
            RestaurantSummary found = processor.getRestaurantInfo(name).orElse(null);
            if (found == null) {
                detailsResults.display("", emptyState("No restaurant named \"" + name + "\"."));
            } else {
                detailsResults.display("Restaurant details", details(summaryRows(found)));
            }
        }));
        addPage("Restaurant details", "Ratings, cuisine and price level for one restaurant.",
                toolbar(new String[] {"Restaurant name"}, new JComponent[] {detailsName}, detailsSearch),
                detailsResults);

        JComboBox<String> directoryHood = combo(processor.getNeighborhoods());
        Results directoryResults = new Results("Choose a neighborhood and press Search.");
        FlatButton directorySearch = searchButton();
        directorySearch.addActionListener(e -> guard(() -> {
            String hood = (String) directoryHood.getSelectedItem();
            showRestaurants(directoryResults, processor.getRestaurantsInNeighborhood(hood), "in " + hood);
        }));
        addPage("Neighborhood directory", "Every restaurant in a neighborhood, sorted by name.",
                toolbar(new String[] {"Neighborhood"}, new JComponent[] {directoryHood}, directorySearch),
                directoryResults);

        JComboBox<String> reportHood = combo(processor.getNeighborhoods());
        Results reportResults = new Results("Choose a neighborhood and press Search.");
        FlatButton reportSearch = searchButton();
        reportSearch.addActionListener(e -> guard(() -> {
            String hood = (String) reportHood.getSelectedItem();
            NeighborhoodReport report = processor.getNeighborhoodReport(hood);
            if (report == null) {
                reportResults.display("", emptyState("No restaurants found in " + hood + "."));
            } else {
                reportResults.display(hood, reportView(report));
            }
        }));
        addPage("Neighborhood report", "Averages and most common cuisines for a neighborhood.",
                toolbar(new String[] {"Neighborhood"}, new JComponent[] {reportHood}, reportSearch),
                reportResults);

        JComboBox<String> priceHood = combo(processor.getNeighborhoods());
        JComboBox<String> priceMax = combo(PRICE_LABELS);
        Results priceResults = new Results("Choose a neighborhood and a price level, then press Search.");
        FlatButton priceSearch = searchButton();
        priceSearch.addActionListener(e -> guard(() -> {
            String hood = (String) priceHood.getSelectedItem();
            int maxPrice = priceMax.getSelectedIndex() + 1;
            showRestaurants(priceResults, processor.getRestaurantsByPriceLevel(hood, maxPrice),
                    "in " + hood + " priced up to " + PRICE_LABELS.get(maxPrice - 1));
        }));
        addPage("Price levels", "Restaurants in a neighborhood at or below a chosen price level.",
                toolbar(new String[] {"Neighborhood", "Maximum price"}, new JComponent[] {priceHood, priceMax},
                        priceSearch),
                priceResults);

        JComboBox<String> bestHood = combo(processor.getNeighborhoods());
        Results bestResults = new Results("Choose a neighborhood and press Search.");
        FlatButton bestSearch = searchButton();
        bestSearch.addActionListener(e -> guard(() -> {
            String hood = (String) bestHood.getSelectedItem();
            Map<String, List<RestaurantSummary>> best = processor.getBestRestaurantsByCuisine(hood);
            List<RestaurantSummary> top = best.values().stream().flatMap(List::stream).toList();
            showRestaurants(bestResults, top, "in " + hood + ", top rated for each cuisine");
        }));
        addPage("Top rated by cuisine", "The highest-rated restaurant(s) for each cuisine in a neighborhood.",
                toolbar(new String[] {"Neighborhood"}, new JComponent[] {bestHood}, bestSearch),
                bestResults);

        JComboBox<String> cuisineHood = combo(processor.getNeighborhoods());
        JComboBox<String> cuisine = combo(processor.getCuisines());
        Results cuisineResults = new Results("Choose a neighborhood and a cuisine, then press Search.");
        FlatButton cuisineSearch = searchButton();
        cuisineSearch.addActionListener(e -> guard(() -> {
            String hood = (String) cuisineHood.getSelectedItem();
            String type = (String) cuisine.getSelectedItem();
            showRestaurants(cuisineResults, processor.getRestaurantsByNeighborhoodAndCuisine(hood, type),
                    "in " + hood + " for " + type);
        }));
        addPage("Search by cuisine", "Restaurants of one cuisine in a neighborhood.",
                toolbar(new String[] {"Neighborhood", "Cuisine"}, new JComponent[] {cuisineHood, cuisine},
                        cuisineSearch),
                cuisineResults);

        // Feature 5: Top N by grade and rating
        JComboBox<String> topNHood = combo(processor.getNeighborhoods());
        JTextField topNRating = hintField("0.0 – 5.0");
        JComboBox<String> topNGrade = combo(List.of("A", "B", "C"));
        JTextField topNCount = hintField("e.g. 10");
        Results topNResults = new Results("Choose a neighborhood and criteria, then press Search.");
        FlatButton topNSearch = searchButton();
        topNSearch.addActionListener(e -> guard(() -> {
            String hood = (String) topNHood.getSelectedItem();
            double minRating;
            try {
                minRating = Double.parseDouble(text(topNRating));
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Rating must be a number between 0.0 and 5.0.");
            }
            String minGrade = (String) topNGrade.getSelectedItem();
            int n;
            try {
                n = Integer.parseInt(text(topNCount));
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("N must be a positive integer.");
            }
            showRestaurants(topNResults,
                    processor.getTopNRestaurants(hood, minRating, minGrade, n),
                    "in " + hood + " (grade ≥ " + minGrade + ", rating ≥ " + minRating + ")");
        }));
        addPage("Top N by grade & rating",
                "Up to N restaurants in a neighborhood meeting a minimum grade and review rating.",
                toolbar(new String[] {"Neighborhood", "Min rating", "Min grade", "Top N"},
                        new JComponent[] {topNHood, topNRating, topNGrade, topNCount}, topNSearch),
                topNResults);

        // Feature 6: Browse by cuisine across all neighborhoods
        JComboBox<String> allCuisine = combo(processor.getCuisines());
        Results allCuisineResults = new Results("Choose a cuisine and press Search.");
        FlatButton allCuisineSearch = searchButton();
        allCuisineSearch.addActionListener(e -> guard(() -> {
            String type = (String) allCuisine.getSelectedItem();
            Map<String, List<RestaurantSummary>> byCuisine = processor.getRestaurantsByCuisine(type);
            List<RestaurantSummary> flat = byCuisine.values().stream().flatMap(List::stream).toList();
            showRestaurants(allCuisineResults, flat, "serving " + type);
        }));
        addPage("Browse by cuisine",
                "Every restaurant of a given cuisine type, sorted by neighborhood.",
                toolbar(new String[] {"Cuisine"}, new JComponent[] {allCuisine}, allCuisineSearch),
                allCuisineResults);
    }

    private void addPage(String title, String subtitle, JComponent toolbar, JComponent results) {
        JLabel heading = new JLabel(title);
        heading.setFont(HEADING);
        heading.setForeground(NAVY);

        JLabel description = new JLabel(subtitle);
        description.setFont(BODY);
        description.setForeground(MUTED);

        JPanel headingBlock = new JPanel(new GridLayout(2, 1, 0, 4));
        headingBlock.setBackground(PAGE);
        headingBlock.add(heading);
        headingBlock.add(description);

        JPanel top = new JPanel(new BorderLayout(0, 16));
        top.setBackground(PAGE);
        top.add(headingBlock, BorderLayout.NORTH);
        top.add(toolbar, BorderLayout.CENTER);

        JPanel page = new JPanel(new BorderLayout(0, 18));
        page.setBackground(PAGE);
        page.add(top, BorderLayout.NORTH);
        page.add(results, BorderLayout.CENTER);
        pageArea.add(page, title);
    }

    // One row of inputs with labels above, and the Search button at the end.
    private static JPanel toolbar(String[] labels, JComponent[] fields, JButton search) {
        JPanel bar = new JPanel(new GridBagLayout());
        bar.setBackground(CARD);
        bar.setBorder(cardBorder());

        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.SOUTH;
        c.weightx = 1;
        c.insets = new Insets(0, 0, 0, 16);
        for (int i = 0; i < fields.length; i++) {
            JPanel group = new JPanel(new BorderLayout(0, 6));
            group.setBackground(CARD);
            group.add(caption(labels[i]), BorderLayout.NORTH);
            group.add(fields[i], BorderLayout.CENTER);
            c.gridx = i;
            c.fill = GridBagConstraints.BOTH;
            bar.add(group, c);
            if (fields[i] instanceof JTextField input) {
                input.addActionListener(e -> search.doClick());
            }
        }

        c.gridx = fields.length;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        c.insets = new Insets(0, 0, 0, 0);
        bar.add(search, c);
        return bar;
    }

    // The area under the toolbar: a summary line and whatever the last search produced.
    private static final class Results extends JPanel {
        private final JLabel summary = new JLabel(" ");
        private JComponent view;

        Results(String prompt) {
            super(new BorderLayout(0, 14));
            setBackground(CARD);
            setBorder(cardBorder());
            summary.setFont(BOLD);
            summary.setForeground(TEXT);
            add(summary, BorderLayout.NORTH);
            display("", emptyState(prompt));
        }

        void display(String text, JComponent next) {
            if (view != null) {
                remove(view);
            }
            view = next;
            summary.setText(text.isEmpty() ? " " : text);
            add(view, BorderLayout.CENTER);
            revalidate();
            repaint();
        }
    }

    private void guard(Runnable search) {
        try {
            search.run();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(frame, ex.getMessage(), "Search failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static void showRestaurants(Results results, List<RestaurantSummary> rows, String where) {
        if (rows.isEmpty()) {
            results.display("", emptyState("No restaurants found " + where + "."));
        } else {
            results.display(plural(rows.size(), "restaurant") + " " + where, restaurantTable(rows));
        }
    }

    private static JComponent restaurantTable(List<RestaurantSummary> rows) {
        RestaurantTableModel model = new RestaurantTableModel(rows);
        JTable table = new JTable(model);
        table.setFont(BODY);
        table.setRowHeight(32);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(SELECTED);
        table.setSelectionForeground(TEXT);
        table.setFillsViewportHeight(true);
        table.setDefaultRenderer(String.class, new CellRenderer());
        table.getTableHeader().setDefaultRenderer(new HeaderRenderer());
        table.getTableHeader().setReorderingAllowed(false);
        for (int i = 0; i < WIDTHS.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(WIDTHS[i]);
        }

        // Ratings and scores are numbers, so sort them as numbers rather than as text.
        TableRowSorter<RestaurantTableModel> sorter = new TableRowSorter<>(model);
        sorter.setComparator(RATING, BY_NUMBER);
        sorter.setComparator(SCORE, BY_NUMBER);
        table.setRowSorter(sorter);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(CARD);
        return scroll;
    }

    private static final class RestaurantTableModel extends AbstractTableModel {
        private final List<RestaurantSummary> rows;

        RestaurantTableModel(List<RestaurantSummary> rows) {
            this.rows = rows;
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public Class<?> getColumnClass(int column) {
            return String.class;
        }

        @Override
        public Object getValueAt(int row, int column) {
            RestaurantSummary r = rows.get(row);
            return switch (column) {
                case NAME -> r.restaurant;
                case ADDRESS -> r.street;
                case ZIP -> r.zip;
                case CUISINE -> r.cuisine;
                case RATING -> r.rating;
                case PRICE -> price(r.priceLevel);
                case GRADE -> r.inspectionGrade;
                default -> r.inspectionScore;
            };
        }
    }

    private static final class CellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focus, row, column);
            setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
            setBackground(selected ? SELECTED : row % 2 == 0 ? CARD : STRIPE);
            setForeground(column == GRADE ? gradeColor(String.valueOf(value)) : TEXT);
            setFont(column == GRADE ? BOLD : BODY);
            setHorizontalAlignment(alignment(column));
            return this;
        }
    }

    private static final class HeaderRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focus, row, column);
            setBackground(HEADER);
            setForeground(NAVY);
            setFont(SMALL_BOLD);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 2, 0, BORDER),
                    BorderFactory.createEmptyBorder(0, 12, 0, 12)));
            setHorizontalAlignment(alignment(column));
            return this;
        }
    }

    private static int alignment(int column) {
        return switch (column) {
            case RATING, SCORE -> SwingConstants.RIGHT;
            case ZIP, PRICE, GRADE -> SwingConstants.CENTER;
            default -> SwingConstants.LEFT;
        };
    }

    private static Color gradeColor(String grade) {
        return switch (grade) {
            case "A" -> GOOD;
            case "B" -> WARN;
            case "C" -> BAD;
            default -> MUTED;
        };
    }

    // Label/value rows for a single record.
    private static JComponent details(String[][] rows) {
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setBackground(CARD);
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new Insets(6, 0, 6, 28);
        for (String[] row : rows) {
            c.gridx = 0;
            c.weightx = 0;
            grid.add(caption(row[0]), c);
            c.gridx = 1;
            c.weightx = 1;
            grid.add(valueLabel(row[1]), c);
            c.gridy++;
        }

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(CARD);
        wrap.add(grid, BorderLayout.NORTH);
        return wrap;
    }

    private static String[][] inspectionRows(Inspection i) {
        return new String[][] {
            {"Restaurant", i.restaurant},
            {"Address", i.street + ", " + i.borough + " " + i.zip},
            {"Grade", i.grade},
            {"Score", i.score},
            {"Grade date", i.gradeDate},
            {"Critical flag", i.flag},
            {"Violation", i.violation}
        };
    }

    private static String[][] summaryRows(RestaurantSummary r) {
        return new String[][] {
            {"Restaurant", r.restaurant},
            {"Address", r.street + ", " + r.zip},
            {"Cuisine", r.cuisine},
            {"Review rating", r.rating},
            {"Price", price(r.priceLevel)},
            {"Inspection grade", r.inspectionGrade},
            {"Inspection score", r.inspectionScore}
        };
    }

    private static JComponent reportView(NeighborhoodReport report) {
        JPanel tiles = new JPanel(new GridLayout(1, 4, 16, 0));
        tiles.setBackground(CARD);
        tiles.add(stat(String.valueOf(report.restaurantCount), "Restaurants"));
        tiles.add(stat(String.format("%.2f", report.averageRating), "Average review rating"));
        tiles.add(stat(report.inspectionCount == 0 ? "N/A" : String.format("%.2f", report.averageInspectionScore),
                "Average inspection score"));
        tiles.add(stat(String.format("%.2f", report.averagePriceLevel), "Average price level"));

        JPanel body = new JPanel(new BorderLayout(0, 24));
        body.setBackground(CARD);
        body.add(tiles, BorderLayout.NORTH);
        body.add(details(new String[][] {{"Most common cuisine(s)", String.join(", ", report.mostCommonCuisines)}}),
                BorderLayout.CENTER);
        return body;
    }

    private static JComponent stat(String value, String label) {
        JLabel number = new JLabel(value);
        number.setFont(STAT);
        number.setForeground(NAVY);

        JPanel tile = new JPanel(new BorderLayout(0, 4));
        tile.setBackground(STRIPE);
        tile.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1, true),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        tile.add(number, BorderLayout.NORTH);
        tile.add(caption(label), BorderLayout.SOUTH);
        return tile;
    }

    private static JComponent emptyState(String message) {
        JLabel label = new JLabel(message, SwingConstants.CENTER);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        label.setForeground(MUTED);

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(CARD);
        panel.add(label, BorderLayout.CENTER);
        return panel;
    }

    private static JLabel caption(String text) {
        JLabel label = new JLabel(text);
        label.setFont(SMALL_BOLD);
        label.setForeground(MUTED);
        return label;
    }

    private static JLabel valueLabel(String text) {
        String safe = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        JLabel label = new JLabel("<html><body style='width: 460px'>" + safe + "</body></html>");
        label.setFont(BODY);
        label.setForeground(TEXT);
        return label;
    }

    private static JComboBox<String> combo(List<String> items) {
        JComboBox<String> box = new JComboBox<>(items.toArray(new String[0]));
        box.setFont(BODY);
        box.setBackground(CARD);
        box.setBorder(fieldBorder());
        return box;
    }

    private static JTextField hintField(String hint) {
        return new HintField(hint);
    }

    // A text field that shows a grey hint while it is empty and unfocused.
    private static final class HintField extends JTextField {
        private final String hint;

        HintField(String hint) {
            super(28);
            this.hint = hint;
            setFont(BODY);
            setBorder(fieldBorder());
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty() && !hasFocus()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(HINT);
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                Insets in = getInsets();
                g2.drawString(hint, in.left, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        }
    }

    private static FlatButton searchButton() {
        return new FlatButton("Search", ACCENT);
    }

    // A rounded button. Swing's own button painting ignores background colours on some look and feels.
    private static final class FlatButton extends JButton {
        FlatButton(String text, Color fill) {
            super(text);
            setBackground(fill);
            setForeground(Color.WHITE);
            setFont(BOLD);
            setBorder(BorderFactory.createEmptyBorder(9, 20, 9, 20));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static Border fieldBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1, true),
                BorderFactory.createEmptyBorder(6, 10, 6, 10));
    }

    private static Border cardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1, true),
                BorderFactory.createEmptyBorder(16, 16, 16, 16));
    }

    private static String text(JTextField field) {
        return field.getText().trim();
    }

    private static String price(String level) {
        try {
            return "$".repeat(Integer.parseInt(level));
        } catch (NumberFormatException e) {
            return level;
        }
    }

    private static double number(String value) {
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static String plural(int count, String noun) {
        return count + " " + noun + (count == 1 ? "" : "s");
    }

    // Uses the Nimbus look and feel when it is available, which is built into the JDK.
    private static void installLookAndFeel() {
        for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
            if ("Nimbus".equals(info.getName())) {
                try {
                    UIManager.setLookAndFeel(info.getClassName());
                } catch (ReflectiveOperationException | UnsupportedLookAndFeelException e) {
                    // keep the default look and feel
                }
                return;
            }
        }
    }

    // Searches upward from the compiled classes for the folder holding the CSV files.
    private static Path findDataDirectory() {
        try {
            Path dir = Paths.get(AppGUI.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            for (; dir != null; dir = dir.getParent()) {
                if (Files.exists(dir.resolve("ratings.csv"))) {
                    return dir;
                }
            }
        } catch (URISyntaxException e) {
            // fall back to the current directory below
        }
        return Paths.get("");
    }
}
