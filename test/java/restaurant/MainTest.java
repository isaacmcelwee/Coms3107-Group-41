package restaurant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.security.SecureClassLoader;
import java.security.cert.Certificate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.ui.UI;
import restaurant.ui.AppGUI;

class MainTest {
    @Test
    void dataDirectoryFallsBackWhenNoCsvIsFoundOrLocationIsInvalid() throws Exception {
        for (Class<?> entry : List.of(Main.class, AppGUI.class)) {
            Method normal = entry.getDeclaredMethod("findDataDirectory");
            normal.setAccessible(true);
            try (MockedStatic<Files> files = mockStatic(Files.class, call -> {
                if (call.getMethod().getName().equals("exists")) {
                    return false;
                }
                return call.callRealMethod();
            })) {
                assertEquals(Path.of(""), normal.invoke(null));
            }

            try (InputStream stream = entry.getResourceAsStream(entry.getSimpleName() + ".class")) {
                assertNotNull(stream);
                byte[] bytes = stream.readAllBytes();
                ClassLoader loader = new SecureClassLoader(entry.getClassLoader()) {
                    @Override
                    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                        if (!name.equals(entry.getName())) {
                            return super.loadClass(name, resolve);
                        }
                        Class<?> loaded = findLoadedClass(name);
                        if (loaded == null) {
                            try {
                                CodeSource source = new CodeSource(new URL("file:/invalid path"), (Certificate[]) null);
                                loaded = defineClass(name, bytes, 0, bytes.length, source);
                            } catch (java.net.MalformedURLException e) {
                                throw new ClassNotFoundException(name, e);
                            }
                        }
                        if (resolve) {
                            resolveClass(loaded);
                        }
                        return loaded;
                    }
                };
                Method malformed = loader.loadClass(entry.getName()).getDeclaredMethod("findDataDirectory");
                malformed.setAccessible(true);
                assertEquals(Path.of(""), malformed.invoke(null));
            }
        }
    }

    @Test
    void loadsCsvFilesAndStartsConsole() {
        assertNotNull(new Main());
        try (MockedConstruction<InspectionReader> inspections = mockConstruction(InspectionReader.class,
                     (reader, context) -> {
                         assertTrue(context.arguments().get(0).toString().endsWith("inspections.csv"));
                         when(reader.readInspections()).thenReturn(List.of());
                     });
             MockedConstruction<RatingReader> ratings = mockConstruction(RatingReader.class,
                     (reader, context) -> {
                         assertTrue(context.arguments().get(0).toString().endsWith("ratings.csv"));
                         when(reader.readRatings()).thenReturn(List.of());
                     });
             MockedConstruction<ZipCodeReader> zipCodes = mockConstruction(ZipCodeReader.class,
                     (reader, context) -> {
                         assertTrue(context.arguments().get(0).toString().endsWith("nyc-zip-codes.csv"));
                         when(reader.readZipCodes()).thenReturn(List.of());
                     });
             MockedConstruction<UI> consoles = mockConstruction(UI.class)) {
            Main.main(new String[0]);
            assertEquals(1, inspections.constructed().size());
            assertEquals(1, ratings.constructed().size());
            assertEquals(1, zipCodes.constructed().size());
            assertEquals(1, consoles.constructed().size());
            verify(consoles.constructed().get(0)).start();
        }
    }
}
