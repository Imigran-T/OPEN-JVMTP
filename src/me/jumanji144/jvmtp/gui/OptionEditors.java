package me.jumanji144.jvmtp.gui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import me.jumanji144.jvmtp.gui.ConfigOption;
import me.jumanji144.jvmtp.gui.ExclusionInclusionPanel;
import me.jumanji144.jvmtp.gui.OptionType;

public final class OptionEditors {
    


    private OptionEditors() {
    }

    


    public static Editor create(ConfigOption configOption) {
        return switch (configOption.type()) {
            default -> throw new MatchException(null, null);
            case OptionType.BOOLEAN -> new BooleanEditor(configOption);
            case OptionType.INTEGER -> new IntegerEditor(configOption);
            case OptionType.ENUM -> new EnumEditor(configOption);
            case OptionType.MULTI_ENUM -> new MultiEnumEditor(configOption);
            case OptionType.STRING, OptionType.LIST -> new TextEditor(configOption);
            case OptionType.PATH -> new PathEditor(configOption);
            case OptionType.INCLUSION_EXCLUSION -> new InclusionExclusionEditor(configOption);
        };
    }

    static final class BooleanEditor
    implements Editor {
        


        private final JCheckBox box = new JCheckBox();

        BooleanEditor(ConfigOption configOption) {
            this.box.setSelected(Boolean.parseBoolean(configOption.defaultValue()));
        }

        boolean isSelected() {
            return this.box.isSelected();
        }

        


        @Override
        public JComponent component() {
            return this.box;
        }

        


        @Override
        public String getValue() {
            return Boolean.toString(this.box.isSelected());
        }

        


        @Override
        public void setValue(String value) {
            this.box.setSelected(value != null && Boolean.parseBoolean(value.trim()));
        }

        


        @Override
        public void setEnabled(boolean enabled) {
            this.box.setEnabled(enabled);
        }

        


        @Override
        public void onChange(Runnable runnable) {
            this.box.addActionListener(actionEvent -> runnable.run());
        }
    }

    static final class IntegerEditor
    implements Editor {
        


        private final JSpinner spinner = new JSpinner(new SpinnerNumberModel(0, Integer.MIN_VALUE, Integer.MAX_VALUE, 1));

        IntegerEditor(ConfigOption configOption) {
            this.spinner.setValue(IntegerEditor.parse(configOption.defaultValue(), 0));
        }

        


        private static int parse(String input, int index) {
            if (input == null || input.isBlank()) {
                return index;
            }
            try {
                return Integer.parseInt(input.trim());
            }
            catch (NumberFormatException exception) {
                return index;
            }
        }

        


        @Override
        public JComponent component() {
            return this.spinner;
        }

        


        @Override
        public String getValue() {
            return String.valueOf(this.spinner.getValue());
        }

        


        @Override
        public void setValue(String value) {
            this.spinner.setValue(IntegerEditor.parse(value, (Integer)this.spinner.getValue()));
        }

        


        @Override
        public void setEnabled(boolean enabled) {
            this.spinner.setEnabled(enabled);
        }

        


        @Override
        public void onChange(Runnable runnable) {
            this.spinner.addChangeListener(changeEvent -> runnable.run());
        }
    }

    static final class EnumEditor
    implements Editor {
        private final JComboBox<String> combo;

        EnumEditor(ConfigOption configOption) {
            this.combo = new JComboBox<String>(configOption.choices().toArray(new String[0]));
            this.combo.setEditable(configOption.isEditable());
            this.setValue(configOption.defaultValue());
        }

        


        @Override
        public JComponent component() {
            return this.combo;
        }

        


        @Override
        public String getValue() {
            Object value = this.combo.getSelectedItem();
            return value == null ? "" : value.toString();
        }

        


        @Override
        public void setValue(String value) {
            if (value == null) {
                this.combo.setSelectedItem(null);
                return;
            }
            if (this.combo.isEditable()) {
                this.combo.setSelectedItem(value);
            } else {
                this.combo.setSelectedItem(value);
            }
        }

        


        @Override
        public void setEnabled(boolean enabled) {
            this.combo.setEnabled(enabled);
        }

        


        @Override
        public void onChange(Runnable runnable) {
            this.combo.addActionListener(actionEvent -> runnable.run());
        }
    }

    static final class MultiEnumEditor
    implements Editor {
        


        private final JPanel panel = new JPanel();
        private final Map<String, JCheckBox> boxes = new LinkedHashMap<String, JCheckBox>();

        MultiEnumEditor(ConfigOption configOption) {
            this.panel.setLayout(new BoxLayout(this.panel, 1));
            for (String textValue : configOption.choices()) {
                JCheckBox jCheckBox = new JCheckBox(textValue);
                jCheckBox.setAlignmentX(0.0f);
                this.boxes.put(textValue, jCheckBox);
                this.panel.add(jCheckBox);
            }
            this.setValue(configOption.defaultValue());
        }

        


        @Override
        public JComponent component() {
            return this.panel;
        }

        


        @Override
        public String getValue() {
            ArrayList items = new ArrayList();
            this.boxes.forEach((textValue, jCheckBox) -> {
                if (jCheckBox.isSelected()) {
                    items.add(textValue);
                }
            });
            return String.join(",", items);
        }

        


        @Override
        public void setValue(String value) {
            List items = value == null ? List.of() : Arrays.stream(value.split(",")).map(String::trim).filter(textValue -> !textValue.isEmpty()).toList();
            this.boxes.forEach((textValue, jCheckBox) -> jCheckBox.setSelected(items.contains(textValue)));
        }

        


        @Override
        public void setEnabled(boolean enabled) {
            for (JCheckBox jCheckBox : this.boxes.values()) {
                jCheckBox.setEnabled(enabled);
            }
        }

        


        @Override
        public void onChange(Runnable runnable) {
            for (JCheckBox jCheckBox : this.boxes.values()) {
                jCheckBox.addActionListener(actionEvent -> runnable.run());
            }
        }
    }

    static final class TextEditor
    implements Editor {
        


        private final JTextField field = new JTextField();

        TextEditor(ConfigOption configOption) {
            this.field.setText(configOption.defaultValue());
        }

        


        @Override
        public JComponent component() {
            return this.field;
        }

        


        @Override
        public String getValue() {
            return this.field.getText();
        }

        


        @Override
        public void setValue(String value) {
            this.field.setText(value == null ? "" : value);
        }

        


        @Override
        public void setEnabled(boolean enabled) {
            this.field.setEnabled(enabled);
        }

        


        @Override
        public void onChange(Runnable runnable) {
            this.field.getDocument().addDocumentListener(new SimpleDocumentListener(runnable));
        }
    }

    static final class PathEditor
    implements Editor {
        


        private final JPanel panel = new JPanel(new BorderLayout(4, 0));
        


        private final JTextField field = new JTextField();
        


        private final JButton browse = new JButton("Browse\u2026");

        PathEditor(ConfigOption configOption) {
            this.field.setText(configOption.defaultValue());
            this.panel.add((Component)this.field, "Center");
            this.panel.add((Component)this.browse, "East");
            this.browse.addActionListener(actionEvent -> {
                JFileChooser jFileChooser = new JFileChooser();
                jFileChooser.setFileSelectionMode(configOption.isDirectoryOnly() ? 1 : 2);
                String textValue = this.field.getText();
                if (textValue != null && !textValue.isBlank()) {
                    jFileChooser.setSelectedFile(new File(textValue));
                }
                if (jFileChooser.showOpenDialog(this.panel) == 0) {
                    this.field.setText(jFileChooser.getSelectedFile().getPath());
                }
            });
        }

        


        @Override
        public JComponent component() {
            return this.panel;
        }

        


        @Override
        public String getValue() {
            return this.field.getText();
        }

        


        @Override
        public void setValue(String value) {
            this.field.setText(value == null ? "" : value);
        }

        


        @Override
        public void setEnabled(boolean enabled) {
            this.field.setEnabled(enabled);
            this.browse.setEnabled(enabled);
        }

        


        @Override
        public void onChange(Runnable runnable) {
            this.field.getDocument().addDocumentListener(new SimpleDocumentListener(runnable));
        }
    }

    static final class InclusionExclusionEditor
    implements Editor {
        


        private final ExclusionInclusionPanel panel = new ExclusionInclusionPanel("com/example/** or Class#method", "com/example/** or Class#method");

        InclusionExclusionEditor(ConfigOption configOption) {
        }

        


        @Override
        public JComponent component() {
            return this.panel;
        }

        


        @Override
        public String getValue() {
            return this.panel.getIncludeValue();
        }

        


        @Override
        public void setValue(String value) {
            this.panel.setIncludeValue(value);
        }

        


        @Override
        public void setEnabled(boolean enabled) {
            this.panel.setEnabled(enabled);
        }

        


        @Override
        public void onChange(Runnable runnable) {
            this.panel.onIncludeChange(runnable);
            this.panel.onExcludeChange(runnable);
        }

        


        public void setExcludeValue(String value) {
            this.panel.setExcludeValue(value);
        }

        


        public String getExcludeValue() {
            return this.panel.getExcludeValue();
        }
    }

    private static final class SimpleDocumentListener
    implements DocumentListener {
        private final Runnable listener;

        SimpleDocumentListener(Runnable runnable) {
            this.listener = runnable;
        }

        


        @Override
        public void insertUpdate(DocumentEvent documentEvent) {
            this.listener.run();
        }

        


        @Override
        public void removeUpdate(DocumentEvent documentEvent) {
            this.listener.run();
        }

        


        @Override
        public void changedUpdate(DocumentEvent documentEvent) {
            this.listener.run();
        }
    }

    public static interface Editor {
        


        public JComponent component();

        


        public String getValue();

        


        public void setValue(String value);

        


        public void setEnabled(boolean enabled);

        


        public void onChange(Runnable listener);
    }
}
