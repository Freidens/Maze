package Game.Engine.Rendering;

import java.awt.*;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Lightweight ambient dust and ember particles in world coordinates. */
public final class ParticleSystem {
    private static final int MAX_PARTICLES = 90;
    private static volatile boolean enabled = true;
    public static void setEnabled(boolean value) { enabled = value; }
    public static boolean isEnabled() { return enabled; }
    private final List<Particle> particles = new ArrayList<>();
    private final Random random = new Random();

    public void update(double deltaTime, float centerX, float centerY) {
        if (!enabled) { particles.clear(); return; }
        double dt = Math.min(0.05, Math.max(0, deltaTime));
        if (particles.size() < MAX_PARTICLES && random.nextDouble() < dt * 35) {
            double angle = random.nextDouble() * Math.PI * 2;
            double radius = 45 + random.nextDouble() * 190;
            particles.add(new Particle(centerX + Math.cos(angle)*radius,
                    centerY + Math.sin(angle)*radius,
                    (random.nextDouble()-0.5)*8, -5-random.nextDouble()*10,
                    2.5+random.nextDouble()*3, random.nextBoolean()));
        }
        Iterator<Particle> iterator = particles.iterator();
        while (iterator.hasNext()) {
            Particle p = iterator.next();
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.life -= dt;
            if (p.life <= 0) iterator.remove();
        }
    }

    public void render(Graphics2D g) {
        if (!enabled) return;
        for (Particle p : particles) {
            int alpha = (int)(Math.min(1, p.life) * (p.purple ? 155 : 125));
            g.setColor(p.purple ? new Color(185,125,255,alpha)
                    : new Color(255,205,125,alpha));
            int size = p.purple ? 2 : 1;
            g.fillRect((int)p.x, (int)p.y, size, size);
        }
    }

    private static final class Particle {
        double x,y,vx,vy,life;
        boolean purple;
        Particle(double x,double y,double vx,double vy,double life,boolean purple) {
            this.x=x; this.y=y; this.vx=vx; this.vy=vy; this.life=life; this.purple=purple;
        }
    }
}
