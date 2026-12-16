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

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class Main {
    private static final Pos PLAYER_SPAWN = new Pos(0, 41, 0);
    private static final Pos VEYRITH_SPAWN = new Pos(10, 42, 0);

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

        new VeyrithEncounter(world).spawn();
        server.start("0.0.0.0", 25565);
        System.out.println("Xenorya Minestom is online for Minecraft 26.2.");
        System.out.println("Veyrith encounter active. Join localhost:25565.");
    }

    private static final class VeyrithEncounter {
        private final InstanceContainer world;
        private final VeyrithModel model;
        private final java.util.Set<UUID> announced = ConcurrentHashMap.newKeySet();
        private long ticks;
        private int attackCooldown;
        private int attackWindup;
        private int attackRecovery;
        private int roarCooldown;

        private VeyrithEncounter(InstanceContainer world) {
            this.world = world;
            this.model = new VeyrithModel(world, VEYRITH_SPAWN);
        }

        private void spawn() {
            MinecraftServer.getSchedulerManager().buildTask(this::tick)
                    .repeat(TaskSchedule.tick(2)).schedule();
        }

        private void tick() {
            ticks++;
            if (attackCooldown > 0) attackCooldown--;
            if (roarCooldown > 0) roarCooldown--;
            model.tick();

            var players = world.getPlayers();
            if (players.isEmpty()) {
                patrol();
                return;
            }

            var target = players.stream().min((a, b) -> Double.compare(
                    a.getPosition().distance(model.position()),
                    b.getPosition().distance(model.position()))).orElse(null);
            if (target == null) return;

            Pos current = model.position();
            Pos targetPos = target.getPosition();
            double dx = targetPos.x() - current.x();
            double dz = targetPos.z() - current.z();
            double distance = Math.sqrt(dx * dx + dz * dz);
            float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            model.face(yaw);

            if (distance < 12 && announced.add(target.getUuid())) {
                target.sendMessage(Component.text("Veyrith has noticed you.", NamedTextColor.DARK_PURPLE));
                play(target, SoundEvent.ENTITY_ENDERMAN_STARE, 0.8f, 0.65f);
            }

            // Attack animation is committed before damage, so the player sees the wind-up.
            if (attackWindup > 0) {
                attackWindup--;
                model.setMotion(VeyrithModel.Motion.ATTACK);
                if (attackWindup == 2) {
                    target.damage(net.minestom.server.entity.damage.Damage.fromEntity(model.damageSource(), 4.0f));
                    target.takeKnockback(0.55f, Math.sin(Math.toRadians(yaw)), -Math.cos(Math.toRadians(yaw)));
                    play(target, SoundEvent.ENTITY_WARDEN_ATTACK_IMPACT, 0.9f, 0.8f);
                    attackRecovery = 8;
                }
                return;
            }
            if (attackRecovery > 0) {
                attackRecovery--;
                model.setMotion(VeyrithModel.Motion.ATTACK_RECOVER);
                return;
            }

            if (distance <= 2.15 && attackCooldown == 0) {
                attackCooldown = 38;
                attackWindup = 7;
                model.setMotion(VeyrithModel.Motion.ATTACK);
                play(target, SoundEvent.ENTITY_WARDEN_ROAR, 0.95f, 0.62f);
                return;
            }

            if (distance > 2.15) {
                double speed = distance > 5.5 ? 0.105 : 0.075;
                model.setMotion(distance > 5.5 ? VeyrithModel.Motion.RUN : VeyrithModel.Motion.WALK);
                double step = Math.min(speed, Math.max(0, distance - 1.65));
                model.setPosition(new Pos(current.x() + dx / Math.max(0.001, distance) * step,
                        VEYRITH_SPAWN.y(), current.z() + dz / Math.max(0.001, distance) * step, yaw, 0));
            } else {
                // Short sidestep instead of endlessly hovering inside the player's hitbox.
                model.setMotion(VeyrithModel.Motion.DODGE);
                double side = Math.sin(ticks * 0.13) * 0.035;
                model.setPosition(new Pos(current.x() + Math.cos(Math.toRadians(yaw)) * side,
                        VEYRITH_SPAWN.y(), current.z() + Math.sin(Math.toRadians(yaw)) * side, yaw, 0));
            }

            // Occasional leap to reposition; flight is a short special movement, not the idle state.
            if (ticks % 260 == 0 && distance > 4 && distance < 10) {
                model.setMotion(VeyrithModel.Motion.JUMP);
                model.setPosition(new Pos(current.x(), current.y() + 0.25, current.z(), yaw, 0));
            }
        }

        private void patrol() {
            double angle = ticks * 0.012;
            double x = VEYRITH_SPAWN.x() + Math.cos(angle) * 2.6;
            double z = VEYRITH_SPAWN.z() + Math.sin(angle) * 2.6;
            double dx = x - model.position().x();
            double dz = z - model.position().z();
            float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            model.face(yaw);
            model.setMotion(VeyrithModel.Motion.WALK);
            model.setPosition(new Pos(x, VEYRITH_SPAWN.y(), z, yaw, 0));
        }

        private static void play(net.minestom.server.entity.Player player, SoundEvent sound,
                                 float volume, float pitch) {
            player.playSound(Sound.sound(sound, Sound.Source.HOSTILE, volume, pitch));
        }
    }
}
