package me.jumanji144.jvmtp.gui;

import java.awt.Color;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTabbedPane;
import me.jumanji144.jvmtp.gui.CollapsibleFilterPanel;
import me.jumanji144.jvmtp.gui.ConfigOption;
import me.jumanji144.jvmtp.gui.ConfigSchema;
import me.jumanji144.jvmtp.gui.OptionEditors;
import me.jumanji144.jvmtp.gui.OptionType;
import me.jumanji144.jvmtp.gui.TrialDetection;

public final class ConfigForm
extends JTabbedPane {
    private final ConfigSchema schema;
    private final Map<String, Row> rows = new LinkedHashMap<String, Row>();
    private final Map<String, String> unknownKeys = new LinkedHashMap<String, String>();
    private Runnable changeListener = () -> {};
    private final Set<String> pairedExcludeKeys = new HashSet<String>();
    private final Map<String, CollapsibleFilterPanel> moduleFilters = new LinkedHashMap<String, CollapsibleFilterPanel>();
    private final Set<String> moduleFilterKeys = new HashSet<String>();
    


    private final boolean trial = TrialDetection.isTrial();
    private final Set<String> trialLockedKeys = new HashSet<String>();

    


    public ConfigForm(ConfigSchema configSchema) {
        this.schema = configSchema;
        this.collectPairedKeys();
        this.buildTabs();
        this.applyTrialLocks();
        this.recomputeDependencies();
    }

    


    public void onChange(Runnable runnable) {
        this.changeListener = runnable == null ? () -> {} : runnable;
    }

    


    private void collectPairedKeys() {
        for (ConfigOption configOption : this.schema.allOptions()) {
            if (configOption.type() == OptionType.INCLUSION_EXCLUSION && configOption.pairedWith() != null) {
                this.pairedExcludeKeys.add(configOption.pairedWith());
            }
            if (!configOption.hasModuleFilter()) continue;
            this.moduleFilterKeys.add(configOption.key() + ".include");
            this.moduleFilterKeys.add(configOption.key() + ".exclude");
        }
    }

    


    private void buildTabs() {
        for (ConfigSchema.Tab tab : this.schema.tabs()) {
            JPanel panel = new JPanel(new GridBagLayout());
            panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
            GridBagConstraints gridBagConstraints = new GridBagConstraints();
            gridBagConstraints.insets = new Insets(4, 6, 4, 6);
            gridBagConstraints.anchor = 18;
            gridBagConstraints.gridy = 0;
            boolean flag = true;
            for (ConfigSchema.Section section : tab.sections()) {
                this.addSectionHeader(panel, gridBagConstraints, section.title(), flag);
                flag = false;
                for (ConfigOption configOption : section.options()) {
                    this.addOptionRow(panel, gridBagConstraints, configOption, section.title());
                }
            }
            gridBagConstraints.gridx = 0;
            ++gridBagConstraints.gridy;
            gridBagConstraints.weighty = 1.0;
            gridBagConstraints.fill = 1;
            panel.add(Box.createGlue(), gridBagConstraints);
            JScrollPane scrollPane = new JScrollPane(panel, 20, 30);
            scrollPane.getVerticalScrollBar().setUnitIncrement(16);
            this.addTab(tab.title(), scrollPane);
        }
    }

    


    private void addSectionHeader(JPanel panel, GridBagConstraints gridBagConstraints, String title, boolean flag) {
        JLabel label = new JLabel(title);
        label.setFont(label.getFont().deriveFont(1, (float)label.getFont().getSize() + 1.0f));
        gridBagConstraints.gridx = 0;
        ++gridBagConstraints.gridy;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.fill = 2;
        gridBagConstraints.insets = new Insets(flag ? 2 : 16, 6, 2, 6);
        panel.add((Component)label, gridBagConstraints);
        ++gridBagConstraints.gridy;
        gridBagConstraints.insets = new Insets(0, 6, 6, 6);
        panel.add((Component)new JSeparator(), gridBagConstraints);
        gridBagConstraints.gridwidth = 1;
        gridBagConstraints.insets = new Insets(4, 6, 4, 6);
    }

    


    private void addOptionRow(JPanel panel, GridBagConstraints gridBagConstraints, ConfigOption configOption, String label) {
        boolean flag;
        OptionEditors.Editor editor = OptionEditors.create(configOption);
        editor.onChange(() -> {
            this.recomputeDependencies();
            this.changeListener.run();
        });
        boolean flag2 = configOption.type() == OptionType.INCLUSION_EXCLUSION;
        boolean flag3 = flag = this.trial && configOption.isTrialRestricted();
        if (flag) {
            this.trialLockedKeys.add(configOption.key());
        }
        boolean flag4 = !configOption.label().equalsIgnoreCase(label);
        String badges = (flag ? "  (Trial)" : "") + (configOption.isExperimental() ? "  (Experimental)" : "");
        JLabel label2 = new JLabel(configOption.label() + badges);
        label2.setToolTipText(ConfigForm.badgeTooltip(configOption, flag));
        if (flag4) {
            gridBagConstraints.gridx = 0;
            ++gridBagConstraints.gridy;
            gridBagConstraints.gridwidth = flag2 ? 2 : 1;
            gridBagConstraints.weightx = 0.0;
            gridBagConstraints.fill = 0;
            panel.add((Component)label2, gridBagConstraints);
        }
        if (flag2) {
            ++gridBagConstraints.gridy;
            gridBagConstraints.gridx = 0;
            gridBagConstraints.gridwidth = 2;
        } else {
            gridBagConstraints.gridx = flag4 ? 1 : 0;
            gridBagConstraints.gridwidth = flag4 ? 1 : 2;
        }
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.fill = 2;
        JComponent component2 = editor.component();
        component2.setToolTipText(flag2 ? null : ConfigForm.tooltip(configOption));
        panel.add((Component)component2, gridBagConstraints);
        JLabel label3 = null;
        if (configOption.description() != null && !configOption.description().isBlank()) {
            label3 = ConfigForm.description(configOption.description());
            gridBagConstraints.gridx = flag2 ? 0 : 1;
            ++gridBagConstraints.gridy;
            gridBagConstraints.gridwidth = flag2 ? 2 : 1;
            gridBagConstraints.weightx = 1.0;
            gridBagConstraints.fill = 2;
            panel.add((Component)label3, gridBagConstraints);
        }
        if (configOption.hasModuleFilter()) {
            CollapsibleFilterPanel collapsibleFilterPanel = new CollapsibleFilterPanel(configOption.key());
            collapsibleFilterPanel.onIncludeChange(() -> this.changeListener.run());
            collapsibleFilterPanel.onExcludeChange(() -> this.changeListener.run());
            gridBagConstraints.gridx = 0;
            ++gridBagConstraints.gridy;
            gridBagConstraints.gridwidth = 2;
            gridBagConstraints.weightx = 1.0;
            gridBagConstraints.fill = 2;
            gridBagConstraints.insets = new Insets(0, 6, 4, 6);
            panel.add((Component)collapsibleFilterPanel, gridBagConstraints);
            gridBagConstraints.insets = new Insets(4, 6, 4, 6);
            this.moduleFilters.put(configOption.key(), collapsibleFilterPanel);
        }
        gridBagConstraints.gridwidth = 1;
        this.rows.put(configOption.key(), new Row(editor, label2, label3));
    }

    


    private static String tooltip(ConfigOption configOption) {
        String description = configOption.description();
        if (description == null || description.isBlank()) {
            return configOption.key();
        }
        return "<html><b>" + configOption.key() + "</b><br>" + ConfigForm.escape(description) + "</html>";
    }

    


    private static String badgeTooltip(ConfigOption configOption, boolean flag) {
        StringBuilder html = new StringBuilder("<html><b>").append(ConfigForm.escape(configOption.key())).append("</b>");
        if (flag) {
            html.append("<br><i>Unavailable in trial builds \u2014 baked out of the trial jar.</i>");
        }
        if (configOption.isExperimental()) {
            html.append("<br><i>Experimental \u2014 not in the regression suite; may be unstable.</i>");
        }
        if (configOption.description() != null && !configOption.description().isBlank()) {
            html.append("<br>").append(ConfigForm.escape(configOption.description()));
        }
        return html.append("</html>").toString();
    }

    


    private static JLabel description(String description) {
        JLabel label = new JLabel("<html>" + ConfigForm.escape(description) + "</html>");
        label.setFont(label.getFont().deriveFont(0, (float)label.getFont().getSize() - 1.0f));
        label.setForeground(Color.GRAY);
        return label;
    }

    


    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    


    public void load(Map<String, String> source) {
        Object editor;
        Object includeValue;
        Object row;
        this.unknownKeys.clear();
        for (Map.Entry<String, String> entry : source.entrySet()) {
            row = this.rows.get(entry.getKey());
            if (row != null) {
                ((Row)row).editor().setValue(entry.getValue());
                continue;
            }
            if (this.pairedExcludeKeys.contains(entry.getKey()) || this.moduleFilterKeys.contains(entry.getKey())) continue;
            this.unknownKeys.put(entry.getKey(), entry.getValue());
        }
        for (ConfigOption configOption : this.schema.allOptions()) {
            if (configOption.type() != OptionType.INCLUSION_EXCLUSION || configOption.pairedWith() == null || (row = this.rows.get(configOption.key())) == null || !((includeValue = ((Row)row).editor()) instanceof OptionEditors.InclusionExclusionEditor)) continue;
            editor = (OptionEditors.InclusionExclusionEditor)includeValue;
            ((OptionEditors.InclusionExclusionEditor)editor).setExcludeValue(source.getOrDefault(configOption.pairedWith(), ""));
        }
        for (Map.Entry entry : this.moduleFilters.entrySet()) {
            row = (String)entry.getKey();
            editor = (CollapsibleFilterPanel)entry.getValue();
            includeValue = source.getOrDefault((String)row + ".include", "");
            String excludeValue = source.getOrDefault((String)row + ".exclude", "");
            ((CollapsibleFilterPanel)editor).setIncludeValue((String)includeValue);
            ((CollapsibleFilterPanel)editor).setExcludeValue(excludeValue);
        }
        for (ConfigOption configOption : this.schema.allOptions()) {
            if (source.containsKey(configOption.key())) continue;
            this.rows.get(configOption.key()).editor().setValue(configOption.defaultValue());
        }
        this.applyTrialLocks();
        this.recomputeDependencies();
    }

    


    public void resetToDefaults() {
        this.unknownKeys.clear();
        for (ConfigOption object : this.schema.allOptions()) {
            OptionEditors.Editor editor;
            Row row;
            this.rows.get(object.key()).editor().setValue(object.defaultValue());
            if (object.type() != OptionType.INCLUSION_EXCLUSION || object.pairedWith() == null || (row = this.rows.get(object.key())) == null || !((editor = row.editor()) instanceof OptionEditors.InclusionExclusionEditor)) continue;
            OptionEditors.InclusionExclusionEditor inclusionExclusionEditor = (OptionEditors.InclusionExclusionEditor)editor;
            inclusionExclusionEditor.setExcludeValue("");
        }
        for (CollapsibleFilterPanel collapsibleFilterPanel : this.moduleFilters.values()) {
            collapsibleFilterPanel.setIncludeValue("");
            collapsibleFilterPanel.setExcludeValue("");
        }
        this.applyTrialLocks();
        this.recomputeDependencies();
    }

    


    private void applyTrialLocks() {
        for (String key : this.trialLockedKeys) {
            Row row = this.rows.get(key);
            if (row == null) continue;
            row.editor().setValue("");
        }
    }

    


    public Map<String, String> collect() {
        LinkedHashMap<String, String> linkedHashMap = new LinkedHashMap<String, String>();
        for (ConfigOption configOption : this.schema.allOptions()) {
            Object editor;
            Object includeValue;
            Object row;
            boolean flag = false;
            String excludeValue = this.rows.get(configOption.key()).editor().getValue();
            if (excludeValue == null) continue;
            switch (configOption.type()) {
                case BOOLEAN:
                case ENUM:
                case INTEGER: {
                    boolean flag3 = true;
                    break;
                }
                default: {
                    boolean flag3 = flag = false;
                }
            }
            if (flag || !excludeValue.isBlank()) {
                linkedHashMap.put(configOption.key(), excludeValue);
            }
            if (configOption.type() == OptionType.INCLUSION_EXCLUSION && configOption.pairedWith() != null && (row = this.rows.get(configOption.key())) != null && (includeValue = ((Row)row).editor()) instanceof OptionEditors.InclusionExclusionEditor && (includeValue = ((OptionEditors.InclusionExclusionEditor)(editor = (OptionEditors.InclusionExclusionEditor)includeValue)).getExcludeValue()) != null && !((String)includeValue).isBlank()) {
                linkedHashMap.put(configOption.pairedWith(), (String)includeValue);
            }
            if (!configOption.hasModuleFilter() || (row = this.moduleFilters.get(configOption.key())) == null) continue;
            editor = ((CollapsibleFilterPanel)row).getIncludeValue();
            includeValue = ((CollapsibleFilterPanel)row).getExcludeValue();
            if (editor != null && !((String)editor).isBlank()) {
                linkedHashMap.put(configOption.key() + ".include", (String)editor);
            }
            if (includeValue == null || ((String)includeValue).isBlank()) continue;
            linkedHashMap.put(configOption.key() + ".exclude", (String)includeValue);
        }
        linkedHashMap.putAll(this.unknownKeys);
        return linkedHashMap;
    }

    


    public Map<String, String> unknownKeys() {
        return this.unknownKeys;
    }

    


    private void recomputeDependencies() {
        LinkedHashMap<String, Boolean> linkedHashMap = new LinkedHashMap<String, Boolean>();
        for (ConfigOption configOption : this.schema.allOptions()) {
            OptionEditors.Editor editor;
            CollapsibleFilterPanel collapsibleFilterPanel;
            boolean flag;
            OptionEditors.Editor editor2;
            Row row;
            boolean flag2 = true;
            String key = configOption.dependsOn();
            if (key != null) {
                OptionEditors.BooleanEditor booleanEditor;
                row = this.rows.get(key);
                boolean flag3 = row != null && (editor2 = row.editor()) instanceof OptionEditors.BooleanEditor && (booleanEditor = (OptionEditors.BooleanEditor)editor2).isSelected();
                flag = linkedHashMap.getOrDefault(key, Boolean.TRUE);
                boolean flag4 = flag2 = flag3 && flag;
            }
            if (this.trialLockedKeys.contains(configOption.key())) {
                flag2 = false;
            }
            row = this.rows.get(configOption.key());
            row.editor().setEnabled(flag2);
            row.label().setEnabled(flag2);
            if (row.description() != null) {
                row.description().setEnabled(flag2);
            }
            linkedHashMap.put(configOption.key(), flag2);
            if (!configOption.hasModuleFilter() || (collapsibleFilterPanel = this.moduleFilters.get(configOption.key())) == null) continue;
            flag = flag2 && (editor = row.editor()) instanceof OptionEditors.BooleanEditor && ((OptionEditors.BooleanEditor)(editor2 = (OptionEditors.BooleanEditor)editor)).isSelected();
            collapsibleFilterPanel.setVisible(flag);
            collapsibleFilterPanel.setEnabled(flag);
        }
    }

    private record Row(OptionEditors.Editor editor, JLabel label, JLabel description) {
    }
}
