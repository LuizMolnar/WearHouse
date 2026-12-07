package view;

import interface_adapter.outfit.OutfitController;
import interface_adapter.outfit.OutfitViewModel;
import interface_adapter.suggestion.SuggestionController;
import interface_adapter.suggestion.SuggestionViewModel;
import use_case.outfit.OutfitOutputData;
import use_case.outfit.OutfitOutputData.ClothingData;
import use_case.outfit.OutfitOutputData.TagData;
import use_case.outfit.OutfitOutputData.OutfitData;
import use_case.suggest_clothing.SuggestClothingOutputData;
import use_case.suggest_clothing.SuggestClothingOutputData.SuggestionData;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.beans.PropertyChangeListener;

public final class OutfitEditorDialog extends JDialog {
    private final JTextField name = new JTextField(22);
    private final Map<String, JCheckBox> clothingChoices = new LinkedHashMap<>();
    private final Map<String, JCheckBox> tagChoices = new LinkedHashMap<>();
    private final JPanel tags = new JPanel(new FlowLayout(FlowLayout.LEFT));
    private final JButton save = new JButton("Save outfit");
    private final JButton newTag = new JButton("+ New tag");
    private final JButton cancel = new JButton("Cancel");
    private final JLabel status = new JLabel(" ");
    private final Map<String, JPanel> columnLists = new LinkedHashMap<>();
    private final Map<String, JPanel> cards = new LinkedHashMap<>();
    private final List<JButton> suggestButtons = new ArrayList<>();
    private final OutfitViewModel model;
    private final SuggestionViewModel suggestionViewModel;
    private final PropertyChangeListener listener;
    private final PropertyChangeListener suggestionListener;

    public OutfitEditorDialog(Window owner,
                              OutfitController controller,
                              OutfitViewModel model,
                              SuggestionViewModel suggestionViewModel,
                              SuggestionController suggestionController) {
        this(owner, controller, model, suggestionViewModel, suggestionController, null);
    }

    /** An existing outfit opens with its name, clothing and tags preselected. */
    public OutfitEditorDialog(Window owner, OutfitController controller, OutfitViewModel model,
                              SuggestionViewModel suggestionViewModel,
                              SuggestionController suggestionController,
                              OutfitData existing) {
        super(owner, existing == null ? "Create outfit" : "Edit outfit", ModalityType.APPLICATION_MODAL);
        this.model = model;
        this.suggestionViewModel = suggestionViewModel;
        if (existing != null) {
            name.setText(existing.name);
            save.setText("Save changes");
            status.setText("Edit name, clothing and tags.");
        }
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setContentPane(content);
        JPanel title = new JPanel(new BorderLayout(8, 0));
        title.add(new JLabel("Outfit name"), BorderLayout.WEST);
        title.add(name, BorderLayout.CENTER);
        content.add(title, BorderLayout.NORTH);

        JPanel columns = new JPanel(new GridLayout(1, 4, 8, 0));
        OutfitOutputData state = model.getState();
        for (String category : List.of("HAT", "TOP", "BOTTOM", "SHOES")) {
            JPanel list = new JPanel();
            list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
            for (ClothingData item : state.clothing) {
                if (!item.category.equals(category)) {
                    continue;
                }
                JCheckBox choice = new JCheckBox("Select");
                if (existing != null) {
                    choice.setSelected(existing.clothingIds.contains(item.id));
                }
                clothingChoices.put(item.id, choice);
                JPanel card = new JPanel(new BorderLayout());
                card.add(new ClothingCardPanel(item), BorderLayout.CENTER);
                card.add(choice, BorderLayout.SOUTH);
                cards.put(item.id, card);
                list.add(card);
            }
            if (list.getComponentCount() == 0) {
                list.add(new JLabel("No clothing yet"));
            }

            JPanel column = new JPanel(new BorderLayout());
            column.setBorder(BorderFactory.createTitledBorder(category));

            JButton suggestion = new JButton("Suggest");
            suggestion.addActionListener(e ->
                    suggestionController.suggest(selected(clothingChoices), category));
            suggestButtons.add(suggestion);
            columnLists.put(category, list);
            column.add(suggestion, BorderLayout.NORTH);
            column.add(new JScrollPane(list), BorderLayout.CENTER);
            columns.add(column);
        }
        content.add(columns, BorderLayout.CENTER);

        JPanel footer = new JPanel();
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        tags.setBorder(BorderFactory.createTitledBorder("Tags (optional)"));
        JScrollPane tagScroll = new JScrollPane(tags);
        tagScroll.setPreferredSize(new Dimension(700, 85));
        footer.add(tagScroll);
        footer.add(status);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(newTag); buttons.add(cancel); buttons.add(save);
        footer.add(buttons);
        content.add(footer, BorderLayout.SOUTH);
        refreshTags(state.tags);
        if (existing != null) {
            tagChoices.forEach((id, choice) -> choice.setSelected(existing.tagIds.contains(id)));
        }

        newTag.addActionListener(e -> {
            String value = JOptionPane.showInputDialog(this, "New tag name:");
            if (value != null) {
                controller.createTag(value);
            }
        });
        save.addActionListener(e -> {
            if (existing == null) {
                controller.createOutfit(name.getText(), selected(clothingChoices), selected(tagChoices));
            } else {
                controller.editOutfit(existing.id, name.getText(),
                        selected(clothingChoices), selected(tagChoices));
            }
        });
        cancel.addActionListener(e -> dispose());
        listener = event -> {
            if (event.getPropertyName().equals("busy")) {
                boolean enabled = !((Boolean) event.getNewValue());
                save.setEnabled(enabled); newTag.setEnabled(enabled); cancel.setEnabled(enabled);
                setDefaultCloseOperation(enabled ? DISPOSE_ON_CLOSE : DO_NOTHING_ON_CLOSE);
            } else if (event.getPropertyName().equals("state")) {
                OutfitOutputData next = model.getState();
                if ((existing == null && next.outfitCreated)
                        || (existing != null && existing.id.equals(next.updatedOutfitId))) {
                    dispose();
                } else {
                    refreshTags(next.tags); status.setText(next.message);
                }
            }
        };
        model.addListener(listener);
        suggestionListener = event -> {
            switch (event.getPropertyName()) {
                case "error":
                    JOptionPane.showMessageDialog(this, event.getNewValue(),
                            "Unable to complete request", JOptionPane.ERROR_MESSAGE);
                    break;
                case "busy":
                    boolean enabled = !((Boolean) event.getNewValue());
                    for (JButton button : suggestButtons) {
                        button.setEnabled(enabled);
                    }
                    break;
                case "state":
                    showSuggestions((SuggestClothingOutputData) event.getNewValue());
                    break;
                default:
                    break;
            }
        };
        suggestionViewModel.addListener(suggestionListener);
        setSize(830, 580);
        setLocationRelativeTo(owner);
    }
    /** Reorders one column to the ranked list and writes each score on its checkbox. */
    private void showSuggestions(SuggestClothingOutputData data) {
        if (data == null) {
            return;
        }
        JPanel list = columnLists.get(data.targetType);
        if (list == null || data.suggestions.isEmpty()) {
            if (!data.message.isBlank()) {
                status.setText(data.message);
            }
            return;
        }
        list.removeAll();
        for (SuggestionData suggestion : data.suggestions) {
            JPanel card = cards.get(suggestion.id);
            JCheckBox choice = clothingChoices.get(suggestion.id);
            if (card == null || choice == null) {
                continue;
            }
            choice.setText(String.format(Locale.ROOT, "Select (%.2f)", suggestion.score));
            list.add(card);
        }
        status.setText(data.message.isBlank() ? "Best matches first." : data.message);
        list.revalidate();
        list.repaint();
    }

    private List<String> selected(Map<String, JCheckBox> choices) {
        List<String> result = new ArrayList<>();
        choices.forEach((id, box) -> {
            if (box.isSelected()) {
                result.add(id);
            }
        });
        return result;
    }
    private void refreshTags(List<TagData> available) {
        List<String> previouslySelected = selected(tagChoices);
        tags.removeAll(); tagChoices.clear();
        for (TagData tag : available) {
            JCheckBox choice = new JCheckBox(tag.name, previouslySelected.contains(tag.id));
            tagChoices.put(tag.id, choice); tags.add(choice);
        }
        if (available.isEmpty()) {
            tags.add(new JLabel("Create a tag to label your outfit."));
        }
        tags.revalidate(); tags.repaint();
    }
    @Override public void dispose() {
        if (listener != null) {
            model.removeListener(listener);
        }
        if (suggestionListener != null) {
            suggestionViewModel.removeListener(suggestionListener);
        }
        super.dispose();
    }
}
