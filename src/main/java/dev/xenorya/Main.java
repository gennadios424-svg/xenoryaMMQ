package dev.xenorya;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.EntityCreature;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.AsyncPlayerConfigurationEvent;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.InstanceManager;
import net.minestom.server.instance.block.Block;
import net.minestom.server.timer.TaskSchedule;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class Main {
    private static final Pos PLAYER_SPAWN = new Pos(0, 41, 0);
    private static final Pos UNKNOWN_SPAWN = new Pos(10, 42, 0);

    private Main() {}

    public static void main(String[] args) {
        MinecraftServer server = MinecraftServer.init();

        InstanceManager instanceManager = MinecraftServer.getInstanceManager();
        InstanceContainer world = instanceManager.createInstanceContainer();
        world.setGenerator(unit -> {
            unit.modifier().fillHeight(0, 40, Block.STONE);
            unit.modifier().fillHeight(40, 41, Block.GRASS_BLOCK);
        });

        GlobalEventHandler events = MinecraftServer.getGlobalEventHandler();
        events.addListener(AsyncPlayerConfigurationEvent.class, event -> {
            event.setSpawningInstance(world);
            event.getPlayer().setRespawnPoint(PLAYER_SPAWN);
        });

        UnknownEncounter encounter = new UnknownEncounter(world);
        encounter.spawn();

        server.start("0.0.0.0", 25565);
        System.out.println("Xenorya Minestom is online for Minecraft 26.2.");
        System.out.println("The Unknown encounter is active. Join localhost:25565.");
    }

    private static final class UnknownEncounter {
        private final InstanceContainer world;
        private final EntityCreature mob;
        private final Set<UUID> warnedPlayers = ConcurrentHashMap.newKeySet();
        private final Set<UUID> angeredPlayers = ConcurrentHashMap.newKeySet();

        private UnknownEncounter(InstanceContainer world) {
            this.world = world;
            this.mob = new EntityCreature(EntityType.IRON_GOLEM);
            this.mob.setNoGravity(true);
            this.mob.setCustomName(Component.text("THE UNKNOWN", NamedTextColor.DARK_PURPLE));
            this.mob.setCustomNameVisible(true);
        }

        private void spawn() {
            mob.setInstance(world, UNKNOWN_SPAWN);

            MinecraftServer.getSchedulerManager()
                    .buildTask(this::tick)
                    .repeat(TaskSchedule.tick(10))
                    .schedule();
        }

        private void tick() {
            for (Player player : world.getPlayers()) {
                double distance = player.getPosition().distance(mob.getPosition());

                if (distance <= 9 && warnedPlayers.add(player.getUuid())) {
                    player.sendMessage(Component.text("THE UNKNOWN: GET AWAY.", NamedTextColor.DARK_PURPLE));
                    player.sendMessage(Component.text("A horrible scream echoes around you...", NamedTextColor.GRAY));
                }

                if (distance <= 5 && angeredPlayers.add(player.getUuid())) {
                    player.sendMessage(Component.text("THE UNKNOWN is getting angrier.", NamedTextColor.DARK_PURPLE));
                    player.sendMessage(Component.text("It reaches out and begins drifting towards you.", NamedTextColor.GRAY));
                }

                if (angeredPlayers.contains(player.getUuid()) && distance > 1.8) {
                    double dx = player.getPosition().x() - mob.getPosition().x();
                    double dy = player.getPosition().y() - mob.getPosition().y();
                    double dz = player.getPosition().z() - mob.getPosition().z();
                    double length = Math.sqrt(dx * dx + dy * dy + dz * dz);

                    if (length > 0.001) {
                        double speed = 0.075;
                        mob.setVelocity(new Vec(
                                dx / length * speed,
                                Math.max(-0.02, Math.min(0.02, dy / length * speed)),
                                dz / length * speed
                        ));
                    }
                } else {
                    mob.setVelocity(Vec.ZERO);
                }

                if (angeredPlayers.contains(player.getUuid()) && distance <= 1.8) {
                    player.sendMessage(Component.text("The Unknown stops inches away, then vanishes into purple haze.", NamedTextColor.DARK_PURPLE));
                    mob.teleport(UNKNOWN_SPAWN);
                    angeredPlayers.remove(player.getUuid());
                    warnedPlayers.remove(player.getUuid());
                }
            }
        }
    }
}
