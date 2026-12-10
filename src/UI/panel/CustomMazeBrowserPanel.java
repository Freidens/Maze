package UI.panel;

import Game.Maze.Storage.MazeStorage;
import Game.Maze.Model.Maze;
import Utilities.Dimension;
import Utilities.Position;
import UI.Components.Button;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.IOException;
import java.util.List;
import java.util.function.IntConsumer;

/** Styled library for browsing, playing, editing and deleting saved mazes. */
public final class CustomMazeBrowserPanel extends InnerPanel {
    private static final Color GOLD=new Color(238,190,112), TEXT=new Color(245,224,190), MUTED=new Color(183,157,125);
    private final DefaultListModel<Integer> model=new DefaultListModel<>();
    private final JList<Integer> mazeList=new JList<>(model);
    private final IntConsumer playAction,editAction,deleteAction;
    private final JLabel details=new JLabel("Select a maze to see its details.");
    private final JLabel emptyState=new JLabel("No saved mazes yet — create your first maze in the builder.",SwingConstants.CENTER);
    private final JButton playButton,editButton,deleteButton;

    public CustomMazeBrowserPanel(Runnable backAction,IntConsumer playAction,IntConsumer editAction,IntConsumer deleteAction){
        super(null,new Position(0,0),new Dimension(0,0),new Button[0]);
        this.playAction=playAction;this.editAction=editAction;this.deleteAction=deleteAction;
        setLayout(new BorderLayout(20,20));setBackground(new Color(29,21,17));setBorder(new EmptyBorder(28,42,28,42));
        add(buildHeader(backAction),BorderLayout.NORTH);
        JPanel body=new JPanel(new BorderLayout(18,0));body.setOpaque(false);
        JPanel listCard=cardPanel();listCard.setLayout(new BorderLayout(0,12));listCard.setBorder(new EmptyBorder(18,18,18,18));
        JLabel listTitle=label("MAZE LIBRARY",16,GOLD,true);listCard.add(listTitle,BorderLayout.NORTH);
        mazeList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);mazeList.setBackground(new Color(38,29,23));mazeList.setForeground(TEXT);mazeList.setFont(new Font("SansSerif",Font.PLAIN,16));mazeList.setFixedCellHeight(76);mazeList.setBorder(new EmptyBorder(4,4,4,4));
        mazeList.setCellRenderer((list,value,index,selected,focus)->{
            JPanel row=new JPanel(new BorderLayout(12,4));row.setOpaque(true);row.setBackground(selected?new Color(100,67,39):new Color(38,29,23));row.setBorder(new EmptyBorder(10,12,10,12));
            JLabel icon=new JLabel("▦",SwingConstants.CENTER);icon.setPreferredSize(new java.awt.Dimension(38,38));icon.setForeground(GOLD);icon.setFont(new Font("Serif",Font.BOLD,27));icon.setOpaque(true);icon.setBackground(new Color(65,47,34));
            JPanel text=new JPanel();text.setOpaque(false);text.setLayout(new BoxLayout(text,BoxLayout.Y_AXIS));JLabel name=label("CUSTOM MAZE  "+String.format("%03d",value),14,TEXT,true);JLabel sub=label("Saved maze  •  Select to view details",11,MUTED,false);text.add(name);text.add(Box.createVerticalStrut(5));text.add(sub);row.add(icon,BorderLayout.WEST);row.add(text,BorderLayout.CENTER);return row;
        });
        JScrollPane scroll=new JScrollPane(mazeList);scroll.setBorder(BorderFactory.createLineBorder(new Color(111,79,49)));scroll.getViewport().setBackground(new Color(38,29,23));listCard.add(scroll,BorderLayout.CENTER);
        JPanel detailCard=cardPanel();detailCard.setPreferredSize(new java.awt.Dimension(280,100));detailCard.setLayout(new BoxLayout(detailCard,BoxLayout.Y_AXIS));detailCard.setBorder(new EmptyBorder(22,22,22,22));
        JLabel detailTitle=label("SELECTED MAZE",13,new Color(194,139,78),true);detailTitle.setAlignmentX(LEFT_ALIGNMENT);details.setForeground(TEXT);details.setFont(new Font("SansSerif",Font.PLAIN,14));details.setAlignmentX(LEFT_ALIGNMENT);
        JLabel hint=label("Choose an action below",12,MUTED,false);hint.setAlignmentX(LEFT_ALIGNMENT);
        detailCard.add(detailTitle);detailCard.add(Box.createVerticalStrut(18));detailCard.add(details);detailCard.add(Box.createVerticalStrut(10));detailCard.add(hint);detailCard.add(Box.createVerticalGlue());
        JLabel legend=label("PLAY  ·  EDIT  ·  DELETE",11,new Color(194,139,78),true);legend.setAlignmentX(LEFT_ALIGNMENT);detailCard.add(legend);
        body.add(listCard,BorderLayout.CENTER);body.add(detailCard,BorderLayout.EAST);add(body,BorderLayout.CENTER);
        JPanel footer=new JPanel(new BorderLayout());footer.setOpaque(false);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,10,0));actions.setOpaque(false);
        playButton=actionButton("PLAY MAZE",true);editButton=actionButton("EDIT",false);deleteButton=actionButton("DELETE",false);
        playButton.addActionListener(e->{Integer id=mazeList.getSelectedValue();if(id!=null)playAction.accept(id);});
        editButton.addActionListener(e->{Integer id=mazeList.getSelectedValue();if(id!=null)editAction.accept(id);});
        deleteButton.addActionListener(e->{Integer id=mazeList.getSelectedValue();if(id!=null&&JOptionPane.showConfirmDialog(this,"Delete Custom Maze "+id+"?","Delete maze",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION)deleteAction.accept(id);});
        actions.add(playButton);actions.add(editButton);actions.add(deleteButton);footer.add(actions,BorderLayout.EAST);add(footer,BorderLayout.SOUTH);
        mazeList.addListSelectionListener(e->{if(!e.getValueIsAdjusting())updateSelection();});
        emptyState.setForeground(MUTED);emptyState.setFont(new Font("SansSerif",Font.PLAIN,15));
        refreshMazes();
    }
    private JComponent buildHeader(Runnable backAction){
        JPanel header=new JPanel(new BorderLayout());header.setOpaque(false);
        JButton back=actionButton("←  BACK",false);back.addActionListener(e->backAction.run());header.add(back,BorderLayout.WEST);
        JPanel title=new JPanel();title.setOpaque(false);title.setLayout(new BoxLayout(title,BoxLayout.Y_AXIS));JLabel eyebrow=label("CUSTOM PLAY  /  LIBRARY",12,new Color(194,139,78),true);eyebrow.setAlignmentX(CENTER_ALIGNMENT);JLabel heading=label("YOUR SAVED MAZES",30,GOLD,true);heading.setAlignmentX(CENTER_ALIGNMENT);title.add(eyebrow);title.add(Box.createVerticalStrut(5));title.add(heading);header.add(title,BorderLayout.CENTER);return header;
    }
    private JPanel cardPanel(){return new JPanel(){@Override protected void paintComponent(Graphics graphics){Graphics2D g=(Graphics2D)graphics.create();g.setColor(new Color(48,35,26));g.fillRoundRect(0,0,getWidth(),getHeight(),18,18);g.setColor(new Color(105,76,48));g.drawRoundRect(0,0,getWidth()-1,getHeight()-1,18,18);g.dispose();}};}
    private JLabel label(String text,int size,Color color,boolean bold){JLabel l=new JLabel(text);l.setFont(new Font("SansSerif",bold?Font.BOLD:Font.PLAIN,size));l.setForeground(color);return l;}
    private JButton actionButton(String text,boolean primary){JButton b=new JButton(text);b.setFocusPainted(false);b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));b.setFont(new Font("SansSerif",Font.BOLD,12));b.setForeground(primary?new Color(35,25,18):TEXT);b.setBackground(primary?GOLD:new Color(83,59,41));b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(primary?new Color(255,215,151):new Color(143,101,59)),new EmptyBorder(11,17,11,17)));b.setOpaque(true);return b;}
    private void updateSelection(){Integer id=mazeList.getSelectedValue();boolean selected=id!=null;playButton.setEnabled(selected);editButton.setEnabled(selected);deleteButton.setEnabled(selected);if(!selected){details.setText("Select a maze to see its details.");return;}try{Maze maze=MazeStorage.loadMaze(id);details.setText("<html><b>Maze "+id+"</b><br><br>Size: "+maze.getWidth()+" × "+maze.getHeight()+"<br><br>Ready to play or edit.</html>");}catch(Exception ex){details.setText("Maze details unavailable.");}}
    @Override protected void paintComponent(Graphics g){super.paintComponent(g);Graphics2D g2=(Graphics2D)g.create();g2.setPaint(new GradientPaint(0,0,new Color(29,21,17),getWidth(),getHeight(),new Color(58,38,25)));g2.fillRect(0,0,getWidth(),getHeight());g2.dispose();}
    public void refreshMazes(){model.clear();try{List<Integer> ids=MazeStorage.listMazeIds();for(Integer id:ids)model.addElement(id);if(!model.isEmpty())mazeList.setSelectedIndex(0);else{details.setText("No saved mazes yet. Create one in the maze builder.");}}catch(IOException e){JOptionPane.showMessageDialog(this,"Could not load saved mazes: "+e.getMessage(),"Browse error",JOptionPane.ERROR_MESSAGE);}boolean has=!model.isEmpty();playButton.setEnabled(has);editButton.setEnabled(has);deleteButton.setEnabled(has);}
    public Integer getSelectedMazeId(){return mazeList.getSelectedValue();}
}
