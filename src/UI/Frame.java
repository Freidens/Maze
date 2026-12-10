package UI;

import Audio.AudioManager;

import Game.Screen.GamePanel;
import Game.Maze.Editor.MazeEditorPanel;
import Game.Maze.Generation.RandomMazeGenerator;
import Game.Maze.Model.Maze;
import Game.Maze.Storage.MazeStorage;
import UI.panel.CustomMazeBrowserPanel;
import UI.panel.CustomMazeMenuPanel;
import UI.panel.OptionsPanel;
import java.io.IOException;
import UI.Components.ActionManager;
import UI.Components.SmoothScroller;
import UI.panel.Panel;
import UI.panel.PanelFactory;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;
import java.util.prefs.Preferences;

public class Frame extends JFrame {

    private final ActionListener actionListener = new ActionManager(this);

    private Panel mainMenu;
    private Panel modeSelection;
    private Panel campaignMap;
    private JComponent customMenu;
    private Panel storyMode;
    private OptionsPanel optionsPanel;
    private MazeEditorPanel mazeEditor;
    private CustomMazeBrowserPanel customMazeBrowser;

    private final GamePanel gamePanel;

    private final CardLayout layout;
    private final JPanel container;

    private volatile JComponent currentPanel;
    private volatile boolean gameActive = false;
    private static final int CAMPAIGN_LEVEL_COUNT = 10;
    private final Preferences progress = Preferences.userNodeForPackage(Frame.class);
    private int highestUnlockedLevel = 1;

    public Frame() {
        this.layout = new CardLayout();
        this.container = new JPanel(layout);
        this.gamePanel = new GamePanel();
        highestUnlockedLevel = Math.max(1, Math.min(CAMPAIGN_LEVEL_COUNT,
                progress.getInt("campaign.highestUnlockedLevel", 1)));
        initializePanels();
        installButtonSounds(container);
        refreshCampaignLocks();

        gamePanel.setOnQuit(() -> changePanel("Campaign_Map"));

        setContentPane(container);
        setFocusable(true);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setUndecorated(true);
        setResizable(false);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent e) { confirmExit(); }
        });
        setVisible(true);
    }

    public void confirmExit() {
        Object[] choices = {"Exit Game", "Keep Playing"};
        int result = JOptionPane.showOptionDialog(this, "Are you sure you want to exit STACKNSEEK?",
                "Exit Game", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE,
                null, choices, choices[1]);
        if (result == 0) {
            AudioManager.get().stopMusic();
            dispose();
            System.exit(0);
        }
    }

    public void openOptions() { changePanel("Options"); }

    public void changePanel(String panel) {
        layout.show(container, panel);

        switch (panel) {
            case "Main_Menu", "Mode_Selection", "Options" -> AudioManager.get().playMusic("menu");
            case "Campaign_Map", "Story_Mode" -> AudioManager.get().playMusic("campaign");
            case "Custom_Menu", "Custom_Browse", "Maze_Editor" -> AudioManager.get().playMusic("custom");
            // Gameplay keeps the music selected by the mode that launched it.
        }

        gameActive = false;

        switch (panel) {
            case "Main_Menu" -> currentPanel = mainMenu;
            case "Options" -> currentPanel = null;
            case "Mode_Selection" -> currentPanel = modeSelection;
            case "Campaign_Map" -> currentPanel = campaignMap;
            case "Custom_Menu" -> currentPanel = customMenu;
            case "Custom_Browse" -> currentPanel = null;
            case "Story_Mode" -> currentPanel = storyMode;
            case "Maze_Editor" -> currentPanel = null;
            case "Gameplay" -> {
                currentPanel = null;
                gameActive = true;
                SwingUtilities.invokeLater(
                        gamePanel::requestFocusInWindow
                );
            }
        }
    }

    public void startGame(int levelID) {
        if (levelID < 1 || levelID > CAMPAIGN_LEVEL_COUNT || levelID > highestUnlockedLevel) {
            return;
        }
        gamePanel.setOnQuit(() -> changePanel("Campaign_Map"));
        AudioManager.get().playMusic("campaign");
        gamePanel.setFinishProceedLabel(levelID < CAMPAIGN_LEVEL_COUNT
                ? "PROCEED TO NEXT LEVEL" : "FINISH CAMPAIGN");
        gamePanel.startLevel(levelID, () -> completeCampaignLevel(levelID));
        changePanel("Gameplay");
    }

    private void completeCampaignLevel(int completedLevel) {
        if (completedLevel < CAMPAIGN_LEVEL_COUNT) {
            highestUnlockedLevel = Math.max(highestUnlockedLevel, completedLevel + 1);
            progress.putInt("campaign.highestUnlockedLevel", highestUnlockedLevel);
            refreshCampaignLocks();
            startGame(completedLevel + 1);
        } else {
            highestUnlockedLevel = CAMPAIGN_LEVEL_COUNT;
            progress.putInt("campaign.highestUnlockedLevel", highestUnlockedLevel);
            refreshCampaignLocks();
            changePanel("Campaign_Map");
        }
    }

    private void refreshCampaignLocks() {
        if (campaignMap == null) return;
        for (int level = 1; level <= CAMPAIGN_LEVEL_COUNT; level++) {
            campaignMap.setButtonLocked("CAMPAIGN_LEVEL" + level, level > highestUnlockedLevel);
        }
    }

    public void updateCurrentPanel(double deltaTime) {
        if (gameActive) {
            gamePanel.updateGame(deltaTime);
            return;
        }

        if (currentPanel instanceof Panel panel) {
            panel.updatePanel();
        }
    }

    private void initializePanels() {
        PanelFactory factory = new PanelFactory(actionListener);
        mainMenu = factory.create("Main_Menu");
        modeSelection = factory.create("Mode_Selection");
        campaignMap = factory.create("Campaign_Map");
        optionsPanel = new OptionsPanel(() -> changePanel("Main_Menu"));
        container.add(optionsPanel, "Options");
        installButtonSounds(optionsPanel);
        customMenu = new CustomMazeMenuPanel(this::openMazeEditor, this::openCustomBrowse, this::startRandomMaze, () -> changePanel("Mode_Selection"));
        storyMode = factory.create("Story_Mode");

        container.add(mainMenu, "Main_Menu");
        container.add(modeSelection, "Mode_Selection");
        container.add(initializeScrolling(campaignMap), "Campaign_Map");
        container.add(customMenu, "Custom_Menu");
        customMazeBrowser = new CustomMazeBrowserPanel(() -> changePanel("Custom_Menu"), this::playCustomMaze, this::editCustomMaze, this::deleteCustomMaze);
        container.add(customMazeBrowser, "Custom_Browse");
        mazeEditor = new MazeEditorPanel(() -> changePanel("Custom_Menu"));
        container.add(mazeEditor, "Maze_Editor");
        container.add(storyMode, "Story_Mode");
        container.add(gamePanel, "Gameplay");
        changePanel("Main_Menu");
    }


    private void installButtonSounds(Container parent) {
        for (Component component : parent.getComponents()) {
            if (component instanceof AbstractButton button) {
                button.addActionListener(e -> AudioManager.get().playEffect("sfx/button"));
            }
            if (component instanceof Container child) installButtonSounds(child);
        }
    }

    private JScrollPane initializeScrolling(Panel panel) {
        JScrollPane scrollPane = new JScrollPane(
                panel,
                JScrollPane.VERTICAL_SCROLLBAR_NEVER,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED
        );

        scrollPane.setBorder(null);
        scrollPane.setViewportBorder(null);

        JScrollBar horizontalBar = scrollPane.getHorizontalScrollBar();
        horizontalBar.setPreferredSize(new Dimension(0, 0));

        SmoothScroller smoothScroller = new SmoothScroller(horizontalBar, 100.0, 0.05);

        scrollPane.addMouseWheelListener(smoothScroller::handleWheel);
        scrollPane.getViewport().addMouseWheelListener(smoothScroller::handleWheel);
        panel.addMouseWheelListener(smoothScroller::handleWheel);

        return scrollPane;
    }

    public Panel getStoryMode() {
        return storyMode;
    }

    public GamePanel getGamePanel() {
        return gamePanel;
    }

    public void openMazeEditor() {
        mazeEditor.startNewMaze();
        changePanel("Maze_Editor");
    }

    public void openCustomBrowse() {
        customMazeBrowser.refreshMazes();
        changePanel("Custom_Browse");
    }

    public void startRandomMaze() {
        try {
            Maze generatedMaze = RandomMazeGenerator.generate();
            RandomMazeGenerator.validate(generatedMaze);
            gamePanel.setOnQuit(() -> changePanel("Custom_Menu"));
            AudioManager.get().playMusic("custom");
            gamePanel.startRandomMaze(generatedMaze, () -> changePanel("Custom_Menu"));
            changePanel("Gameplay");
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, "Could not generate a random maze: " + ex.getMessage(),
                    "Random maze error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void playCustomMaze(int id) {
        try {
            gamePanel.setOnQuit(this::openCustomBrowse);
            AudioManager.get().playMusic("custom");
            gamePanel.startCustomLevel(MazeStorage.getPath(id), this::openCustomBrowse);
            changePanel("Gameplay");
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, "Could not start this maze: " + ex.getMessage(), "Load error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void editCustomMaze(int id) {
        try { mazeEditor.loadSavedMaze(id); changePanel("Maze_Editor"); }
        catch (IOException | RuntimeException ex) { JOptionPane.showMessageDialog(this, "Could not open this maze: " + ex.getMessage(), "Edit error", JOptionPane.ERROR_MESSAGE); }
    }

    private void deleteCustomMaze(int id) {
        try { MazeStorage.delete(id); customMazeBrowser.refreshMazes(); }
        catch (IOException ex) { JOptionPane.showMessageDialog(this, "Could not delete this maze: " + ex.getMessage(), "Delete error", JOptionPane.ERROR_MESSAGE); }
    }
}
