package app;

import data_access.FakeClothingEmbedder;
import data_access.LegacyWardrobeMigration;
import data_access.LocalImageStore;
import data_access.SqliteDatabase;
import data_access.SqliteRepository;
import interface_adapter.outfit.*;
import interface_adapter.wardrobe.*;
import use_case.outfit.*;
import use_case.wardrobe.*;
import view.OutfitView;
import view.WardrobeView;
import javax.swing.*;
import java.nio.file.Path;

public final class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Path databaseFile = Path.of("data", "wardrobe.db");
            FakeClothingEmbedder embedder = new FakeClothingEmbedder();
            LegacyWardrobeMigration.apply(databaseFile, embedder, FakeClothingEmbedder.MODEL_ID);
            SqliteRepository repository = new SqliteRepository(
                    new SqliteDatabase(databaseFile, FakeClothingEmbedder.MODEL_ID));

            // Wardrobe use case (add / edit / delete / tags / filter)
            WardrobeViewModel wardrobeModel = new WardrobeViewModel();
            WardrobePresenter wardrobePresenter = new WardrobePresenter(wardrobeModel);
            WardrobeInputBoundary wardrobe = new WardrobeInteractor(
                    repository, new LocalImageStore(Path.of("wardrobe_images")),
                    embedder, wardrobePresenter);
            WardrobeController wardrobeController = new WardrobeController(wardrobe, wardrobeModel);

            // Outfit use case (UC3)
            OutfitViewModel outfitModel = new OutfitViewModel();
            OutfitPresenter outfitPresenter = new OutfitPresenter(outfitModel);
            OutfitInputBoundary outfitInteractor = new OutfitInteractor(repository, outfitPresenter);
            OutfitController outfitController = new OutfitController(outfitInteractor, outfitModel);

            JTabbedPane tabs = new JTabbedPane();
            tabs.addTab("Wardrobe", new WardrobeView(wardrobeController, wardrobeModel));
            tabs.addTab("Outfits", new OutfitView(outfitController, outfitModel));
            // Outfits tab needs to see clothing that was just added.
            tabs.addChangeListener(e -> {
                if (tabs.getSelectedIndex() == 1) outfitController.load(null);
            });

            JFrame frame = new JFrame("Wear House");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(tabs);
            frame.setSize(1000, 700);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            wardrobeController.load();
            outfitController.load(null);
        });
    }
}
