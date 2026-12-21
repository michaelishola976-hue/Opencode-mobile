package dev.ike.opencodemobile

import android.content.Context
import java.io.File
import java.io.RandomAccessFile
import java.net.InetSocketAddress
import java.net.Socket

/** Owns the app-bundled OpenCode server process. */
class EngineManager(context: Context) {
    private val app = context.applicationContext
    private val nativeDir = File(app.applicationInfo.nativeLibraryDir)
    private val engine = File(nativeDir, "libopencode.so")
    private val opentui = File(nativeDir, "libopentui.so")
    private val pty = File(nativeDir, "librust_pty_arm64.so")
    private val home = File(app.filesDir, "opencode-home")
    private val config = File(app.filesDir, "opencode-config")
    private val data = File(app.filesDir, "opencode-data")
    private val cache = File(app.cacheDir, "opencode-cache")

    @Volatile private var process: Process? = null

    /** Reject missing, non-executable, or wrong-architecture payloads before launching. */
    fun isBundled(): Boolean = engine.isFile && engine.canExecute() && isArm64Elf(engine)

    private fun isArm64Elf(file: File): Boolean = runCatching {
        RandomAccessFile(file, "r").use { input ->
            if (input.readUnsignedByte() != 0x7f || input.readUnsignedByte() != 0x45 ||
                input.readUnsignedByte() != 0x4c || input.readUnsignedByte() != 0x46
            ) return@use false
            input.seek(18)
            val low = input.readUnsignedByte()
            val high = input.readUnsignedByte()
            (high shl 8 or low) == 183 // EM_AARCH64
        }
    }.getOrDefault(false)

    fun start(onReady: () -> Unit, onFailure: (String) -> Unit) {
        Thread {
            try {
                if (!isBundled()) {
                    onFailure(
                        "No runnable ARM64 OpenCode engine is packaged in this APK. " +
                            "The Android app shell is present, but the 2.6.6 engine build is still required."
                    )
                    return@Thread
                }

                listOf(home, config, data, cache).forEach { it.mkdirs() }
                if (isServerResponding()) {
                    onReady()
                    return@Thread
                }

                val log = File(app.filesDir, "opencode-engine.log")
                val builder = ProcessBuilder(
                    engine.absolutePath, "serve",
                    "--hostname", "127.0.0.1",
                    "--port", "4096"
                )
                    .directory(home)
                    .redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.appendTo(log))

                builder.environment().apply {
                    put("HOME", home.absolutePath)
                    put("TMPDIR", cache.absolutePath)
                    put("TEMP", cache.absolutePath)
                    put("TMP", cache.absolutePath)
                    put("OPENCODE_CONFIG_DIR", config.absolutePath)
                    put("OPENCODE_DATA_DIR", data.absolutePath)
                    put("OPENCODE_CACHE_DIR", cache.absolutePath)
                    put("OPENCODE_EXPERIMENTAL_DISABLE_FILEWATCHER", "true")
                    put("OPENTUI_LIB_PATH", opentui.absolutePath)
                    if (pty.isFile) put("BUN_PTY_LIB", pty.absolutePath)
                    put("LD_LIBRARY_PATH", nativeDir.absolutePath)
                    put("PATH", "${nativeDir.absolutePath}:/system/bin:/system/xbin")
                    put("NO_PROXY", "127.0.0.1,localhost")
                    put("no_proxy", "127.0.0.1,localhost")
                }

                val child = builder.start()
                process = child
                val deadline = System.currentTimeMillis() + 30_000L
                while (System.currentTimeMillis() < deadline) {
                    if (!child.isAlive) {
                        val tail = runCatching {
                            log.readLines().takeLast(24).joinToString("\n")
                        }.getOrDefault("")
                        throw IllegalStateException("OpenCode exited during startup.\n$tail")
                    }
                    if (isServerResponding()) {
                        onReady()
                        return@Thread
                    }
                    Thread.sleep(350)
                }
                throw IllegalStateException(
                    "OpenCode did not open port 4096 within 30 seconds. Check the engine log."
                )
            } catch (error: Exception) {
                onFailure(error.message ?: "Unable to start the local OpenCode engine.")
            }
        }.apply { name = "opencode-engine-start" }.start()
    }

    fun isServerResponding(): Boolean = try {
        Socket().use { socket ->
            socket.connect(InetSocketAddress("127.0.0.1", 4096), 250)
            true
        }
    } catch (_: Exception) {
        false
    }

    fun stop() {
        process?.destroy()
        process = null
    }
}
