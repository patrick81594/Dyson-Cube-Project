# Port log: Dyson Cube Project 1.21.1 → 26.1.2 (FTB Evolution 2)

One entry per step: what, why, command, result, lesson. Used for the step-by-step walkthrough after the port.
Build helper (WSL): `~/dev/DysonCubeProject_UpVersion/gradle.sh <logname> <gradle args>` — Docker, Gradle cache volume
`dcp-gradle-cache`, log in `~/dev/DysonCubeProject_UpVersion/out/<logname>.log`. Env `IMAGE` (default `ae-port-dev:test`, JDK 25)
and `TREE` (default `wt-26.1.2`). Source of the helper: `C:\Users\Patrick\dev\DysonCubeProject_UpVersion\tools\gradle.sh` (+ `sync.sh`).

## Step 0 — Setup (2026-11-25)
- Forked IOI/Dyson-Cube-Project → patrick81594/Dyson-Cube-Project; cloned into WSL; `upstream` remote push-disabled;
  worktree `wt-26.1.2` on branch `26.1.2-neoforge` from `master` (13c01e0).
- Pack versions read from the Prism instance (`mmc-pack.json` + `mods/`): MC 26.1.2, NeoForge 26.1.2.126,
  Titanium 26.1.2-4.0.17, JEI 29.53.0.115, EnderIO 9.0.7-alpha. Titanium + JEI artifacts exist on maven.blamejared.com.
- Reference sources: `refs/titanium` (branches 1.21 and 26.1.2), MC 26.1.2 decompiled sources from the AE port
  (`~/dev/ae-port/mc-src/26.1.2`).
- Lesson: from PowerShell, `wsl -- bash -c '... $VAR ...'` loses `$VAR`; from Git Bash, `$VAR` is expanded on Windows first.
  Always write a script file and run `wsl -d Ubuntu -- bash /mnt/c/.../script.sh`.
- Lesson: Gradle 8.8 (upstream wrapper) cannot run on JDK 25 → the baseline builds in `eclipse-temurin:21-jdk`.

## Step 0b — Baseline build (upstream master, untouched)
- Command (WSL): `TREE=Dyson-Cube-Project IMAGE=eclipse-temurin:21-jdk ~/dev/DysonCubeProject_UpVersion/gradle.sh baseline-1211 build`
- Result: BUILD SUCCESSFUL, jar `dysoncubeproject-1.0.5.jar`, 171 entries. This is the reference to compare against.
- Lesson: the clone's `gradlew` had no exec bit inside the container → the helper runs `sh ./gradlew`.

## Step 1 — Build tooling only (commit 14405e1)
- What: Gradle wrapper 8.8 → 9.2.1 (copied from the AE port), MDG 2.0.107 → 2.0.148, foojay resolver 0.8.0 → 1.0.0. MC still 1.21.1, toolchain Java 21.
- Why: change one variable at a time. Gradle 9.2.1 runs on JDK 25 (the dev image) and foojay downloads JDK 21 for compiling.
- Result: BUILD SUCCESSFUL; jar entry list identical to the baseline.

## Step 2 — Coordinated version bump (script `tools/step2-mcbump.sh`)
- gradle.properties: MC 26.1.2 (range `[26.1.2]`), NeoForge 26.1.2.126, loader `[1,)`, JEI 29.53.0.115, new `titanium_version`
  26.1.2-4.0.17 and `titanium_version_range` `[4.0.17,)`; parchment properties removed.
- build.gradle: Java 25 toolchain; parchment block removed (MC 26 ships with official, unobfuscated names); JEI artifact names from
  `${minecraft_version}`; Titanium from the property; 1.21.1 EnderIO dev-runtime jar commented out; `-Xmaxerrs 10000`.
- neoforge.mods.toml: added a REQUIRED Titanium dependency (upstream never declared it → a missing Titanium crashed with class errors
  instead of a clear "missing dependency" screen).
- Lesson: a mod's declared version can differ from its file name — Titanium's jar is `titanium-26.1.2-4.0.17.jar` but its mods.toml
  uses `${file.jarVersion}` = manifest `Implementation-Version` = `4.0.17`, so the range must be `[4.0.17,)`.
- Result: dependencies resolve (`dependencies --configuration compileClasspath`), but `createMinecraftArtifacts` failed:
  "Access transformers failed validation: missing-target" for ModelBakery$ModelBakerImpl ctor, ModelBakery#getModel,
  RenderStateShard$LineStateShard. Lesson: ATs are validated against the new MC before any Java compiles — stale ATs are the
  first wall. Fix: commented those 4 lines out (marked `# 26.1.2 ...`); the code using them is rewritten in the render port.
- Then `compileJava`: 504 error lines. Biggest groups: ShaderInstance/RenderType/RenderStateShard (rendering rewrite),
  ResourceLocation→Identifier, GuiGraphics, BakedModel, ExistingFileHelper/model generators (datagen), ItemInteractionResult,
  Titanium API changes (IScreenAddonProvider generics, Message#handleServerMessage), NBT Optional getters.
- Commit 82deefc. Sources for lookups extracted to `refs/neoforge-src` (MC patched, from build/moddev/artifacts) and
  `refs/neoforge-api` (neoforge-26.1.2.126-sources.jar from the Gradle cache). Lesson: in 26.x MDG's sources jar only contains
  Minecraft; NeoForge's own classes are a separate artifact.

## Step 3 — Compile fixes, split by area (parallel worktrees)
- `wt-common` (branch port/common): common/server code + Titanium GUI addons.
- `wt-datagen` (branch port/datagen): data generators.
- Rendering (client/DCP*, render/, tile/, ClientSetup): planned first (out/plan-rendering.md), ported after the merge.
- Result: both branches merged cleanly (f2c2d63); remaining errors only in the 8 rendering files.
- API replacements, common (d4830b1):
  - ResourceLocation → Identifier; ResourceKey#location() → identifier(). Item.Properties needs the registry id
    (Titanium DeferredRegistryHelper.applyItemRegistrationId).
  - Titanium Message: handleMessage → handleServerMessage (abstract) + handleClientMessage. INBTSerializable now Titanium's
    (com.hrznstudio.titanium.nbthandler). IScreenAddonProvider#getScreenAddons → List<IFactory<?>>.
  - NBT getters return Optional → getIntOr/getStringOr/getCompoundOrEmpty, getAllKeys → keySet.
  - SavedData: computeIfAbsent(Factory,id) → computeIfAbsent(SavedDataType) with a Codec (CompoundTag.CODEC.xmap bridge).
    Save file now data/dysoncubeproject/dyson_sphere_progress.dat — no migration needed (no 1.21.1 worlds exist in this pack).
  - ItemInteractionResult → InteractionResult. Block#onRemove → affectNeighborsAfterRemoval + BlockEntity#preRemoveSideEffects
    (BE is already gone when the block's removal hook runs → item drops moved into preRemoveSideEffects).
  - Capabilities.ItemHandler/EnergyStorage → Capabilities.Item/Energy (new transfer API: EnergyHandler.insert inside a
    Transaction; commit only if something was accepted).
  - Level time: getTimeOfDay*360 → environmentAttributes().getValue(EnvironmentAttributes.SUN_ANGLE, pos);
    isDay/isNight → isBrightOutside/isDarkOutside.
  - Commands: hasPermission(4) → Commands.hasPermission(Commands.LEVEL_OWNERS); GameProfile#getId → id() (record).
  - GUI: GuiGraphics → GuiGraphicsExtractor, drawString → text(); colours need alpha (0xFFFFFF → 0xFFFFFFFF, else invisible).
- API replacements, datagen (c7f265d):
  - GatherDataEvent split into .Client (models, lang) / .Server (recipes, loot, tags, advancements); ExistingFileHelper gone.
  - BlockStateProvider → vanilla ModelProvider (+ new items/*.json item model definitions, required in MC 26).
  - NeoForge AdvancementProvider → vanilla AdvancementProvider + AdvancementSubProvider; package critereon → criterion.
  - RecipeProvider → RecipeProvider.Runner returning an inner RecipeProvider with buildRecipes().
- Lesson: split parallel agents by FILE ownership; the one shared file (DysonCubeProject.java) was edited in disjoint
  methods, so git auto-merged it.

## Step 4 — Rendering (plan: out/plan-rendering.md)
- Decisions (Patrick, 2026-11-25): drop the dead `dyson_sun` shader; rail electric arcs become thin camera-facing quads
  (fixes a 2-vertices-into-QUADS misalignment that would corrupt the shared BE batch); accept Globals.GameTime wrap every 20 min.

## Test bed — dedicated server 1.10.1 (Docker)
- The real instance is pack 1.10.1 (Prism instance.cfg `ManagedPackVersionName`); the AE port's server copy was 1.9.0 (Titanium 4.0.16)
  → installed a fresh one: FTB API `api.feed-the-beast.com/v1/modpacks/public/modpack/135` → version 1.10.1 = id 100624;
  `serverinstall -pack 135 -version 100624 -dir ... -auto -force -no-java -accept-eula` (tools/install-server.sh).
- Control: `tools/server.sh start [jar] | stop | status` (container dcp-server, ae-port-dev:test JDK 25, host port 25566).
- Baseline without our mod: Done after 55 s, 47 ERROR lines, all from other mods (out/server-baseline-errors.txt).
- Rendering port done by the Opus agent in 8 commits (91d3de8 … 8a1dd27), see its replacements:
  - ShaderInstance/RegisterShadersEvent/shader json → RenderPipeline (RenderPipelines snippets) via RegisterRenderPipelinesEvent.
  - RenderType.create(CompositeState) → RenderType.create(name, RenderSetup.builder(pipeline)...).
  - Loose GLSL uniforms → `#version 330` + `#moj_import` uniform blocks; time = Globals.GameTime*1200; per-instance params in UV0.
  - BlockEntityRenderer.render → createRenderState / extractRenderState / submit(SubmitNodeCollector).
  - BakedModel baking via ModelBakerImpl → ModelEvent.RegisterStandalone + ModelManager.getStandaloneModel.
  - RenderHighlightEvent → ExtractBlockOutlineRenderStateEvent custom renderer; RenderLevelStageEvent AFTER_SKY → .AfterSky.
  - Fixed old bugs: unpopped pose stack (hologram), wrong endBatch (sky), mid-render endBatch (rail ejector).

## Step 5 — Data generation (commit 20f0b9d)
- `data` run → `clientData` + `serverData`. Problem 1: each run deleted the other's output ("removed stale: 26" in the HashCache
  log line) → separate folders src/generated/client + src/generated/server.
- Problem 2: serverData crashed "Missing tag c:gems/diamond": Titanium 4.0.17 TitaniumShapedRecipeBuilder#define(TagKey) looks tags
  up in BuiltInRegistries.ITEM (no tags bound in datagen). Fix: small local builder on vanilla `shaped(...)`/`has(tag)` that uses
  the provider's registry lookup. Generated JSON content unchanged, only MC 26 format (e.g. `"#c:gems/diamond"` ingredient strings,
  `neoforge:registered` condition).

## Step 6 — Dedicated server (commit below)
- First start crashed: NoClassDefFoundError net/minecraft/client/resources/sounds/SoundInstance while Titanium reflected over
  EMRailEjectorBlockEntity. Cause: NeoForge 26 no longer strips `@OnlyIn(Dist.CLIENT)` members (log warns "OnlyIn ... runtime
  member-stripping behaviour ... no longer present"). The JVM verifier checks `clientTick`'s `new SimpleSoundInstance` →
  `play(SoundInstance)` call and loads both client classes when the class links.
- Fix: new `client/DCPClientHooks` (sound + destroy-progress forwarding); block entities call it behind `level.isClientSide()`;
  all `@OnlyIn` removed. Lesson: client code in a common class must live in a separate class that is only called on the client.
- Result: server Done in 50 s; ERROR lines 47 = baseline, identical messages; 34580 recipes / 1867 advancements loaded.

## Step 7 — In-game test 1: rail ejector GUI shows "no progress" (found by Patrick)
- Symptom: sky showed the sphere at 50% (set via command), but the EM Rail Ejector GUI showed 0% progress.
- Cause (Titanium 4.0.17 bug, still present in Titanium's 26.1.2 branch head): BasicTile#getUpdatePacket writes the @Save fields
  at the TOP LEVEL of the tag, while BasicTile#loadAdditional only reads them from the "TitaniumData" sub-tag, and Titanium dropped
  its onDataPacket override, so NeoForge's default (loadWithComponents → loadAdditional) applies the packet. Effect: every
  markForUpdate() block update is ignored on the client; only chunk loading (getUpdateTag, fixed in Titanium 7dcc27dc) works.
  The client BE kept dysonSphereId = "" → GUI read an empty sphere.
- Fix: our 3 block entities override getUpdatePacket() with `ClientboundBlockEntityDataPacket.create(this)` (uses getUpdateTag,
  which includes "TitaniumData"); setDysonSphereId now calls markForUpdate() on the server.
- Lesson: a library ported by its own authors can still have port bugs; check the save/load/sync round trip, not just compile.
  Diagnostic: if leaving and rejoining the world "fixes" a GUI, the chunk-load path works and the live update path does not.
- Side note: `/dysoncubeproject set|add` with a mistyped id creates an empty, unused sphere entry (computeIfAbsent) — harmless.

## Step 8 — In-game test 2: sync fixes confirmed; rail ejector never consumed sails (found by Patrick)
- Confirmed in game: receiver + ejector GUIs show sphere progress; ejector follows the sun (yaw/pitch reach the client through the
  fixed update packets); multiblock parts get their hit box.
- New bug: sphere progress rose but the sails in the ejector were never used up. Cause: Titanium 26's InventoryComponent extends
  NeoForge's ItemStacksResourceHandler (transfer API); getStackInSlot() returns `resource.toStack(amount)` — a NEW stack every
  call. `getStackInSlot(0).shrink(1)` (fine in 1.21.1, where it returned the live stack) only shrank a copy.
- Fix: `input.extractItem(0, 1, false)` (transaction-based; fires onContentsChanged → markComponentDirty → client sync).
- Lesson: when a library moves to the transfer API, every "mutate the stack you got from a slot" call silently becomes a no-op.
  grep for `getStackInSlot(...).shrink/grow/setCount` after such a port.
- Confirmed in game (test 3): sails are consumed.

## Step 9 — Crack animation (commit 273ee11) — confirmed in game
- Symptom: mining a multiblock showed no crack. Cause: in 1.21.1 LevelRenderer wrapped the BE buffer source in a crumbling decal
  consumer, so everything a BER drew got the crack for free (the controllers' own block models are empty). In 26.1.2 the crack is
  passed to the BER as `state.breakProgress` (CrumblingOverlay) and `submitBlockModel` has no crumbling parameter.
- Fix: after submitBlockModel, if breakProgress != null, submit the same quads via submitCustomGeometry with
  `ModelBakery.DESTROY_TYPES.get(progress)` and a `SheetedDecalTextureGenerator(buffer, crumbling.cameraPose(), 1.0F)` — the
  vanilla path from BlockFeatureRenderer#renderBreakingBlockModelSubmits.

## Step 10 — Iris shader packs (commits c05b0c3, 85b6fef; plan out/plan-iris.md)
- Cause: Iris 1.11.4 only manages a RenderPipeline if a mod calls IrisApi.assignPipeline(pipeline, IrisProgram); NeoForge's
  RegisterRenderPipelinesEvent is invisible to Iris → our overlay and BE effects vanished under a pack.
- Decisions (Patrick): phase 1 only (flat overlay, no baked hex texture yet); Iris via reflection (no compile dependency).
- Fix: DCPIrisCompat (reflection, guarded by ModList.isLoaded("iris"), once, never crashes): sky overlay → SKY_TEXTURED (Iris variant
  with Sampler0 + white texture + pack sunPathRotation), hologram/holo_hex/rail_beam/rail_electric → TEXTURED.
- Log proof: "Found okay program match for dysoncubeproject:pipeline/...: SKY_TEXTURED_COLOR / TEXTURED_COLOR" + "Iris compat applied".
  Harmless WARN "does not use sampler Sampler0" (the sampler is only for the pack's program).
- Under a pack the pack's program replaces our GLSL → flat tinted quads, no hex animation (phase 2 = baked mask textures).

## Step 11 — Tuning from in-game tests (commits 5f6eac8, 7829670, 4097e52)
- Arcs looked too thin → ARC_HALF_WIDTH 0.012 → 0.024 (confirmed good).
- Sky overlay under shaders was mostly transparent (only the flat 0.7-alpha vertex colour survives the pack's program) →
  alpha 1.0 on the Iris path only (confirmed good).
- Receiver hex panel under shaders: alpha 0.85 became an almost opaque, flickering panel → shader path only: alpha 0.35 (sides 0.15),
  lifted 0.005 off the dish. Flicker gone; it now looks like a matte grey-cyan panel (the pack lights it as normal geometry).
  Patrick: keep as is.
- Accepted known issue: with a shader pack the overlay does not sit exactly on the pack's sun (sunPathRotation placement in the
  rotation chain could not be verified from Iris bytecode).
- Lesson: under Iris, a mod's custom GLSL is replaced by the pack's program — tune vertex colour/alpha for that path separately,
  and judge it with screenshots taken in bursts (F2 several times) to spot frame-to-frame flicker.

## Step 12 — Save/load and multiplayer tests; subscribe buttons never worked (commit 4280344)
- Save/load confirmed in game. Multiplayer on the Docker server: Patrick's other tests passed.
- First join was rejected ("Incompatible client! Please use NeoForge 26.1.2.126"). The client log's channel list showed the real
  cause: two client-side extra mods (Applied Enhancements, Applied Crafting Extras) were missing on the server. Lesson: read the
  ModMismatchDisconnectedScreen "Channel [...] failed to connect" lines, not the headline.
- Subscribe/unsubscribe had no visible effect with one player, so it was checked in the saved data: after Subscribe + /save-all,
  `subscribedPlayers` in dyson_sphere_progress.dat was still empty.
- Cause: Titanium 26.1.2's BasicScreenAddon#isMouseOver takes screen coordinates and subtracts leftPos/topPos itself (1.21's
  compared GUI-relative values). Our buttons still subtracted the GUI origin first, so the hit test never matched. Tooltips
  worked because Titanium calls isMouseOver with screen coordinates.
- Fix: call isMouseOver(mouseX, mouseY) in both button addons. Build green. Confirmed on the multiplayer server through saved data: Subscribe adds the entry, Unsubscribe removes it.
- Lesson: a method that keeps its signature can still change its contract, and the compiler will not tell you. Test every button,
  and when an action has no visible effect, check the server-side state it should change.
- Upstream behaviour left alone: publishAdvancements only loops over `subscribedPlayers`, so a player on the default (personal)
  sphere gets no sphere-progress advancements until they press Subscribe once, although the sphere used is the same.
- Sphere-progress advancements confirmed in game (awarded after the first successful Subscribe).
