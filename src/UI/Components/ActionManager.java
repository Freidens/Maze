package UI.Components;

import UI.Frame;
import UI.panel.Panel;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class ActionManager implements ActionListener {

    private final Frame frame;

    public ActionManager(Frame frame) {
        this.frame = frame;
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        switch (e.getActionCommand()) {
            case "MENU_PLAY", "CAMPAIGN_BACK", "CUSTOM_BACK", "STORY_BACK" -> frame.changePanel("Mode_Selection");
            case "CUSTOM_CREATE" -> frame.openMazeEditor();
            case "CUSTOM_BROWSE" -> frame.openCustomBrowse();
            case "CUSTOM_RANDOM" -> frame.startRandomMaze();

            case "MENU_OPTIONS" -> frame.openOptions();
            case "MENU_EXIT" -> frame.confirmExit();

            case "SELECTION_CAMPAIGN" -> frame.changePanel("Campaign_Map");
            case "SELECTION_CUSTOM" -> frame.changePanel("Custom_Menu");
            case "SELECTION_STORY" -> frame.changePanel("Story_Mode");
            case "SELECTION_BACK" -> frame.changePanel("Main_Menu");

            case "CAMPAIGN_LEVEL1" -> frame.startGame(1);
            case "CAMPAIGN_LEVEL2" -> frame.startGame(2);
            case "CAMPAIGN_LEVEL3" -> frame.startGame(3);
            case "CAMPAIGN_LEVEL4" -> frame.startGame(4);
            case "CAMPAIGN_LEVEL5" -> frame.startGame(5);
            case "CAMPAIGN_LEVEL6" -> frame.startGame(6);
            case "CAMPAIGN_LEVEL7" -> frame.startGame(7);
            case "CAMPAIGN_LEVEL8" -> frame.startGame(8);
            case "CAMPAIGN_LEVEL9" -> frame.startGame(9);
            case "CAMPAIGN_LEVEL10" -> frame.startGame(10);

            case "STORY_CHAPTER1" -> frame.getStoryMode().changePanel("1");
            case "STORY_CHAPTER2" -> frame.getStoryMode().changePanel("2");
            case "STORY_CHAPTER3" -> frame.getStoryMode().changePanel("3");
            case "STORY_CHAPTER4" -> frame.getStoryMode().changePanel("4");
            case "STORY_CHAPTER5" -> frame.getStoryMode().changePanel("5");
        }
    }
}
