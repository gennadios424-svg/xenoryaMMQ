package dev.xenorya;

import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.AsyncPlayerConfigurationEvent;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.InstanceManager;
import net.minestom.server.instance.block.Block;
import net.minestom.server.sound.SoundEvent;
import net.minestom.server.timer.TaskSchedule;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class Main {
    private static final Pos PLAYER_SPAWN = new Pos(0, 41, 0);
    private static final Pos SQUAD_CENTER = new Pos(10, 41, 0);

    private Main() {}

    public static void main(String[] args) {
        MinecraftServer server = MinecraftServer.init();
        InstanceManager instanceManager = MinecraftServer.getInstanceManager();
        InstanceContainer world = instanceManager.createInstanceContainer();
        world.setGenerator(unit -> {
            unit.modifier().fillHeight(0, 40, Block.END_STONE);
            unit.modifier().fillHeight(40, 41, Block.PURPUR_BLOCK);
        });

        GlobalEventHandler events = MinecraftServer.getGlobalEventHandler();
        events.addListener(AsyncPlayerConfigurationEvent.class, event -> {
            event.setSpawningInstance(world);
            event.getPlayer().setRespawnPoint(PLAYER_SPAWN);
        });

        new VeyrithSquad(world).spawn();
        server.start("0.0.0.0", 25565);
        System.out.println("Xenorya Minestom is online for Minecraft 26.2.");
        System.out.println("Veyrith ship-guard squad active. Join localhost:25565.");
    }

    private static final class VeyrithSquad {
        private static final int SOLDIER_COUNT = 4;
        private static final double ALERT_RADIUS = 15.0;
        private static final double RELEASE_RADIUS = 21.0;
        private final InstanceContainer world;
        private final List<VeyrithModel> soldiers = new ArrayList<>();
        private final java.util.Set<UUID> announced = ConcurrentHashMap.newKeySet();
        private boolean alerted;
        private int attackCooldown;
        private int attackWindup;
        private int recovery;
        private long ticks;
        private float formationYaw;

        private VeyrithSquad(InstanceContainer world) {
            this.world = world;
            for (int i = 0; i < SOLDIER_COUNT; i++) {
                double offset = (i - (SOLDIER_COUNT - 1) / 2.0) * 1.15;
                soldiers.add(new VeyrithModel(world,
                        new Pos(SQUAD_CENTER.x() + offset, SQUAD_CENTER.y(), SQUAD_CENTER.z())));
            }
        }

        private void spawn() {
            MinecraftServer.getSchedulerManager().buildTask(this::tick)
                    .repeat(TaskSchedule.tick(2)).schedule();
        }

        private void tick() {
            ticks += 2;
            soldiers.forEach(VeyrithModel::tick);
            if (attackCooldown > 0) attackCooldown--;
            if (attackWindup > 0) attackWindup--;
            if (recovery > 0) recovery--;

            var target = world.getPlayers().stream()
                    .min((a, b) -> Double.compare(
                            a.getPosition().distance(SQUAD_CENTER),
                            b.getPosition().distance(SQUAD_CENTER)))
                    .orElse(null);

            if (target == null) {
                alerted = false;
                patrol();
                return;
            }

            Pos player = target.getPosition();
            double dx = player.x() - SQUAD_CENTER.x();
            double dz = player.z() - SQUAD_CENTER.z();
            double distance = Math.sqrt(dx * dx + dz * dz);
            formationYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));

            if (!alerted && distance <= ALERT_RADIUS) {
                alerted = true;
                if (announced.add(target.getUuid())) {
                    target.sendMessage(Component.text("The Veyrith guards block your way.", NamedTextColor.DARK_PURPLE));
                }
                play(target, SoundEvent.ENTITY_ENDERMAN_STARE, 0.75f, 0.7f);
            }

            if (alerted && distance >= RELEASE_RADIUS) {
                alerted = false;
                attackWindup = 0;
                recovery = 0;
                patrol();
                return;
            }

            if (!alerted) {
                patrol();
                return;
            }

            // The squad faces as one unit. Slots are perpendicular to the player's direction.
            double sideX = Math.cos(Math.toRadians(formationYaw));
            double sideZ = Math.sin(Math.toRadians(formationYaw));
            boolean allInPlace = true;

            for (int i = 0; i < soldiers.size(); i++) {
                VeyrithModel soldier = soldiers.get(i);
                double slot = (i - (SOLDIER_COUNT - 1) / 2.0) * 1.05;
                Pos goal = new Pos(SQUAD_CENTER.x() + sideX * slot, SQUAD_CENTER.y(),
                        SQUAD_CENTER.z() + sideZ * slot, formationYaw, 0);
                Pos here = soldier.position();
                double sx = goal.x() - here.x();
                double sz = goal.z() - here.z();
                double remaining = Math.sqrt(sx * sx + sz * sz);

                if (remaining > 0.16) {
                    allInPlace = false;
                    double step = Math.min(0.24, remaining);
                    soldier.setMotion(VeyrithModel.Motion.PANIC_RUN);
                    soldier.setPosition(new Pos(here.x() + sx / remaining * step, SQUAD_CENTER.y(),
                            here.z() + sz / remaining * step, formationYaw, 0));
                } else {
                    soldier.setPosition(new Pos(here.x(), SQUAD_CENTER.y(), here.z(), formationYaw, 0));
                    soldier.setMotion(VeyrithModel.Motion.FORMATION);
                }
            }

            // They do not attack while still scrambling into their shield wall.
            if (!allInPlace || distance > 2.6 || attackCooldown > 0 || attackWindup > 0 || recovery > 0) {
                if (attackWindup > 0) soldiers.forEach(s -> s.setMotion(VeyrithModel.Motion.SPEAR_THRUST));
                else if (recovery > 0) soldiers.forEach(s -> s.setMotion(VeyrithModel.Motion.RECOVER));
                return;
            }

            attackCooldown = 34;
            attackWindup = 6;
            soldiers.forEach(s -> s.setMotion(VeyrithModel.Motion.SPEAR_THRUST));
            play(target, SoundEvent.ENTITY_WARDEN_ROAR, 0.55f, 1.25f);
            // Damage lands at the end of the short synchronized spear-thrust wind-up.
            MinecraftServer.getSchedulerManager().buildTask(() -> {
                if (target.isOnline() && target.getInstance() == world
                        && target.getPosition().distance(SQUAD_CENTER) <= 3.2) {
                    target.damage(net.minestom.server.entity.damage.Damage.fromEntity(
                            soldiers.get(0).damageSource(), 2.0f));
                    target.takeKnockback(0.35f, Math.sin(Math.toRadians(formationYaw)),
                            -Math.cos(Math.toRadians(formationYaw)));
                    play(target, SoundEvent.ENTITY_WARDEN_ATTACK_IMPACT, 0.65f, 1.1f);
                }
                recovery = 8;
            }).delay(TaskSchedule.tick(6)).schedule();
        }

        private void patrol() {
            double angle = ticks * 0.004;
            double centerX = SQUAD_CENTER.x() + Math.cos(angle) * 1.4;
            double centerZ = SQUAD_CENTER.z() + Math.sin(angle) * 1.4;
            for (int i = 0; i < soldiers.size(); i++) {
                double slot = (i - (SOLDIER_COUNT - 1) / 2.0) * 1.05;
                double x = centerX + slot;
                double z = centerZ;
                VeyrithModel soldier = soldiers.get(i);
                Pos here = soldier.position();
                double dx = x - here.x();
                double dz = z - here.z();
                double dist = Math.sqrt(dx * dx + dz * dz);
                float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
                if (dist > 0.06) {
                    double step = Math.min(0.045, dist);
                    soldier.setMotion(VeyrithModel.Motion.PATROL);
                    soldier.setPosition(new Pos(here.x() + dx / dist * step, SQUAD_CENTER.y(),
                            here.z() + dz / dist * step, yaw, 0));
                } else {
                    soldier.setMotion(VeyrithModel.Motion.IDLE);
                    soldier.face(yaw);
                }
            }
        }

        private static void play(net.minestom.server.entity.Player player, SoundEvent sound,
                                 float volume, float pitch) {
            player.playSound(Sound.sound(sound, Sound.Source.HOSTILE, volume, pitch));
        }
    }
}
