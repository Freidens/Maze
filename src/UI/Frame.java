package UI;

import Game.Screen.GamePanel;
import Game.Maze.Editor.MazeEditorPanel;
import Game.Maze.Generation.RandomMazeGenerator;
import Game.Maze.Model.Maze;
import Game.Maze.Storage.MazeStorage;
import UI.panel.CustomMazeBrowserPanel;
import java.io.IOException;
import UI.Components.ActionManager;
import UI.Components.SmoothScroller;
import UI.panel.Panel;
import UI.panel.PanelFactory;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;

public class Frame extends JFrame {

    private final ActionListener actionListener = new ActionManager(this);

    private Panel mainMenu;
    private Panel modeSelection;
    private Panel campaignMap;
    private Panel customMenu;
    private Panel storyMode;
    private MazeEditorPanel mazeEditor;
    private CustomMazeBrowserPanel customMazeBrowser;

    private final GamePanel gamePanel;

    private final CardLayout layout;
    private final JPanel container;

    private volatile Panel currentPanel;
    private volatile boolean gameActive = false;

    public Frame() {
        this.layout = new CardLayout();
        this.container = new JPanel(layout);
        this.gamePanel = new GamePanel();
        initializePanels();

        setContentPane(container);
        setFocusable(true);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setUndecorated(true);
        setResizable(false);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setVisible(true);
    }

    public void changePanel(String panel) {
        layout.show(container, panel);

        gameActive = false;

        switch (panel) {
            case "Main_Menu" -> currentPanel = mainMenu;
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
        gamePanel.startLevel(levelID, () -> changePanel("Campaign_Map"));
        changePanel("Gameplay");
    }

    public void updateCurrentPanel(double deltaTime) {
        if (gameActive) {
            gamePanel.updateGame(deltaTime);
            return;
        }

        if (currentPanel != null) {
            currentPanel.updatePanel();
        }
    }

    private void initializePanels() {
        PanelFactory factory = new PanelFactory(actionListener);
        mainMenu = factory.create("Main_Menu");
        modeSelection = factory.create("Mode_Selection");
        campaignMap = factory.create("Campaign_Map");
        customMenu = factory.create("Custom_Menu");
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
            gamePanel.startRandomMaze(generatedMaze, () -> changePanel("Custom_Menu"));
            changePanel("Gameplay");
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, "Could not generate a random maze: " + ex.getMessage(),
                    "Random maze error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void playCustomMaze(int id) {
        try {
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
