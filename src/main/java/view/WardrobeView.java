package view;

import interface_adapter.wardrobe.WardrobeController;
import interface_adapter.wardrobe.WardrobeViewModel;
import use_case.add_clothing.WardrobeOutputData;
import use_case.outfit.OutfitOutputData.ClothingData;
import use_case.outfit.OutfitOutputData.TagData;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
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
    private boolean busy;
    private boolean updatingTagFilter;

    public WardrobeView(WardrobeController controller, WardrobeViewModel model) {
        this.controller = controller; this.model = model;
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
        typeFilter.addActionListener(e -> render());
        tagFilter.addActionListener(e -> { if (!updatingTagFilter) render(); });
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { render(); }
            public void removeUpdate(DocumentEvent e) { render(); }
            public void changedUpdate(DocumentEvent e) { render(); }
        });

        model.addListener(event -> {
            switch (event.getPropertyName()) {
                case "state":
                    refreshTagFilter(model.getState().tags);
                    render();
                    break;
                case "error":
                    Window owner = SwingUtilities.getWindowAncestor(this);
                    Component parent = owner;
                    if (owner != null) {
                        for (Window child : owner.getOwnedWindows()) {
                            if (child.isVisible()) parent = child;
                        }
                    }
                    JOptionPane.showMessageDialog(parent, event.getNewValue(),
                            "Unable to complete request", JOptionPane.ERROR_MESSAGE);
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

    /** Rebuilds the tag dropdown from the latest tags, keeping the current choice if it still exists. */
    private void refreshTagFilter(List<TagData> tags) {
        Object previous = tagFilter.getSelectedItem();
        updatingTagFilter = true;
        try {
            tagFilter.removeAllItems();
            tagFilter.addItem(ALL_TAGS);
            for (TagData tag : tags) tagFilter.addItem(tag.name);
            if (previous != null) tagFilter.setSelectedItem(previous);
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
                SwingUtilities.getWindowAncestor(this), controller, model, item).setVisible(true));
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
        if (state == null) return;
        String query = search.getText().trim().toLowerCase();
        String selectedType = (String) typeFilter.getSelectedItem();
        boolean allTypes = selectedType == null || selectedType.equals("All types");
        String selectedTagName = (String) tagFilter.getSelectedItem();
        final String tagId = (selectedTagName == null || selectedTagName.equals(ALL_TAGS))
                ? null
                : state.tags.stream().filter(t -> t.name.equals(selectedTagName))
                .map(t -> t.id).findFirst().orElse(null);
        List<ClothingData> shown = state.clothing.stream()
                .filter(c -> allTypes || c.category.equals(selectedType))
                .filter(c -> tagId == null || c.tagIds.contains(tagId))
                .filter(c -> query.isEmpty() || c.name.toLowerCase().contains(query))
                .collect(Collectors.toList());

        grid.removeAll();
        editButtons.clear();
        if (state.clothing.isEmpty()) {
            grid.setLayout(new FlowLayout(FlowLayout.LEFT));
            grid.add(new JLabel("Your wardrobe is empty. Click \"Add Clothing\" to add your first item!"));
        } else if (shown.isEmpty()) {
            grid.setLayout(new FlowLayout(FlowLayout.LEFT));
            grid.add(new JLabel("No matching items"));
        } else {
            grid.setLayout(new GridLayout(0, 4, 10, 10));
            for (ClothingData item : shown) grid.add(buildCard(item, state.tags));
            // Keep a lone card from stretching across the whole grid.
            while (grid.getComponentCount() < 4) grid.add(new JPanel());
        }
        status.setText(state.message.isBlank()
                ? state.clothing.size() + " item(s) in your wardrobe" : state.message);
        add.setEnabled(!busy);
        grid.revalidate(); grid.repaint();
    }
}
