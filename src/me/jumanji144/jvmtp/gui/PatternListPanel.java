package me.jumanji144.jvmtp.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;

public final class PatternListPanel
extends JPanel {
    private final List<String> patterns = new ArrayList<String>();
    private final JPanel listPanel;
    private final JTextField inputField;
    private final JButton addButton;
    private final String placeholder;
    private Runnable changeListener = () -> {};

    


    public PatternListPanel(String initialValue) {
        this.placeholder = initialValue;
        this.setLayout(new BorderLayout(0, 4));
        this.listPanel = new JPanel();
        this.listPanel.setLayout(new BoxLayout(this.listPanel, 1));
        JScrollPane scrollPane = new JScrollPane(this.listPanel, 20, 31);
        scrollPane.setPreferredSize(new Dimension(0, 120));
        scrollPane.setMinimumSize(new Dimension(0, 60));
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        this.add((Component)scrollPane, "Center");
        JPanel panel = new JPanel(new BorderLayout(4, 0));
        this.inputField = new JTextField();
        this.setupPlaceholder(this.inputField);
        this.addButton = new JButton("+");
        this.addButton.setToolTipText("Add pattern");
        this.addButton.setMargin(new Insets(2, 8, 2, 8));
        panel.add((Component)this.inputField, "Center");
        panel.add((Component)this.addButton, "East");
        this.add((Component)panel, "South");
        this.addButton.addActionListener(actionEvent -> this.commitInput());
        this.inputField.addKeyListener(new KeyAdapter(){

            @Override
            public void keyPressed(KeyEvent keyEvent) {
                if (keyEvent.getKeyCode() == 10) {
                    PatternListPanel.this.commitInput();
                    keyEvent.consume();
                }
            }
        });
    }

    


    public String getValue() {
        return String.join(", ", this.patterns);
    }

    


    public void setValue(String pattern) {
        this.patterns.clear();
        if (pattern != null && !pattern.isBlank()) {
            Arrays.stream(pattern.split(",")).map(String::trim).filter(part -> !part.isEmpty()).forEach(this.patterns::add);
        }
        this.rebuildList();
    }

    


    public void onChange(Runnable runnable) {
        this.changeListener = runnable == null ? () -> {} : runnable;
    }

    


    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        this.inputField.setEnabled(enabled);
        this.addButton.setEnabled(enabled);
        for (Component component : this.listPanel.getComponents()) {
            PatternListPanel.setEnabledRecursive(component, enabled);
        }
    }

    


    private void commitInput() {
        String rawInput = this.inputField.getText().trim();
        if (rawInput.isEmpty() || rawInput.equals(this.placeholder)) {
            return;
        }
        for (String pattern : rawInput.split(",")) {
            String trimmedInput = pattern.trim();
            if (trimmedInput.isEmpty() || this.patterns.contains(trimmedInput)) continue;
            this.patterns.add(trimmedInput);
        }
        this.inputField.setText("");
        this.rebuildList();
        this.changeListener.run();
    }

    


    private void removePattern(int index) {
        if (index >= 0 && index < this.patterns.size()) {
            this.patterns.remove(index);
            this.rebuildList();
            this.changeListener.run();
        }
    }

    


    private void rebuildList() {
        this.listPanel.removeAll();
        for (int patternIndex = 0; patternIndex < this.patterns.size(); ++patternIndex) {
            this.listPanel.add(this.createPatternRow(patternIndex, this.patterns.get(patternIndex)));
        }
        if (this.patterns.isEmpty()) {
            JLabel label = new JLabel("No patterns defined");
            label.setForeground(Color.GRAY);
            label.setFont(label.getFont().deriveFont(2));
            label.setBorder(new EmptyBorder(8, 8, 8, 8));
            label.setAlignmentX(0.0f);
            this.listPanel.add(label);
        }
        this.listPanel.revalidate();
        this.listPanel.repaint();
    }

    


    private JPanel createPatternRow(int index, String pattern) {
        JPanel panel = new JPanel(new BorderLayout(4, 0));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        panel.setAlignmentX(0.0f);
        panel.setBorder(new EmptyBorder(2, 6, 2, 6));
        JLabel label = new JLabel("\u2022");
        label.setFont(label.getFont().deriveFont(1));
        label.setBorder(new EmptyBorder(0, 2, 0, 4));
        panel.add((Component)label, "West");
        JLabel label2 = new JLabel(pattern);
        label2.setFont(new Font("Monospaced", 0, label2.getFont().getSize()));
        label2.setToolTipText(pattern);
        panel.add((Component)label2, "Center");
        JButton button = new JButton("\u2715");
        button.setToolTipText("Remove pattern");
        button.setMargin(new Insets(0, 4, 0, 4));
        button.setFont(button.getFont().deriveFont(0, 10.0f));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setCursor(Cursor.getPredefinedCursor(12));
        button.addActionListener(actionEvent -> this.removePattern(index));
        panel.add((Component)button, "East");
        return panel;
    }

    


    private void setupPlaceholder(final JTextField textField) {
        textField.setForeground(Color.GRAY);
        textField.setText(this.placeholder);
        textField.addFocusListener(new FocusAdapter(){

            @Override
            public void focusGained(FocusEvent focusEvent) {
                if (textField.getText().equals(PatternListPanel.this.placeholder)) {
                    textField.setText("");
                    textField.setForeground(UIManager.getColor("TextField.foreground"));
                }
            }

            @Override
            public void focusLost(FocusEvent focusEvent) {
                if (textField.getText().isEmpty()) {
                    textField.setForeground(Color.GRAY);
                    textField.setText(PatternListPanel.this.placeholder);
                }
            }
        });
    }

    String getInputText() {
        String input = this.inputField.getText();
        return this.placeholder.equals(input) ? "" : input;
    }

    


    private static void setEnabledRecursive(Component component, boolean flag) {
        component.setEnabled(flag);
        if (component instanceof Container) {
            Container container = (Container)component;
            for (Component component2 : container.getComponents()) {
                PatternListPanel.setEnabledRecursive(component2, flag);
            }
        }
    }
}
