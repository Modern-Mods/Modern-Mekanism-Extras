# Port a 1.21.1 (NeoForge 21.1.250) - Modern Mekanism: Extras

Origen: `Modern-Mekanism-Extras` (26.1.2). Esta carpeta no modifica el origen.

## Que se hizo
- Base de codigo: la rama upstream 1.21.1 de lostmyself8 (los cambios de Modern en 26.1.2 son de metadatos/marca), con `src/main/templates` movido a `src/main/resources/META-INF` y el `neoforge.mods.toml` de Modern (displayName `${mod_named}`, dependencia opcional de `mekmm` con `[${mekmm_version},)`).
- Migrado a ModDevGradle con los templates de `.claude/templates/gradle`; despues solo dependencias y variables. `mod_version` 2.0.0 (version de los addons portados a 26.2 y 1.21.1). Minecraft 1.21.1, NeoForge 21.1.250, Parchment 1.21.1.
- Dependencias: Modern Mekanism 1.21.1 (`velrondevs.mekanismmodern:Mekanism:10.8.7-neoforge-1.21.1`, mavenLocal; cambiar a JitPack cuando haya tag), More Machines 1.21.1 (`com.jerry:Modern-Mekanism-More-Machines-1.21.1:1.21.1-2.0.0-NeoForge`, mavenLocal, `transitive = false`; cambiar a JitPack `com.github.Modern-Mods:Modern-Mekanism-More-Machines:2.0.0-neoforge-1.21.1` cuando exista), AE2 19.2.17, GuideMe, JEI, EMI, CRT, CC:Tweaked por Maven oficial; Jade, Cucumber, Mystical Agriculture, Evolved Mekanism (+ Iglee Library runtime), Mekanism Covers por CurseMaven. Nada de Modrinth.
- Cambio de API por Mekanism 10.7.20: `setCanTankEject` -> `setCanChemicalTankEject((dataType, tank) -> ...)` / `setCanFluidTankEject` (ExtraLiquifyingFactory) en `com/jerry/mekextras/common/integration/mekaf/tile/factory/*`.
- En 1.21.1 se conservan EMI y el AlloyingFactory (en 26.1.2 se excluyeron por no existir esos mods).
- CI: workflow en rama `Neo/1.21.1`, Java 21, tag `1.21.1-<version>`.

## Comprobaciones
- `./gradlew compileJava`: BUILD SUCCESSFUL.
- `./gradlew runClient`: arranca con Extras 2.0.0 y MoreMachine 2.0.0 cargados, sin errores fatales ni de mixin.

## Pendiente
- Probar en un mundo las factories extra y las integraciones (AE2, Evolved Mekanism, etc.).
- Cambiar las dependencias de mavenLocal a JitPack cuando se etiqueten Modern Mekanism y More Machines para 1.21.1.

## Bloqueos
- Ninguno.
