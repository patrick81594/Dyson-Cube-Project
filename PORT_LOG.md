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
