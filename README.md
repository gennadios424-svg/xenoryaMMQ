# Xenorya Minestom

A standalone Minestom server project targeting **Minecraft 26.2**.

## Requirements

- Java 25+
- Gradle 9.1+ (the GitHub Actions workflow installs it for CI)

## Build

```bash
gradle clean build
```

The runnable shaded server JAR is written to `build/libs/xenorya-minestom-0.1.0.jar`.

## Run

```bash
java -jar build/libs/xenorya-minestom-0.1.0.jar
```

Connect with a Minecraft 26.2 client to `localhost:25565`.

## The Unknown — prototype

The first prototype creates a flat test world and spawns an iron-golem placeholder named **THE UNKNOWN**. It has a proximity warning, a scream cue in chat, an anger transition, and a non-damaging floating pursuit that resets when it reaches the player.

### Current limitations

- The golem is a placeholder, not the final custom purple model.
- Dialogue is currently chat text; recorded voice audio and a client resource pack are not included yet.
- This is an early prototype, not a finished production server.
- No projectile or damage attacks are included.

The next visual pass should replace the placeholder with a custom model/resource pack and add proper purple particle and animation effects.
