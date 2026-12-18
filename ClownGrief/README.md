# ClownGrief

Fabric mod for Minecraft **1.21.11** (Java 21).

`/ClownGrief <x> <z> [radius]` (operators only) scatters 70 nether portals randomly around X/Z
(default radius 50) at 70 different Y levels (~210 blocks of height) and spawns 5 TNT minecarts from each (350 total).

## Build
Push to GitHub. Actions builds it; download the jar from the run's **Artifacts**.
Locally: `gradle build` (Java 21). Jar is in `build/libs/` (use the one without `-sources`).

Requires Fabric Loader and Fabric API. Only use where you have permission.
