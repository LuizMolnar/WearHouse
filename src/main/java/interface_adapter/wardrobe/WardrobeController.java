package interface_adapter.wardrobe;

import use_case.wardrobe.WardrobeInputBoundary;
import javax.swing.SwingWorker;
import java.util.List;

/** Serialize requests and run storage/file work off the Swing event thread. */
public final class WardrobeController {
    private final WardrobeInputBoundary input;
    private final WardrobeViewModel model;
    private boolean busy;
    private Runnable pendingFilter;   // latest filter request made while busy

    public WardrobeController(WardrobeInputBoundary input, WardrobeViewModel model) {
        this.input = input; this.model = model;
    }
    public void load() {
        submit(input::load);
    }

    public void createTag(String name) {
        submit(() -> input.createTag(name));
    }
    public void addClothing(String name, String type, String imagePath, List<String> tagIds) {
        List<String> tagSnapshot = List.copyOf(tagIds);
        submit(() -> input.addClothing(name, type, imagePath, tagSnapshot));
    }
    public void editClothing(String clothingId, String name, String type, String newImagePath,
                             List<String> tagIds) {
        List<String> tagSnapshot = List.copyOf(tagIds);
        submit(() -> input.editClothing(clothingId, name, type, newImagePath, tagSnapshot));
    }
    public void deleteClothing(String clothingId) {
        submit(() -> input.deleteClothing(clothingId));
    }
    /**
     * Filtering fires on every keystroke, so a request made while another is running is
     * remembered (only the latest one) and run afterwards instead of being dropped.
     */
    public void filterClothing(String query, String type, String tagId) {
        Runnable action = () -> input.filterClothing(query, type, tagId);
        if (busy) {
            pendingFilter = action;
            return;
        }
        submit(action);
    }
    private void submit(Runnable action) {
        if (busy) {
            return;
        }
        busy = true;
        model.setBusy(true);
        new SwingWorker<Void, Void>() {
            protected Void doInBackground() {
                action.run();
                return null;
            }

            protected void done() {
                try {
                    get();
                } catch (Exception ex) {
                    model.showError("Unexpected error. Please retry.");
                } finally {
                    busy = false;
                    model.setBusy(false);
                    Runnable next = pendingFilter;
                    pendingFilter = null;
                    if (next != null) {
                        submit(next);
                    }
                }
            }
        }.execute();
    }
}
