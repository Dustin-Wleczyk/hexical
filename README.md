# hexical for NeoForge 26.3

**Unofficial port for Minecraft 26.3, NeoForge 26.3.0.98 through 26.3.0.102 and Java 25.** All credit for the original project goes to its original owners, authors and credited contributors. [Original project](https://github.com/miyucomics/hexical) · [Pinned source and original notices](https://github.com/miyucomics/hexical/tree/c516ea92db4029874a0a76f09856fbc3f6c16bef)

Please do not open pull requests on this fork. Send proposed changes for the original project to its maintainers under their contribution rules. Report problems specific to the NeoForge 26.3 port in this fork’s issue tracker when enabled. See the original material below for its authors, artist, translation, and contributor credits and relative asset links. Recorded attribution: Miyu (2026)

## Build the port

From the root of a local checkout of the `neoforge-26.3` branch, use JDK 25 and the Gradle wrapper in `port/`. Guide conversion also uses Python 3. The first build needs network access for the wrapper, plugins and ordinary Gradle dependencies.

Set `HEXPORT_MAVEN` to a Maven directory containing the exact paths and SHA-256 values in the [build-input lock](port/dependency-lock.json). Use the pinned Hex Casting JAR and POM and any additional files listed for this project. The historical HexPort-produced artifacts are currently available through the local build-input kit. A fresh checkout needs access to those exact files before it can build.

```sh
cd port
./gradlew "-PhexLocalMaven=${HEXPORT_MAVEN:?Set HEXPORT_MAVEN to the extracted maven directory}" :jar
```

In Windows PowerShell, run `cd port` followed by `.\gradlew.bat "-PhexLocalMaven=$env:HEXPORT_MAVEN" :jar`. The gameplay JAR appears in `port/build/libs/` relative to the repository root. Copy that JAR and its required mods into a fresh NeoForge 26.3.0.98 through 26.3.0.102 profile’s `mods/` directory.

### Required runtime dependencies

- Hex Casting `[1.0.0]`
- Kotlin for Forge `[6.4.0,)`
- MoreIotas `[0.1.2+26.3.1,)`
- Hexpose `[3.0.0+26.3.1,)`

### Optional runtime integrations

Player Animation Library 1.2.9 (client poses), Hexal, Modonomicon, EMI recipe display

### Pinned local build and verification inputs

- `at.petrak.hexcasting:hexcasting:1.0.0+26.3.r34.e4eb6b46ee9b` (pinned-base)
- `com.klikli_dev:modonomicon-26.3-neoforge:2.23.1` (hexical-runtime)
- `file:PlayerAnimationLibMerged-1.2.9+mc.26.3.jar` (compile-only-provider). [Exact publisher release](https://modrinth.com/mod/player-animation-library/version/lQIjpkZc)
- `file:emi-port-forward-2.0.2+26.3+neoforge.jar` (compile-only-provider). [Exact publisher release](https://modrinth.com/mod/pf-emi/version/88eQm3EQ)
- `maven.modrinth:geckolib:5.5.7` (hexical-runtime)
- `org.hexcasting.addons.fixture:hexal:0.3.1+26.3.1.r34.568681200796` (hexical-runtime)
- `org.hexcasting.addons.fixture:hexpose:3.0.0+26.3.1.r34.d4057e0e9dd7` (hexical-runtime)
- `org.hexcasting.addons.fixture:moreiotas:0.1.2+26.3.1.r34.b22010d34be5` (hexical-runtime)

## Notices

The original notice and upstream authoring files are retained at their original paths. The port build also carries the applicable project notice. The pinned upstream source remains at the repository root. The NeoForge 26.3 implementation, build, and guide inputs live in `port/`. [Port provenance](port/PORT-SOURCE.json)


## Original upstream documentation

# Hexical
At time of writing, I believe Hexical is most feature-rich, extensive, and fleshed-out Hexcasting addon in existence. It started as wanting to fill in various gaps I saw in Hexcasting. What are things that a Hexcaster should be able to do, that any mage should be able to do? Simple things like conjuring floating text and patterns, compiling a grimoire to cast faster, and cast Hexes by waving their arms like evokers.

Over time, Hexical grew. I added Conjure Flower for a person I love. I added Greater Blink because I was taking linear algebra and wanted to make people use matrix operations to teleport, but made up for it in versatility, reliability, and cheapness. When I got obsessed with D&D spells, I added Magic Missile, Prestidigitation, and Wristpocket.

Hexical is my passion project. It is my own additions and spins to a mod I greatly enjoyed for a game that I dearly adore. It also has a very flexible and fluid identity, but a distinct identity nonetheless. I have removed features like mage blocks that have been in since the beginning since they grew unwieldy to program and manage, and they could not be done justice in Hexical, nor did I feel that Hexical improved from their being there. Amber Seal was a spell that let you magically seal a block entity, break it, and move it elsewhere before placing but that felt so non-modular, like it was a thing to do rather than a function to do more things so I removed it before it ever had a public version.

I wanted to make an addon that filled in the holes of the Hexcasting experience for me, while still being something I enjoy working on, and something with a coherent substance. Hexical is the mod that adds extra spells while also adding a handful of magical items and trinkets and quirky plushies to collect. Based on its popularity, it seems it has filled that gap for other people too. Enjoy :]

## Build inputs from public sources

To prepare the locked dependencies from public sources, use the [Hex Casting bootstrap](https://github.com/Dustin-Wleczyk/HexMod/blob/neoforge-26.3/port/README.md#build-from-source) with this port and its producer checkouts. Pass its Maven directory to the documented wrapper command.
