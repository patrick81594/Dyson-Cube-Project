# In-game checklist — Dyson Cube Project 26.1.2 port

Instance: Prism "FTB Evolution 2 - DCP-TEST" (copy of the pack, no worlds). Use a NEW creative world (cheats on).
After the session: Claude reads `logs/latest.log` (shader/pipeline errors, exceptions naming dysoncubeproject).

## 1. Startup
- [ ] Game reaches the title screen; no crash.
- [ ] Creative tab "Dyson Cube Project" shows 7 items with correct icons (beam, beam package, solar sail, solar sail package,
      EM Rail Ejector Controller, Ray Receiver Controller, multiblock structure) — no purple/black "missing model" cubes.
- [ ] JEI shows the 6 crafting recipes (e.g. EM Rail Ejector Controller: diamond, redstone, beams, copper block, smooth stone slabs).

## 2. Ray Receiver (simplest renderer)
- [ ] Hold the Ray Receiver Controller and look at the ground: the placement HOLOGRAM preview appears (hex lattice), with a
      different colour where it cannot be placed. It draws once (not doubled), and the normal block outline is still there.
- [ ] Place it: the multiblock model renders solid; the holo-hex effect is visible and animates.
- [ ] Right-click: GUI opens (power gen / progress text readable, white text not invisible), subscribe / unsubscribe buttons work.
- [ ] Daytime, clear weather: every ~17 s the "ray" sound plays near it.
- [ ] Break one of its multiblock parts: crack animation shows on the controller; the whole structure breaks and drops.

## 3. EM Rail Ejector
- [ ] Placement hologram as above; place it.
- [ ] Model renders and rotates (yaw/pitch) towards the sun over the day (`/time set` 1000 / 6000 / 11000).
- [ ] Insert solar sails / beams (or packages): charge-up, then the RAIL BEAM (additive, bright) and the ELECTRIC ARCS
      (now thin quads — compare thickness with the 1.21.1 look) appear; railgun sound plays when it fires.
- [ ] GUI: progress bar, energy bar, sails/beams counts; with FE power it ramps up faster (power optional).
- [ ] Breaking the controller drops the inserted items (this moved to a new hook in the port).
- [ ] Ejected sails raise the sphere progress → advancements "The Sun Has Been Notified" (5%) etc. (use
      `/dysoncubeproject add panels <sphereId> <n>` to jump).

## 4. Sky
- [ ] With progress > 0, look at the sun: the Dyson-sphere hex overlay sits ON the sun and moves with it across the sky.
- [ ] It fades with rain; not visible upside down / at the moon; no flicker. Try with and without shaders (Iris) if you use them.
- [ ] Animation jumps slightly once per 20 in-game minutes (accepted).

## 5. Multiplayer (optional, Docker server on localhost:25566)
- [ ] Join the test server, repeat 2–3 briefly; sphere progress syncs to the client GUI.

## 6. Save / load
- [ ] Leave and rejoin the world: sphere progress and machine contents are kept.
