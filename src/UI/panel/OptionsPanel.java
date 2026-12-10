package UI.panel;

import Audio.AudioManager;
import Game.Engine.Rendering.ParticleSystem;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.prefs.Preferences;

/** Persistent player-facing audio and visual settings. */
public final class OptionsPanel extends JPanel {
    private static final Color GOLD = new Color(238, 190, 112);
    private static final Color TEXT = new Color(244, 224, 190);
    private static final Color MUTED = new Color(183, 157, 125);
    private final Preferences prefs = Preferences.userNodeForPackage(OptionsPanel.class);

    public OptionsPanel(Runnable backAction) {
        setLayout(new GridBagLayout());
        setOpaque(false);
        AudioManager audio = AudioManager.get();
        int savedMusic = prefs.getInt("options.musicVolume", 65);
        int savedSound = prefs.getInt("options.soundVolume", 85);
        boolean particles = prefs.getBoolean("options.particles", true);
        audio.setMusicVolume(savedMusic / 100f);
        audio.setEffectsVolume(savedSound / 100f);
        ParticleSystem.setEnabled(particles);

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(new Color(39, 29, 23, 245));
        card.setBorder(new EmptyBorder(30, 42, 30, 42));
        card.setPreferredSize(new Dimension(540, 470));

        JLabel eyebrow = label("STACKNSEEK  /  SETTINGS", MUTED, 12, true);
        JLabel title = label("OPTIONS", GOLD, 36, true);
        JLabel subtitle = label("Adjust your journey through the dungeon.", TEXT, 14, false);
        eyebrow.setAlignmentX(CENTER_ALIGNMENT); title.setAlignmentX(CENTER_ALIGNMENT); subtitle.setAlignmentX(CENTER_ALIGNMENT);
        card.add(eyebrow); card.add(Box.createVerticalStrut(8)); card.add(title); card.add(Box.createVerticalStrut(5)); card.add(subtitle); card.add(Box.createVerticalStrut(28));

        card.add(volumeRow("MUSIC VOLUME", savedMusic, value -> {
            audio.setMusicVolume(value / 100f); prefs.putInt("options.musicVolume", value);
        }));
        card.add(Box.createVerticalStrut(22));
        card.add(volumeRow("SOUND EFFECTS", savedSound, value -> {
            audio.setEffectsVolume(value / 100f); prefs.putInt("options.soundVolume", value);
        }));
        card.add(Box.createVerticalStrut(24));

        JCheckBox particleToggle = new JCheckBox("Ambient particles", particles);
        particleToggle.setForeground(TEXT); particleToggle.setFont(new Font("SansSerif", Font.BOLD, 15));
        particleToggle.setOpaque(false); particleToggle.setFocusPainted(false); particleToggle.setAlignmentX(Component.LEFT_ALIGNMENT);
        particleToggle.addActionListener(e -> { ParticleSystem.setEnabled(particleToggle.isSelected()); prefs.putBoolean("options.particles", particleToggle.isSelected()); });
        card.add(particleToggle);
        JLabel hint = label("Turn off dust and ember effects for a cleaner view or better performance.", MUTED, 11, false);
        hint.setAlignmentX(Component.LEFT_ALIGNMENT); card.add(Box.createVerticalStrut(5)); card.add(hint);
        card.add(Box.createVerticalStrut(28));

        JButton back = new JButton("BACK TO MENU");
        back.setAlignmentX(Component.CENTER_ALIGNMENT); back.setFocusPainted(false); back.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        back.setFont(new Font("SansSerif", Font.BOLD, 13)); back.setForeground(new Color(35,25,18)); back.setBackground(GOLD);
        back.setBorder(new EmptyBorder(12, 30, 12, 30)); back.addActionListener(e -> backAction.run());
        card.add(back);

        add(card);
    }

    private JPanel volumeRow(String name, int initial, java.util.function.IntConsumer changed) {
        JPanel row = new JPanel(new BorderLayout(0, 8)); row.setOpaque(false); row.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel heading = label(name, TEXT, 13, true);
        JSlider slider = new JSlider(0, 100, initial); slider.setOpaque(false); slider.setFocusable(false);
        slider.setMajorTickSpacing(25); slider.setPaintTicks(true);
        JLabel value = label(initial + "%", GOLD, 12, true); value.setHorizontalAlignment(SwingConstants.RIGHT);
        JPanel line = new JPanel(new BorderLayout()); line.setOpaque(false); line.add(heading, BorderLayout.WEST); line.add(value, BorderLayout.EAST);
        slider.addChangeListener(e -> { int v = slider.getValue(); value.setText(v + "%"); changed.accept(v); });
        row.add(line, BorderLayout.NORTH); row.add(slider, BorderLayout.CENTER); return row;
    }
    private JLabel label(String text, Color color, int size, boolean bold) {
        JLabel label = new JLabel(text); label.setForeground(color); label.setFont(new Font("SansSerif", bold ? Font.BOLD : Font.PLAIN, size)); return label;
    }
    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics); Graphics2D g=(Graphics2D)graphics.create();
        g.setPaint(new GradientPaint(0,0,new Color(29,21,17),getWidth(),getHeight(),new Color(61,39,25))); g.fillRect(0,0,getWidth(),getHeight());
        g.setColor(new Color(185,128,67,35)); for(int i=0;i<8;i++) g.drawOval(getWidth()-280+i*15,70+i*12,300-i*25,300-i*25); g.dispose();
    }
}
