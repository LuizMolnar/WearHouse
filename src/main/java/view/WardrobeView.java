package view;

import interface_adapter.clothing_usage.ClothingUsageController;
import interface_adapter.clothing_usage.ClothingUsageViewModel;
import interface_adapter.wardrobe.WardrobeController;
import interface_adapter.wardrobe.WardrobeViewModel;
import use_case.wardrobe.WardrobeOutputData;
import use_case.outfit.OutfitOutputData.ClothingData;
import use_case.outfit.OutfitOutputData.TagData;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** Wardrobe page: grid of saved clothing with search, type/tag filters, and per-item edit buttons. */
public final class WardrobeView extends JPanel {
    private static final String ALL_TAGS = "All tags";

    private final JPanel grid = new JPanel(new GridLayout(0, 4, 10, 10));
    private final JPanel gridHolder = new JPanel(new BorderLayout());
    private final JTextField search = new JTextField(14);
    private final JComboBox<String> typeFilter = new JComboBox<>(
            new String[]{"All types", "HAT", "TOP", "BOTTOM", "SHOES"});
    private final JComboBox<String> tagFilter = new JComboBox<>(new String[]{ALL_TAGS});
    private final JButton add = new JButton("Add Clothing");
    private final JLabel status = new JLabel("Loading...");
    private final List<JButton> editButtons = new ArrayList<>();
    private final WardrobeController controller;
    private final WardrobeViewModel model;
    private final ClothingUsageViewModel usageModel;
    private final ClothingUsageController usageController;
    private boolean busy;
    private boolean updatingTagFilter;

    public WardrobeView(WardrobeController controller, WardrobeViewModel model,
                        ClothingUsageViewModel usageModel, ClothingUsageController usageController) {
        this.controller = controller;
        this.model = model;
        this.usageModel = usageModel;
        this.usageController = usageController;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        toolbar.add(new JLabel("Wardrobe"));
        toolbar.add(new JLabel("Search:"));
        toolbar.add(search);
        toolbar.add(new JLabel("Type:"));
        toolbar.add(typeFilter);
        toolbar.add(new JLabel("Tag:"));
        toolbar.add(tagFilter);
        toolbar.add(add);
        add(toolbar, BorderLayout.NORTH);

        gridHolder.add(grid, BorderLayout.NORTH);
        add(new JScrollPane(gridHolder), BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        add.setEnabled(false);

        add.addActionListener(e -> new AddClothingDialog(
                SwingUtilities.getWindowAncestor(this), controller, model).setVisible(true));
        // The view only reports what the user chose; the use case decides what matches.
        typeFilter.addActionListener(e -> requestFilter());
        tagFilter.addActionListener(e -> {
            if (!updatingTagFilter) {
                requestFilter();
            }
        });
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                requestFilter();
            }

            public void removeUpdate(DocumentEvent e) {
                requestFilter();
            }

            public void changedUpdate(DocumentEvent e) {
                requestFilter();
            }
        });

        model.addListener(event -> {
            switch (event.getPropertyName()) {
                case "state":
                    refreshTagFilter(model.getState().tags);
                    render();
                    break;
                case "error":
                    showError((String) event.getNewValue());
                    break;
                case "busy":
                    busy = (Boolean) event.getNewValue();
                    add.setEnabled(!busy && model.getState() != null);
                    editButtons.forEach(b -> b.setEnabled(!busy));
                    break;
                default: break;
            }
        });
    }

    private void showError(String message) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        Component parent = owner;
        if (owner != null) {
            for (Window child : owner.getOwnedWindows()) {
                if (child.isVisible()) {
                    parent = child;
                }
            }
        }
        JOptionPane.showMessageDialog(parent, message,
                "Unable to complete request", JOptionPane.ERROR_MESSAGE);
    }

    /** Sends the current search text, type and tag choices to the use case. */
    private void requestFilter() {
        WardrobeOutputData state = model.getState();
        if (state == null) {
            return;   // nothing loaded yet
        }
        String selectedType = (String) typeFilter.getSelectedItem();
        String type = selectedType == null || selectedType.equals("All types") ? null : selectedType;
        String selectedTag = (String) tagFilter.getSelectedItem();
        String tagId = selectedTag == null || selectedTag.equals(ALL_TAGS)
                ? null
                : state.tags.stream().filter(t -> t.name.equals(selectedTag))
                .map(t -> t.id).findFirst().orElse(null);
        controller.filterClothing(search.getText(), type, tagId);
    }

    /** Rebuilds the tag dropdown from the latest tags, keeping the current choice if it still exists. */
    private void refreshTagFilter(List<TagData> tags) {
        Object previous = tagFilter.getSelectedItem();
        updatingTagFilter = true;
        try {
            tagFilter.removeAllItems();
            tagFilter.addItem(ALL_TAGS);
            for (TagData tag : tags) {
                tagFilter.addItem(tag.name);
            }
            if (previous != null) {
                tagFilter.setSelectedItem(previous);
            }
        } finally {
            updatingTagFilter = false;
        }
    }

    private JPanel buildCard(ClothingData item, List<TagData> allTags) {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBorder(BorderFactory.createTitledBorder(item.category));

        JButton edit = new JButton("Edit");
        edit.setMargin(new Insets(1, 6, 1, 6));
        edit.setFocusable(false);
        edit.setEnabled(!busy);
        edit.addActionListener(e -> new EditClothingDialog(
                SwingUtilities.getWindowAncestor(this), controller, model,
                usageModel, usageController, item).setVisible(true));
        editButtons.add(edit);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        top.add(edit);
        wrapper.add(top, BorderLayout.NORTH);
        wrapper.add(new ClothingCardPanel(item), BorderLayout.CENTER);

        List<String> tagNames = allTags.stream().filter(t -> item.tagIds.contains(t.id))
                .map(t -> t.name).collect(Collectors.toList());
        if (!tagNames.isEmpty()) {
            JLabel tagLabel = new JLabel("Tags: " + String.join(", ", tagNames),
                    SwingConstants.CENTER);
            tagLabel.setFont(tagLabel.getFont().deriveFont(Font.ITALIC, 11f));
            wrapper.add(tagLabel, BorderLayout.SOUTH);
        }
        return wrapper;
    }

    private void render() {
        WardrobeOutputData state = model.getState();
        if (state == null) {
            return;
        }
        grid.removeAll();
        editButtons.clear();
        if (state.totalClothing == 0) {
            grid.setLayout(new FlowLayout(FlowLayout.LEFT));
            grid.add(new JLabel("Your wardrobe is empty. Click \"Add Clothing\" to add your first item!"));
        } else if (state.clothing.isEmpty()) {
            grid.setLayout(new FlowLayout(FlowLayout.LEFT));
            grid.add(new JLabel("No matching items"));
        } else {
            grid.setLayout(new GridLayout(0, 4, 10, 10));
            // state.clothing already holds only the items that match the filter.
            for (ClothingData item : state.clothing) {
                grid.add(buildCard(item, state.tags));
            }
            // Keep a lone card from stretching across the whole grid.
            while (grid.getComponentCount() < 4) {
                grid.add(new JPanel());
            }
        }
        String count = state.clothing.size() == state.totalClothing
                ? state.totalClothing + " item(s) in your wardrobe"
                : state.clothing.size() + " of " + state.totalClothing + " item(s) shown";
        status.setText(state.message.isBlank() ? count : state.message);
        add.setEnabled(!busy);
        grid.revalidate(); grid.repaint();
    }
}
