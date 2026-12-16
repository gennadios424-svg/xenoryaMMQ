# Xenorya Minestom

A standalone Minestom server project targeting **Minecraft Java 26.2**.

## Requirements

- Java 25+
- Gradle 9.1+ (the GitHub Actions workflow installs Gradle)

## Build

```bash
gradle clean build
```

Build outputs:
- `build/libs/Xenorya-Server-0.3.0.jar` — runnable Minestom server.
- `build/distributions/Xenorya-Resource-Pack-26.2.zip` — resource pack for vanilla Minecraft clients.

## Run

```bash
java -jar build/libs/Xenorya-Server-0.3.0.jar
```

Connect using a Minecraft Java 26.2 client to `localhost:25565`.

## End ship guards

The four guards now render as a single connected 3D item model named `xenorya:guard`, rather than a pile of separate item displays. The resource pack uses vanilla purple and purpur textures.

### Current limitations

- The connected model is static. Vanilla resource packs cannot add arbitrary skeletal animation to a custom humanoid entity.
- The server currently includes the pack in its build outputs, but it does not yet automatically offer it to joining players. That requires a public HTTPS URL for the ZIP and its SHA-1 hash.
- Movement and squad behaviour remain server-side.
