package interface_adapter.clothing_usage;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/**
 * Result of the "is this item used in outfits?" check. Views listen for "usage", "error"
 * and "busy"; on "usage" they show the delete confirmation for {@link #getClothingId()}.
 */
public final class ClothingUsageViewModel {
    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
    private String clothingId = "";
    private boolean inUse;
    private String warning = "";

    public String getClothingId() {
        return clothingId;
    }

    public boolean isInUse() {
        return inUse;
    }

    /** Text to add to the delete confirmation; empty when no outfit uses the item. */
    public String getWarning() {
        return warning;
    }

    public void setUsage(String clothingId, boolean inUse, String warning) {
        this.clothingId = clothingId;
        this.inUse = inUse;
        this.warning = warning;
        changes.firePropertyChange("usage", null, clothingId);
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
