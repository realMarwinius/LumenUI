package de.marwinius.lumenui.holo;

import de.marwinius.lumenui.LumenUI;
import de.marwinius.lumenui.Settings;
import de.marwinius.lumenui.data.Shop;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * One open floating menu. Everything is spawned as display entities that only this
 * player can see. Each tick the player's look ray is intersected with the panel to
 * move the cursor and find the hovered button; a swing (left-click) presses it.
 */
public final class HoloSession {

    public enum Screen { HOME, QUESTS, LEADERBOARD, SETTINGS, SHOP }

    private record Node(Spec spec, Display entity) {
    }

    private static final Color TRANSPARENT = Color.fromARGB(0, 0, 0, 0);
    private static final float HOVER_GROW = 1.04f;
    private static final int CURSOR_SIZE = 7;

    private final LumenUI plugin;
    private final Player player;
    private final Frame frame;

    // Screen state, read by Screens when building.
    public Screen screen = Screen.HOME;
    public int page;
    public int shopCategory;
    public Shop.Item confirm;

    private List<Node> nodes = new ArrayList<>();
    private boolean modal;
    private Node hovered;
    private TextDisplay cursor;
    private boolean cursorShown;
    private long lastClick = -100;
    private long ticks;
    private boolean closed;
    private Vector lastPos;

    HoloSession(LumenUI plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        Settings s = plugin.settings();
        Location eye = player.getEyeLocation();
        // Pull the panel closer if a wall is in the way, and shrink it by the same amount so it looks the same size.
        double d = Frame.freeDistance(eye, s.distance, 1.0);
        double scale = s.scale * d / s.distance;
        this.frame = Frame.inFrontOf(eye, d, s.drop * d / s.distance, scale, s.layerGap * d / s.distance);
        this.lastPos = player.getLocation().toVector();
    }

    public Player player() {
        return player;
    }

    public LumenUI plugin() {
        return plugin;
    }

    public void open(Screen screen) {
        this.screen = screen;
        this.page = 0;
        this.confirm = null;
        render();
    }

    /** Rebuilds the whole panel. New entities are spawned first and old ones removed a tick later, so nothing flickers. */
    public void render() {
        if (closed) return;
        Canvas canvas = Screens.build(this);
        modal = canvas.hasModal();
        List<Node> fresh = new ArrayList<>();
        for (Spec spec : canvas.specs()) {
            Display d = spawn(spec);
            if (d != null) fresh.add(new Node(spec, d));
        }
        List<Node> old = nodes;
        nodes = fresh;
        hovered = null;
        Bukkit.getScheduler().runTask(plugin, () -> old.forEach(n -> n.entity().remove()));
        if (cursor == null) cursor = spawnCursor();
    }

    public void close() {
        if (closed) return;
        closed = true;
        nodes.forEach(n -> n.entity().remove());
        nodes.clear();
        if (cursor != null) cursor.remove();
        plugin.holo().forget(this);
    }

    public boolean isClosed() {
        return closed;
    }

    // ---------------------------------------------------------------- tick, hover, click

    void tick() {
        ticks++;
        if (!player.isOnline() || player.isDead()) {
            close();
            return;
        }
        Settings s = plugin.settings();
        Location loc = player.getLocation();
        if (!loc.getWorld().equals(frame.world())) {
            close();
            return;
        }
        follow(loc.toVector());

        double[] hit = frame.hit(player.getEyeLocation());
        boolean inside = hit != null && hit[0] >= 0 && hit[0] <= Frame.WIDTH && hit[1] >= 0 && hit[1] <= Frame.HEIGHT;
        moveCursor(inside ? hit : null);

        Node target = inside ? nodeAt(hit[0], hit[1]) : null;
        if (target != hovered) {
            if (hovered != null) setHover(hovered, false);
            if (target != null) {
                setHover(target, true);
                player.playSound(player.getLocation(), s.hoverSound, 0.25f, 1.8f);
            }
            hovered = target;
        }
    }

    /** The menu walks with the player: it keeps its direction, but moves by however far they moved. */
    private void follow(Vector now) {
        Vector delta = now.clone().subtract(lastPos);
        if (delta.lengthSquared() < 1.0e-4) return;
        if (delta.lengthSquared() > 25) { // more than 5 blocks in one tick: a teleport, not walking
            close();
            return;
        }
        lastPos = now;
        frame.shift(delta);
        for (Node n : nodes) {
            if (n.entity().isValid()) n.entity().teleport(n.entity().getLocation().add(delta));
        }
        if (cursor != null && cursor.isValid()) cursor.teleport(cursor.getLocation().add(delta));
    }

    /** Called on swing / right-click. Presses the hovered button. */
    public void click() {
        if (ticks - lastClick < 4) return;
        lastClick = ticks;
        if (hovered == null || hovered.spec().action == null) return;
        player.playSound(player.getLocation(), plugin.settings().clickSound, 0.6f, 1.2f);
        hovered.spec().action.run();
    }

    private Node nodeAt(double px, double py) {
        Node best = null;
        for (Node n : nodes) {
            Spec s = n.spec();
            if (!s.clickable() || !s.contains(px, py)) continue;
            if (modal && !s.modal) continue;
            if (best == null || s.layer >= best.spec().layer) best = n;
        }
        return best;
    }

    private void setHover(Node n, boolean on) {
        if (!n.entity().isValid() || !(n.entity() instanceof TextDisplay td)) return;
        Spec s = n.spec();
        td.setBackgroundColor(on && s.hoverColor != null ? s.hoverColor : s.color);
        td.setInterpolationDelay(0);
        td.setInterpolationDuration(3);
        td.setTransformation(rectTransform(s, on ? HOVER_GROW : 1f));
    }

    private void moveCursor(double[] hit) {
        if (cursor == null || !cursor.isValid()) return;
        if (hit == null) {
            if (cursorShown) {
                cursor.setTransformation(scaled(0, 0, 0));
                cursorShown = false;
            }
            return;
        }
        Location to = frame.at(hit[0], hit[1] + CURSOR_SIZE / 2.0, 40);
        cursor.teleport(to);
        if (!cursorShown) {
            cursor.setTransformation(cursorTransform());
            cursorShown = true;
        }
    }

    // ---------------------------------------------------------------- spawning

    private Display spawn(Spec s) {
        Settings st = plugin.settings();
        return switch (s.kind) {
            case RECT -> {
                Location loc = frame.at(s.x + s.w / 2.0, s.y + s.h, s.layer);
                yield show(loc.getWorld().spawn(loc, TextDisplay.class, e -> {
                    base(e);
                    e.text(Component.text(" "));
                    e.setBackgroundColor(s.color);
                    e.setTransformation(rectTransform(s, 1f));
                }));
            }
            case TEXT -> {
                Location loc = frame.at(s.x, s.y, s.layer);
                float ts = (float) (s.h * st.scale / st.textUnit);
                yield show(loc.getWorld().spawn(loc, TextDisplay.class, e -> {
                    base(e);
                    e.text(s.text);
                    e.setDefaultBackground(false);
                    e.setBackgroundColor(TRANSPARENT);
                    e.setShadowed(s.shadow);
                    e.setLineWidth(4000);
                    e.setTransformation(scaled(ts, ts, ts));
                }));
            }
            case ITEM -> {
                Location loc = frame.at(s.x, s.y, s.layer);
                float is = (float) (s.w * st.scale / st.itemUnit);
                yield show(loc.getWorld().spawn(loc, ItemDisplay.class, e -> {
                    base(e);
                    e.setItemStack(s.item);
                    e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.GUI);
                    // flatten depth a little so 3D blocks don't poke through the panel
                    e.setTransformation(scaled(is, is, is * 0.35f));
                }));
            }
        };
    }

    private TextDisplay spawnCursor() {
        Location loc = frame.at(Frame.WIDTH / 2.0, Frame.HEIGHT / 2.0, 40);
        TextDisplay c = loc.getWorld().spawn(loc, TextDisplay.class, e -> {
            base(e);
            e.text(Component.text(" "));
            e.setBackgroundColor(Color.fromARGB(255, 255, 255, 255));
            e.setTeleportDuration(1);
            e.setTransformation(scaled(0, 0, 0));
        });
        return show(c);
    }

    private void base(Display e) {
        e.setPersistent(false);
        e.setVisibleByDefault(false);
        e.setBillboard(Display.Billboard.FIXED);
        e.setBrightness(new Display.Brightness(15, 15));
        e.setTeleportDuration(2); // smooth movement when the menu follows the player
    }

    private <T extends Display> T show(T e) {
        player.showEntity(plugin, e);
        return e;
    }

    private Transformation rectTransform(Spec s, float grow) {
        Settings st = plugin.settings();
        float sx = (float) (s.w * st.scale / st.bgUnitX) * grow;
        float sy = (float) (s.h * st.scale / st.bgUnitY) * grow;
        float ty = (float) -(s.h * st.scale * (grow - 1f) / 2.0);
        return new Transformation(new Vector3f(0, ty, 0), new Quaternionf(), new Vector3f(sx, sy, 1), new Quaternionf());
    }

    private Transformation cursorTransform() {
        Settings st = plugin.settings();
        float sx = (float) (CURSOR_SIZE * st.scale / st.bgUnitX);
        float sy = (float) (CURSOR_SIZE * st.scale / st.bgUnitY);
        return scaled(sx, sy, 1);
    }

    private static Transformation scaled(float x, float y, float z) {
        return new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(x, y, z), new Quaternionf());
    }
}
