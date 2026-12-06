package me.jumanji144.jvmtp.gui;

import java.util.List;
import me.jumanji144.jvmtp.gui.OptionType;

public final class ConfigOption {
    private final String key;
    private final String label;
    private final OptionType type;
    private String defaultValue = "";
    private String description = null;
    private String dependsOn = null;
    


    private List<String> choices = List.of();
    private boolean editable = false;
    private boolean directoryOnly = false;
    private String pairedWith = null;
    private boolean hasModuleFilter = false;
    private boolean trialRestricted = false;
    private boolean experimental = false;

    


    private ConfigOption(String key, String label, OptionType optionType) {
        this.key = key;
        this.label = label;
        this.type = optionType;
    }

    


    public static ConfigOption of(String key, String label, OptionType optionType) {
        return new ConfigOption(key, label, optionType);
    }

    


    public ConfigOption defaultValue(String value) {
        this.defaultValue = value == null ? "" : value;
        return this;
    }

    


    public ConfigOption defaultValue(boolean flag) {
        return this.defaultValue(Boolean.toString(flag));
    }

    


    public ConfigOption describe(String description) {
        this.description = description;
        return this;
    }

    


    public ConfigOption dependsOn(String dependencyKey) {
        this.dependsOn = dependencyKey;
        return this;
    }

    


    public ConfigOption choices(String ... choice) {
        this.choices = List.of(choice);
        return this;
    }

    


    public ConfigOption editable() {
        this.editable = true;
        return this;
    }

    


    public ConfigOption directoryOnly() {
        this.directoryOnly = true;
        return this;
    }

    


    public ConfigOption pairedWith(String pairedKey) {
        this.pairedWith = pairedKey;
        return this;
    }

    


    public ConfigOption moduleFilter() {
        this.hasModuleFilter = true;
        return this;
    }

    


    public ConfigOption trialRestricted() {
        this.trialRestricted = true;
        return this;
    }

    


    public ConfigOption experimental() {
        this.experimental = true;
        return this;
    }

    


    public String key() {
        return this.key;
    }

    


    public String label() {
        return this.label;
    }

    


    public OptionType type() {
        return this.type;
    }

    


    public String defaultValue() {
        return this.defaultValue;
    }

    


    public String description() {
        return this.description;
    }

    


    public String dependsOn() {
        return this.dependsOn;
    }

    


    public List<String> choices() {
        return this.choices;
    }

    


    public boolean isEditable() {
        return this.editable;
    }

    


    public boolean isDirectoryOnly() {
        return this.directoryOnly;
    }

    


    public String pairedWith() {
        return this.pairedWith;
    }

    


    public boolean hasModuleFilter() {
        return this.hasModuleFilter;
    }

    


    public boolean isTrialRestricted() {
        return this.trialRestricted;
    }

    


    public boolean isExperimental() {
        return this.experimental;
    }
}
