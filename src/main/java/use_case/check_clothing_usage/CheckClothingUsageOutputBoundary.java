package use_case.check_clothing_usage;

public interface CheckClothingUsageOutputBoundary {
    void present(CheckClothingUsageOutputData data);

    void presentError(String message);
}
