package dev.ike.opencodemobile

import android.content.Context
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket

/** Owns the optional, app-bundled OpenCode server process. */
class EngineManager(context: Context) {
    private val app = context.applicationContext
    private val engine = File(app.applicationInfo.nativeLibraryDir, "libopencode.so")
    private val home = File(app.filesDir, "opencode-home")
    private val config = File(app.filesDir, "opencode-config")
    private val data = File(app.filesDir, "opencode-data")
    private val cache = File(app.cacheDir, "opencode-cache")
    @Volatile private var process: Process? = null

    fun isBundled(): Boolean = engine.isFile && engine.canExecute()

    fun start(onReady: () -> Unit, onFailure: (String) -> Unit) {
        Thread {
            try {
                if (!isBundled()) {
                    onFailure("The local OpenCode engine is not bundled in this build yet.")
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
                    put("PATH", "/system/bin:/system/xbin")
                    put("NO_PROXY", "127.0.0.1,localhost")
                    put("no_proxy", "127.0.0.1,localhost")
                }
                val child = builder.start()
                process = child
                val deadline = System.currentTimeMillis() + 30_000L
                while (System.currentTimeMillis() < deadline) {
                    if (!child.isAlive) {
                        val tail = runCatching { log.readLines().takeLast(18).joinToString("\n") }.getOrDefault("")
                        throw IllegalStateException("OpenCode exited during startup.\n$tail")
                    }
                    if (isServerResponding()) {
                        onReady()
                        return@Thread
                    }
                    Thread.sleep(350)
                }
                throw IllegalStateException("OpenCode did not open port 4096 within 30 seconds. Check the engine log.")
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
