package dev.xenorya;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.metadata.display.ItemDisplayMeta;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;

/**
 * Temporary multipart in-game prototype. This is intentionally a stepping stone:
 * the next visual milestone is a real custom resource-pack model, not more block parts.
 */
public final class VeyrithModel {
    public enum Motion { IDLE, WALK, RUN, FLY, JUMP, DODGE, ATTACK, ATTACK_RECOVER }

    private record Part(Entity entity, double x, double y, double z, Role role) {}
    private enum Role { BODY, HEAD, LEFT_ARM, RIGHT_ARM, LEFT_FOREARM, RIGHT_FOREARM,
        LEFT_HAND, RIGHT_HAND, LEFT_LEG, RIGHT_LEG, LEFT_FOOT, RIGHT_FOOT,
        LEFT_EYE, RIGHT_EYE, MOUTH }

    private final Instance instance;
    private final List<Part> parts = new ArrayList<>();
    private Pos anchor;
    private Motion motion = Motion.IDLE;
    private long animationTick;

    public VeyrithModel(Instance instance, Pos spawn) {
        this.instance = instance;
        this.anchor = spawn;

        // Use muted, coherent materials for now; no amethyst head, pearl eyes or obsidian footwear.
        add(Material.PURPLE_CONCRETE, 0, 1.34, 0, .34, .82, .24, Role.BODY);
        add(Material.PURPLE_TERRACOTTA, 0, 2.12, 0, .40, .48, .34, Role.HEAD);
        add(Material.PURPLE_CONCRETE, -.29, 1.55, 0, .15, .55, .15, Role.LEFT_ARM);
        add(Material.PURPLE_CONCRETE, .29, 1.55, 0, .15, .55, .15, Role.RIGHT_ARM);
        add(Material.PURPLE_TERRACOTTA, -.34, 1.12, -.015, .13, .43, .13, Role.LEFT_FOREARM);
        add(Material.PURPLE_TERRACOTTA, .34, 1.12, -.015, .13, .43, .13, Role.RIGHT_FOREARM);
        add(Material.PURPLE_WOOL, -.36, .83, -.025, .15, .15, .14, Role.LEFT_HAND);
        add(Material.PURPLE_WOOL, .36, .83, -.025, .15, .15, .14, Role.RIGHT_HAND);
        add(Material.PURPLE_CONCRETE, -.12, .55, 0, .17, .58, .18, Role.LEFT_LEG);
        add(Material.PURPLE_CONCRETE, .12, .55, 0, .17, .58, .18, Role.RIGHT_LEG);
        add(Material.PURPLE_TERRACOTTA, -.12, .13, -.06, .23, .13, .31, Role.LEFT_FOOT);
        add(Material.PURPLE_TERRACOTTA, .12, .13, -.06, .23, .13, .31, Role.RIGHT_FOOT);
        add(Material.WHITE_CONCRETE, -.105, 2.17, -.178, .055, .065, .035, Role.LEFT_EYE);
        add(Material.WHITE_CONCRETE, .105, 2.17, -.178, .055, .065, .035, Role.RIGHT_EYE);
        add(Material.BLACK_CONCRETE, 0, 2.035, -.184, .12, .035, .025, Role.MOUTH);
        updateParts();
    }

    private void add(Material material, double x, double y, double z,
                     double sx, double sy, double sz, Role role) {
        Entity display = new Entity(EntityType.ITEM_DISPLAY);
        display.setNoGravity(true);
        display.setHasPhysics(false);
        display.setAutoViewable(true);
        ItemDisplayMeta meta = (ItemDisplayMeta) display.getEntityMeta();
        meta.setItemStack(ItemStack.of(material));
        meta.setDisplayContext(ItemDisplayMeta.DisplayContext.NONE);
        meta.setScale(new Vec(sx, sy, sz));
        display.setInstance(instance, anchor).join();
        parts.add(new Part(display, x, y, z, role));
    }

    public Pos position() { return anchor; }
    public Entity damageSource() { return parts.getFirst().entity(); }

    public void face(float yaw) {
        anchor = new Pos(anchor.x(), anchor.y(), anchor.z(), yaw, 0);
    }

    public void setPosition(Pos position) { anchor = position; }
    public void setMotion(Motion motion) { this.motion = motion; }

    public void tick() {
        animationTick++;
        updateParts();
    }

    private void updateParts() {
        double phase = animationTick * (motion == Motion.RUN ? .48 : .25);
        double swing = Math.sin(phase);
        double bob = Math.sin(animationTick * .11) * .012;
        double armSwing = 0, legSwing = 0, lift = 0, side = 0, reach = 0;

        switch (motion) {
            case WALK -> { armSwing = swing * .18; legSwing = swing * .24; }
            case RUN -> { armSwing = swing * .30; legSwing = swing * .34; bob += Math.abs(swing) * .035; }
            case FLY -> { lift = .16 + Math.sin(phase) * .045; armSwing = -.22; legSwing = .08; }
            case JUMP -> { lift = Math.max(0, Math.sin(Math.min(1, animationTick / 10.0) * Math.PI)) * .42; armSwing = -.25; }
            case DODGE -> { side = Math.sin(phase * 1.7) * .22; bob += Math.abs(Math.sin(phase)) * .025; }
            case ATTACK -> { reach = Math.sin(Math.min(1, animationTick / 7.0) * Math.PI) * .42; armSwing = -.22; }
            case ATTACK_RECOVER -> { reach = .10; armSwing = .12; }
            case IDLE -> { }
        }

        double radians = Math.toRadians(anchor.yaw());
        double sin = Math.sin(radians), cos = Math.cos(radians);
        for (Part part : parts) {
            double x = part.x, y = part.y + bob + lift, z = part.z;
            switch (part.role) {
                case LEFT_ARM -> { y += armSwing; z -= reach * .55; }
                case RIGHT_ARM -> { y -= armSwing; z -= reach * .55; }
                case LEFT_FOREARM -> { y += armSwing * .65; z -= reach; }
                case RIGHT_FOREARM -> { y -= armSwing * .65; z -= reach; }
                case LEFT_HAND -> { y += armSwing * .45; z -= reach * 1.15; }
                case RIGHT_HAND -> { y -= armSwing * .45; z -= reach * 1.15; }
                case LEFT_LEG -> y += legSwing;
                case RIGHT_LEG -> y -= legSwing;
                case LEFT_FOOT -> y += legSwing;
                case RIGHT_FOOT -> y -= legSwing;
                case HEAD -> y += bob * .4;
                default -> { }
            }
            x += side;
            double worldX = x * cos - z * sin;
            double worldZ = x * sin + z * cos;
            part.entity.teleport(new Pos(anchor.x() + worldX, anchor.y() + y, anchor.z() + worldZ, anchor.yaw(), 0));
        }
    }

    public void remove() {
        for (Part part : parts) part.entity.remove();
        parts.clear();
    }
}
