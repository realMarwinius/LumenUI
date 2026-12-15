package de.marwinius.lumenui.holo;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

/**
 * The flat, upright plane a menu is drawn on. Layout coordinates are "pixels"
 * from the top-left corner of a {@link #WIDTH} x {@link #HEIGHT} panel, like the mockup.
 */
public final class Frame {

    public static final int WIDTH = 760;
    public static final int HEIGHT = 540;

    private final World world;
    private Vector center;
    private final Vector right;
    private final Vector up = new Vector(0, 1, 0);
    private final Vector toward; // from the panel towards the player
    private final double scale;
    private final double layerGap;
    private final float displayYaw;

    private Frame(World world, Vector center, Vector right, Vector toward, double scale, double layerGap, float displayYaw) {
        this.world = world;
        this.center = center;
        this.right = right;
        this.toward = toward;
        this.scale = scale;
        this.layerGap = layerGap;
        this.displayYaw = displayYaw;
    }

    /** A panel straight ahead of the eye location, upright, facing back at the player. */
    public static Frame inFrontOf(Location eye, double distance, double drop, double scale, double layerGap) {
        float yaw = eye.getYaw();
        double rad = Math.toRadians(yaw);
        Vector forward = new Vector(-Math.sin(rad), 0, Math.cos(rad));
        Vector right = new Vector(-Math.cos(rad), 0, -Math.sin(rad));
        Vector center = eye.toVector().add(forward.clone().multiply(distance)).add(new Vector(0, -drop, 0));
        float displayYaw = yaw + 180f;
        if (displayYaw > 180f) displayYaw -= 360f;
        return new Frame(eye.getWorld(), center, right, forward.multiply(-1), scale, layerGap, displayYaw);
    }

    /** Moves the whole panel, e.g. to follow the player when they walk. */
    public void shift(Vector delta) {
        center = center.clone().add(delta);
    }

    /**
     * How far in front of the eye the panel can go without ending up inside a wall.
     * Returns the wanted distance, or less if a block is in the way (never below {@code min}).
     */
    public static double freeDistance(Location eye, double wanted, double min) {
        double rad = Math.toRadians(eye.getYaw());
        Vector forward = new Vector(-Math.sin(rad), 0, Math.cos(rad));
        RayTraceResult hit = eye.getWorld().rayTraceBlocks(eye, forward, wanted + 0.4);
        if (hit == null || hit.getHitPosition() == null) return wanted;
        double free = hit.getHitPosition().distance(eye.toVector()) - 0.4;
        return Math.max(min, Math.min(wanted, free));
    }

    public World world() {
        return world;
    }

    public double scale() {
        return scale;
    }

    public Vector center() {
        return center.clone();
    }

    /** World location of a layout point, pushed {@code layer} steps towards the player. */
    public Location at(double px, double py, int layer) {
        Vector v = center.clone()
                .add(right.clone().multiply((px - WIDTH / 2.0) * scale))
                .add(up.clone().multiply((HEIGHT / 2.0 - py) * scale))
                .add(toward.clone().multiply(layer * layerGap));
        return new Location(world, v.getX(), v.getY(), v.getZ(), displayYaw, 0f);
    }

    /**
     * Where the player's look ray hits the panel, in layout pixels, or null if
     * they look away from it. The result may lie outside the panel.
     */
    public double[] hit(Location eye) {
        if (eye.getWorld() == null || !eye.getWorld().equals(world)) return null;
        Vector dir = eye.getDirection();
        double denom = dir.dot(toward);
        if (denom > -1e-6) return null;
        Vector origin = eye.toVector();
        double t = center.clone().subtract(origin).dot(toward) / denom;
        if (t <= 0) return null;
        Vector p = origin.add(dir.multiply(t)).subtract(center);
        double px = p.dot(right) / scale + WIDTH / 2.0;
        double py = HEIGHT / 2.0 - p.dot(up) / scale;
        return new double[]{px, py};
    }
}
