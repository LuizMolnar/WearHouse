package use_case.wardrobe;

public interface WardrobeOutputBoundary {
    void present(WardrobeOutputData data);
    void presentError(String message);
}
