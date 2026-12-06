package me.jumanji144.jvmtp.gui;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Toolkit;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import javax.swing.ButtonGroup;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.KeyStroke;
import javax.swing.LookAndFeel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import me.jumanji144.jvmtp.gui.ConfigForm;
import me.jumanji144.jvmtp.gui.ConfigIO;
import me.jumanji144.jvmtp.gui.ConfigSchema;
import me.jumanji144.jvmtp.gui.RunnerDialog;

public final class ConfigGui
extends JFrame {
    private static final String TITLE = "jvmtp configuration editor";
    


    private final ConfigSchema schema = ConfigSchema.build();
    


    private final ConfigForm form = new ConfigForm(this.schema);
    


    private final JLabel status = new JLabel(" ");
    private Path currentFile;
    private boolean modified;
    private RunnerDialog runner;

    


    public ConfigGui() {
        super(TITLE);
        this.setDefaultCloseOperation(0);
        this.setLayout(new BorderLayout());
        this.add((Component)this.form, "Center");
        this.status.setBorder(new EmptyBorder(4, 8, 4, 8));
        this.add((Component)this.status, "South");
        this.setJMenuBar(this.buildMenuBar());
        this.form.onChange(this::markModified);
        this.addWindowListener(new WindowAdapter(){

            @Override
            public void windowClosing(WindowEvent windowEvent) {
                ConfigGui.this.confirmExit();
            }
        });
        this.setSize(720, 640);
        this.setLocationRelativeTo(null);
    }

    


    private JMenuBar buildMenuBar() {
        int index = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
        JMenu jMenu = new JMenu("File");
        jMenu.setMnemonic(70);
        jMenu.add(ConfigGui.menuItem("Open\u2026", 79, index, this::openDialog));
        jMenu.add(ConfigGui.menuItem("Save", 83, index, this::save));
        jMenu.add(ConfigGui.menuItem("Save As\u2026", 83, index | 0x40, this::saveAs));
        jMenu.add(ConfigGui.menuItem("Reload", 82, index, this::reload));
        jMenu.addSeparator();
        jMenu.add(ConfigGui.menuItem("Reset to Defaults", 0, 0, this::resetToDefaults));
        jMenu.addSeparator();
        jMenu.add(ConfigGui.menuItem("Exit", 0, 0, this::confirmExit));
        JMenu jMenu2 = new JMenu("View");
        jMenu2.setMnemonic(86);
        ButtonGroup buttonGroup = new ButtonGroup();
        JRadioButtonMenuItem jRadioButtonMenuItem = new JRadioButtonMenuItem("Light", true);
        JRadioButtonMenuItem jRadioButtonMenuItem2 = new JRadioButtonMenuItem("Dark");
        jRadioButtonMenuItem.addActionListener(actionEvent -> this.applyTheme(false));
        jRadioButtonMenuItem2.addActionListener(actionEvent -> this.applyTheme(true));
        buttonGroup.add(jRadioButtonMenuItem);
        buttonGroup.add(jRadioButtonMenuItem2);
        jMenu2.add(jRadioButtonMenuItem);
        jMenu2.add(jRadioButtonMenuItem2);
        JMenu jMenu3 = new JMenu("Run");
        jMenu3.setMnemonic(82);
        JMenuItem jMenuItem = new JMenuItem("Run jvmtp\u2026");
        jMenuItem.setAccelerator(KeyStroke.getKeyStroke(116, 0));
        jMenuItem.addActionListener(actionEvent -> this.openRunner());
        jMenu3.add(jMenuItem);
        JMenu jMenu4 = new JMenu("Help");
        jMenu4.setMnemonic(72);
        jMenu4.add(ConfigGui.menuItem("About", 0, 0, this::about));
        JMenuBar jMenuBar = new JMenuBar();
        jMenuBar.add(jMenu);
        jMenuBar.add(jMenu2);
        jMenuBar.add(jMenu3);
        jMenuBar.add(jMenu4);
        return jMenuBar;
    }

    


    private void openRunner() {
        if (this.runner == null) {
            this.runner = new RunnerDialog(this, this.schema, this.form::collect, this.currentFile);
        }
        this.runner.setVisible(true);
        this.runner.toFront();
        this.runner.requestFocus();
    }

    


    private void applyTheme(boolean flag) {
        FlatLaf.setup((LookAndFeel)(flag ? new FlatDarkLaf() : new FlatLightLaf()));
        FlatLaf.updateUI();
        this.setStatus(flag ? "Switched to dark theme" : "Switched to light theme");
    }

    


    private static JMenuItem menuItem(String label, int index, int index2, Runnable runnable) {
        JMenuItem jMenuItem = new JMenuItem(label);
        if (index != 0) {
            jMenuItem.setMnemonic(index);
            if (index2 != 0) {
                jMenuItem.setAccelerator(KeyStroke.getKeyStroke(index, index2));
            }
        }
        jMenuItem.addActionListener(actionEvent -> runnable.run());
        return jMenuItem;
    }

    


    public void openFile(Path path) {
        try {
            this.form.load(ConfigIO.load(path));
            this.currentFile = path;
            this.modified = false;
            this.updateTitle();
            this.setStatus("Loaded " + String.valueOf(path.toAbsolutePath()));
        }
        catch (IOException exception) {
            this.error("Could not open " + String.valueOf(path) + ":\n" + exception.getMessage());
        }
    }

    


    public void openDefaults() {
        this.form.load(ConfigIO.loadDefault());
        this.currentFile = null;
        this.modified = false;
        this.updateTitle();
        this.setStatus("No config.conf found \u2014 loaded bundled defaults (Save to create config.conf)");
    }

    


    private void openDialog() {
        if (!this.confirmDiscard()) {
            return;
        }
        JFileChooser chooser = this.configChooser();
        if (chooser.showOpenDialog(this) == 0) {
            this.openFile(chooser.getSelectedFile().toPath());
        }
    }

    


    private void reload() {
        if (this.currentFile == null) {
            this.setStatus("Nothing to reload \u2014 no file open");
            return;
        }
        if (!this.confirmDiscard()) {
            return;
        }
        this.openFile(this.currentFile);
    }

    


    private void save() {
        if (this.currentFile == null) {
            this.saveAs();
            return;
        }
        this.writeTo(this.currentFile);
    }

    


    private void saveAs() {
        JFileChooser chooser = this.configChooser();
        chooser.setSelectedFile((this.currentFile != null ? this.currentFile : Path.of("config.conf", new String[0])).toFile());
        if (chooser.showSaveDialog(this) == 0) {
            Path selectedPath = chooser.getSelectedFile().toPath();
            this.writeTo(selectedPath);
            this.currentFile = selectedPath;
            this.updateTitle();
        }
    }

    


    private void writeTo(Path path) {
        try {
            ConfigIO.save(path, this.schema, this.form.collect());
            this.modified = false;
            this.updateTitle();
            this.setStatus("Saved " + String.valueOf(path.toAbsolutePath()));
        }
        catch (IOException exception) {
            this.error("Could not save " + String.valueOf(path) + ":\n" + exception.getMessage());
        }
    }

    


    private void resetToDefaults() {
        int index = JOptionPane.showConfirmDialog(this, "Reset every option to its default value?", "Reset to Defaults", 2, 2);
        if (index == 0) {
            this.form.resetToDefaults();
            this.markModified();
            this.setStatus("Reset all options to defaults");
        }
    }

    


    private void about() {
        JOptionPane.showMessageDialog(this, "jvmtp configuration editor\n\nEdits the flat .conf file consumed by jvmtp.\nAll fields are generated automatically from the tool's option schema.", "About", 1);
    }

    


    private JFileChooser configChooser() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Configuration files (*.conf)", "conf"));
        if (this.currentFile != null && this.currentFile.getParent() != null) {
            chooser.setCurrentDirectory(this.currentFile.getParent().toFile());
        }
        return chooser;
    }

    


    private void markModified() {
        if (!this.modified) {
            this.modified = true;
            this.updateTitle();
        }
    }

    


    private void updateTitle() {
        String title = this.currentFile == null ? "untitled" : this.currentFile.getFileName().toString();
        this.setTitle((this.modified ? "*" : "") + title + " jvmtp configuration editor");
    }

    


    private void setStatus(String message) {
        this.status.setText(message);
    }

    


    private void error(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", 0);
        this.setStatus(message.replace('\n', ' '));
    }

    


    private boolean confirmDiscard() {
        if (!this.modified) {
            return true;
        }
        int index = JOptionPane.showConfirmDialog(this, "Discard unsaved changes?", "Unsaved Changes", 0, 2);
        return index == 0;
    }

    


    private void confirmExit() {
        if (!this.modified) {
            this.dispose();
            return;
        }
        int index = JOptionPane.showConfirmDialog(this, "Save changes before exiting?", "Unsaved Changes", 1, 2);
        switch (index) {
            case 0: {
                this.save();
                if (this.modified) break;
                this.dispose();
                break;
            }
            case 1: {
                this.dispose();
                break;
            }
        }
    }

    


    public static void launch(String arg) {
        SwingUtilities.invokeLater(() -> {
            FlatLightLaf.setup();
            ConfigGui configGui = new ConfigGui();
            Path configPath = ConfigGui.resolveInitialFile(arg);
            if (configPath != null) {
                configGui.openFile(configPath);
            } else {
                configGui.openDefaults();
            }
            configGui.setVisible(true);
        });
    }

    


    private static Path resolveInitialFile(String arg) {
        if (arg != null && !arg.isBlank()) {
            return Path.of(arg, new String[0]);
        }
        Path candidate = Path.of("config.conf", new String[0]);
        return Files.isRegularFile(candidate, new LinkOption[0]) ? candidate : null;
    }

    public static void main(String[] values) {
        ConfigGui.launch(values.length > 0 ? values[0] : null);
    }
}
