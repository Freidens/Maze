package UI.panel;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionListener;

/** Main hub for custom maze creation and saved-maze browsing. */
public final class CustomMazeMenuPanel extends JPanel {
    private static final Color GOLD = new Color(238, 190, 112);
    private static final Color TEXT = new Color(244, 224, 190);
    private static final Color MUTED = new Color(183, 157, 125);
    private static final Color PANEL = new Color(48, 34, 25, 238);
    private final Runnable createAction, browseAction, randomAction, backAction;

    public CustomMazeMenuPanel(Runnable createAction, Runnable browseAction, Runnable randomAction, Runnable backAction) {
        this.createAction = createAction; this.browseAction = browseAction;
        this.randomAction = randomAction; this.backAction = backAction;
        setLayout(new BorderLayout()); setOpaque(false);
        add(buildContent(), BorderLayout.CENTER);
    }

    private JComponent buildContent() {
        JPanel content = new JPanel(new GridBagLayout()); content.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints(); c.gridx=0; c.gridy=0; c.weightx=1; c.fill=GridBagConstraints.HORIZONTAL;
        c.insets=new Insets(0,0,24,0);
        JPanel heading = new JPanel(); heading.setOpaque(false); heading.setLayout(new BoxLayout(heading,BoxLayout.Y_AXIS));
        JLabel eyebrow = new JLabel("STACKNSEEK  /  CUSTOM PLAY"); eyebrow.setForeground(new Color(190,139,78)); eyebrow.setFont(new Font("SansSerif",Font.BOLD,13)); eyebrow.setAlignmentX(CENTER_ALIGNMENT);
        JLabel title = new JLabel("MAKE YOUR OWN MAZE"); title.setForeground(GOLD); title.setFont(new Font("Serif",Font.BOLD, forty())); title.setAlignmentX(CENTER_ALIGNMENT);
        JLabel subtitle = new JLabel("Build a challenge, revisit your creations, or let the dungeon surprise you."); subtitle.setForeground(MUTED); subtitle.setFont(new Font("SansSerif",Font.PLAIN,15)); subtitle.setAlignmentX(CENTER_ALIGNMENT);
        heading.add(eyebrow); heading.add(Box.createVerticalStrut(10)); heading.add(title); heading.add(Box.createVerticalStrut(8)); heading.add(subtitle);
        content.add(heading,c);
        c.gridy++; c.insets=new Insets(0,0,0,0); c.fill=GridBagConstraints.NONE;
        JPanel cards = new JPanel(new GridLayout(1,3,18,0)); cards.setOpaque(false); cards.setPreferredSize(new Dimension(930,260));
        cards.add(card("01", "CREATE MAZE", "Design your own maze, place the start, key and exit, then test your route.", "OPEN BUILDER", e->createAction.run(), new Color(119,76,43)));
        cards.add(card("02", "SAVED MAZES", "Browse, play, edit or remove mazes saved on this device.", "BROWSE LIBRARY", e->browseAction.run(), new Color(91,73,48)));
        cards.add(card("03", "RANDOM MAZE", "Jump straight into a freshly generated maze and see where it leads.", "GENERATE", e->randomAction.run(), new Color(76,69,48)));
        content.add(cards,c);
        c.gridy++; c.insets=new Insets(24,0,0,0);
        JButton back = new JButton("←  BACK TO MODES"); styleButton(back,false); back.addActionListener(e->backAction.run()); content.add(back,c);
        return content;
    }
    private JPanel card(String number,String title,String description,String action,ActionListener listener,Color accent) {
        JPanel card = new JPanel(new BorderLayout(0,14)) {
            @Override protected void paintComponent(Graphics graphics) { Graphics2D g=(Graphics2D)graphics.create(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON); g.setColor(PANEL); g.fillRoundRect(0,0,getWidth(),getHeight(),22,22); g.setColor(new Color(137,96,56)); g.drawRoundRect(0,0,getWidth()-1,getHeight()-1,22,22); g.setColor(accent); g.fillRoundRect(0,0,7,getHeight(),7,7); g.dispose(); }
        };
        card.setOpaque(false); card.setBorder(new EmptyBorder(22,24,22,24));
        JLabel num=new JLabel(number); num.setForeground(new Color(198,145,83)); num.setFont(new Font("SansSerif",Font.BOLD,14));
        JLabel name=new JLabel("<html><div style='width:220px'>"+title+"</div></html>"); name.setForeground(GOLD); name.setFont(new Font("Serif",Font.BOLD,24));
        JLabel desc=new JLabel("<html><div style='width:225px;line-height:155%'>"+description+"</div></html>"); desc.setForeground(TEXT); desc.setFont(new Font("SansSerif",Font.PLAIN,14));
        JPanel copy=new JPanel(); copy.setOpaque(false); copy.setLayout(new BoxLayout(copy,BoxLayout.Y_AXIS)); copy.add(num); copy.add(Box.createVerticalStrut(13)); copy.add(name); copy.add(Box.createVerticalStrut(12)); copy.add(desc);
        JButton button=new JButton(action); styleButton(button,true); button.addActionListener(listener);
        card.add(copy,BorderLayout.CENTER); card.add(button,BorderLayout.SOUTH); return card;
    }
    private void styleButton(JButton b,boolean primary) { b.setFocusPainted(false); b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); b.setFont(new Font("SansSerif",Font.BOLD,13)); b.setForeground(primary?new Color(35,25,18):TEXT); b.setBackground(primary?GOLD:new Color(77,55,39)); b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(primary?new Color(255,215,151):new Color(143,101,59),1),new EmptyBorder(12,18,12,18))); b.setOpaque(true); }
    private int forty(){ return 40; }
    @Override protected void paintComponent(Graphics graphics) { super.paintComponent(graphics); Graphics2D g=(Graphics2D)graphics.create(); g.setRenderingHint(RenderingHints.KEY_RENDERING,RenderingHints.VALUE_RENDER_QUALITY); g.setPaint(new GradientPaint(0,0,new Color(29,21,17),getWidth(),getHeight(),new Color(61,39,25))); g.fillRect(0,0,getWidth(),getHeight()); g.setColor(new Color(185,128,67,35)); for(int i=0;i<9;i++) g.drawOval(getWidth()-330+i*17,70+i*13,360-i*28,360-i*28); g.dispose(); }
}
