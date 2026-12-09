# Aether Engine testing

## Current scope

Aether is a standalone Fabric client mod for Minecraft 1.21.11 / Java 21.

The replacement path captures the posed player base model at the same point vanilla submits it. This allows the custom base-model path to handle ordinary standing, baby-scaled, sneaking, swimming, gliding, sleeping, upside-down, and flying-rotation poses. Hurt/shaking, invisible, spectator, outline, and extra-ear states stay on vanilla. Armor, capes, held items, name tags, fire overlays, and other feature layers remain vanilla.

## Adaptive chunk upload pacing checks

- Chunk pacing is OFF by default. Run `/aether chunks adaptive on` to enable it.
- The scheduler always allows the first chunk upload drain each frame. When FPS is below 50 and the current frame has already used its upload budget, it may defer up to two extra drains in a row; the next extra drain is allowed to prevent starvation.
- Terrain mesh generation and world simulation are not changed. The trade-off is that some chunk uploads can appear later, so watch for terrain pop-in while moving quickly.
- Use `/aether chunks adaptive stats` to inspect deferred counts. Run `/aether chunks adaptive off` to restore vanilla upload pacing.
- Compare the same travel route and camera direction with the feature off and on. Keep it off if chunk appearance becomes noticeably delayed or the profiler does not show a benefit.

## Adaptive visibility checks

- Visibility is OFF by default. Vanilla frustum culling and normal entity visibility remain unchanged until `/aether visibility on` is used.
- With it enabled, vanilla frustum culling runs first. Aether then applies a distance limit to remote entities, using a slower-changing pressure level based on current FPS and the previous frame's visible candidate count.
- The local player and active camera entity are always preserved. Remote players receive a longer range than non-player entities. Entity simulation, server state, collision, and AI are not modified.
- Use `/aether visibility stats` to inspect the active level, ranges, and candidate/cull counts. Use `/aether visibility off` to immediately restore vanilla entity distance visibility.
- Test in an empty area, a normal world, and a crowded multiplayer scene. Check name tags, outlines, special entities, and entities entering/leaving the distance boundary. The feature is an opt-in visual trade-off, not a claim of measured FPS improvement.

## Automated checks

Run:

```sh
gradle test
gradle build
```

The tests cover player-state routing, compact CPU-to-GPU vertex packing, allocation-free geometry reordering, one contiguous draw range per compatible skin group, and adaptive visibility thresholds/hysteresis.

## In-game checks

1. Install the built Aether Engine jar with Fabric Loader 0.18.2+ and Fabric API for 1.21.11.
2. Launch a test world and verify startup completes without a Mixin error.
3. Run `/aether stats` and verify player capture counts update.
4. Run `/aether visibility on` separately if you want to test the optional distance budget; use `/aether visibility stats` and `/aether visibility off` to restore vanilla behavior.
5. Run `/aether mirror on` first. Confirm the extra player model is visually aligned, textured, lit, and depth-tested. Run `/aether mirror off` afterward.
6. Run `/aether replace on`. Aether first keeps vanilla rendering while it validates a complete custom draw frame. Once armed, eligible player base models are submitted by Aether instead of vanilla.
7. Run `/aether stats` and inspect `replaceReady`, `suppressed`, and `status`.
8. Run `/aether replace off` immediately if any player base model disappears, flickers, has incorrect positioning, skin transparency, lighting, or depth behavior.
9. Test standing, sneaking, swimming, gliding, sleeping, baby-sized, and upside-down player poses, plus multiple skins, resource reloads, world changes, and multiplayer players.

## Fallback behavior and limitations

- Replacement is opt-in and OFF by default.
- The first successful custom frame is a validation frame; vanilla remains active during that frame.
- Only eligible base models are replaced. Feature layers and unsupported player states stay vanilla.
- If the custom pass reports a failure, Aether disarms replacement so vanilla rendering resumes on the following frame. A GPU failure can still cause a one-frame visual gap because the ordered vanilla command has already been skipped for that frame.
- This is experimental and has not yet been validated in a real Minecraft world or multiplayer session.
- No performance gains are claimed. Measure only after visual correctness is confirmed.


## Entity extraction and enqueue profiling

1. Run `/aether entities profile start`.
2. Reproduce the same entity-heavy scene for at least 30 seconds.
3. Run `/aether entities profile report` and save the output.
4. Run `/aether entities profile stop`.

The report separates CPU time spent creating/updating entity render states from CPU time spent enqueueing entity render commands. It also reports extraction call counts and player extraction counts. These are CPU-side timings only; they do not measure GPU execution or final draw completion.

## CPU frame profiling (RetroGPU work)

1. Use the same world, location, camera direction, render distance, and graphics settings for every comparison.
2. Run `/aether profile start`.
3. Play or stand in the chosen scene for at least 30 seconds.
4. Run `/aether profile report` and save the output.
5. Run `/aether profile stop`.
6. Repeat the exact scene with the baseline mod set and then with each experimental feature enabled separately.

The report includes current FPS, average/p95/p99/max wall-clock time spent inside MinecraftClient.render(boolean), estimated render rate from average CPU render-call time, counts of samples exceeding 16.67/20/33.33/50 ms, and Java heap use. This is CPU-side render-call timing only. It does not measure GPU completion time, VirGL queue time, or total frame presentation latency. Use it to compare repeatable CPU-side behavior, not as proof of GPU performance.

The profiler is opt-in and uses a fixed 300-sample ring. With profiling disabled, its mixin hooks take a fast disabled check and do not allocate per frame.
