package view;

import use_case.outfit.OutfitOutputData.TagData;
import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Reusable checkbox list of tags, shared by the Add and Edit clothing dialogs. */
public final class TagPickerPanel extends JPanel {
    private final Map<String, JCheckBox> choices = new LinkedHashMap<>();
    private final JPanel box = new JPanel(new FlowLayout(FlowLayout.LEFT));

    public TagPickerPanel() {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createTitledBorder("Tags (optional)"));
        JScrollPane scroll = new JScrollPane(box);
        scroll.setPreferredSize(new Dimension(300, 85));
        add(scroll, BorderLayout.CENTER);
    }

    /** Rebuilds the checkboxes, keeping whatever the user had already ticked. */
    public void setAvailable(List<TagData> available) {
        List<String> keep = getSelectedIds();
        box.removeAll();
        choices.clear();
        for (TagData tag : available) {
            JCheckBox choice = new JCheckBox(tag.name, keep.contains(tag.id));
            choices.put(tag.id, choice);
            box.add(choice);
        }
        if (available.isEmpty()) {
            box.add(new JLabel("No tags yet. Use \"+ New tag\" to create one."));
        }
        box.revalidate();
        box.repaint();
    }

    /** Ticks exactly the given tag ids. */
    public void select(List<String> ids) {
        choices.forEach((id, choice) -> choice.setSelected(ids.contains(id)));
    }

    public List<String> getSelectedIds() {
        List<String> result = new ArrayList<>();
        choices.forEach((id, choice) -> {
            if (choice.isSelected()) {
                result.add(id);
            }
        });
        return result;
    }
}
