from pathlib import Path
p = Path('opencode-mobile-android/app/src/main/java/dev/ike/opencodemobile/MainActivity.kt')
s = p.read_text()
if 'private val engine by lazy' not in s:
    s = s.replace('    private val prefs by lazy { getSharedPreferences("opencode_mobile", MODE_PRIVATE) }\n', '    private val prefs by lazy { getSharedPreferences("opencode_mobile", MODE_PRIVATE) }\n    private val engine by lazy { EngineManager(this) }\n')
old = '''        showConnectScreen(prefs.getString("server_url", "http://127.0.0.1:4096") ?: "http://127.0.0.1:4096")'''
new = '''        if (engine.isBundled()) startLocalEngine() else showConnectScreen(
            prefs.getString("server_url", "http://127.0.0.1:4096") ?: "http://127.0.0.1:4096",
            "The local OpenCode engine is not bundled in this development build yet."
        )'''
if old in s:
    s = s.replace(old, new, 1)
else:
    raise SystemExit('Could not locate onCreate connection screen call')
marker = '    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()\n'
insert = '''    private fun startLocalEngine() {
        showStatusScreen("Starting your local OpenCode engine…", "Preparing the workspace and checking the local server.")
        engine.start(
            onReady = { runOnUiThread { showWebView("http://127.0.0.1:4096") } },
            onFailure = { message -> runOnUiThread {
                showConnectScreen(
                    prefs.getString("server_url", "http://127.0.0.1:4096") ?: "http://127.0.0.1:4096",
                    message
                )
            } }
        )
    }

    private fun showStatusScreen(heading: String, detail: String) {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(32), dp(28), dp(32))
            setBackgroundColor(bg)
        }
        root.addView(TextView(this).apply {
            text = "OPENCODE"
            textSize = 13f
            letterSpacing = .22f
            setTextColor(lime)
        })
        root.addView(TextView(this).apply {
            text = heading
            textSize = 27f
            setTextColor(textColor)
            gravity = Gravity.CENTER
            setPadding(0, dp(18), 0, dp(10))
        })
        root.addView(ProgressBar(this).apply {
            indeterminateTintList = android.content.res.ColorStateList.valueOf(lime)
        }, LinearLayout.LayoutParams(dp(36), dp(36)).apply { topMargin = dp(22) })
        root.addView(TextView(this).apply {
            text = detail
            textSize = 14f
            setTextColor(muted)
            gravity = Gravity.CENTER
            setPadding(0, dp(22), 0, 0)
        })
        setContentView(root)
    }

'''
if marker not in s:
    raise SystemExit('Could not locate dp helper')
s = s.replace(marker, insert + marker, 1)
s = s.replace('    private fun showConnectScreen(initial: String) {', '    private fun showConnectScreen(initial: String, statusMessage: String? = null) {', 1)
s = s.replace('''            text = "Connect to an OpenCode server running on this device or another computer on your network."''', '''            text = "A focused workspace for your projects, sessions and coding agents."''', 1)
old = '''        val input = EditText(this).apply {'''
status = '''        root.addView(TextView(this).apply {
            text = statusMessage ?: "Connect to an OpenCode server on this device or your network."
            textSize = 13f
            setTextColor(if (statusMessage == null) muted else lime)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            setBackgroundColor(panel)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(24) })
        val input = EditText(this).apply {'''
if old not in s:
    raise SystemExit('Could not locate server input')
s = s.replace(old, status, 1)
s = s.replace('''            text = "Local default: http://127.0.0.1:4096\\nThe server must be running before you connect."''', '''            text = "Local address: http://127.0.0.1:4096\\nThe app will start its own engine automatically when the runtime is bundled."''', 1)
p.write_text(s)
