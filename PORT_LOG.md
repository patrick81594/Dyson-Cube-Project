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
