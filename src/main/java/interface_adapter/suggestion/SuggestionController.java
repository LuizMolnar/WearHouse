package interface_adapter.suggestion;

import use_case.suggest_clothing.SuggestClothingInputBoundary;

import javax.swing.SwingWorker;
import java.util.List;

/** Runs suggestions off the Swing event thread: scoring may call the web API later. */
public final class SuggestionController {
    private final SuggestClothingInputBoundary input;
    private final SuggestionViewModel model;
    private boolean busy;

    public SuggestionController(SuggestClothingInputBoundary input, SuggestionViewModel model) {
        this.input = input;
        this.model = model;
    }

    /**
     * @param selectedIds ids of the items currently in the outfit
     * @param targetType  the column to rank, e.g. "BOTTOM"
     */
    public void suggest(List<String> selectedIds, String targetType) {
        List<String> snapshot = List.copyOf(selectedIds);
        submit(() -> input.suggest(snapshot, targetType));
    }

    private void submit(Runnable action) {
        if (busy) {
            return;
        }
        busy = true;
        model.setBusy(true);
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                action.run();
                return null;
            }

            @Override protected void done() {
                try {
                    get();
                } catch (Exception ex) {
                    model.showError("Unexpected error. Please retry.");
                } finally {
                    busy = false;
                    model.setBusy(false);
                }
            }
        }.execute();
    }
}
