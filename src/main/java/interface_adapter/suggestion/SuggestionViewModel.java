package interface_adapter.suggestion;

import use_case.suggest_clothing.SuggestClothingOutputData;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/** Holds the latest ranked column; views listen for "state", "error" and "busy". */
public final class SuggestionViewModel {
    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
    private SuggestClothingOutputData state;

    public SuggestClothingOutputData getState() {
        return state;
    }

    public void setState(SuggestClothingOutputData state) {
        this.state = state;
        changes.firePropertyChange("state", null, state);
    }

    public void showError(String message) {
        changes.firePropertyChange("error", null, message);
    }

    public void setBusy(boolean busy) {
        changes.firePropertyChange("busy", null, busy);
    }

    public void addListener(PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    public void removeListener(PropertyChangeListener listener) {
        changes.removePropertyChangeListener(listener);
    }
}
