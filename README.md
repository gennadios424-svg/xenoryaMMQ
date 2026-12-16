# Xenorya Minestom

A standalone Minestom server prototype targeting **Minecraft Java 26.2**.

## Requirements

- Java 25+
- Gradle 9.1+ (the GitHub Actions workflow installs Gradle)

## Build

```bash
gradle clean build
```

Build outputs:

- `build/libs/Xenorya-Server-0.3.0.jar` — runnable Minestom server.
- `build/distributions/Xenorya-Resource-Pack-26.2.zip` — client resource pack.

The latest CI build is published under the repository's **Actions → Build Xenorya → Artifacts**.

## Run

```bash
java -jar build/libs/Xenorya-Server-0.3.0.jar
```

Connect with a Minecraft Java 26.2 client to `localhost:25565`.

## Veyrith guards

- Four small purple guards patrol the End-stone/Purpur test platform.
- When a player approaches, the guards notice them, turn toward them, and rapidly reform into a shoulder-to-shoulder line.
- They hold their line and return to patrol after the player leaves the area.
- The prototype is non-damaging: there is no combat or weapon-attack behaviour.

## Model and client pack

The guards are rendered as one resource-pack item model, rather than many disconnected display entities. The model uses vanilla block textures and includes connected body geometry, armor details, and a forearm guard plate.

**Known limitation:** the model is currently static. The server moves and turns the whole model, but it does not yet have independently animated legs, arms, or facial expressions. A standard resource pack alone cannot provide arbitrary skeletal animation for this custom entity.

The resource-pack ZIP is built alongside the server JAR. For Minecraft's built-in server resource-pack prompt, the ZIP must first be hosted at a stable public HTTPS URL and its SHA-1 hash supplied to the server's resource-pack configuration. That hosting step is not configured in this repository yet, so the server does not claim to auto-install the pack.

## Project status

This is a working prototype and build artifact, not a finished game. The next visual milestone is replacing the static item-model display with a client-supported animated model solution, then testing the result in an actual Minecraft client.
