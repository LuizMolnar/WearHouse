package view;

import interface_adapter.clothing_usage.ClothingUsageController;
import interface_adapter.clothing_usage.ClothingUsageViewModel;
import interface_adapter.wardrobe.WardrobeController;
import interface_adapter.wardrobe.WardrobeViewModel;
import use_case.outfit.OutfitOutputData.ClothingData;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Window;
import java.beans.PropertyChangeListener;
import java.io.File;

/** Popup for editing a clothing item's details (image, tags) or deleting it. */
public final class EditClothingDialog extends JDialog {
    private static final String[] TYPES = {"HAT", "TOP", "BOTTOM", "SHOES"};

    private final JTextField name;
    private final JComboBox<String> type = new JComboBox<>(TYPES);
    private final TagPickerPanel tagPicker = new TagPickerPanel();
    private final JLabel preview = new JLabel("No image", SwingConstants.CENTER);
    private final JLabel imageName = new JLabel(" ");
    private final JButton chooseImage = new JButton("Change image...");
    private final JButton newTag = new JButton("+ New tag");
    private final JButton save = new JButton("Save changes");
    private final JButton delete = new JButton("Delete");
    private final JButton cancel = new JButton("Cancel");
    private final WardrobeViewModel model;
    private final ClothingUsageViewModel usageModel;
    private final PropertyChangeListener listener;
    private final PropertyChangeListener usageListener;
    /** Empty means "keep the current image". */
    private String newImagePath = "";

    public EditClothingDialog(Window owner, WardrobeController controller,
                              WardrobeViewModel model, ClothingUsageViewModel usageModel,
                              ClothingUsageController usageController, ClothingData item) {
        super(owner, "Edit clothing", ModalityType.APPLICATION_MODAL);
        this.model = model;
        this.usageModel = usageModel;
        this.name = new JTextField(item.name, 20);
        this.type.setSelectedItem(item.category);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel content = new JPanel(new BorderLayout(12, 12));
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setContentPane(content);

        preview.setPreferredSize(new Dimension(220, 220));
        preview.setBorder(BorderFactory.createLineBorder(Color.GRAY));
        showPreview(item.imagePath);
        JPanel left = new JPanel(new BorderLayout(4, 4));
        left.add(preview, BorderLayout.CENTER);
        JPanel imageControls = new JPanel(new BorderLayout(4, 4));
        imageControls.add(chooseImage, BorderLayout.NORTH);
        imageControls.add(imageName, BorderLayout.SOUTH);
        left.add(imageControls, BorderLayout.SOUTH);
        content.add(left, BorderLayout.WEST);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.NORTHWEST;
        c.gridx = 0; c.gridy = 0; form.add(new JLabel("Name"), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1; form.add(name, c);
        c.gridx = 0; c.gridy = 1; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        form.add(new JLabel("Type"), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; form.add(type, c);
        c.gridx = 0; c.gridy = 2; c.gridwidth = 2; c.weighty = 1; c.fill = GridBagConstraints.BOTH;
        form.add(tagPicker, c);
        content.add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new BorderLayout());
        buttons.add(delete, BorderLayout.WEST);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        right.add(newTag); right.add(cancel); right.add(save);
        buttons.add(right, BorderLayout.EAST);
        content.add(buttons, BorderLayout.SOUTH);

        tagPicker.setAvailable(model.getState().tags);
        tagPicker.select(item.tagIds);

        chooseImage.addActionListener(e -> chooseNewImage());
        newTag.addActionListener(e -> {
            String value = JOptionPane.showInputDialog(this, "New tag name:");
            if (value != null) {
                controller.createTag(value);
            }
        });
        save.addActionListener(e -> controller.editClothing(
                item.id, name.getText(), (String) type.getSelectedItem(), newImagePath,
                tagPicker.getSelectedIds()));
        delete.addActionListener(e -> usageController.checkUsage(item.id));
        cancel.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(save);

        listener = event -> {
            if (event.getPropertyName().equals("busy")) {
                setButtonsEnabled(!((Boolean) event.getNewValue()));
            } else if (event.getPropertyName().equals("state")) {
                if (model.getState().itemUpdated) {
                    dispose();
                } else {
                    tagPicker.setAvailable(model.getState().tags);
                }
            }
        };
        model.addListener(listener);
        usageListener = event -> {
            switch (event.getPropertyName()) {
                case "usage":
                    if (item.id.equals(usageModel.getClothingId())) {
                        confirmDelete(controller, item);
                    }
                    break;
                case "error":
                    JOptionPane.showMessageDialog(this, event.getNewValue(),
                            "Unable to complete request", JOptionPane.ERROR_MESSAGE);
                    break;
                case "busy":
                    setButtonsEnabled(!((Boolean) event.getNewValue()));
                    break;
                default:
                    break;
            }
        };
        usageModel.addListener(usageListener);
        pack();
        setLocationRelativeTo(owner);
    }

    private void setButtonsEnabled(boolean enabled) {
        save.setEnabled(enabled);
        delete.setEnabled(enabled);
        cancel.setEnabled(enabled);
        chooseImage.setEnabled(enabled);
        newTag.setEnabled(enabled);
        setDefaultCloseOperation(enabled ? DISPOSE_ON_CLOSE : DO_NOTHING_ON_CLOSE);
    }

    /** Asks after the usage check. The warning is empty when no outfit contains the item. */
    private void confirmDelete(WardrobeController controller, ClothingData item) {
        String message = "Delete \"" + item.name + "\" from your wardrobe?";
        if (!usageModel.getWarning().isBlank()) {
            message = message + "\n\n" + usageModel.getWarning();
        }
        if (JOptionPane.showConfirmDialog(this, message, "Confirm deletion",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            controller.deleteClothing(item.id);
        }
    }

    private void chooseNewImage() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter(
                "Images (png, jpg, jpeg, gif, bmp)", "png", "jpg", "jpeg", "gif", "bmp"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        newImagePath = file.getAbsolutePath();
        imageName.setText("New image: " + file.getName());
        showPreview(newImagePath);
    }

    private void showPreview(String path) {
        preview.setIcon(null);
        preview.setText("No image");
        if (path == null || path.isBlank() || !new File(path).isFile()) {
            return;
        }
        ImageIcon icon = new ImageIcon(path);
        if (icon.getIconWidth() > 0) {
            double scale = Math.min(210.0 / icon.getIconWidth(), 210.0 / icon.getIconHeight());
            preview.setIcon(new ImageIcon(icon.getImage().getScaledInstance(
                    Math.max(1, (int) (icon.getIconWidth() * scale)),
                    Math.max(1, (int) (icon.getIconHeight() * scale)), Image.SCALE_SMOOTH)));
            preview.setText("");
        } else {
            preview.setText("Preview unavailable");
        }
    }

    @Override public void dispose() {
        if (listener != null) {
            model.removeListener(listener);
        }
        if (usageListener != null) {
            usageModel.removeListener(usageListener);
        }
        super.dispose();
    }
}
