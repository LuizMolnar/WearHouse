package interface_adapter.outfit;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import use_case.outfit.OutfitInputBoundary;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OutfitControllerTest {
    @Test
    void keepsOnlyLatestPendingSearch() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch finished = new CountDownLatch(1);
        List<String> calls = new CopyOnWriteArrayList<>();
        OutfitInputBoundary input = (OutfitInputBoundary) Proxy.newProxyInstance(
                OutfitInputBoundary.class.getClassLoader(), new Class<?>[]{OutfitInputBoundary.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("filterOutfits")) {
                        String query = (String) args[0];
                        calls.add(query);
                        if (query.equals("first")) {
                            started.countDown();
                            if (!release.await(5, TimeUnit.SECONDS)) {
                                throw new AssertionError("Search was not released");
                            }
                        } else if (query.equals("latest")) {
                            finished.countDown();
                        }
                    }
                    return null;
                });
        OutfitController controller = new OutfitController(input, new OutfitViewModel());
        SwingUtilities.invokeAndWait(() -> controller.filterOutfits("first", null));
        try {
            assertTrue(started.await(5, TimeUnit.SECONDS));
            SwingUtilities.invokeAndWait(() -> {
                controller.filterOutfits("discarded", null);
                controller.filterOutfits("latest", "school");
            });
        } finally {
            release.countDown();
        }
        assertTrue(finished.await(5, TimeUnit.SECONDS));
        assertEquals(List.of("first", "latest"), calls);
    }
}
