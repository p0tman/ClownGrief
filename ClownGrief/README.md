# ClownGrief

Fabric mod for Minecraft **1.21.11**.

`/ClownGrief <x> <z> [radius]` (op required) scatters 70 nether portals randomly around X/Z (default radius 50) at 70 different Y levels (~210 blocks of height),
about 210 blocks tall starting at the given X/Z, and spawns 5 TNT minecarts out of each one (350 total).

## Build
Push to GitHub: Actions builds it, and the jar is under the run's **Artifacts**.
Locally: `gradle build` (Java 21), jar ends up in `build/libs/`.

Requires Fabric Loader + Fabric API. Only use on worlds/servers where you have permission.
