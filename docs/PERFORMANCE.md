# Performance

Use this file for startup, memory, rendering, RecyclerView, images, battery, and Android vitals.

## Official References

- Measuring app performance: https://developer.android.com/topic/performance/measuring-performance
- Android vitals: https://developer.android.com/topic/performance/vitals
- Memory: https://developer.android.com/topic/performance/memory
- Memory management: https://developer.android.com/topic/performance/memory-management

## Core Targets

Care about:

- Startup latency.
- Smooth scrolling and transitions.
- Memory usage and leaks.
- Bitmap size and image loading.
- Main-thread blocking.
- Battery usage and wake locks.
- Crash, ANR, and low-memory-kill rates.

## Startup

Rules:

- Do not add heavy work to `Application.onCreate`.
- Do not block startup on remote config, ads, analytics, database warmup, or network calls unless the product requires it.
- Initialize lazy dependencies when first needed.
- Keep splash behavior deterministic and bounded.
- Avoid trampoline activities unless there is a clear product need.

## Main Thread

Do not run these on the main thread:

- Blocking disk I/O.
- Network calls.
- Large JSON parsing.
- Large bitmap decoding.
- Database migrations.
- Expensive loops over large lists.

Use Coroutines with injected dispatchers.

## XML Layout Performance

Rules:

- Prefer `ConstraintLayout` for complex responsive layouts.
- Keep hierarchies shallow.
- Avoid unnecessary nested `LinearLayout`.
- Use `include` for repeated static chunks.
- Avoid overdraw-heavy layered backgrounds.
- Do not use fixed sizes that cause repeated measure/layout issues with dynamic text.

## RecyclerView

Rules:

- Use `ListAdapter` with `DiffUtil.ItemCallback`.
- Submit immutable lists.
- Avoid expensive work in `onBindViewHolder`.
- Do not allocate heavy objects repeatedly during bind.
- Use payloads when partial updates are frequent and measurable.
- Keep item click listeners simple.

## Images

Rules:

- Use Glide or the existing project image-loading approach.
- Load images at the size they are displayed.
- Prefer vector drawables for simple icons.
- Prefer WebP or optimized PNG/JPG for raster assets.
- Avoid shipping oversized images from Figma exports.
- Clear or scope image requests according to lifecycle when needed.

## Memory

Rules:

- Do not hold `Activity`, `Fragment`, `View`, or binding references in ViewModel, singleton, adapter static state, or long-lived callbacks.
- Clear Fragment binding in `onDestroyView`; this is already handled by `BaseFragment`.
- Scope DI objects to the shortest practical lifecycle.
- Watch bitmap and animation memory.
- Use profilers or leak tools when changing lifecycle-heavy code.

## Flow And Coroutines

Rules:

- Collect UI flows with lifecycle awareness.
- Avoid duplicate collectors from repeated setup.
- Cancel work when the owning lifecycle ends.
- Avoid unbounded flows or channels.
- Use `distinctUntilChanged` when repeated identical emissions cause UI work.

## Battery And Background Work

Rules:

- Avoid unnecessary polling.
- Prefer push, callbacks, or scheduled work.
- Keep background work bounded.
- Avoid wake locks unless absolutely required.
- Respect Doze, app standby, and network constraints.

## Verification

For performance-sensitive changes:

- Run targeted unit tests for logic changes.
- Run `assembleDebug` for resource/layout changes when practical.
- Manually inspect scrolling and navigation on a realistic device or emulator.
- Use Android Studio profiler for suspected memory or jank problems.
- For release performance, measure non-debug builds when possible.

## Handoff Checklist

- No new startup blocking work.
- No main-thread I/O.
- Lists use DiffUtil/ListAdapter.
- Images are not oversized.
- View hierarchy is reasonable.
- Lifecycle references are not leaked.
- Performance verification is listed in the final response.
