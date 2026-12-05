package interface_adapter.wardrobe;

import use_case.add_clothing.AddClothingInputBoundary;
import javax.swing.SwingWorker;
import java.util.List;

/** Serialize requests and run storage/file work off the Swing event thread. */
public final class WardrobeController {
    private final AddClothingInputBoundary input;
    private final WardrobeViewModel model;
    private boolean busy;

    public WardrobeController(AddClothingInputBoundary input, WardrobeViewModel model) {
        this.input = input; this.model = model;
    }
    public void load() { submit(input::load); }
    public void createTag(String name) { submit(() -> input.createTag(name)); }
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
    private void submit(Runnable action) {
        if (busy) return;
        busy = true;
        model.setBusy(true);
        new SwingWorker<Void, Void>() {
            protected Void doInBackground() { action.run(); return null; }
            protected void done() {
                try { get(); }
                catch (Exception ex) { model.showError("Unexpected error. Please retry."); }
                finally { busy = false; model.setBusy(false); }
            }
        }.execute();
    }
}
