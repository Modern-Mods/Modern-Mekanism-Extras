# PORTING - Modern Mekanism Extras 26.1.2 -> 26.2

Origen: `Modern-Mekanism-Extras` (rama Neo/26.1.2, sin modificar). Trabajo en esta carpeta, rama `Neo/26.2` (sin commits ni push).
`mod_version` 2.0.0 (version de los addons portados a 26.2 y 1.21.1).

## Cambios hechos
- Migrado a la estructura del template ModDevGradle: `gradlew`, `gradlew.bat`, `settings.gradle` del template tal cual;
  `build.gradle` con la estructura del template (moddev 2.0.150, runs `client/server/gameTestServer/clientData/serverData`,
  `replaceProperties`, manifest, publishing). Se anaden solo dependencias: lombok (`compileOnly`/`annotationProcessor`),
  annotations de JetBrains, Modern Mekanism (+generators), More Machines, JEI. Se conservan las exclusiones de Java sin
  dependencia 26.x (EMI y la fabrica de aleacion de Evolved Mekanism) y la exclusion de loot tables de bloques inexistentes.
- `gradle.properties` al estilo del template: `mcversion`, `neoversion`, `mod_name` (archivo) / `mod_named` (nombre a mostrar;
  `neoforge.mods.toml` usa `${mod_named}`). Minecraft 26.2 (`[26.2,26.3)`), NeoForge 26.2.0.95, JEI 30.48.0.244,
  Modern Mekanism `26.2-10.8.7` (`mekanism_version=10.8.7`).
- `pack.mcmeta`: `min_format [88,0]` / `max_format [107,0]` (formatos de 26.2).
- Workflow de GitHub: rama `Neo/26.2`, tags `26.2-<version>`, `MC="26.2"`.
- Render: `MultiBufferSource` -> shim `mekanism.client.render.lib.MultiBufferSource` de Modern Mekanism 26.2 (11 clases).
  Cambios de API de 26.2 en 4 clases, igual que en Modern Mekanism: `Sheets.cutoutBlockSheet()` ->
  `RenderTypes.entityCutoutCull(TextureAtlas.LOCATION_BLOCKS)`, `levelRenderer.getTicks()` ->
  `gameRenderer.gameRenderState().levelRenderState.gameTime`, `LevelRenderer.getLightCoords` -> `LightCoordsUtil.getLightCoords`,
  `BlockPos.getCenter()` -> `Vec3.atCenterOf`, `EntityType.ITEM` -> `EntityTypes.ITEM`.

## Dependencias
- Modern Mekanism / Generators: coordenada parametrizada, por defecto JitPack `26.2-10.8.7` (tag aun NO publicado).
- More Machines: `com.jerry:mekmm:26.2-2.0.0-NeoForge` desde mavenLocal, publicado con `publishToMavenLocal` desde
  `Modern-Mekanism-More-Machines-26.2` (group com.jerry, artifact mekmm).
- Sin version 26.2: Evolved Mekanism (fabrica de aleacion, sigue excluida) y EMI.

## Estado de compilacion
- `compileJava` OK contra la copia local de Modern Mekanism 26.2 (snapshot en curso del otro port, ver docs de More Machines) y
  More Machines 26.2 publicado en un repo Maven local (`-Dmaven.repo.local=<repo>`).
- `runClient` NO se ha lanzado: habia un `runClient` de otro agente en marcha (regla: no abrir otro cliente).

## Pendiente
- Repetir `compileJava` y probar `runClient` cuando Modern Mekanism 26.2 y More Machines 26.2 esten publicados.

## Actualizacion: coordenada de Modern Mekanism 26.2 (sustituye a lo anterior sobre JitPack/stand-ins)
- Modern Mekanism 26.2 ya esta publicado en mavenLocal: `velrondevs.mekanismmodern:Mekanism:10.8.7-neoforge-26.2`
  (`modern_mekanism_group/_artifact/_version` en `gradle.properties`). `build.gradle`: `compileOnly` main + `generators`,
  `runtimeOnly` `all`; More Machines como `implementation` de `com.jerry:mekmm:26.2-2.0.0-NeoForge` (mavenLocal).
  **Al etiquetar Modern Mekanism 26.2 en JitPack hay que volver a la coordenada JitPack `com.github.Modern-Mods:Modern-Mekanism:26.2-10.8.7`.**
- `neoforge.mods.toml`: `logoFile` (obsoleto) -> `bannerFile` (logo 960x600). Hay muchos `.png.mcmeta` (animaciones) pero ninguno con `"frames": []`.
- `./gradlew compileJava` normal OK (con `--rerun-tasks`, sin stand-ins). `runClient` NO ejecutado.
- Que verificar en el `runClient` final: carga con Modern Mekanism 26.2 + More Machines 26.2 sin excepciones; cubos de energia y tanques
  de fluido extra (bloque e item, con barra de energia/fluido en JEI y creativo), bins extra (texto/item mostrado), transmisores
  cosmic/infinite (cable, tuberia, tubo, conductor, transporte logistico y sus items), reactor Naquadah, fabricas extra y tier installers,
  texturas animadas, tanques de quimicos extra, que no falten items en el creativo.
