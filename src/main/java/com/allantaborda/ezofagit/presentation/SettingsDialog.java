/*
 * EzofaGit - Git client with a Java Swing interface
 * Copyright (C) 2026 Allan Taborda dos Santos
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General
 * Public License as published by the Free Software Foundation, version 3 of the License.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the
 * implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License
 * for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program. If not, see
 * <https://www.gnu.org/licenses/>.
 */
package com.allantaborda.ezofagit.presentation;

import com.allantaborda.ezofagit.business.GitTools;
import com.allantaborda.ezofagit.business.Language;
import com.allantaborda.ezofagit.business.Settings;
import com.allantaborda.ezofagit.business.Texts;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.io.IOException;
import java.nio.file.InvalidPathException;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

/** Dialog for changing the program settings. */
final class SettingsDialog {

    private final JComboBox<Language> languageField = new JComboBox<>(Language.values());
    private final JCheckBox createHooksField = new JCheckBox(Texts.get("settings.create_hooks"));
    private final JCheckBox useSystemGitField = new JCheckBox(Texts.get("settings.use_system_git"));
    private final JLabel gitPathLabel = new JLabel(Texts.get("settings.git_path"));
    private final JTextField gitPathField = new JTextField(32);
    private final JButton chooseGitButton = new JButton(Texts.get("button.choose"));
    private final JButton okButton = new JButton(Texts.get("button.ok"));
    private final JPanel content = new JPanel(new GridBagLayout());

    private SettingsDialog(Settings settings) {
        languageField.setMaximumRowCount(Language.values().length);
        languageField.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean selected, boolean focused) {
                return super.getListCellRendererComponent(
                        list, ((Language) value).getName(), index, selected, focused);
            }
        });
        languageField.setSelectedItem(settings.getLanguage());
        createHooksField.setSelected(settings.isCreateHooks());
        useSystemGitField.setSelected(settings.isUseSystemGit());
        useSystemGitField.addActionListener(e -> updateGitFields());
        gitPathField.setText(settings.getGitPath());
        gitPathField.setEditable(false);
        chooseGitButton.addActionListener(e -> chooseGit());
        updateGitFields();

        JLabel languageLabel = new JLabel(Texts.get("settings.language"));
        languageLabel.setLabelFor(languageField);
        gitPathLabel.setLabelFor(gitPathField);
        add(languageLabel, 0, 0, 1);
        add(languageField, 0, 1, 2);
        add(createHooksField, 1, 0, 3);
        add(useSystemGitField, 2, 0, 3);
        add(gitPathLabel, 3, 0, 1);
        add(gitPathField, 3, 1, 1);
        add(chooseGitButton, 3, 2, 1);

        JButton aboutButton = new JButton(Texts.get("button.about", EzofaGit.NAME));
        aboutButton.addActionListener(e -> AboutDialog.open(content));
        JPanel aboutBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0)); // Keeps the button from being stretched.
        aboutBar.add(aboutButton);
        add(aboutBar, 4, 0, 3);
    }

    /** Returns the settings chosen by the user or null if the user cancels or closes the dialog. */
    static Settings open(Component parent, Settings settings) {
        SettingsDialog dialog = new SettingsDialog(settings);
        if (!Dialogs.showOkCancel(parent, Texts.get("button.settings"), null, dialog.content,
                dialog.languageField, dialog.okButton)) {
            return null;
        }
        return new Settings((Language) dialog.languageField.getSelectedItem(), dialog.createHooksField.isSelected(),
                dialog.useSystemGitField.isSelected(), dialog.gitPathField.getText());
    }

    private void add(JComponent component, int row, int column, int width) {
        GridBagConstraints position = new GridBagConstraints();
        position.gridx = column;
        position.gridy = row;
        position.gridwidth = width;
        position.fill = GridBagConstraints.HORIZONTAL;
        position.weightx = component == gitPathField ? 1 : 0;
        position.insets = new Insets(4, 4, 4, 4);
        content.add(component, position);
    }

    /** The path only matters when the system's git is not used, and then it is required. */
    private void updateGitFields() {
        boolean usePath = !useSystemGitField.isSelected();
        gitPathLabel.setEnabled(usePath);
        gitPathField.setEnabled(usePath);
        chooseGitButton.setEnabled(usePath);
        okButton.setEnabled(!usePath || !gitPathField.getText().isEmpty());
    }

    private void chooseGit() {
        String gitPath = gitPathField.getText();
        if (gitPath.isEmpty()) {
            String programs = System.getenv("ProgramFiles"); // Only exists on Windows.
            gitPath = programs != null ? programs : "/usr";
        }
        JFileChooser chooser = new JFileChooser(new File(gitPath));
        chooser.setDialogTitle(Texts.get("dialog.git_folder.title"));
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setAcceptAllFileFilterUsed(false);
        if (chooser.showDialog(content, Texts.get("button.choose")) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            gitPathField.setText(GitTools.findInstallation(chooser.getSelectedFile().toPath()).toString());
            updateGitFields();
        } catch (IOException | InvalidPathException e) {
            JOptionPane.showMessageDialog(content, e.getMessage(), Texts.get("button.settings"),
                    JOptionPane.ERROR_MESSAGE);
        }
    }
}
