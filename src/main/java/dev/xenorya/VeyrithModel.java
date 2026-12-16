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
 * Client-visible, multipart Veyrith prototype made from vanilla item displays.
 * It deliberately avoids a hostile combat controller. The custom OBJ/Blender
 * source remains bundled separately for the next resource-pack rendering pass.
 */
public final class VeyrithModel {
    public enum Motion { IDLE, WALK, RUN, FLY, JUMP, DODGE }

    private record Part(Entity entity, double x, double y, double z,
                        double sx, double sy, double sz, Role role) {}
    private enum Role { STATIC, LEFT_ARM, RIGHT_ARM, LEFT_FOREARM, RIGHT_FOREARM,
        LEFT_HAND, RIGHT_HAND, LEFT_LEG, RIGHT_LEG, LEFT_FOOT, RIGHT_FOOT,
        HEAD, LEFT_EYE, RIGHT_EYE, MOUTH }

    private final Instance instance;
    private final List<Part> parts = new ArrayList<>();
    private Pos anchor;
    private Motion motion = Motion.IDLE;
    private long animationTick;

    public VeyrithModel(Instance instance, Pos spawn) {
        this.instance = instance;
        this.anchor = spawn;

        // A tall, narrow silhouette: long torso, thin limbs, oversized head.
        add(Material.PURPLE_CONCRETE, 0, 1.34, 0, .34, .82, .24, Role.STATIC);
        add(Material.AMETHYST_BLOCK, 0, 2.12, 0, .46, .48, .40, Role.HEAD);

        add(Material.PURPLE_CONCRETE, -.29, 1.55, 0, .16, .55, .16, Role.LEFT_ARM);
        add(Material.PURPLE_CONCRETE,  .29, 1.55, 0, .16, .55, .16, Role.RIGHT_ARM);
        add(Material.PURPLE_STAINED_GLASS, -.34, 1.12, -.015, .13, .43, .13, Role.LEFT_FOREARM);
        add(Material.PURPLE_STAINED_GLASS,  .34, 1.12, -.015, .13, .43, .13, Role.RIGHT_FOREARM);
        add(Material.AMETHYST_SHARD, -.36, .83, -.025, .17, .18, .16, Role.LEFT_HAND);
        add(Material.AMETHYST_SHARD,  .36, .83, -.025, .17, .18, .16, Role.RIGHT_HAND);

        add(Material.PURPLE_CONCRETE, -.12, .55, 0, .19, .58, .20, Role.LEFT_LEG);
        add(Material.PURPLE_CONCRETE,  .12, .55, 0, .19, .58, .20, Role.RIGHT_LEG);
        add(Material.CRYING_OBSIDIAN, -.12, .13, -.06, .30, .15, .40, Role.LEFT_FOOT);
        add(Material.CRYING_OBSIDIAN,  .12, .13, -.06, .30, .15, .40, Role.RIGHT_FOOT);

        // Face points toward negative Z. Bright pearls give Veyrith visible eyes.
        add(Material.ENDER_PEARL, -.105, 2.17, -.205, .085, .085, .055, Role.LEFT_EYE);
        add(Material.ENDER_PEARL,  .105, 2.17, -.205, .085, .085, .055, Role.RIGHT_EYE);
        add(Material.BLACK_CONCRETE, 0, 2.035, -.208, .16, .045, .035, Role.MOUTH);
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
        parts.add(new Part(display, x, y, z, sx, sy, sz, role));
    }

    public Pos position() { return anchor; }

    public void setPosition(Pos position) {
        this.anchor = position;
    }

    public void setMotion(Motion motion) {
        this.motion = motion;
    }

    public void tick() {
        animationTick++;
        updateParts();
    }

    private void updateParts() {
        double phase = animationTick * (motion == Motion.RUN ? .42 : .22);
        double swing = Math.sin(phase);
        double bob = Math.sin(animationTick * .12) * .035;
        double armSwing = 0, legSwing = 0, lift = 0, side = 0;

        switch (motion) {
            case WALK -> { armSwing = swing * .16; legSwing = swing * .20; }
            case RUN -> { armSwing = swing * .27; legSwing = swing * .31; bob += Math.abs(swing) * .07; }
            case FLY -> { lift = .34 + Math.sin(phase) * .08; armSwing = -.20; legSwing = .12; }
            case JUMP -> { lift = Math.max(0, Math.sin(Math.min(1, animationTick / 12.0) * Math.PI)) * .62; armSwing = -.28; legSwing = -.12; }
            case DODGE -> { side = Math.sin(phase * 1.7) * .42; bob += Math.abs(Math.sin(phase)) * .06; }
            case IDLE -> { }
        }

        for (Part part : parts) {
            double x = part.x + side;
            double y = part.y + bob + lift;
            double z = part.z;

            switch (part.role) {
                case LEFT_ARM -> { y += armSwing; z += Math.abs(armSwing) * .12; }
                case RIGHT_ARM -> { y -= armSwing; z += Math.abs(armSwing) * .12; }
                case LEFT_FOREARM -> y += armSwing * .65;
                case RIGHT_FOREARM -> y -= armSwing * .65;
                case LEFT_HAND -> y += armSwing * .45;
                case RIGHT_HAND -> y -= armSwing * .45;
                case LEFT_LEG -> { y += legSwing; z += Math.abs(legSwing) * .10; }
                case RIGHT_LEG -> { y -= legSwing; z += Math.abs(legSwing) * .10; }
                case LEFT_FOOT -> y += legSwing;
                case RIGHT_FOOT -> y -= legSwing;
                case HEAD -> y += bob * .45;
                default -> { }
            }
            part.entity.teleport(new Pos(anchor.x() + x, anchor.y() + y, anchor.z() + z));
        }
    }

    public void remove() {
        for (Part part : parts) part.entity.remove();
        parts.clear();
    }
}
