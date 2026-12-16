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

/** Compact End-ship guard made from display parts; resource-pack geometry is the next quality step. */
public final class VeyrithModel {
    public enum Motion { IDLE, PATROL, PANIC_RUN, FORMATION, SPEAR_THRUST, RECOVER }

    private record Part(Entity entity, double x, double y, double z, Role role) {}
    private enum Role { BODY, HEAD, LEFT_ARM, RIGHT_ARM, LEFT_LEG, RIGHT_LEG,
        LEFT_EYE, RIGHT_EYE, SHIELD, SPEAR, CHEST, LEFT_SHOULDER, RIGHT_SHOULDER,
        HELMET, LEFT_BOOT, RIGHT_BOOT, BELT }

    private final Instance instance;
    private final List<Part> parts = new ArrayList<>();
    private Pos anchor;
    private Motion motion = Motion.IDLE;
    private long animationTick;

    public VeyrithModel(Instance instance, Pos spawn) {
        this.instance = instance;
        this.anchor = spawn;

        // Compact silhouette: about 1.35 blocks tall, with the feet at the anchor floor.
        add(Material.PURPLE_CONCRETE, 0, .66, 0, .25, .48, .19, Role.BODY);
        add(Material.PURPLE_TERRACOTTA, 0, 1.12, 0, .23, .27, .22, Role.HEAD);
        add(Material.PURPLE_CONCRETE, -.205, .69, 0, .105, .38, .11, Role.LEFT_ARM);
        add(Material.PURPLE_CONCRETE, .205, .69, 0, .105, .38, .11, Role.RIGHT_ARM);
        add(Material.PURPLE_TERRACOTTA, -.09, .25, 0, .105, .43, .12, Role.LEFT_LEG);
        add(Material.PURPLE_TERRACOTTA, .09, .25, 0, .105, .43, .12, Role.RIGHT_LEG);
        add(Material.WHITE_CONCRETE, -.065, 1.14, -.116, .025, .025, .02, Role.LEFT_EYE);
        add(Material.WHITE_CONCRETE, .065, 1.14, -.116, .025, .025, .02, Role.RIGHT_EYE);

        // Visible armour: chest plate, shoulder guards, helmet rim, belt and boots.
        add(Material.PURPLE_TERRACOTTA, 0, .72, -.105, .29, .31, .075, Role.CHEST);
        add(Material.PURPLE_CONCRETE, -.225, .88, 0, .15, .16, .15, Role.LEFT_SHOULDER);
        add(Material.PURPLE_CONCRETE, .225, .88, 0, .15, .16, .15, Role.RIGHT_SHOULDER);
        add(Material.PURPUR_BLOCK, 0, 1.27, 0, .27, .07, .25, Role.HELMET);
        add(Material.PURPUR_BLOCK, -.09, .09, -.015, .16, .16, .22, Role.LEFT_BOOT);
        add(Material.PURPUR_BLOCK, .09, .09, -.015, .16, .16, .22, Role.RIGHT_BOOT);
        add(Material.PURPUR_BLOCK, 0, .43, -.01, .28, .09, .22, Role.BELT);

        // Shield is carried on the left; a plain stick shaft with a pointed end reads as a spear.
        add(Material.SHIELD, -.34, .68, -.17, .30, .39, .09, Role.SHIELD);
        add(Material.STICK, .32, .72, -.24, .055, .68, .055, Role.SPEAR);
        add(Material.AMETHYST_SHARD, .32, 1.08, -.24, .09, .12, .09, Role.SPEAR);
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
        meta.setDisplayContext(ItemDisplayMeta.DisplayContext.FIXED);
        meta.setScale(new Vec(sx, sy, sz));
        display.setInstance(instance, anchor).join();
        parts.add(new Part(display, x, y, z, role));
    }

    public Pos position() { return anchor; }
    public Entity damageSource() { return parts.getFirst().entity(); }
    public void face(float yaw) { anchor = new Pos(anchor.x(), anchor.y(), anchor.z(), yaw, 0); }
    public void setPosition(Pos position) { anchor = position; }
    public void setMotion(Motion motion) { this.motion = motion; }

    public void tick() {
        animationTick++;
        updateParts();
    }

    private void updateParts() {
        double phase = animationTick * (motion == Motion.PANIC_RUN ? .92 : .36);
        double swing = Math.sin(phase);
        double opposite = -swing;
        double bob = motion == Motion.PANIC_RUN ? Math.abs(Math.sin(phase * 2)) * .018 : 0;
        double armSwing = 0;
        double legSwing = 0;
        double spearJab = 0;
        double shieldBrace = 0;

        switch (motion) {
            case PATROL -> { armSwing = swing * .045; legSwing = swing * .10; }
            case PANIC_RUN -> { armSwing = swing * .075; legSwing = swing * .19; shieldBrace = .015; }
            case FORMATION -> shieldBrace = .035;
            case SPEAR_THRUST -> { spearJab = Math.max(0, Math.sin(Math.min(1, animationTick / 5.0) * Math.PI)) * .30; shieldBrace = .045; }
            case RECOVER -> { spearJab = .045; shieldBrace = .025; }
            case IDLE -> { }
        }

        double radians = Math.toRadians(anchor.yaw());
        double sin = Math.sin(radians), cos = Math.cos(radians);
        for (Part part : parts) {
            double x = part.x;
            double y = part.y + bob;
            double z = part.z;
            switch (part.role) {
                // Limb motion is forward/back, not vertical bobbing. The arms counter-swing the legs.
                case LEFT_ARM -> z -= armSwing;
                case RIGHT_ARM -> z += armSwing;
                case LEFT_LEG -> z -= legSwing;
                case RIGHT_LEG -> z += legSwing;
                case SHIELD -> z -= shieldBrace;
                case SPEAR -> z -= spearJab;
                default -> { }
            }
            double worldX = x * cos - z * sin;
            double worldZ = x * sin + z * cos;
            part.entity.teleport(new Pos(anchor.x() + worldX, anchor.y() + y,
                    anchor.z() + worldZ, anchor.yaw(), 0));
        }
    }

    public void remove() {
        for (Part part : parts) part.entity.remove();
        parts.clear();
    }
}
