package interface_adapter.suggestion;

import use_case.suggest_clothing.SuggestClothingOutputBoundary;
import use_case.suggest_clothing.SuggestClothingOutputData;

import javax.swing.SwingUtilities;

public final class SuggestionPresenter implements SuggestClothingOutputBoundary {
    private final SuggestionViewModel model;

    public SuggestionPresenter(SuggestionViewModel model) {
        this.model = model;
    }

    @Override public void present(SuggestClothingOutputData data) {
        onUi(() -> model.setState(data));
    }

    @Override public void presentError(String message) {
        onUi(() -> model.showError(message));
    }

    private void onUi(Runnable action) {
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
        } else {
            SwingUtilities.invokeLater(action);
        }
    }
}
