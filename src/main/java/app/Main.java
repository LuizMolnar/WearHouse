package app;

import data_access.LegacyWardrobeMigration;
import data_access.LocalImageStore;
import data_access.SqliteDatabase;
import data_access.SqliteRepository;
import interface_adapter.outfit.OutfitController;
import interface_adapter.outfit.OutfitPresenter;
import interface_adapter.outfit.OutfitViewModel;
import interface_adapter.suggestion.SuggestionController;
import interface_adapter.suggestion.SuggestionPresenter;
import interface_adapter.suggestion.SuggestionViewModel;
import interface_adapter.wardrobe.WardrobeController;
import interface_adapter.wardrobe.WardrobePresenter;
import interface_adapter.wardrobe.WardrobeViewModel;
import interface_adapter.clothing_usage.ClothingUsageController;
import interface_adapter.clothing_usage.ClothingUsagePresenter;
import interface_adapter.clothing_usage.ClothingUsageViewModel;
import use_case.check_clothing_usage.CheckClothingUsageInputBoundary;
import use_case.check_clothing_usage.CheckClothingUsageInteractor;
import use_case.outfit.OutfitInputBoundary;
import use_case.outfit.OutfitInteractor;
import use_case.suggest_clothing.SuggestClothingInputBoundary;
import use_case.suggest_clothing.SuggestClothingInteractor;
import use_case.wardrobe.WardrobeInputBoundary;
import use_case.wardrobe.WardrobeInteractor;
import view.OutfitView;
import view.WardrobeView;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import java.nio.file.Path;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        // Contact the API (GET /v1/info) before any window opens, so the UI never waits on it.
        ModelServices models;
        try {
            models = ModelServices.fromEnvironment(System.getenv());
        } catch (RuntimeException ex) {
            showStartupError("Could not connect to the Wear House API.\n" + ex.getMessage()
                    + "\n\nStart the API server, or unset " + ModelServices.API_URL_VARIABLE
                    + " to run without it.");
            return;
        }
        SwingUtilities.invokeLater(() -> start(models));
    }

    private static void start(ModelServices models) {
        Path databaseFile = Path.of("data", "wardrobe.db");
        SqliteRepository repository;
        try {
            LegacyWardrobeMigration.apply(databaseFile, models.getEmbedder(), models.getEmbeddingModelId());
            repository = new SqliteRepository(new SqliteDatabase(databaseFile, models.getEmbeddingModelId()));
        } catch (RuntimeException ex) {
            showStartupError("Could not open the wardrobe database.\n" + ex.getMessage());
            return;
        }

        // Wardrobe use case (add / edit / delete / tags / filter)
        WardrobeViewModel wardrobeModel = new WardrobeViewModel();
        WardrobePresenter wardrobePresenter = new WardrobePresenter(wardrobeModel);
        WardrobeInputBoundary wardrobe = new WardrobeInteractor(repository, models.getBackgroundRemover(),
                new LocalImageStore(Path.of("wardrobe_images")), models.getEmbedder(), wardrobePresenter);
        WardrobeController wardrobeController = new WardrobeController(wardrobe, wardrobeModel);

        // Outfit use case (UC3)
        OutfitViewModel outfitModel = new OutfitViewModel();
        OutfitPresenter outfitPresenter = new OutfitPresenter(outfitModel);
        OutfitInputBoundary outfitInteractor = new OutfitInteractor(repository, outfitPresenter);
        OutfitController outfitController = new OutfitController(outfitInteractor, outfitModel);

        // Suggest clothing use case (UC4)
        // TODO: Pass the suggestionModel and suggestionController into the outfit editor.
        SuggestionViewModel suggestionModel = new SuggestionViewModel();
        SuggestClothingInputBoundary suggestInteractor = new SuggestClothingInteractor(
                repository, models.getScorer(), new SuggestionPresenter(suggestionModel));
        SuggestionController suggestionController = new SuggestionController(suggestInteractor, suggestionModel);
        // For delete warning: which outfits use the item that user wants to delete
        // TODO: Pass the usageModel and usageController into the outfit editor.
        ClothingUsageViewModel usageModel = new ClothingUsageViewModel();
        CheckClothingUsageInputBoundary usageInteractor = new CheckClothingUsageInteractor(
                repository, new ClothingUsagePresenter(usageModel));
        ClothingUsageController usageController = new ClothingUsageController(usageInteractor, usageModel);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Wardrobe", new WardrobeView(wardrobeController, wardrobeModel));
        tabs.addTab("Outfits", new OutfitView(outfitController, outfitModel));
        // Outfits tab needs to see clothing that was just added.
        tabs.addChangeListener(e -> {
            if (tabs.getSelectedIndex() == 1) {
                outfitController.load(null);
            }
        });

        JFrame frame = new JFrame("Wear House (" + models.getDescription() + ")");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(tabs);
        frame.setSize(1000, 700);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        wardrobeController.load();
        outfitController.load(null);
    }

    private static void showStartupError(String message) {
        JOptionPane.showMessageDialog(null, message, "Wear House", JOptionPane.ERROR_MESSAGE);
    }
}
