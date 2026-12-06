package interface_adapter.wardrobe;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.wardrobe.WardrobeOutputData;

import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class WardrobePresenterTest {
    private WardrobeViewModel model;
    private WardrobePresenter presenter;
    private List<String> events;
    private final WardrobeOutputData data =
            new WardrobeOutputData(List.of(), List.of(), 0, "", false, false);

    @BeforeEach
    void setUp() {
        model = new WardrobeViewModel();
        presenter = new WardrobePresenter(model);
        events = new ArrayList<>();
        model.addListener(e -> events.add(e.getPropertyName() + ":" + e.getNewValue()));
    }

    private static void flushEventThread() throws Exception {
        SwingUtilities.invokeAndWait(() -> { });
    }

    @Test
    void presentOnEventThreadUpdatesStateImmediately() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            presenter.present(data);
            assertSame(data, model.getState());
        });
        assertEquals(1, events.size());
    }

    @Test
    void presentFromBackgroundThreadIsMovedToEventThread() throws Exception {
        presenter.present(data);
        flushEventThread();

        assertSame(data, model.getState());
        assertEquals(1, events.size());
        assertEquals("state:" + data, events.get(0));
    }

    @Test
    void presentErrorOnEventThreadFiresErrorImmediately() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            presenter.presentError("boom");
            assertEquals(List.of("error:boom"), events);
        });
        assertNull(model.getState());
    }

    @Test
    void presentErrorFromBackgroundThreadIsMovedToEventThread() throws Exception {
        presenter.presentError("boom");
        flushEventThread();

        assertEquals(List.of("error:boom"), events);
    }
}
