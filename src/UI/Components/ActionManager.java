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
            case "MENU_OPTIONS" -> {}
            case "MENU_EXIT" -> {}

            case "SELECTION_CAMPAIGN" -> frame.changePanel("Campaign_Map");
            case "SELECTION_CUSTOM" -> frame.changePanel("Custom_Menu");
            case "SELECTION_STORY" -> frame.changePanel("Story_Mode");
            case "SELECTION_BACK" -> frame.changePanel("Main_Menu");

            case "CAMPAIGN_LEVEL1" -> {}
            case "CAMPAIGN_LEVEL2" -> {}
            case "CAMPAIGN_LEVEL3" -> {}
            case "CAMPAIGN_LEVEL4" -> {}
            case "CAMPAIGN_LEVEL5" -> {}
            case "CAMPAIGN_LEVEL6" -> {}
            case "CAMPAIGN_LEVEL7" -> {}
            case "CAMPAIGN_LEVEL8" -> {}
            case "CAMPAIGN_LEVEL9" -> {}
            case "CAMPAIGN_LEVEL10" -> {}

            case "STORY_CHAPTER1" -> frame.getStoryMode().changePanel("1");
            case "STORY_CHAPTER2" -> frame.getStoryMode().changePanel("2");
            case "STORY_CHAPTER3" -> frame.getStoryMode().changePanel("3");
            case "STORY_CHAPTER4" -> frame.getStoryMode().changePanel("4");
            case "STORY_CHAPTER5" -> frame.getStoryMode().changePanel("5");
        }
    }
}
