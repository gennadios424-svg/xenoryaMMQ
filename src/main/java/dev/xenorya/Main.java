package dev.xenorya;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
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

        VeyrithEncounter encounter = new VeyrithEncounter(world);
        encounter.spawn();

        server.start("0.0.0.0", 25565);
        System.out.println("Xenorya Minestom is online for Minecraft 26.2.");
        System.out.println("Veyrith's multipart purple model is active. Join localhost:25565.");
    }

    private static final class VeyrithEncounter {
        private final InstanceContainer world;
        private final VeyrithModel model;
        private final Set<UUID> greetedPlayers = ConcurrentHashMap.newKeySet();
        private long ticks;

        private VeyrithEncounter(InstanceContainer world) {
            this.world = world;
            this.model = new VeyrithModel(world, VEYRITH_SPAWN);
        }

        private void spawn() {
            MinecraftServer.getSchedulerManager()
                    .buildTask(this::tick)
                    .repeat(TaskSchedule.tick(2))
                    .schedule();
        }

        private void tick() {
            ticks++;
            model.tick();

            var players = world.getPlayers();
            if (players.isEmpty()) {
                model.setMotion(VeyrithModel.Motion.IDLE);
                return;
            }

            var nearest = players.stream()
                    .min((a, b) -> Double.compare(
                            a.getPosition().distance(model.position()),
                            b.getPosition().distance(model.position())))
                    .orElse(null);
            if (nearest == null) return;

            double distance = nearest.getPosition().distance(model.position());
            if (distance < 9 && greetedPlayers.add(nearest.getUuid())) {
                nearest.sendMessage(Component.text("You notice Veyrith, a curious violet creature from the End.", NamedTextColor.LIGHT_PURPLE));
            }

            // Curious, non-combat movement: it approaches slowly, then floats away.
            if (distance > 2.4 && distance < 9) {
                model.setMotion(distance > 5.5 ? VeyrithModel.Motion.WALK : VeyrithModel.Motion.RUN);
                double dx = nearest.getPosition().x() - model.position().x();
                double dz = nearest.getPosition().z() - model.position().z();
                double length = Math.max(.001, Math.sqrt(dx * dx + dz * dz));
                double speed = distance > 5.5 ? .018 : .027;
                model.setPosition(new Pos(
                        model.position().x() + dx / length * speed,
                        VEYRITH_SPAWN.y(),
                        model.position().z() + dz / length * speed
                ));
            } else if (distance <= 2.4) {
                model.setMotion(ticks % 80 < 40 ? VeyrithModel.Motion.DODGE : VeyrithModel.Motion.FLY);
                if (ticks % 80 == 0) {
                    model.setPosition(VEYRITH_SPAWN);
                    greetedPlayers.remove(nearest.getUuid());
                }
            } else if (ticks % 900 < 100) {
                model.setMotion(VeyrithModel.Motion.FLY);
            } else if (ticks % 900 < 112) {
                model.setMotion(VeyrithModel.Motion.JUMP);
            } else {
                model.setMotion(VeyrithModel.Motion.IDLE);
            }
        }
    }
}
