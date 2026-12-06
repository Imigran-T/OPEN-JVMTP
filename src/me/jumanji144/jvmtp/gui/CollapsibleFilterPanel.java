package me.jumanji144.jvmtp.gui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Insets;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import me.jumanji144.jvmtp.gui.ExclusionInclusionPanel;

public final class CollapsibleFilterPanel
extends JPanel {
    private final JButton toggle;
    private final ExclusionInclusionPanel filterPanel;
    private boolean expanded = false;

    


    public CollapsibleFilterPanel(String title) {
        this.setLayout(new BorderLayout(0, 2));
        this.setBorder(new EmptyBorder(0, 20, 0, 0));
        this.toggle = new JButton("\u25b6 Scope filter\u2026");
        this.toggle.setFont(this.toggle.getFont().deriveFont(0, (float)this.toggle.getFont().getSize() - 1.0f));
        this.toggle.setBorderPainted(false);
        this.toggle.setContentAreaFilled(false);
        this.toggle.setFocusPainted(false);
        this.toggle.setCursor(Cursor.getPredefinedCursor(12));
        this.toggle.setHorizontalAlignment(2);
        this.toggle.setMargin(new Insets(0, 0, 0, 0));
        this.toggle.setToolTipText("Per-module include/exclude patterns for " + title);
        this.filterPanel = new ExclusionInclusionPanel("class#method or intrinsic_name", "class#method or intrinsic_name");
        this.filterPanel.setVisible(false);
        this.toggle.addActionListener(actionEvent -> this.setExpanded(!this.expanded));
        this.add((Component)this.toggle, "North");
        this.add((Component)this.filterPanel, "Center");
    }

    


    public void setExpanded(boolean flag) {
        this.expanded = flag;
        this.filterPanel.setVisible(flag);
        this.toggle.setText(flag ? "\u25bc Scope filter" : "\u25b6 Scope filter\u2026");
        this.revalidate();
        this.repaint();
    }

    


    public boolean isExpanded() {
        return this.expanded;
    }

    


    public String getIncludeValue() {
        return this.filterPanel.getIncludeValue();
    }

    


    public String getExcludeValue() {
        return this.filterPanel.getExcludeValue();
    }

    


    public void setIncludeValue(String includePattern) {
        this.filterPanel.setIncludeValue(includePattern);
        if (includePattern != null && !includePattern.isBlank()) {
            this.setExpanded(true);
        }
    }

    


    public void setExcludeValue(String excludePattern) {
        this.filterPanel.setExcludeValue(excludePattern);
        if (excludePattern != null && !excludePattern.isBlank()) {
            this.setExpanded(true);
        }
    }

    


    public void onIncludeChange(Runnable runnable) {
        this.filterPanel.onIncludeChange(runnable);
    }

    


    public void onExcludeChange(Runnable runnable) {
        this.filterPanel.onExcludeChange(runnable);
    }

    


    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        this.toggle.setEnabled(enabled);
        this.filterPanel.setEnabled(enabled);
    }
}
