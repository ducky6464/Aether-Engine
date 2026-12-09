# Aether Engine

A standalone experimental Fabric client mod for Minecraft 1.21.11.

## Current status

- Standalone Fabric Loom project targeting Minecraft 1.21.11 and Java 21.
- Player base-model capture, geometry staging, GPU upload, and custom draw pass.
- Captured player meshes are repacked into contiguous skin groups so one draw call can cover all compatible players sharing a skin, rather than issuing one draw per player.
- Custom player shaders use GLSL 1.40 for compatibility with OpenGL 3.1-class contexts; actual driver compilation still requires in-world verification.
- Optional adaptive entity visibility applies a stable distance budget after vanilla frustum culling. It preserves the local player and camera entity and never changes entity simulation.
- Opt-in replacement for eligible player base models, armed only after a successful custom validation frame.
- Captured poses include standing, baby-scaled, sneaking, swimming, gliding, sleeping, upside-down, and flying-rotation states.
- Hurt/shaking, invisible, spectator, outline, and extra-ear states remain vanilla.
- Armor, capes, held items, name tags, fire overlays, and other feature layers remain vanilla.
- Automated routing and vertex-packing tests run as part of the Gradle build.
- Replacement is experimental and has not yet been validated in a real Minecraft world.
- No performance improvement is claimed until measured in-world.
- The RetroGPU profiling branch adds an opt-in CPU frame profiler. It measures wall-clock time inside MinecraftClient.render(boolean); it does not measure GPU execution time and must not be interpreted as GPU frame time.

## Commands

- `/aether profile start` - record 300 rolling CPU-side frame-time samples.
- `/aether profile report` - report average, p95, p99, maximum CPU render-call time, current FPS, estimated render rate from average CPU render-call time, counts of samples exceeding 16.67/20/33.33/50 ms, and Java heap use.
- `/aether profile stop` - stop sampling.
- `/aether entities profile start|report|stop` - measure CPU time for entity render-state extraction separately from render-command enqueue; this does not measure GPU execution.
- `/aether chunks` - report the vanilla chunk builder's scheduled tasks, pending uploads, free buffers, completed chunks, and debug summary.
- `/aether chunks profile start|report|stop` - optionally measure CPU time spent draining the vanilla chunk-upload queue; this is not GPU completion time.
- `/aether chunks adaptive on|off` - optionally pace repeated chunk upload drains when a frame is already over budget. First upload is always allowed; terrain generation is unchanged.
- `/aether chunks adaptive stats` - show deferred upload counts and scheduler state.
- `/aether visibility on|off` - enable or disable adaptive distance culling for remote entities (OFF by default).
- `/aether visibility stats` - show current visibility level, ranges, and culling counters.
- `/aether stats`
- `/aether mirror on|off`
- `/aether replace on|off`

Replacement is OFF by default. See [AETHER_TESTING.md](AETHER_TESTING.md) before enabling it.

## Build

Use Java 21 and Gradle 9.4.0 or compatible:

```sh
gradle test
gradle build
```

The distributable jar is written to `build/libs/`.
