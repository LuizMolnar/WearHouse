package interface_adapter.wardrobe;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.wardrobe.WardrobeInputBoundary;

import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WardrobeControllerTest {
    private FakeInput input;
    private WardrobeViewModel model;
    private WardrobeController controller;
    private List<String> events;
    private CountDownLatch finished;

    @BeforeEach
    void setUp() {
        input = new FakeInput();
        model = new WardrobeViewModel();
        controller = new WardrobeController(input, model);
        events = Collections.synchronizedList(new ArrayList<>());
        finished = new CountDownLatch(1);
        model.addListener(e -> {
            events.add(e.getPropertyName() + ":" + e.getNewValue());
            if (e.getPropertyName().equals("busy") && Boolean.FALSE.equals(e.getNewValue())) {
                finished.countDown();
            }
        });
    }

    /** Runs the controller call on the event thread, like the real UI, then waits for it to finish. */
    private void runAndWait(Runnable action) throws Exception {
        SwingUtilities.invokeAndWait(action);
        assertTrue(finished.await(5, TimeUnit.SECONDS), "controller never became idle");
    }

    @Test
    void loadDelegatesToUseCaseAndTogglesBusy() throws Exception {
        runAndWait(controller::load);

        assertEquals(List.of("load"), input.calls);
        assertEquals(List.of("busy:true", "busy:false"), events);
    }

    @Test
    void createTagDelegates() throws Exception {
        runAndWait(() -> controller.createTag("Summer"));

        assertEquals(List.of("createTag:Summer"), input.calls);
    }

    @Test
    void addClothingDelegatesWithTags() throws Exception {
        runAndWait(() -> controller.addClothing("Cap", "HAT", "cap.png", List.of("t1", "t2")));

        assertEquals(List.of("add:Cap|HAT|cap.png|[t1, t2]"), input.calls);
    }

    @Test
    void editClothingDelegatesWithTags() throws Exception {
        runAndWait(() -> controller.editClothing("id-1", "Cap", "HAT", "new.png", List.of("t1")));

        assertEquals(List.of("edit:id-1|Cap|HAT|new.png|[t1]"), input.calls);
    }

    @Test
    void deleteClothingDelegates() throws Exception {
        runAndWait(() -> controller.deleteClothing("id-1"));

        assertEquals(List.of("delete:id-1"), input.calls);
    }

    @Test
    void ignoresNewRequestsWhileOneIsRunning() throws Exception {
        input.gate = new CountDownLatch(1);

        SwingUtilities.invokeAndWait(() -> {
            controller.load();
            controller.deleteClothing("id-1");   // dropped: controller is busy
        });
        input.gate.countDown();
        assertTrue(finished.await(5, TimeUnit.SECONDS), "controller never became idle");

        assertEquals(List.of("load"), input.calls);
    }

    @Test
    void filterDelegates() throws Exception {
        runAndWait(() -> controller.filterClothing("cap", "HAT", "t1"));

        assertEquals(List.of("filter:cap|HAT|t1"), input.calls);
    }

    @Test
    void filterRequestsMadeWhileBusyAreCoalescedToTheLatest() throws Exception {
        input.gate = new CountDownLatch(1);

        SwingUtilities.invokeAndWait(() -> {
            controller.load();                              // runs and waits on the gate
            controller.filterClothing("c", null, null);     // superseded
            controller.filterClothing("cap", null, null);   // remembered, run afterwards
        });
        input.gate.countDown();
        assertTrue(finished.await(5, TimeUnit.SECONDS), "controller never became idle");
        // The remembered filter starts after the first run ends; wait for it to be recorded.
        for (int i = 0; i < 100 && input.calls.size() < 2; i++) {
            Thread.sleep(50);
        }

        assertEquals(List.of("load", "filter:cap|null|null"), input.calls);
    }

    @Test
    void unexpectedFailureShowsErrorAndFreesTheController() throws Exception {
        input.failure = new IllegalStateException("boom");

        runAndWait(controller::load);

        assertEquals(List.of("busy:true", "error:Unexpected error. Please retry.", "busy:false"),
                events);

        // The controller must accept new work after a failure.
        input.failure = null;
        finished = new CountDownLatch(1);
        runAndWait(() -> controller.deleteClothing("id-1"));
        assertEquals(List.of("delete:id-1"), input.calls);
    }

    private static final class FakeInput implements WardrobeInputBoundary {
        final List<String> calls = Collections.synchronizedList(new ArrayList<>());
        volatile CountDownLatch gate;
        volatile RuntimeException failure;

        private void record(String call) {
            if (failure != null) {
                throw failure;
            }
            calls.add(call);
        }

        @Override public void load() {
            CountDownLatch g = gate;
            if (g != null) {
                try {
                    g.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }
            record("load");
        }
        @Override public void addClothing(String name, String type, String path, List<String> tagIds) {
            record("add:" + name + "|" + type + "|" + path + "|" + tagIds);
        }
        @Override public void editClothing(String id, String name, String type, String path,
                                           List<String> tagIds) {
            record("edit:" + id + "|" + name + "|" + type + "|" + path + "|" + tagIds);
        }
        @Override public void deleteClothing(String id) {
            record("delete:" + id);
        }

        @Override public void createTag(String name) {
            record("createTag:" + name);
        }
        @Override public void filterClothing(String query, String type, String tagId) {
            record("filter:" + query + "|" + type + "|" + tagId);
        }
    }
}
