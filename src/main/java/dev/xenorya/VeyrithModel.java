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
 * Temporary multipart soldier prototype. A custom resource-pack model is still required
 * for the final detailed mesh and true skeletal animation.
 */
public final class VeyrithModel {
    public enum Motion { IDLE, PATROL, PANIC_RUN, FORMATION, SPEAR_THRUST, RECOVER }

    private record Part(Entity entity, double x, double y, double z, Role role) {}
    private enum Role { BODY, HEAD, LEFT_ARM, RIGHT_ARM, LEFT_LEG, RIGHT_LEG,
        LEFT_EYE, RIGHT_EYE, SHIELD, SPEAR }

    private final Instance instance;
    private final List<Part> parts = new ArrayList<>();
    private Pos anchor;
    private Motion motion = Motion.IDLE;
    private long animationTick;

    public VeyrithModel(Instance instance, Pos spawn) {
        this.instance = instance;
        this.anchor = spawn;

        add(Material.PURPLE_CONCRETE, 0, 1.20, 0, .30, .68, .22, Role.BODY);
        add(Material.PURPLE_TERRACOTTA, 0, 1.92, 0, .31, .38, .28, Role.HEAD);
        add(Material.PURPLE_CONCRETE, -.25, 1.30, 0, .13, .52, .13, Role.LEFT_ARM);
        add(Material.PURPLE_CONCRETE, .25, 1.30, 0, .13, .52, .13, Role.RIGHT_ARM);
        add(Material.PURPLE_TERRACOTTA, -.105, .48, 0, .15, .48, .16, Role.LEFT_LEG);
        add(Material.PURPLE_TERRACOTTA, .105, .48, 0, .15, .48, .16, Role.RIGHT_LEG);
        add(Material.WHITE_CONCRETE, -.09, 1.96, -.148, .04, .045, .025, Role.LEFT_EYE);
        add(Material.WHITE_CONCRETE, .09, 1.96, -.148, .04, .045, .025, Role.RIGHT_EYE);

        // A visible shield and a short spear make the role readable even in the prototype.
        add(Material.SHIELD, -.39, 1.15, -.20, .34, .43, .12, Role.SHIELD);
        add(Material.TRIDENT, .39, 1.18, -.30, .10, .58, .10, Role.SPEAR);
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
        double phase = animationTick * (motion == Motion.PANIC_RUN ? .78 : .32);
        double swing = Math.sin(phase);
        double bob = 0;
        double armSwing = 0;
        double legSwing = 0;
        double spearJab = 0;
        double shieldBrace = 0;

        switch (motion) {
            case PATROL -> { armSwing = swing * .09; legSwing = swing * .13; }
            case PANIC_RUN -> {
                armSwing = swing * .16;
                legSwing = swing * .28;
                bob = Math.abs(swing) * .045;
                shieldBrace = .025;
            }
            case FORMATION -> shieldBrace = .045;
            case SPEAR_THRUST -> { spearJab = Math.max(0, Math.sin(Math.min(1, animationTick / 6.0) * Math.PI)) * .42; shieldBrace = .06; }
            case RECOVER -> { spearJab = .08; shieldBrace = .035; }
            case IDLE -> { }
        }

        double radians = Math.toRadians(anchor.yaw());
        double sin = Math.sin(radians), cos = Math.cos(radians);
        for (Part part : parts) {
            double x = part.x;
            double y = part.y + bob;
            double z = part.z;
            switch (part.role) {
                case LEFT_ARM -> y += armSwing;
                case RIGHT_ARM -> { y -= armSwing; z -= spearJab; }
                case LEFT_LEG -> y += legSwing;
                case RIGHT_LEG -> y -= legSwing;
                case SHIELD -> { z -= shieldBrace; y += bob * .25; }
                case SPEAR -> z -= spearJab;
                case HEAD -> y += bob * .2;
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
