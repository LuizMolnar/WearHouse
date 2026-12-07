package use_case.suggest_clothing;

public interface SuggestClothingOutputBoundary {
    void present(SuggestClothingOutputData data);

    void presentError(String message);
}
