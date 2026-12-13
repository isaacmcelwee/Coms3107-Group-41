package restaurant.ui;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.LookAndFeel;
import javax.swing.UIManager;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import restaurant.common.Inspection;
import restaurant.common.NeighborhoodReport;
import restaurant.common.RestaurantSummary;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;

class AppGUITest {
    @Test
    void unavailableNimbusLeavesExistingLookAndFeelIntact() throws Exception {
        Method install = AppGUI.class.getDeclaredMethod("installLookAndFeel");
        install.setAccessible(true);
        LookAndFeel original = UIManager.getLookAndFeel();
        try (MockedStatic<UIManager> manager = mockStatic(UIManager.class, call -> {
            if (call.getMethod().getName().equals("getInstalledLookAndFeels")) {
                return new UIManager.LookAndFeelInfo[] {new UIManager.LookAndFeelInfo("Nimbus", "missing.LookAndFeel")};
            }
            return call.callRealMethod();
        })) {
            install.invoke(null);
            assertSame(original, UIManager.getLookAndFeel());
        }
        try (MockedStatic<UIManager> manager = mockStatic(UIManager.class, call -> {
            if (call.getMethod().getName().equals("getInstalledLookAndFeels")) {
                return new UIManager.LookAndFeelInfo[0];
            }
            return call.callRealMethod();
        })) {
            install.invoke(null);
            assertSame(original, UIManager.getLookAndFeel());
        }
    }

    @Test
    void startupLoadsDataAndReportsLoadErrors() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            LookAndFeel original = UIManager.getLookAndFeel();
            AtomicInteger loads = new AtomicInteger();
            try (MockedStatic<SwingUtilities> swing = mockStatic(SwingUtilities.class, call -> {
                     if (call.getMethod().getName().equals("invokeLater")) {
                         call.<Runnable>getArgument(0).run();
                         return null;
                     }
                     return call.callRealMethod();
                 });
                 MockedStatic<JOptionPane> dialogs = mockStatic(JOptionPane.class);
                 MockedConstruction<JFrame> frames = mockConstruction(JFrame.class,
                         (frame, context) -> {
                             JPanel content = new JPanel();
                             when(frame.getContentPane()).thenReturn(content);
                         });
                 MockedConstruction<RatingReader> ratings = mockConstruction(RatingReader.class,
                         (reader, context) -> when(reader.readRatings()).thenAnswer(call -> {
                             if (loads.incrementAndGet() == 2) {
                                 throw new IllegalStateException("Data unavailable");
                             }
                             return List.of();
                         }));
                 MockedConstruction<InspectionReader> inspections = mockConstruction(InspectionReader.class,
                         (reader, context) -> when(reader.readInspections()).thenReturn(List.of()));
                 MockedConstruction<ZipCodeReader> zipCodes = mockConstruction(ZipCodeReader.class,
                         (reader, context) -> when(reader.readZipCodes()).thenReturn(List.of()))) {
                AppGUI.main(new String[0]);
                assertEquals(1, frames.constructed().size());
                verify(frames.constructed().get(0)).setVisible(true);
                assertEquals(1, ratings.constructed().size());
                assertEquals(1, inspections.constructed().size());
                assertEquals(1, zipCodes.constructed().size());
                AppGUI.main(new String[0]);
                dialogs.verify(() -> JOptionPane.showMessageDialog(null, "Data unavailable",
                        "Could not load data", JOptionPane.ERROR_MESSAGE));
            } finally {
                try {
                    UIManager.setLookAndFeel(original);
                } catch (javax.swing.UnsupportedLookAndFeelException e) {
                    throw new AssertionError(e);
                }
            }
        });
    }

    @Test
    void searchesRenderResultsAndEmptyStates() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            RestaurantProcessor processor = mock(RestaurantProcessor.class);
            RestaurantSummary summary = new RestaurantSummary("Alpha", "Main", "10001", "Pizza", "4.5", "2", "A", "10");
            Inspection inspection = new Inspection("Alpha", "Manhattan", "Main", "10001", "None", "N", "10", "A", "today");
            when(processor.getNeighborhoods()).thenReturn(List.of("Village"));
            when(processor.getCuisines()).thenReturn(List.of("Pizza"));
            when(processor.getInspectionForRestaurant("Alpha")).thenReturn(Optional.of(inspection));
            when(processor.getRestaurantInfo("Alpha")).thenReturn(Optional.of(summary));

            try (MockedConstruction<JFrame> frames = mockConstruction(JFrame.class,
                    (frame, context) -> when(frame.getContentPane()).thenReturn(new JPanel()))) {
                AppGUI app = new AppGUI(processor);
                app.show();
                assertEquals(1, frames.constructed().size());
                JPanel pages = pageArea(app);
                assertEquals(9, pages.getComponentCount());
                ArgumentCaptor<Component> sidebar = ArgumentCaptor.forClass(Component.class);
                verify(frames.constructed().get(0)).add(sidebar.capture(), eq(BorderLayout.WEST));
                components((Container) sidebar.getValue(), JButton.class).stream()
                        .filter(button -> button.getText().equals("Browse by cuisine"))
                        .findFirst().orElseThrow().doClick();
                assertTrue(pages.getComponent(8).isVisible());

                JPanel inspectionPage = (JPanel) pages.getComponent(0);
                JTextField hint = fields(inspectionPage).get(0);
                hint.setSize(200, 30);
                paint(hint);
                hint.setText("Alpha");
                paint(hint);
                hint.setText("");
                JTextField focused = spy(hint);
                doReturn(true).when(focused).hasFocus();
                paint(focused);
                JButton searchButton = components(inspectionPage, JButton.class).get(0);
                searchButton.setSize(100, 30);
                paint(searchButton);
                search(inspectionPage);
                assertTrue(labels(inspectionPage).contains("Enter a restaurant name and press Search."));
                fields(inspectionPage).get(0).setText("Missing");
                search(inspectionPage);
                assertTrue(labels(inspectionPage).contains("No inspection found for \"Missing\"."));
                fields(inspectionPage).get(0).setText("Alpha");
                fields(inspectionPage).get(0).postActionEvent();
                assertTrue(labels(inspectionPage).contains("Inspection record"));

                JPanel detailsPage = (JPanel) pages.getComponent(1);
                search(detailsPage);
                fields(detailsPage).get(0).setText("Missing");
                search(detailsPage);
                assertTrue(labels(detailsPage).contains("No restaurant named \"Missing\"."));
                fields(detailsPage).get(0).setText("Alpha");
                search(detailsPage);
                assertTrue(labels(detailsPage).contains("Restaurant details"));

                JPanel directory = (JPanel) pages.getComponent(2);
                search(directory);
                assertTrue(labels(directory).contains("No restaurants found in Village."));
                when(processor.getRestaurantsInNeighborhood("Village")).thenReturn(List.of(summary));
                search(directory);
                JTable table = components(directory, JTable.class).get(0);
                assertEquals(1, table.getRowCount());
                assertEquals("Alpha", table.getValueAt(0, 0));
                assertEquals("$$", table.getValueAt(0, 5));
                for (int col = 0; col < table.getColumnCount(); col++) {
                    table.getCellRenderer(0, col).getTableCellRendererComponent(table, table.getValueAt(0, col), false, false, 0, col);
                    table.getTableHeader().getDefaultRenderer().getTableCellRendererComponent(table, table.getColumnName(col), false, false, -1, col);
                }
                table.getRowSorter().toggleSortOrder(4);
                table.getCellRenderer(0, 6).getTableCellRendererComponent(table, "B", true, false, 0, 6);
                table.getCellRenderer(0, 6).getTableCellRendererComponent(table, "C", false, false, 0, 6);
                table.getCellRenderer(0, 6).getTableCellRendererComponent(table, "N/A", false, false, 0, 6);
                RestaurantSummary unknown = new RestaurantSummary("Beta", "Main", "10001", "Pizza", "N/A", "N/A", "N/A", "N/A");
                when(processor.getRestaurantsInNeighborhood("Village")).thenReturn(List.of(summary, unknown));
                search(directory);
                table = components(directory, JTable.class).get(0);
                assertEquals("N/A", table.getValueAt(1, 5));
                table.getCellRenderer(1, 0).getTableCellRendererComponent(table, "Beta", false, false, 1, 0);
                table.getRowSorter().toggleSortOrder(4);
                assertEquals("Beta", table.getValueAt(0, 0));

                JPanel report = (JPanel) pages.getComponent(3);
                search(report);
                assertTrue(labels(report).contains("No restaurants found in Village."));
                when(processor.getNeighborhoodReport("Village")).thenReturn(
                        new NeighborhoodReport(1, 4.5, 2, 0, 0, List.of("Pizza")),
                        new NeighborhoodReport(1, 4.5, 2, 1, 10, List.of("Pizza")));
                search(report);
                assertTrue(labels(report).contains("N/A"));
                search(report);
                assertTrue(labels(report).contains("10.00"));

                when(processor.getRestaurantsByPriceLevel("Village", 1)).thenReturn(List.of(summary));
                when(processor.getBestRestaurantsByCuisine("Village")).thenReturn(Map.of("Pizza", List.of(summary)));
                when(processor.getRestaurantsByNeighborhoodAndCuisine("Village", "Pizza")).thenReturn(List.of(summary));
                when(processor.getTopNRestaurants("Village", 4.0, "A", 2)).thenReturn(List.of(summary));
                when(processor.getRestaurantsByCuisine("Pizza")).thenReturn(Map.of("Village", List.of(summary)));
                for (int i : new int[] {4, 5, 6, 8}) {
                    JPanel page = (JPanel) pages.getComponent(i);
                    search(page);
                    assertEquals(1, components(page, JTable.class).size());
                }
                JPanel top = (JPanel) pages.getComponent(7);
                try (MockedStatic<JOptionPane> dialogs = mockStatic(JOptionPane.class)) {
                    search(top);
                    dialogs.verify(() -> JOptionPane.showMessageDialog(any(), eq("Rating must be a number between 0.0 and 5.0."), eq("Search failed"), eq(JOptionPane.ERROR_MESSAGE)));
                    fields(top).get(0).setText("4");
                    search(top);
                    dialogs.verify(() -> JOptionPane.showMessageDialog(any(), eq("N must be a positive integer."), eq("Search failed"), eq(JOptionPane.ERROR_MESSAGE)));
                    fields(top).get(1).setText("2");
                    search(top);
                }
                assertEquals(1, components(top, JTable.class).size());
                verify(processor).getTopNRestaurants("Village", 4.0, "A", 2);
            }
        });
    }

    private static void paint(Component component) {
        BufferedImage image = new BufferedImage(200, 30, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            component.paint(graphics);
        } finally {
            graphics.dispose();
        }
    }

    private static JPanel pageArea(AppGUI gui) {
        try {
            Field field = AppGUI.class.getDeclaredField("pageArea");
            field.setAccessible(true);
            return (JPanel) field.get(gui);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void search(Container page) {
        components(page, JButton.class).stream().filter(button -> button.getText().equals("Search"))
                .findFirst().orElseThrow().doClick();
    }

    private static List<JTextField> fields(Container page) {
        return components(page, JTextField.class);
    }

    private static List<String> labels(Container page) {
        return components(page, JLabel.class).stream().map(JLabel::getText).toList();
    }

    private static <T extends Component> List<T> components(Container root, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (Component child : root.getComponents()) {
            if (type.isInstance(child)) {
                found.add(type.cast(child));
            }
            if (child instanceof Container container) {
                found.addAll(components(container, type));
            }
        }
        return found;
    }
}
