package UI;

import UI.Components.ActionManager;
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

    private final CardLayout layout;
    private final JPanel container;

    private Panel currentPanel;

    public Frame() {
        this.layout = new CardLayout();
        this.container = new JPanel(layout);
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

        switch (panel) {
            case "Main_Menu" -> currentPanel = mainMenu;
            case "Mode_Selection" -> currentPanel = modeSelection;
            case "Campaign_Map" -> currentPanel = campaignMap;
            case "Custom_Menu" -> currentPanel = customMenu;
            case "Story_Mode" -> currentPanel = storyMode;
        }
    }

    public void updateCurrentPanel() {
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
        container.add(campaignMap, "Campaign_Map");
        container.add(customMenu, "Custom_Menu");
        container.add(storyMode, "Story_Mode");
        changePanel("Main_Menu");
    }
}
