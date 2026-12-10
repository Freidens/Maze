package UI.panel;

import Game.Maze.Storage.MazeStorage;
import Utilities.Dimension;
import Utilities.Position;
import UI.Components.Button;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.IOException;
import java.util.List;
import java.util.function.IntConsumer;

/** Browse, play, edit and delete controls for saved user mazes. */
public final class CustomMazeBrowserPanel extends InnerPanel {
    private final DefaultListModel<Integer> model = new DefaultListModel<>();
    private final JList<Integer> mazeList = new JList<>(model);
    private final IntConsumer playAction, editAction, deleteAction;

    public CustomMazeBrowserPanel(Runnable backAction, IntConsumer playAction, IntConsumer editAction, IntConsumer deleteAction) {
        super(null, new Position(0, 0), new Dimension(0, 0), new Button[0]);
        this.playAction = playAction; this.editAction = editAction; this.deleteAction = deleteAction;
        setLayout(new BorderLayout(16,16)); setBackground(new Color(31,20,14)); setBorder(new EmptyBorder(32,48,32,48));
        JLabel title = new JLabel("YOUR CUSTOM MAZES", SwingConstants.CENTER);
        title.setForeground(new Color(242,190,103)); title.setFont(new Font("Serif",Font.BOLD,30)); add(title,BorderLayout.NORTH);
        mazeList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); mazeList.setBackground(new Color(54,36,25)); mazeList.setForeground(new Color(255,224,166));
        mazeList.setFont(new Font("Serif",Font.PLAIN,20)); mazeList.setFixedCellHeight(42);
        mazeList.setCellRenderer((list,value,index,selected,focus)->{
            JLabel label=new JLabel("  Custom Maze " + value); label.setOpaque(true); label.setBorder(new EmptyBorder(6,10,6,10));
            label.setBackground(selected?new Color(130,78,39):new Color(54,36,25)); label.setForeground(new Color(255,224,166)); return label;
        });
        JScrollPane scroll=new JScrollPane(mazeList); scroll.setBorder(BorderFactory.createLineBorder(new Color(166,103,48),2)); add(scroll,BorderLayout.CENTER);
        JPanel buttons=new JPanel(new FlowLayout(FlowLayout.CENTER,14,0)); buttons.setOpaque(false);
        JButton play=button("PLAY"), edit=button("EDIT"), delete=button("DELETE"), back=button("BACK");
        play.addActionListener(e->{Integer id=mazeList.getSelectedValue(); if(id!=null) playAction.accept(id);});
        edit.addActionListener(e->{Integer id=mazeList.getSelectedValue(); if(id!=null) editAction.accept(id);});
        delete.addActionListener(e->{Integer id=mazeList.getSelectedValue(); if(id!=null && JOptionPane.showConfirmDialog(this,"Delete Custom Maze " + id + "?","Confirm delete",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION) deleteAction.accept(id);});
        back.addActionListener(e->backAction.run());
        buttons.add(play); buttons.add(edit); buttons.add(delete); buttons.add(back); add(buttons,BorderLayout.SOUTH);
        refreshMazes();
    }
    private JButton button(String text){ JButton b=new JButton(text); b.setFocusPainted(false); b.setForeground(new Color(255,224,166)); b.setBackground(new Color(105,57,30)); b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(196,126,57),2),new EmptyBorder(9,18,9,18))); return b; }
    @Override protected void paintComponent(Graphics g) {
        g.setColor(new Color(31,20,14));
        g.fillRect(0, 0, getWidth(), getHeight());
    }
    public void refreshMazes(){ model.clear(); try { List<Integer> ids=MazeStorage.listMazeIds(); for(Integer id:ids) model.addElement(id); if(!model.isEmpty()) mazeList.setSelectedIndex(0); } catch(IOException e){ JOptionPane.showMessageDialog(this,"Could not load saved mazes: "+e.getMessage(),"Browse error",JOptionPane.ERROR_MESSAGE); } }
    public Integer getSelectedMazeId(){ return mazeList.getSelectedValue(); }
}
