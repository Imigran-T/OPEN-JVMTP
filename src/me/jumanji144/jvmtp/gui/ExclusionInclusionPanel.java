package me.jumanji144.jvmtp.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import me.jumanji144.jvmtp.gui.PatternListPanel;

public final class ExclusionInclusionPanel
extends JPanel {
    private final PatternListPanel includePanel;
    private final PatternListPanel excludePanel;

    


    public ExclusionInclusionPanel(String includePattern, String excludePattern) {
        this.setLayout(new GridLayout(1, 2, 8, 0));
        this.includePanel = new PatternListPanel(includePattern);
        this.excludePanel = new PatternListPanel(excludePattern);
        JPanel panel = ExclusionInclusionPanel.wrap("Include", this.includePanel, new Color(46, 125, 50));
        JPanel panel2 = ExclusionInclusionPanel.wrap("Exclude", this.excludePanel, new Color(198, 40, 40));
        this.add(panel);
        this.add(panel2);
    }

    


    public ExclusionInclusionPanel() {
        this("com/example/** or Class#method", "com/example/** or Class#method");
    }

    


    public String getIncludeValue() {
        return this.includePanel.getValue();
    }

    


    public String getExcludeValue() {
        return this.excludePanel.getValue();
    }

    


    public void setIncludeValue(String includePattern) {
        this.includePanel.setValue(includePattern);
    }

    


    public void setExcludeValue(String excludePattern) {
        this.excludePanel.setValue(excludePattern);
    }

    


    public void onIncludeChange(Runnable runnable) {
        this.includePanel.onChange(runnable);
    }

    


    public void onExcludeChange(Runnable runnable) {
        this.excludePanel.onChange(runnable);
    }

    


    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        this.includePanel.setEnabled(enabled);
        this.excludePanel.setEnabled(enabled);
    }

    


    private static JPanel wrap(String title, PatternListPanel patternListPanel, Color color) {
        JPanel panel = new JPanel(new BorderLayout());
        TitledBorder titledBorder = BorderFactory.createTitledBorder(BorderFactory.createLineBorder(color, 1, true), title);
        titledBorder.setTitleColor(color);
        panel.setBorder(BorderFactory.createCompoundBorder(titledBorder, new EmptyBorder(4, 4, 4, 4)));
        panel.add((Component)patternListPanel, "Center");
        return panel;
    }
}
