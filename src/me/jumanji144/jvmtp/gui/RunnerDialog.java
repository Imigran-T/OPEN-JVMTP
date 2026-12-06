package me.jumanji144.jvmtp.gui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import me.jumanji144.jvmtp.gui.ConfigIO;
import me.jumanji144.jvmtp.gui.ConfigSchema;

public final class RunnerDialog
extends JFrame {
    private static final String MAIN_CLASS = "me.jumanji144.jvmtp.JvmTP";
    private final ConfigSchema schema;
    private final Supplier<Map<String, String>> configSupplier;
    


    private final JTextField jarField = new JTextField();
    


    private final JTextField workdirField = new JTextField();
    


    private final JRadioButton useEditorConfig = new JRadioButton("Current editor settings", true);
    


    private final JRadioButton useFileConfig = new JRadioButton("Config file:");
    


    private final JTextField configFileField = new JTextField();
    


    private final JButton configBrowse = new JButton("Browse\u2026");
    


    private final JCheckBox logEnabled = new JCheckBox("Write log to file:");
    


    private final JTextField logField = new JTextField();
    


    private final JCheckBox logAppend = new JCheckBox("append");
    


    private final JButton runButton = new JButton("Run");
    


    private final JButton stopButton = new JButton("Stop");
    


    private final JButton clearButton = new JButton("Clear output");
    


    private final JTextArea console = new JTextArea();
    


    private final JLabel status = new JLabel(" ");
    private volatile Process process;

    


    public RunnerDialog(JFrame owner, ConfigSchema configSchema, Supplier<Map<String, String>> supplier, Path logPath) {
        super("Run jvmtp");
        this.schema = configSchema;
        this.configSupplier = supplier;
        this.setDefaultCloseOperation(0);
        this.setLayout(new BorderLayout());
        this.add((Component)this.buildInputs(logPath), "North");
        this.add((Component)this.buildConsole(), "Center");
        this.add((Component)this.buildButtons(), "South");
        this.workdirField.setText(System.getProperty("user.dir"));
        if (logPath != null) {
            this.configFileField.setText(logPath.toString());
        }
        this.updateConfigEnabled();
        this.setRunning(false);
        this.addWindowListener(new WindowAdapter(){

            @Override
            public void windowClosing(WindowEvent windowEvent) {
                RunnerDialog.this.onClose();
            }
        });
        this.setSize(760, 620);
        this.setLocationRelativeTo(owner);
    }

    


    private JComponent buildInputs(Path jarPath) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(new EmptyBorder(12, 12, 8, 12));
        GridBagConstraints gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.insets = new Insets(4, 4, 4, 4);
        gridBagConstraints.anchor = 17;
        gridBagConstraints.gridy = 0;
        RunnerDialog.addLabel(panel, gridBagConstraints, "Input JAR:");
        this.jarField.setToolTipText("The jar to transpile/obfuscate");
        RunnerDialog.addField(panel, gridBagConstraints, this.jarField, this.browseButton(this.jarField, true, "JAR files (*.jar)", "jar"));
        ++gridBagConstraints.gridy;
        RunnerDialog.addLabel(panel, gridBagConstraints, "Working dir:");
        this.workdirField.setToolTipText("jvmtp resolves relative paths (output folder, user/ intrinsics) against this");
        RunnerDialog.addField(panel, gridBagConstraints, this.workdirField, this.browseButton(this.workdirField, false, null, null));
        ++gridBagConstraints.gridy;
        RunnerDialog.addLabel(panel, gridBagConstraints, "Configuration:");
        ButtonGroup buttonGroup = new ButtonGroup();
        buttonGroup.add(this.useEditorConfig);
        buttonGroup.add(this.useFileConfig);
        this.useEditorConfig.addActionListener(actionEvent -> this.updateConfigEnabled());
        this.useFileConfig.addActionListener(actionEvent -> this.updateConfigEnabled());
        JPanel panel2 = new JPanel(new BorderLayout(8, 0));
        panel2.add((Component)this.useEditorConfig, "West");
        panel2.add((Component)this.useFileConfig, "Center");
        gridBagConstraints.gridx = 1;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.fill = 2;
        gridBagConstraints.gridwidth = 2;
        panel.add((Component)panel2, gridBagConstraints);
        gridBagConstraints.gridwidth = 1;
        ++gridBagConstraints.gridy;
        gridBagConstraints.gridx = 1;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.fill = 2;
        JPanel panel3 = new JPanel(new BorderLayout(4, 0));
        panel3.add((Component)this.configFileField, "Center");
        this.configBrowse.addActionListener(actionEvent -> this.chooseInto(this.configFileField, true, "Configuration files (*.conf)", "conf"));
        panel3.add((Component)this.configBrowse, "East");
        panel.add((Component)panel3, gridBagConstraints);
        ++gridBagConstraints.gridy;
        gridBagConstraints.gridx = 0;
        gridBagConstraints.weightx = 0.0;
        gridBagConstraints.fill = 0;
        panel.add((Component)this.logEnabled, gridBagConstraints);
        this.logEnabled.addActionListener(actionEvent -> this.updateLogEnabled());
        gridBagConstraints.gridx = 1;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.fill = 2;
        JPanel panel4 = new JPanel(new BorderLayout(4, 0));
        panel4.add((Component)this.logField, "Center");
        JPanel panel5 = new JPanel(new BorderLayout(4, 0));
        panel5.add((Component)this.browseButton(this.logField, false, null, null), "West");
        panel5.add((Component)this.logAppend, "East");
        panel4.add((Component)panel5, "East");
        panel.add((Component)panel4, gridBagConstraints);
        this.updateLogEnabled();
        return panel;
    }

    


    private JComponent buildConsole() {
        this.console.setEditable(false);
        this.console.setFont(new Font("Monospaced", 0, 12));
        this.console.setLineWrap(false);
        JScrollPane scrollPane = new JScrollPane(this.console);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Output"));
        scrollPane.setPreferredSize(new Dimension(0, 320));
        return scrollPane;
    }

    


    private JComponent buildButtons() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(new EmptyBorder(0, 12, 8, 12));
        this.status.setBorder(new EmptyBorder(4, 2, 6, 2));
        panel.add((Component)this.status, "North");
        JPanel panel2 = new JPanel();
        panel2.setLayout(new BoxLayout(panel2, 0));
        this.runButton.addActionListener(actionEvent -> this.run());
        this.stopButton.addActionListener(actionEvent -> this.stop());
        this.clearButton.addActionListener(actionEvent -> this.console.setText(""));
        JButton button = new JButton("Close");
        button.addActionListener(actionEvent -> this.onClose());
        panel2.add(this.clearButton);
        panel2.add(Box.createHorizontalGlue());
        panel2.add(this.stopButton);
        panel2.add(Box.createHorizontalStrut(6));
        panel2.add(this.runButton);
        panel2.add(Box.createHorizontalStrut(6));
        panel2.add(button);
        panel.add((Component)panel2, "South");
        return panel;
    }

    


    private static void addLabel(JPanel panel, GridBagConstraints gridBagConstraints, String label) {
        gridBagConstraints.gridx = 0;
        gridBagConstraints.weightx = 0.0;
        gridBagConstraints.fill = 0;
        panel.add((Component)new JLabel(label), gridBagConstraints);
    }

    


    private static void addField(JPanel panel, GridBagConstraints gridBagConstraints, JTextField field, JButton button) {
        gridBagConstraints.gridx = 1;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.fill = 2;
        JPanel panel2 = new JPanel(new BorderLayout(4, 0));
        panel2.add((Component)field, "Center");
        panel2.add((Component)button, "East");
        panel.add((Component)panel2, gridBagConstraints);
    }

    


    private JButton browseButton(JTextField field, boolean flag, String dialogTitle, String initialPath) {
        JButton button = new JButton("Browse\u2026");
        button.addActionListener(actionEvent -> this.chooseInto(field, flag, dialogTitle, initialPath));
        return button;
    }

    


    private void chooseInto(JTextField field, boolean directories, String title, String extension) {
        String dialogTitle;
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(directories ? 0 : 1);
        if (title != null) {
            chooser.setFileFilter(new FileNameExtensionFilter(title, extension));
        }
        if ((dialogTitle = field.getText()) != null && !dialogTitle.isBlank()) {
            chooser.setSelectedFile(new File(dialogTitle));
        }
        if (chooser.showOpenDialog(this) == 0) {
            field.setText(chooser.getSelectedFile().getPath());
        }
    }

    


    private void updateConfigEnabled() {
        boolean flag = this.useFileConfig.isSelected();
        this.configFileField.setEnabled(flag);
        this.configBrowse.setEnabled(flag);
    }

    


    private void updateLogEnabled() {
        boolean flag = this.logEnabled.isSelected();
        this.logField.setEnabled(flag);
        this.logAppend.setEnabled(flag);
    }

    


    private void run() {
        Object process;
        String command = this.jarField.getText().trim();
        if (command.isEmpty() || !Files.isRegularFile(Path.of(command, new String[0]), new LinkOption[0])) {
            this.error("Select an existing input JAR first.");
            return;
        }
        Path jarPath = Path.of(this.workdirField.getText().isBlank() ? System.getProperty("user.dir") : this.workdirField.getText().trim(), new String[0]);
        if (!Files.isDirectory(jarPath, new LinkOption[0])) {
            this.error("Working directory does not exist:\n" + String.valueOf(jarPath));
            return;
        }
        if (this.useFileConfig.isSelected() && (((String)(process = this.configFileField.getText().trim())).isEmpty() || !Files.isRegularFile(Path.of((String)process, new String[0]), new LinkOption[0]))) {
            this.error("Select an existing config file, or switch to \"Current editor settings\".");
            return;
        }
        if (this.logEnabled.isSelected() && this.logField.getText().isBlank()) {
            this.error("Enter a log file path, or uncheck \"Write log to file\".");
            return;
        }
        this.setRunning(true);
        process = new Thread(() -> this.execute(command, jarPath), "jvmtp-runner");
        ((Thread)process).setDaemon(true);
        ((Thread)process).start();
    }

    


    private void execute(String jarArg, Path workDir) {
        Path jarPath = null;
        try {
            Path logPath;
            if (this.useFileConfig.isSelected()) {
                logPath = Path.of(this.configFileField.getText().trim(), new String[0]).toAbsolutePath();
            } else {
                jarPath = Files.createTempFile("jvmtp-run-", ".conf", new FileAttribute[0]);
                ConfigIO.save(jarPath, this.schema, this.configSupplier.get());
                logPath = jarPath.toAbsolutePath();
            }
            List<String> items = this.buildCommand(jarArg, logPath);
            this.appendLine("$ " + String.join(" ", items));
            this.appendLine("");
            ProcessBuilder processBuilder = new ProcessBuilder(items).directory(workDir.toFile()).redirectErrorStream(true);
            this.process = processBuilder.start();
            try (BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(this.process.getInputStream(), StandardCharsets.UTF_8));){
                String message;
                while ((message = bufferedReader.readLine()) != null) {
                    this.appendLine(message);
                }
            }
            int index = this.process.waitFor();
            this.appendLine("");
            this.appendLine((String)(index == 0 ? "[done] jvmtp finished successfully (exit 0)" : "[error] jvmtp exited with code " + index));
            this.setStatus((String)(index == 0 ? "Finished successfully" : "Failed (exit " + index + ")"));
        }
        catch (IOException e3) {
            this.appendLine("[error] could not launch jvmtp: " + e3.getMessage());
            this.setStatus("Launch failed");
        }
        catch (InterruptedException e2) {
            Thread.currentThread().interrupt();
            this.appendLine("[stopped] run interrupted");
            this.setStatus("Stopped");
        }
        finally {
            this.process = null;
            if (jarPath != null) {
                try {
                    Files.deleteIfExists(jarPath);
                }
                catch (IOException e3) {}
            }
            SwingUtilities.invokeLater(() -> this.setRunning(false));
        }
    }

    


    private List<String> buildCommand(String jarArg, Path jarPath) {
        ArrayList<String> items = new ArrayList<String>();
        items.add(RunnerDialog.javaExecutable());
        items.add("-cp");
        items.add(System.getProperty("java.class.path"));
        items.add(MAIN_CLASS);
        items.add(jarArg);
        items.add(jarPath.toString());
        if (this.logEnabled.isSelected() && !this.logField.getText().isBlank()) {
            items.add("--log");
            items.add(this.logField.getText().trim());
            if (this.logAppend.isSelected()) {
                items.add("--log-append");
            }
        }
        return items;
    }

    


    private static String javaExecutable() {
        boolean flag = System.getProperty("os.name", "").toLowerCase().contains("win");
        return Path.of(System.getProperty("java.home"), "bin", flag ? "java.exe" : "java").toString();
    }

    


    private void stop() {
        Process process = this.process;
        if (process != null && process.isAlive()) {
            process.destroy();
            Thread thread = new Thread(() -> {
                try {
                    if (!process.waitFor(2L, TimeUnit.SECONDS)) {
                        process.destroyForcibly();
                    }
                }
                catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                }
            }, "jvmtp-runner-stop");
            thread.setDaemon(true);
            thread.start();
            this.setStatus("Stopping\u2026");
        }
    }

    


    private void onClose() {
        Process process = this.process;
        if (process != null && process.isAlive()) {
            int index = JOptionPane.showConfirmDialog(this, "A run is in progress. Stop it and close?", "Run in progress", 2, 2);
            if (index != 0) {
                return;
            }
            this.stop();
        }
        this.dispose();
    }

    


    private void setRunning(boolean flag) {
        this.runButton.setEnabled(!flag);
        this.stopButton.setEnabled(flag);
        this.status.setText(flag ? "Running\u2026" : "Idle");
    }

    


    private void appendLine(String line) {
        SwingUtilities.invokeLater(() -> {
            this.console.append(line);
            this.console.append("\n");
            this.console.setCaretPosition(this.console.getDocument().getLength());
        });
    }

    


    private void setStatus(String message) {
        SwingUtilities.invokeLater(() -> this.status.setText(message));
    }

    


    private void error(String message) {
        JOptionPane.showMessageDialog(this, message, "Cannot run", 0);
    }
}
