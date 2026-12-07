package interface_adapter.clothing_usage;

import use_case.check_clothing_usage.CheckClothingUsageInputBoundary;

import javax.swing.SwingWorker;

/** Runs the usage check off the Swing event thread (it reads the database). */
public final class ClothingUsageController {
    private final CheckClothingUsageInputBoundary input;
    private final ClothingUsageViewModel model;
    private boolean busy;

    public ClothingUsageController(CheckClothingUsageInputBoundary input, ClothingUsageViewModel model) {
        this.input = input;
        this.model = model;
    }

    /** Call when the user presses Delete; show the confirmation when "usage" fires. */
    public void checkUsage(String clothingId) {
        if (busy) {
            return;
        }
        busy = true;
        model.setBusy(true);
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                input.checkUsage(clothingId);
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
