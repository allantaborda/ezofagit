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

import com.allantaborda.ezofagit.business.Branch;
import com.allantaborda.ezofagit.business.BranchOperations;
import com.allantaborda.ezofagit.business.BranchProtection;
import com.allantaborda.ezofagit.business.ChangedFile;
import com.allantaborda.ezofagit.business.Cloning;
import com.allantaborda.ezofagit.business.Commit;
import com.allantaborda.ezofagit.business.ConflictMarkers;
import com.allantaborda.ezofagit.business.Differences;
import com.allantaborda.ezofagit.business.Discard;
import com.allantaborda.ezofagit.business.GitTools;
import com.allantaborda.ezofagit.business.History;
import com.allantaborda.ezofagit.business.IgnoredFiles;
import com.allantaborda.ezofagit.business.OngoingOperation;
import com.allantaborda.ezofagit.business.RepositoryBranches;
import com.allantaborda.ezofagit.business.RepositoryChanges;
import com.allantaborda.ezofagit.business.RepositoryCreation;
import com.allantaborda.ezofagit.business.RepositoryList;
import com.allantaborda.ezofagit.business.StagingArea;
import com.allantaborda.ezofagit.business.Settings;
import com.allantaborda.ezofagit.business.Stash;
import com.allantaborda.ezofagit.business.StashOperations;
import com.allantaborda.ezofagit.business.Synchronization;
import com.allantaborda.ezofagit.business.Texts;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/** Main window of the Git client. */
public class MainWindow extends JFrame {

    private static final int GAP = 8;

    private final GitTools gitTools = new GitTools();
    private final RepositoryCreation repositoryCreation = new RepositoryCreation();
    private final Cloning cloning = new Cloning();
    private final StagingArea stagingArea = new StagingArea();
    private final ConflictMarkers conflictMarkers = new ConflictMarkers();
    private final Differences differences = new Differences();
    private final History history = new History();
    private final Discard discard = new Discard();
    private final IgnoredFiles ignoredFiles = new IgnoredFiles();
    private final Synchronization synchronization = new Synchronization();
    private final BranchOperations branchOperations = new BranchOperations();
    private final StashOperations stashOperations = new StashOperations();
    private final BranchProtection branchProtection = new BranchProtection();
    private final RepositoryList repositoryList = new RepositoryList();

    /** Reapply the component texts when the language changes. Must come before the components. */
    private final List<Runnable> componentTexts = new ArrayList<>();

    private final DefaultListModel<String> repositoryModel = new DefaultListModel<>();
    private final DefaultListModel<Branch> branchModel = new DefaultListModel<>();
    private final DefaultListModel<ChangedFile> unstagedModel = new DefaultListModel<>();
    private final DefaultListModel<ChangedFile> stagedModel = new DefaultListModel<>();

    private final JList<String> repositoryListView = new JList<>(repositoryModel);
    private final JList<Branch> branchListView = new JList<>(branchModel);
    private final JList<ChangedFile> unstagedListView = new JList<>(unstagedModel) {
        /** Called when the menu is about to open; selects the file under the mouse, if it is not selected yet. */
        @Override
        public Point getPopupLocation(MouseEvent e) {
            int index = e != null ? locationToIndex(e.getPoint()) : -1;
            if (index >= 0 && getCellBounds(index, index).contains(e.getPoint()) && !isSelectedIndex(index)) {
                setSelectedIndex(index);
            }
            return super.getPopupLocation(e);
        }
    };
    private final JList<ChangedFile> stagedListView = new JList<>(stagedModel);

    private final JTextField repositoryFilterField = new JTextField();
    private final JTextField branchFilterField = new JTextField();
    private final JTextArea messageField = new JTextArea();
    private final JCheckBox amendField = new JCheckBox();
    private final JTextArea terminalOutput = new JTextArea();

    private final JButton newRepositoryButton = createButton("button.new_repository");
    private final JButton cloneRepositoryButton = createButton("button.clone_repository");
    private final JButton removeRepositoryButton = createButton("button.remove_repository");
    private final JButton newBranchButton = createButton("button.new_branch");
    private final JButton renameBranchButton = createButton("button.rename_branch");
    private final JButton deleteBranchButton = createButton("button.delete_branch");
    private final JButton protectButton = new JButton();
    private final JButton updateBranchesButton = createButton("button.update_branches");
    private final JButton historyButton = createButton("button.history");
    private final JButton stashButton = createButton("button.stash");
    private final JButton selectAllUnstagedButton = createButton("button.select_all");
    private final JButton stageButton = createButton("button.add");
    private final JButton discardButton = createButton("button.discard");
    private final JButton selectAllStagedButton = createButton("button.select_all");
    private final JButton unstageButton = createButton("button.unstage");
    private final JButton statusButton = createButton("button.status");
    private final JButton pullButton = createButton("button.pull");
    private final JButton commitButton = new JButton();
    private final JButton pushButton = createButton("button.push");
    private final JButton mergeButton = new JButton();
    private final JButton terminalButton = createButton("button.open_terminal", GitTools.getTerminalName());
    private final JButton gitkButton = createButton("button.gitk");
    private final JButton settingsButton = createButton("button.settings");

    /** Message of the last commit, placed in the field to be corrected; null if the field only has the user's text. */
    private String messageToAmend;

    private final JMenuItem ignoreItem = new JMenuItem();

    private final JSplitPane centralPanels;

    /** All the user's repositories, including those hidden by the filter. */
    private List<String> repositories = new ArrayList<>();

    /** Open repository, which the filter may have hidden from the list; null if none was selected. */
    private String currentRepository;

    /** True while the filter rebuilds the list, so that the selection change is not taken as the user's. */
    private boolean filteringRepositories;

    /** Branches of the current repository; null if no repository is selected or if reading failed. */
    private RepositoryBranches branches;

    /** Number of the last refresh requested, used to drop the results of earlier reads. */
    private int lastRefresh;

    private int readsInProgress;

    /** True during a change, since git does not accept two at once in the same repository. */
    private boolean changingRepository;

    public MainWindow() {
        showBranches(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setIconImages(ProgramIcon.load()); // The dialogs inherit it.

        configureComponents();
        configureActions();
        loadRepositories();

        JPanel mainArea = new JPanel(new BorderLayout(GAP, GAP));
        mainArea.setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));
        centralPanels = split(JSplitPane.HORIZONTAL_SPLIT, createLeftPanel(), createRightPanel(), 0.5);
        mainArea.add(centralPanels, BorderLayout.CENTER);
        mainArea.add(createMainButtons(), BorderLayout.SOUTH);

        setContentPane(split(JSplitPane.VERTICAL_SPLIT, mainArea,
                withTitle("panel.terminal", terminalOutput, 130), 1.0));
        applyTexts();

        pack();
        adjustWidth();
        setLocationRelativeTo(null);
    }

    private void showBranches(RepositoryBranches newBranches) {
        if (branches == null || newBranches == null
                || !Objects.equals(branches.getLastCommit(), newBranches.getLastCommit())) {
            amendField.setSelected(false); // The choice was about another commit.
        }
        branches = newBranches;
        filterBranches();
        applyRepositoryTexts();
    }

    /** Title and buttons that depend on the state of the repository. */
    private void applyRepositoryTexts() {
        String title = EzofaGit.NAME + " v" + EzofaGit.VERSION;
        if (branches != null) {
            String remoteName = branches.getRemoteName().isEmpty()
                    ? Texts.get("title.no_remote") : branches.getRemoteName();
            title += " - " + branches.getCurrent() + " : " + remoteName;
        }
        setTitle(title);
        mergeButton.setText(Texts.get(mergeButtonText(branches)));
        commitButton.setText(Texts.get(isRebasing() ? "button.continue_rebase" : "button.commit"));
        applyProtectButtonText();
        updateButtons();
    }

    /**
     * The text depends on the selected branch; the size is that of the longest text, so that the buttons do
     * not move.
     */
    private void applyProtectButtonText() {
        protectButton.setPreferredSize(null);
        protectButton.setText(Texts.get("button.protect"));
        Dimension size = protectButton.getPreferredSize();
        protectButton.setText(Texts.get("button.unprotect"));
        size.width = Math.max(size.width, protectButton.getPreferredSize().width);
        protectButton.setPreferredSize(size);

        Branch selected = branchListView.getSelectedValue();
        if (selected == null || !selected.isProtected()) {
            protectButton.setText(Texts.get("button.protect"));
        }
    }

    /** Puts all the texts of the window in the current language. */
    private void applyTexts() {
        // These apply to Java's own texts, such as those of the folder chooser. The default locale also has to
        // change because Java falls back to it, not to English, when it does not find the requested translation.
        Locale.setDefault(Texts.getLanguage().getLocale());
        JComponent.setDefaultLocale(Texts.getLanguage().getLocale());

        componentTexts.forEach(Runnable::run);
        applyRepositoryTexts();

        // Changing the renderer makes the list recalculate the width of the items, which changes with the
        // language.
        branchListView.setCellRenderer(new BranchRenderer());
        unstagedListView.setCellRenderer(new FileRenderer());
        stagedListView.setCellRenderer(new FileRenderer());
    }

    /** Makes sure that the buttons fit, since the size of the texts changes with the language. */
    private void adjustWidth() {
        int borders = getInsets().left + getInsets().right;
        // If the window is smaller than the minimum, Swing enlarges it.
        setMinimumSize(new Dimension(getContentPane().getPreferredSize().width + borders, 590));
        validate();
        centralPanels.resetToPreferredSizes();
    }

    private void changeSettings() {
        Settings previous = Settings.getCurrent();
        Settings chosen = SettingsDialog.open(this, previous);
        if (chosen == null) {
            return;
        }
        try {
            Settings.change(chosen);
        } catch (IOException e) {
            writeToTerminal(Texts.get("error.save_settings", e.getMessage()));
        }
        applyTexts();
        adjustWidth();
        if (chosen.isCreateHooks() != previous.isCreateHooks()) {
            // Branches that are already protected must follow the new setting too, in all repositories.
            changeRepository("error.update_hooks",
                    () -> Texts.get("result.hooks_updated", branchProtection.updateAllHooks()), () -> { });
        } else {
            refreshRepository(true); // The git may be another one, and the text for a detached HEAD is translated.
        }
    }

    private JButton createButton(String key, Object... values) {
        JButton button = new JButton();
        componentTexts.add(() -> button.setText(Texts.get(key, values)));
        return button;
    }

    private boolean isRebasing() {
        return branches != null && branches.getOngoingOperation() == OngoingOperation.REBASE;
    }

    /** Text key. During a merge or rebase it is not possible to start a merge, and the button aborts them. */
    private static String mergeButtonText(RepositoryBranches branches) {
        if (branches == null || branches.getOngoingOperation() == OngoingOperation.NONE) {
            return "button.merge";
        }
        return branches.getOngoingOperation() == OngoingOperation.MERGE
                ? "button.abort_merge" : "button.abort_rebase";
    }

    private void showChanges(RepositoryChanges changes) {
        fill(unstagedModel, changes != null ? changes.getUnstaged() : Collections.emptyList());
        fill(stagedModel, changes != null ? changes.getStaged() : Collections.emptyList());
        updateFileButtons();
        updateCommitButton();
    }

    /** Only touches the list if something changed, to keep the selection and the scroll position. */
    private static void fill(DefaultListModel<ChangedFile> model, List<ChangedFile> files) {
        if (!Collections.list(model.elements()).equals(files)) {
            model.clear();
            model.addAll(files);
        }
    }

    private void clearRepository() {
        showBranches(null);
        showChanges(null);
    }

    /** Reads the branches and the changes of the selected repository again. */
    private void refreshRepository(boolean reportError) {
        lastRefresh++;
        String repository = currentRepository;
        if (repository == null) {
            clearRepository();
            return;
        }
        read("error.read_branches", () -> RepositoryBranches.read(Paths.get(repository)),
                this::showBranches, reportError);
        read("error.read_changes", () -> RepositoryChanges.read(Paths.get(repository)),
                this::showChanges, reportError);
    }

    /** Reads in the background, so that the window does not freeze while git runs. On error, shows null. */
    private <T> void read(String errorKey, GitOperation<T> readOperation, Consumer<T> display, boolean reportError) {
        int refresh = lastRefresh;
        readsInProgress++;
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws IOException {
                return readOperation.run();
            }

            @Override
            protected void done() {
                readsInProgress--;
                if (refresh != lastRefresh) {
                    return; // Another refresh was requested during the read; this result is out of date.
                }
                try {
                    display.accept(get());
                } catch (InterruptedException | ExecutionException e) {
                    display.accept(null);
                    if (reportError) {
                        writeToTerminal(Texts.get(errorKey, messageOf(e)));
                    }
                }
            }
        }.execute();
    }

    private void configureComponents() {
        repositoryListView.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        branchListView.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        messageField.setLineWrap(true);
        messageField.setWrapStyleWord(true);

        JPopupMenu unstagedMenu = new JPopupMenu();
        unstagedMenu.add(ignoreItem);
        unstagedListView.setComponentPopupMenu(unstagedMenu);
        componentTexts.add(() -> ignoreItem.setText(Texts.get("button.ignore")));

        componentTexts.add(() -> amendField.setText(Texts.get("label.amend")));

        terminalOutput.setEditable(false);
        terminalOutput.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
    }

    private void configureActions() {
        newRepositoryButton.addActionListener(e -> addRepository());
        cloneRepositoryButton.addActionListener(e -> cloneRepository());
        removeRepositoryButton.addActionListener(e -> removeRepository());
        settingsButton.addActionListener(e -> changeSettings());
        commitButton.addActionListener(e -> commit());
        amendField.addItemListener(e -> changeAmending());
        pullButton.addActionListener(e -> runCommand("pull", synchronization::pull));
        pushButton.addActionListener(e -> doPush());
        mergeButton.addActionListener(e -> doMerge());
        newBranchButton.addActionListener(e -> createBranch());
        renameBranchButton.addActionListener(e -> renameBranch());
        deleteBranchButton.addActionListener(e -> deleteBranch());
        protectButton.addActionListener(e -> changeProtection());
        branchListView.addListSelectionListener(e -> {
            applyProtectButtonText();
            updateRenameButton();
        });
        updateBranchesButton.addActionListener(e -> updateRemoteBranches());
        historyButton.addActionListener(e -> showHistory());
        stashButton.addActionListener(e -> showStashes());
        selectAllUnstagedButton.addActionListener(e -> selectAll(unstagedListView));
        stageButton.addActionListener(e -> moveFiles(unstagedListView.getSelectedValuesList(), true));
        discardButton.addActionListener(e -> discardChanges());
        ignoreItem.addActionListener(e -> ignoreFiles());
        unstagedListView.addListSelectionListener(e -> updateFileButtons());
        selectAllStagedButton.addActionListener(e -> selectAll(stagedListView));
        unstageButton.addActionListener(e -> moveFiles(stagedListView.getSelectedValuesList(), false));
        stagedListView.addListSelectionListener(e -> updateFileButtons());
        statusButton.addActionListener(e -> runCommand("status", RepositoryChanges::readStatus));
        removeRepositoryButton.setEnabled(false);
        repositoryListView.addListSelectionListener(e -> {
            removeRepositoryButton.setEnabled(!repositoryListView.isSelectionEmpty());
            if (!e.getValueIsAdjusting() && !filteringRepositories) {
                currentRepository = repositoryListView.getSelectedValue();
                saveSelectedAsDefault();
                clearRepository();
                refreshRepository(true);
            }
        });
        ListFilter.onTextChange(repositoryFilterField, this::filterRepositories);
        ListFilter.onTextChange(branchFilterField, this::filterBranches);
        ListFilter.onTextChange(messageField, this::updateCommitButton);
        onDoubleClick(branchListView, this::switchBranch);
        onDoubleClick(unstagedListView, file -> showDifferences(file, false));
        onDoubleClick(stagedListView, file -> showDifferences(file, true));

        FileDragHandler dragHandler = new FileDragHandler(() -> !changingRepository,
                (target, files) -> moveFiles(files, target == stagedListView));
        dragHandler.installOn(unstagedListView);
        dragHandler.installOn(stagedListView);

        // When returning to the window, reflects what was done outside it, such as a checkout in a terminal.
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowActivated(WindowEvent e) {
                // If a read is already in progress, repeating it would only drop the errors it would report.
                if (readsInProgress == 0) {
                    refreshRepository(false);
                }
            }
        });

        terminalButton.addActionListener(e -> openTool(GitTools.getTerminalName(), gitTools::openTerminal));
        gitkButton.addActionListener(e -> openTool("Gitk", gitTools::openGitk));
    }

    private void loadRepositories() {
        try {
            showRepositories(repositoryList.getDefault());
        } catch (IOException e) {
            writeToTerminal(Texts.get("error.read_repositories", e.getMessage()));
        }
    }

    private void showRepositories(String selected) throws IOException {
        repositories = repositoryList.load();
        repositoryFilterField.setText(""); // The filter could hide the repository that is about to be selected.
        filterRepositories();
        repositoryListView.setSelectedValue(selected, true);
    }

    /**
     * Shows only the repositories containing the filter text. The current one stays open even if it leaves the
     * list.
     */
    private void filterRepositories() {
        filteringRepositories = true;
        try {
            repositoryModel.clear();
            repositoryModel.addAll(ListFilter.apply(repositories, repositoryFilterField, repository -> repository));
            repositoryListView.setSelectedValue(currentRepository, true);
        } finally {
            filteringRepositories = false;
        }
    }

    /**
     * Shows only the branches with the filter text in their name, keeping the selection if it is still in the
     * list.
     */
    private void filterBranches() {
        Branch selected = branchListView.getSelectedValue();
        branchModel.clear();
        if (branches != null) {
            branchModel.addAll(ListFilter.apply(branches.getBranches(), branchFilterField, Branch::getName));
            branchListView.setSelectedValue(selected, true);
        }
    }

    /** The selected repository becomes the one that opens when the program starts. */
    private void saveSelectedAsDefault() {
        String repository = currentRepository;
        if (repository == null) {
            return;
        }
        try {
            repositoryList.setDefault(repository);
        } catch (IOException e) {
            writeToTerminal(Texts.get("error.save_default", e.getMessage()));
        }
    }

    /**
     * Folder that contains the selected repository or, with no selection, the default one. Returns null, which
     * makes the chooser use the system's default folder, if no repository has been added.
     */
    private File chooserInitialFolder() {
        String repository = currentRepository;
        if (repository == null) {
            try {
                repository = repositoryList.getDefault();
            } catch (IOException e) {
                writeToTerminal(Texts.get("error.read_default", e.getMessage()));
            }
        }
        File folder = repository != null ? new File(repository).getParentFile() : null;
        while (folder != null && !folder.isDirectory()) {
            folder = folder.getParentFile(); // The folder was moved or deleted: uses the nearest one that exists.
        }
        return folder;
    }

    /** Asks for a folder; returns null if the user cancels. Receives the keys of the title and of the button. */
    private Path chooseFolder(String title, String button) {
        JFileChooser chooser = new JFileChooser(chooserInitialFolder());
        chooser.setDialogTitle(Texts.get(title));
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setAcceptAllFileFilterUsed(false); // There are only folders to choose from, so it would be useless.
        return chooser.showDialog(this, Texts.get(button)) == JFileChooser.APPROVE_OPTION
                ? chooser.getSelectedFile().toPath() : null;
    }

    private void addRepository() {
        Path folder = chooseFolder("dialog.folder.title", "button.add");
        if (folder == null) {
            return;
        }
        // A folder that does not exist is refused when adding it, instead of being offered to become a repository.
        if (repositoryCreation.isRepository(folder) || !Files.isDirectory(folder)) {
            addRepository(folder);
        } else {
            createRepository(folder);
        }
    }

    /** Offers to create a repository in the folder, which is then added to the list. */
    private void createRepository(Path folder) {
        queryBeforeChange("error.create_repository", () -> repositoryCreation.isInsideRepository(folder), inside -> {
            if (Dialogs.confirmRepositoryCreation(this, folder, inside)) {
                changeRepository("error.create_repository", () -> {
                    repositoryCreation.create(folder);
                    return Texts.get("result.repository_created", folder);
                }, () -> addRepository(folder));
            }
        });
    }

    private void addRepository(Path folder) {
        try {
            String repository = repositoryList.add(folder);
            showRepositories(repository);
            writeToTerminal(Texts.get("result.repository_added", repository));
        } catch (IOException | InvalidPathException e) {
            writeToTerminal(Texts.get("error.add_repository", e.getMessage()));
        }
    }

    /** Asks for the address and for the folder that will contain the clone, which is then added to the list. */
    private void cloneRepository() {
        String url = Dialogs.askForText(this, Texts.get("button.clone_repository"), Texts.get("dialog.clone.text"));
        if (url == null) {
            return;
        }
        Path parent = chooseFolder("dialog.clone_folder.title", "button.clone");
        if (parent == null) {
            return;
        }
        Path target;
        try {
            target = cloning.targetFolder(url, parent);
        } catch (IOException e) {
            writeToTerminal(Texts.get("error.clone", e.getMessage()));
            return;
        }
        // Shows the folder instead of the address, which may contain a password.
        writeToTerminal(Texts.get("progress.clone", target));
        changeRepository("error.clone", () -> cloning.run(url, target), () -> addRepository(target));
    }

    private void removeRepository() {
        String repository = repositoryListView.getSelectedValue();
        try {
            repositoryList.remove(repository);
            repositories.remove(repository);
            repositoryModel.removeElement(repository);
            writeToTerminal(Texts.get("result.repository_removed", repository));
        } catch (IOException e) {
            writeToTerminal(Texts.get("error.remove_repository", e.getMessage()));
        }
    }

    private static void selectAll(JList<ChangedFile> list) {
        list.setSelectionInterval(0, list.getModel().getSize() - 1);
    }

    /** Before staging, warns if any file still has conflict markers. */
    private void moveFiles(List<ChangedFile> files, boolean toStaged) {
        Path repository = Paths.get(currentRepository);
        if (!toStaged) {
            moveFiles(repository, files, false);
            return;
        }
        queryBeforeChange("error.check_files", () -> conflictMarkers.find(repository, files), withMarkers -> {
            if (withMarkers.isEmpty() || Dialogs.confirmConflictMarkers(this, withMarkers)) {
                moveFiles(repository, files, true);
            }
        });
    }

    private void moveFiles(Path repository, List<ChangedFile> files, boolean toStaged) {
        changeRepository("error.move", () -> {
            if (toStaged) {
                stagingArea.add(repository, files);
            } else {
                stagingArea.remove(repository, files);
            }
            return Texts.get(
                    toStaged ? "result.moved_staged" : "result.moved_unstaged", files.size());
        }, () -> { });
    }

    private void ignoreFiles() {
        Path repository = Paths.get(currentRepository);
        List<ChangedFile> files = unstagedListView.getSelectedValuesList();
        changeRepository("error.ignore", () -> {
            ignoredFiles.ignore(repository, files);
            return Texts.get("result.ignored", files.size());
        }, () -> { });
    }

    private void discardChanges() {
        Path repository = Paths.get(currentRepository);
        List<ChangedFile> files = unstagedListView.getSelectedValuesList();
        try {
            discard.validate(files);
        } catch (IOException e) {
            writeToTerminal(Texts.get("error.discard", e.getMessage()));
            return;
        }
        if (Dialogs.confirmDiscard(this, files)) {
            changeRepository("error.discard", () -> {
                discard.discard(repository, files);
                return Texts.get("result.discarded", files.size());
            }, () -> { });
        }
    }

    /** Lists the stashes and does what the user chooses: saves the current changes, restores or deletes a stash. */
    private void showStashes() {
        Path repository = Paths.get(currentRepository);
        boolean hasChanges = !unstagedModel.isEmpty() || !stagedModel.isEmpty();
        queryBeforeChange("error.list_stashes", () -> stashOperations.list(repository), stashes -> {
            StashDialog dialog = StashDialog.open(this, stashes, hasChanges,
                    (source, stash) -> showStash(repository, source, stash));
            if (dialog.getAction() == null) {
                return;
            }
            Stash selected = dialog.getSelected();
            switch (dialog.getAction()) {
                case SAVE:
                    changeRepository("error.save_stash",
                            () -> stashOperations.save(repository, dialog.getDescription()), () -> { });
                    break;
                case RESTORE:
                    changeRepository("error.restore_stash",
                            () -> stashOperations.restore(repository, selected), () -> { });
                    break;
                default:
                    if (Dialogs.confirmStashDeletion(this, selected.getDescription())) {
                        changeRepository("error.delete_stash",
                                () -> stashOperations.delete(repository, selected), () -> { });
                    }
            }
        });
    }

    /** The window belongs to the dialog, which would otherwise block it, and closes with it. */
    private void showStash(Path repository, StashDialog dialog, Stash stash) {
        fetch("error.read_stash", () -> differences.readStash(repository, stash), () -> { }, diff -> {
            if (dialog.isShowing()) { // The user may have closed it during the read.
                new DifferencesWindow(dialog, stash.getDescription(), diff).setVisible(true);
            }
        });
    }

    /** During a rebase, git itself makes the commits, so the button is used to go on with it. */
    private void commit() {
        String repository = currentRepository;
        if (repository == null) {
            writeToTerminal(Texts.get("select.commit"));
            return;
        }
        if (isRebasing()) {
            runCommand(repository, "continue_rebase", branchOperations::continueRebase);
            return;
        }
        String message = messageField.getText();
        boolean amend = amendField.isSelected();
        changeRepository("error.commit",
                () -> amend ? stagingArea.amend(Paths.get(repository), message)
                        : stagingArea.commit(Paths.get(repository), message),
                () -> {
                    messageField.setText("");
                    amendField.setSelected(false);
                });
    }

    /**
     * When the user chooses to correct the last commit, shows its message, unless there is already another one
     * in the field. When the user gives up, removes it if it was not changed.
     */
    private void changeAmending() {
        updateCommitButton();
        if (!amendField.isSelected()) {
            if (messageField.getText().equals(messageToAmend)) {
                messageField.setText("");
            }
            messageToAmend = null;
            return;
        }
        String repository = currentRepository;
        fetch("error.read_commit", () -> stagingArea.readLastMessage(Paths.get(repository)), () -> { }, message -> {
            if (amendField.isSelected() && repository.equals(currentRepository) && messageField.getText().isBlank()) {
                messageField.setText(message);
                messageToAmend = messageField.getText();
            }
        });
    }

    /**
     * Runs a command that only needs the selected repository and writes the answer to the terminal. The
     * operation name completes the keys of its texts, as in select.pull, progress.pull and error.pull.
     */
    private void runCommand(String operation, RepositoryCommand command) {
        String repository = currentRepository;
        if (repository == null) {
            writeToTerminal(Texts.get("select." + operation));
            return;
        }
        runCommand(repository, operation, command);
    }

    private void runCommand(String repository, String operation, RepositoryCommand command) {
        writeToTerminal(Texts.get("progress." + operation, repository));
        changeRepository("error." + operation, () -> command.run(Paths.get(repository)), () -> { });
    }

    /**
     * With more than one remote, asks which one to use and suggests the one tracked by the current branch or
     * origin.
     */
    private void updateRemoteBranches() {
        String repository = currentRepository;
        if (repository == null) {
            writeToTerminal(Texts.get("select.update_branches"));
            return;
        }
        String trackedRemote = branches != null ? branches.getRemoteName() : "";
        queryBeforeChange("error.list_remotes", () -> synchronization.listRemotes(Paths.get(repository)), remotes -> {
            if (remotes.isEmpty()) {
                writeToTerminal(Texts.get("notice.no_remote"));
                return;
            }
            String remoteName = chooseRemote("button.update_branches", "dialog.update_branches.text",
                    remotes, remotes.contains(trackedRemote) ? trackedRemote : "origin");
            if (remoteName != null) {
                runCommand(repository, "update_branches",
                        folder -> synchronization.updateBranches(folder, remoteName));
            }
        });
    }

    /**
     * If the current branch does not track a remote yet, it is published to one, chosen by the user if there
     * are several.
     */
    private void doPush() {
        String repository = currentRepository;
        if (repository == null) {
            writeToTerminal(Texts.get("select.push"));
            return;
        }
        queryBeforeChange("error.push",
                () -> synchronization.listRemotesForPublishing(Paths.get(repository)), remotes -> {
            if (remotes.isEmpty()) {
                runCommand(repository, "push", synchronization::push);
                return;
            }
            String remoteName = chooseRemote("button.push", "dialog.push.text", remotes, "origin");
            if (remoteName != null) {
                runCommand(repository, "push", folder -> synchronization.publish(folder, remoteName));
            }
        });
    }

    /**
     * Asks which remote to use, unless there is only one. Receives the keys of the title and of the text and
     * returns null if the user cancels.
     */
    private String chooseRemote(String title, String text, List<String> remotes, String suggested) {
        return remotes.size() == 1 ? remotes.get(0)
                : Dialogs.choose(this, Texts.get(title), Texts.get(text), remotes, suggested,
                        remoteName -> remoteName, null);
    }

    /** Fetches information needed before a change, without allowing another change in the meantime. */
    private <T> void queryBeforeChange(String errorKey, GitOperation<T> query, Consumer<T> onResult) {
        setChangingRepository(true);
        fetch(errorKey, query, () -> setChangingRepository(false), onResult);
    }

    /** Runs the query in the background, calls {@code onFinish} and, if it succeeded, delivers the result. */
    private <T> void fetch(String errorKey, GitOperation<T> query, Runnable onFinish, Consumer<T> onResult) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws IOException {
                return query.run();
            }

            @Override
            protected void done() {
                onFinish.run();
                T result;
                try {
                    result = get();
                } catch (InterruptedException | ExecutionException e) {
                    writeToTerminal(Texts.get(errorKey, messageOf(e)));
                    return;
                }
                onResult.accept(result);
            }
        }.execute();
    }

    private void createBranch() {
        String repository = currentRepository;
        if (repository == null || branches == null) {
            writeToTerminal(Texts.get("select.create_branch"));
            return;
        }
        String name = Dialogs.askForText(this, Texts.get("button.new_branch"),
                Texts.get("dialog.new_branch.text", branches.getCurrent()));
        if (name != null) {
            changeRepository("error.create_branch",
                    () -> branchOperations.create(Paths.get(repository), name), () -> { });
        }
    }

    /** The button is only enabled with a local branch selected. */
    private void renameBranch() {
        Path repository = Paths.get(currentRepository);
        String branch = branchListView.getSelectedValue().getName();
        String newName = Dialogs.askForText(this, Texts.get("button.rename_branch"),
                Texts.get("dialog.rename_branch.text", branch), branch);
        if (newName != null) {
            changeRepository("error.rename_branch",
                    () -> branchOperations.rename(repository, branch, newName), () -> { });
        }
    }

    private static String labelOf(Branch branch) {
        if (branch.isRemote()) {
            return Texts.get("branch.remote", branch.getName());
        }
        return branch.isProtected() ? Texts.get("branch.protected", branch.getName()) : branch.getName();
    }

    /** Commits to push and to pull, as in " ↑2 ↓1"; empty if there are none. */
    private static String indicatorOf(Branch branch) {
        return (branch.getCommitsToPush() > 0 ? " ↑" + branch.getCommitsToPush() : "")
                + (branch.getCommitsToPull() > 0 ? " ↓" + branch.getCommitsToPull() : "");
    }

    /** Explains the indicator; null if there is none. */
    private static String indicatorToolTipOf(Branch branch) {
        List<String> parts = new ArrayList<>();
        if (branch.getCommitsToPush() > 0) {
            parts.add(Texts.get("branch.to_push", branch.getCommitsToPush()));
        }
        if (branch.getCommitsToPull() > 0) {
            parts.add(Texts.get("branch.to_pull", branch.getCommitsToPull()));
        }
        return parts.isEmpty() ? null : String.join("; ", parts);
    }

    private boolean isCurrent(Branch branch) {
        return !branch.isRemote() && branch.getName().equals(branches.getCurrent());
    }

    static <T> void onDoubleClick(JList<T> list, Consumer<T> action) {
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() != 2 || !SwingUtilities.isLeftMouseButton(e)) {
                    return;
                }
                // A click on the empty area would be attributed to the last item, so the position is checked.
                int index = list.locationToIndex(e.getPoint());
                if (index >= 0 && list.getCellBounds(index, index).contains(e.getPoint())) {
                    action.accept(list.getModel().getElementAt(index));
                }
            }
        });
    }

    private void showHistory() {
        String repository = currentRepository;
        if (repository == null || branches == null) {
            writeToTerminal(Texts.get("select.history"));
            return;
        }
        String current = branches.getCurrent();
        Path folder = Paths.get(repository);
        fetch("error.history", () -> history.read(folder), () -> { }, commits -> {
            String key = commits.size() < History.MAX_COMMITS
                    ? "history.title" : "history.title_with_limit";
            new HistoryWindow(this, Texts.get(key, current, commits.size()), commits,
                    commit -> showCommit(folder, commit)).setVisible(true);
        });
    }

    /** Receives the repository because the history can stay open after another one is selected. */
    private void showCommit(Path repository, Commit commit) {
        fetch("error.read_commit", () -> differences.readCommit(repository, commit), () -> { },
                text -> new DifferencesWindow(this, commit.getHash() + " - " + commit.getMessage(), text)
                        .setVisible(true));
    }

    private void showDifferences(ChangedFile file, boolean staged) {
        Path repository = Paths.get(currentRepository);
        fetch("error.differences",
                () -> staged ? differences.readStaged(repository, file)
                        : differences.readUnstaged(repository, file),
                () -> { },
                diff -> {
                    if (diff.isBlank()) {
                        writeToTerminal(Texts.get("notice.no_differences", file.getPath()));
                        return;
                    }
                    String title = file.getPath() + (staged ? " (staged)" : " (unstaged)");
                    new DifferencesWindow(this, title, diff).setVisible(true);
                });
    }

    private void switchBranch(Branch branch) {
        if (changingRepository) {
            return;
        }
        if (isCurrent(branch)) {
            return;
        }
        Path repository = Paths.get(currentRepository);
        changeRepository("error.switch_branch", () -> branchOperations.switchTo(repository, branch), () -> { });
    }

    private void deleteBranch() {
        String repository = currentRepository;
        Branch selected = branchListView.getSelectedValue();
        if (repository == null || selected == null) {
            writeToTerminal(Texts.get("select.delete_branch"));
            return;
        }
        String branch = selected.getName();
        if (selected.isRemote()) {
            deleteRemoteBranch(Paths.get(repository), selected);
            return;
        }
        if (isCurrent(selected)) {
            writeToTerminal(Texts.get("notice.current_branch", branch));
            return;
        }
        if (selected.isProtected()) {
            writeToTerminal(Texts.get("reason.protected", branch));
            return;
        }
        Path folder = Paths.get(repository);
        queryBeforeChange("error.check_branch",
                () -> branchOperations.countExclusiveCommits(folder, selected), lostCommits -> {
                    if (Dialogs.confirmDeletion(this, selected, lostCommits)) {
                        changeRepository("error.delete_branch",
                                () -> branchOperations.delete(folder, branch), () -> { });
                    }
                });
    }

    /** Checks whether the branch can be deleted before asking for confirmation. */
    private void deleteRemoteBranch(Path repository, Branch branch) {
        queryBeforeChange("error.delete_branch", () -> {
            synchronization.requireCanDelete(repository, branch);
            return branchOperations.countExclusiveCommits(repository, branch);
        }, lostCommits -> {
            if (Dialogs.confirmDeletion(this, branch, lostCommits)) {
                writeToTerminal(Texts.get("progress.delete_remote_branch", branch.getName()));
                changeRepository("error.delete_branch", () -> synchronization.delete(repository, branch), () -> { });
            }
        });
    }

    /** Protects the selected branch or, if it is already protected, removes the protection. */
    private void changeProtection() {
        String repository = currentRepository;
        Branch selected = branchListView.getSelectedValue();
        if (repository == null || selected == null || selected.isRemote()) {
            writeToTerminal(Texts.get("select.protect"));
            return;
        }
        String branch = selected.getName();
        boolean protect = !selected.isProtected();
        if (!(protect ? Dialogs.confirmProtection(this, branch) : Dialogs.confirmUnprotection(this, branch))) {
            return;
        }
        Path folder = Paths.get(repository);
        changeRepository("error.protect", () -> {
            if (protect) {
                branchProtection.protect(folder, branch);
            } else {
                branchProtection.unprotect(folder, branch);
            }
            return Texts.get(protect ? "result.protected" : "result.unprotected", branch);
        }, () -> { });
    }

    private void abortOngoingOperation(Path repository, String current) {
        if (isRebasing()) {
            if (Dialogs.confirmRebaseAbort(this)) {
                changeRepository("error.abort_rebase", () -> {
                    branchOperations.abortRebase(repository);
                    return Texts.get("result.rebase_aborted");
                }, () -> { });
            }
        } else if (Dialogs.confirmMergeAbort(this, current)) {
            changeRepository("error.abort_merge", () -> {
                branchOperations.abortMerge(repository);
                return Texts.get("result.merge_aborted", current);
            }, () -> { });
        }
    }

    /** Starts a merge or, if a merge or rebase is in progress, offers to abort it. */
    private void doMerge() {
        String repository = currentRepository;
        if (repository == null || branches == null) {
            writeToTerminal(Texts.get("select.merge"));
            return;
        }
        String current = branches.getCurrent();
        if (branches.getOngoingOperation() != OngoingOperation.NONE) {
            abortOngoingOperation(Paths.get(repository), current);
            return;
        }
        List<Branch> mergeable = branches.getMergeable();
        if (mergeable.isEmpty()) {
            writeToTerminal(Texts.get("notice.no_other_branch", current));
            return;
        }
        Branch branch = Dialogs.choose(this, Texts.get("button.merge"),
                Texts.get("dialog.merge.text", current), mergeable, branchListView.getSelectedValue(),
                MainWindow::labelOf, Branch::getName);
        if (branch == null) {
            return;
        }
        writeToTerminal(Texts.get("progress.merge", labelOf(branch), current));
        changeRepository("error.merge",
                () -> branchOperations.merge(Paths.get(repository), branch), () -> { });
    }

    /**
     * Runs in the background an operation that changes the repository, writes the text it returns to the
     * terminal and reads the repository again. {@code onSuccess} is only called if the operation succeeds.
     */
    private void changeRepository(String errorKey, GitOperation<String> operation, Runnable onSuccess) {
        setChangingRepository(true);
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws IOException {
                return operation.run();
            }

            @Override
            protected void done() {
                setChangingRepository(false);
                try {
                    writeToTerminal(get());
                    onSuccess.run();
                } catch (InterruptedException | ExecutionException e) {
                    writeToTerminal(Texts.get(errorKey, messageOf(e)));
                }
                refreshRepository(true);
            }
        }.execute();
    }

    /** Enables the buttons below the file lists according to the files in them and to the selected ones. */
    private void updateFileButtons() {
        boolean unstagedSelected = !changingRepository && !unstagedListView.isSelectionEmpty();
        selectAllUnstagedButton.setEnabled(!unstagedModel.isEmpty());
        stageButton.setEnabled(unstagedSelected);
        discardButton.setEnabled(unstagedSelected);
        boolean canIgnore = ignoredFiles.canIgnore(unstagedListView.getSelectedValuesList());
        ignoreItem.setEnabled(unstagedSelected && canIgnore);
        ignoreItem.setToolTipText(unstagedSelected && !canIgnore ? Texts.get("notice.only_new_ignored") : null);
        selectAllStagedButton.setEnabled(!stagedModel.isEmpty());
        unstageButton.setEnabled(!changingRepository && !stagedListView.isSelectionEmpty());
    }

    /** Only local branches can be renamed, and not the protected ones, whose protection depends on the name. */
    private void updateRenameButton() {
        Branch selected = branchListView.getSelectedValue();
        boolean isProtected = selected != null && selected.isProtected();
        renameBranchButton.setEnabled(!changingRepository && selected != null && !selected.isRemote() && !isProtected);
        renameBranchButton.setToolTipText(isProtected ? Texts.get("reason.protected", selected.getName()) : null);
    }

    private void updateAmendField() {
        boolean canAmend = branches != null && branches.canAmend();
        if (!canAmend) {
            amendField.setSelected(false);
        }
        amendField.setEnabled(!changingRepository && canAmend);
        amendField.setToolTipText(canAmend ? null : Texts.get("notice.amend_unavailable"));
    }

    private void updateCommitButton() {
        // Continuing a rebase does not need a message, and git itself checks whether there is something to commit.
        // The last commit can be corrected just to change its message.
        boolean ready = isRebasing()
                || (amendField.isSelected() || hasSomethingToCommit()) && !messageField.getText().isBlank();
        enableIfUnprotected(commitButton, !changingRepository && ready, isCurrentProtected());
    }

    private boolean hasSomethingToCommit() {
        if (!stagedModel.isEmpty()) {
            return true;
        }
        // If the conflicts were resolved by keeping the current version of the files, nothing is staged, but the
        // merge still has to be finished with a commit.
        return branches != null && branches.getOngoingOperation() == OngoingOperation.MERGE
                && Collections.list(unstagedModel.elements()).stream()
                        .noneMatch(file -> file.getState() == ChangedFile.State.IN_CONFLICT);
    }

    private boolean isCurrentProtected() {
        return branches != null && branches.isCurrentProtected();
    }

    private void setChangingRepository(boolean changing) {
        changingRepository = changing;
        updateButtons();
    }

    /** Enables the buttons according to the ongoing operation and to the state of the current branch. */
    private void updateButtons() {
        boolean idle = !changingRepository;
        newRepositoryButton.setEnabled(idle);
        cloneRepositoryButton.setEnabled(idle);
        pullButton.setEnabled(idle && branches != null && !branches.getRemoteName().isEmpty());
        newBranchButton.setEnabled(idle);
        updateRenameButton();
        deleteBranchButton.setEnabled(idle);
        protectButton.setEnabled(idle);
        updateBranchesButton.setEnabled(idle);
        stashButton.setEnabled(idle && branches != null);
        statusButton.setEnabled(idle);
        settingsButton.setEnabled(idle);
        messageField.setEditable(idle);
        updateFileButtons();
        updateAmendField();
        updateCommitButton();

        // Aborting a merge or rebase returns the branch to what it was, so it is still allowed.
        boolean isProtected = isCurrentProtected();
        boolean aborting = branches != null && branches.getOngoingOperation() != OngoingOperation.NONE;
        enableIfUnprotected(pushButton, idle && branches != null && branches.hasSomethingToPush(), isProtected);
        enableIfUnprotected(mergeButton, idle, isProtected && !aborting);
    }

    private static void enableIfUnprotected(JButton button, boolean available, boolean isProtected) {
        button.setEnabled(available && !isProtected);
        button.setToolTipText(isProtected ? Texts.get("notice.current_protected") : null);
    }

    /** SwingWorker wraps the original error in an ExecutionException. */
    private static String messageOf(Exception e) {
        return (e.getCause() != null ? e.getCause() : e).getMessage();
    }

    private void openTool(String name, ToolOpener opener) {
        try {
            Path folder = currentFolder();
            opener.open(folder);
            writeToTerminal(Texts.get("result.tool_opened", name, folder));
            if (branches != null && branches.hasProtectedOnlyInThisProgram()) {
                writeToTerminal(Texts.get("notice.external_protection", name));
            }
        } catch (IOException | InvalidPathException e) {
            writeToTerminal(Texts.get("error.open_tool", name, e.getMessage()));
        }
    }

    /** Selected repository or, with no selection, the folder from which the program was started. */
    private Path currentFolder() {
        String repository = currentRepository;
        return Paths.get(repository != null ? repository : "").toAbsolutePath();
    }

    private void writeToTerminal(String text) {
        terminalOutput.append(text + "\n");
        terminalOutput.setCaretPosition(terminalOutput.getDocument().getLength());
    }

    /** Repositories and branches, each list with its buttons. */
    private JComponent createLeftPanel() {
        return split(JSplitPane.VERTICAL_SPLIT,
                withButtons(withFilter(withTitle("panel.repositories", repositoryListView, 180), repositoryFilterField),
                        createBar(newRepositoryButton, cloneRepositoryButton, removeRepositoryButton)),
                withButtons(withFilter(withTitle("panel.branches", branchListView, 160), branchFilterField),
                        createBar(newBranchButton, renameBranchButton, deleteBranchButton),
                        createBar(protectButton, updateBranchesButton, historyButton, stashButton)),
                0.6);
    }

    /** Unstaged files, staged files and commit message. */
    private JComponent createRightPanel() {
        JComponent messagePanel = withTitle("panel.message", messageField, 130);
        messagePanel.add(amendField, BorderLayout.SOUTH);
        JSplitPane stagedAndMessage = split(JSplitPane.VERTICAL_SPLIT,
                withButtons(withTitle("panel.staged", stagedListView, 135),
                        createBar(selectAllStagedButton, unstageButton)),
                messagePanel,
                0.5);
        return split(JSplitPane.VERTICAL_SPLIT,
                withButtons(withTitle("panel.unstaged", unstagedListView, 135),
                        createBar(selectAllUnstagedButton, stageButton, discardButton)),
                stagedAndMessage,
                1.0 / 3);
    }

    /** Two rows of four buttons. */
    private JComponent createMainButtons() {
        JPanel bar = new JPanel(new GridLayout(2, 4, GAP, GAP));
        bar.add(statusButton);
        bar.add(pullButton);
        bar.add(commitButton);
        bar.add(pushButton);
        bar.add(mergeButton);
        bar.add(terminalButton);
        bar.add(gitkButton);
        bar.add(settingsButton);
        return bar;
    }

    private static JComponent createBar(JButton... buttons) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, GAP, 0));
        for (JButton button : buttons) {
            bar.add(button);
        }
        return bar;
    }

    /** Places the button bars below the content, one per row. */
    private static JComponent withButtons(JComponent content, JComponent... bars) {
        JPanel rows = new JPanel(new GridLayout(0, 1, 0, GAP));
        for (JComponent bar : bars) {
            rows.add(bar);
        }
        JPanel panel = new JPanel(new BorderLayout(0, GAP));
        panel.add(content, BorderLayout.CENTER);
        panel.add(rows, BorderLayout.SOUTH);
        return panel;
    }

    /** Places the filter field and its label below the list, inside the titled panel. */
    private JComponent withFilter(JComponent panel, JTextField field) {
        JLabel label = new JLabel();
        componentTexts.add(() -> label.setText(Texts.get("label.filter")));
        panel.add(ListFilter.createPanel(label, field), BorderLayout.SOUTH);
        panel.setMinimumSize(new Dimension(200, 90));
        return panel;
    }

    private JComponent withTitle(String titleKey, JComponent content, int height) {
        JScrollPane scroll = new JScrollPane(content);
        JPanel panel = new JPanel(new BorderLayout());
        componentTexts.add(
                () -> panel.setBorder(BorderFactory.createTitledBorder(Texts.get(titleKey))));
        panel.add(scroll, BorderLayout.CENTER);
        panel.setPreferredSize(new Dimension(440, height));
        panel.setMinimumSize(new Dimension(200, 60));
        return panel;
    }

    /** Adjustable divider; {@code weight} is the fraction of the extra space that goes to the first side. */
    private static JSplitPane split(int orientation, JComponent first, JComponent second, double weight) {
        JSplitPane splitPane = new JSplitPane(orientation, true, first, second);
        splitPane.setResizeWeight(weight);
        splitPane.setDividerSize(GAP);
        splitPane.setBorder(null);
        return splitPane;
    }

    /** Shows the current branch in bold, identifies the remote ones and tells how many commits are out of sync. */
    private class BranchRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                boolean selected, boolean focused) {
            Branch branch = (Branch) value;
            super.getListCellRendererComponent(list, labelOf(branch) + indicatorOf(branch), index, selected, focused);
            setToolTipText(indicatorToolTipOf(branch));
            if (branches != null && isCurrent(branch)) {
                setFont(getFont().deriveFont(Font.BOLD));
            }
            return this;
        }
    }

    /** Shows the state and the path of the file, as in "modified: src/Example.java". */
    private static class FileRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                boolean selected, boolean focused) {
            ChangedFile file = (ChangedFile) value;
            String text = file.getState().getDescription() + ": ";
            if (file.getOriginalPath() != null) {
                text += file.getOriginalPath() + " → ";
            }
            text += file.getPath();
            return super.getListCellRendererComponent(list, text, index, selected, focused);
        }
    }

    @FunctionalInterface
    private interface GitOperation<T> {
        T run() throws IOException;
    }

    @FunctionalInterface
    private interface RepositoryCommand {
        String run(Path repository) throws IOException;
    }

    @FunctionalInterface
    private interface ToolOpener {
        void open(Path folder) throws IOException;
    }
}
