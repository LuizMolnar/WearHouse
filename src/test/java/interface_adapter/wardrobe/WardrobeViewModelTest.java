package interface_adapter.wardrobe;

import org.junit.jupiter.api.Test;
import use_case.wardrobe.WardrobeOutputData;

import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class WardrobeViewModelTest {

    @Test
    void stateStartsEmptyAndFiresWhenSet() {
        WardrobeViewModel model = new WardrobeViewModel();
        List<String> events = new ArrayList<>();
        model.addListener(e -> events.add(e.getPropertyName()));
        assertNull(model.getState());

        WardrobeOutputData data = new WardrobeOutputData(List.of(), List.of(), 0, "hi", false, false);
        model.setState(data);

        assertSame(data, model.getState());
        assertEquals(List.of("state"), events);
    }

    @Test
    void errorAndBusyAreFiredWithTheirValues() {
        WardrobeViewModel model = new WardrobeViewModel();
        List<String> events = new ArrayList<>();
        model.addListener(e -> events.add(e.getPropertyName() + ":" + e.getNewValue()));

        model.showError("oops");
        model.setBusy(true);
        model.setBusy(false);

        assertEquals(List.of("error:oops", "busy:true", "busy:false"), events);
    }

    @Test
    void removedListenerNoLongerReceivesEvents() {
        WardrobeViewModel model = new WardrobeViewModel();
        List<String> events = new ArrayList<>();
        PropertyChangeListener listener = e -> events.add(e.getPropertyName());
        model.addListener(listener);
        model.showError("one");

        model.removeListener(listener);
        model.showError("two");

        assertEquals(1, events.size());
    }
}
