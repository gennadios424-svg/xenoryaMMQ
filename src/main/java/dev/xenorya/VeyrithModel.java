package dev.xenorya;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.metadata.display.ItemDisplayMeta;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

/**
 * One connected, resource-pack-rendered Xenorya guard.
 *
 * The client renders the complete cuboid geometry as one item model, rather
 * than a collection of unrelated vanilla item displays.
 */
public final class VeyrithModel {
    public enum Motion { IDLE, PATROL, PANIC_RUN, FORMATION, SPEAR_THRUST, RECOVER }

    private final Entity display;
    private Pos anchor;
    private Motion motion = Motion.IDLE;
    private long animationTick;

    public VeyrithModel(Instance instance, Pos spawn) {
        this.anchor = spawn;
        this.display = new Entity(EntityType.ITEM_DISPLAY);
        display.setNoGravity(true);
        display.setHasPhysics(false);
        display.setAutoViewable(true);

        ItemDisplayMeta meta = (ItemDisplayMeta) display.getEntityMeta();
        meta.setItemStack(ItemStack.of(Material.PAPER).withItemModel("xenorya:guard"));
        meta.setDisplayContext(ItemDisplayMeta.DisplayContext.FIXED);
        meta.setScale(new Vec(1.0, 1.0, 1.0));

        // Item model coordinates are centered around the display origin.
        // Put that origin half a block above the floor so the boots touch it.
        display.setInstance(instance, renderPosition()).join();
    }

    public Pos position() {
        return anchor;
    }

    public Entity damageSource() {
        return display;
    }

    public void face(float yaw) {
        anchor = new Pos(anchor.x(), anchor.y(), anchor.z(), yaw, 0);
        syncPosition();
    }

    public void setPosition(Pos position) {
        anchor = position;
        syncPosition();
    }

    public void setMotion(Motion motion) {
        this.motion = motion;
    }

    public void tick() {
        animationTick++;
        // Keep the single-piece model planted. Movement animation is deliberately
        // not faked with vertical bobbing; the next pass can add supported poses.
        if (animationTick % 10 == 0) {
            syncPosition();
        }
    }

    private Pos renderPosition() {
        return new Pos(anchor.x(), anchor.y() + 0.5, anchor.z(), anchor.yaw(), 0);
    }

    private void syncPosition() {
        display.teleport(renderPosition());
    }

    public void remove() {
        display.remove();
    }
}
