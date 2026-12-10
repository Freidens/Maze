package Audio;

import javax.sound.sampled.*;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/** Centralized Java Sound manager for looping background music and one-shot effects. */
public final class AudioManager {
    private static final AudioManager INSTANCE = new AudioManager();
    private final Map<String, Clip> music = new HashMap<>();
    private final Map<String, Clip> effects = new HashMap<>();
    private String currentTrack;
    private boolean musicPaused;
    private boolean musicEnabled = true;
    private boolean effectsEnabled = true;
    private float musicVolume = 0.65f;
    private float effectsVolume = 0.85f;

    private AudioManager() { }
    public static AudioManager get() { return INSTANCE; }

    public synchronized void playMusic(String track) {
        if (track == null || track.equals(currentTrack)) return;
        stopMusic();
        currentTrack = track;
        if (!musicEnabled) return;
        Clip clip = music.computeIfAbsent(track, this::loadClip);
        if (clip == null) { currentTrack = null; return; }
        applyVolume(clip, musicVolume);
        clip.setFramePosition(0);
        clip.loop(Clip.LOOP_CONTINUOUSLY);
        musicPaused = false;
    }

    public synchronized void stopMusic() {
        if (currentTrack != null) {
            Clip clip = music.get(currentTrack);
            if (clip != null) clip.stop();
        }
        currentTrack = null;
        musicPaused = false;
    }

    public synchronized void pauseMusic() {
        if (currentTrack == null || musicPaused) return;
        Clip clip = music.get(currentTrack);
        if (clip != null && clip.isRunning()) { clip.stop(); musicPaused = true; }
    }

    public synchronized void resumeMusic() {
        if (!musicPaused || currentTrack == null || !musicEnabled) return;
        Clip clip = music.get(currentTrack);
        if (clip != null) { clip.start(); musicPaused = false; }
    }

    public synchronized void playEffect(String effect) {
        if (!effectsEnabled) return;
        Clip clip = effects.computeIfAbsent(effect, this::loadClip);
        if (clip == null) return;
        applyVolume(clip, effectsVolume);
        clip.stop();
        clip.setFramePosition(0);
        clip.start();
    }

    public synchronized void setMusicEnabled(boolean enabled) {
        musicEnabled = enabled;
        if (!enabled) stopMusic();
        else if (currentTrack != null) playMusic(currentTrack);
    }
    public synchronized void setEffectsEnabled(boolean enabled) { effectsEnabled = enabled; }
    public synchronized float getMusicVolume() { return musicVolume; }
    public synchronized float getEffectsVolume() { return effectsVolume; }
    public synchronized void setMusicVolume(float volume) {
        musicVolume = clamp(volume);
        music.values().forEach(c -> applyVolume(c, musicVolume));
    }
    public synchronized void setEffectsVolume(float volume) {
        effectsVolume = clamp(volume);
        effects.values().forEach(c -> applyVolume(c, effectsVolume));
    }

    private Clip loadClip(String resource) {
        String path = resource.startsWith("sfx/")
                ? "/audio/sfx/" + resource.substring(4) + ".wav"
                : "/audio/music/" + resource + ".wav";
        try (InputStream raw = AudioManager.class.getResourceAsStream(path)) {
            if (raw == null) {
                System.err.println("Audio resource not found: " + path);
                return null;
            }
            try (AudioInputStream audio = AudioSystem.getAudioInputStream(new BufferedInputStream(raw))) {
                Clip clip = AudioSystem.getClip();
                clip.open(audio);
                return clip;
            }
        } catch (UnsupportedAudioFileException | IOException | LineUnavailableException ex) {
            System.err.println("Could not load audio " + path + ": " + ex.getMessage());
            return null;
        }
    }

    private void applyVolume(Clip clip, float volume) {
        if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl control = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            float db = volume <= 0.0001f ? control.getMinimum() : (float) (20.0 * Math.log10(volume));
            control.setValue(Math.max(control.getMinimum(), Math.min(control.getMaximum(), db)));
        }
    }
    private float clamp(float value) { return Math.max(0f, Math.min(1f, value)); }
}
