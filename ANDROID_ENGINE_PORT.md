# Android Engine Port — OpenCode 2.6.6

## Current state

The Android APK currently contains a native Android shell and a WebView for the OpenCode server UI. The shell alone is not the OpenCode engine.

The Android bootstrap now:
- looks for an ARM64 engine executable packaged as `libopencode.so` in the app's native library directory;
- starts it as `opencode serve --hostname 127.0.0.1 --port 4096`;
- creates private HOME, config, data, cache, and log directories;
- waits for the local port before opening the WebView;
- preserves manual connection to a server on another device.

**No engine executable is bundled yet.** The bootstrap is preparation, not proof that standalone mode works.

## Findings from the supplied source archive

The supplied source is OpenCode 2.6.6 and pins Bun 1.4.4. The CLI build target list in `packages/cli/script/build.ts` includes Linux, macOS, and Windows targets, but no Android target.

The runtime also has platform-sensitive components that need an Android port or Android-compatible builds, including:
- Bun runtime and Android syscall/seccomp behavior;
- OpenTUI native rendering dependency;
- PTY support used for terminal sessions;
- filesystem watcher bindings;
- bundled helper binaries and platform-specific native modules.

A third-party Android/Termux port demonstrates that an Android ARM64 Bun/OpenCode runtime is possible, but its documented v2 build is based on an older OpenCode 2.0.0-era dependency set and a Termux package layout. It cannot be dropped into this APK as a verified 2.6.6 engine.

## Required engine milestones

1. **Runtime feasibility:** build and run a minimal Bun 1.4.4 ARM64 Android executable inside a normal Android app process, without Termux.
2. **CLI target:** add an explicit Android target to the 2.6.6 CLI build and verify the standalone executable starts.
3. **Native dependencies:** build/port the exact 2.6.6 OpenTUI, PTY, watcher, and helper dependencies for Android ARM64; disable only features that have safe fallbacks.
4. **Server smoke test:** start `opencode serve` on loopback, verify health/API and WebSocket behavior, then verify a basic session and terminal workflow.
5. **APK packaging:** package the tested runtime and required shared libraries in the APK, launch it through `EngineManager`, and test on a physical Android 17 ARM64 device.
6. **Product polish:** add lifecycle handling, engine logs/diagnostics, storage controls, project-folder selection, and a reliable first-run provider setup.

## Compatibility rule

Do not label a build “standalone OpenCode” until the exact 2.6.6 engine has started from the installed APK and passed the local server/API smoke tests on Android. Keep external-server mode available as a separate option.
