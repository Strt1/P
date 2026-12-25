package com.example.appkeeper

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("keeper", MODE_PRIVATE) }
    private val checks = mutableMapOf<String, CheckBox>()
    private lateinit var status: TextView
    private external fun toggleSelection(current: String, packageName: String): String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        System.loadLibrary("appkeeper")
        createUi()
        loadApps()
    }

    private fun createUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 20, 20, 12)
        }
        root.addView(TextView(this).apply {
            text = "App Keeper — whitelist Doze via root"
            textSize = 20f
        })
        root.addView(TextView(this).apply {
            text = "Mode eksperimen mengurangi pembatasan idle untuk pilihan Anda. Latensi nol tidak dijamin."
            setPadding(0, 8, 0, 8)
        })
        status = TextView(this).apply { text = "Pilih aplikasi lalu setujui permintaan root." }
        root.addView(status)
        root.addView(Switch(this).apply {
            text = "Aktifkan Zero-latency Engine (root)"
            isChecked = prefs.getBoolean("engine_enabled", false)
            setOnCheckedChangeListener { _, enabled ->
                prefs.edit().putBoolean("engine_enabled", enabled).apply()
                runRootCommands(
                    checks.filterValues { it.isChecked }.keys.toList(),
                    enabled,
                    if (enabled) "Engine aktif untuk aplikasi terpilih."
                    else "Whitelist engine dinonaktifkan untuk aplikasi terpilih.",
                )
            }
        })
        val scroll = ScrollView(this)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        val selected = prefs.getString("selected", "").orEmpty()
        val apply = Button(this).apply {
            text = "Terapkan whitelist ke aplikasi terpilih"
            setOnClickListener { applyWhitelist() }
        }
        root.addView(apply)
        setContentView(root)
        list.tag = selected
        this.list = list
    }

    private lateinit var list: LinearLayout

    private fun loadApps() {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val selected = prefs.getString("selected", "").orEmpty()
        packageManager.queryIntentActivities(intent, 0)
            .map { it.activityInfo.packageName to it.loadLabel(packageManager).toString() }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }
            .forEach { (pkg, label) ->
                val check = CheckBox(this).apply {
                    text = "$label ($pkg)"
                    isChecked = pkg in selected.lines()
                    setOnCheckedChangeListener { _, _ ->
                        prefs.edit().putString("selected", toggleSelection(
                            prefs.getString("selected", "").orEmpty(), pkg
                        )).apply()
                        if (prefs.getBoolean("engine_enabled", false)) {
                            runRootCommands(
                                listOf(pkg),
                                isChecked,
                                if (isChecked) "Engine diterapkan ke $label."
                                else "Engine dilepas dari $label.",
                            )
                        }
                    }
                }
                checks[pkg] = check
                list.addView(check)
            }
    }

    private fun applyWhitelist() {
        val packages = checks.filterValues { it.isChecked }.keys
        if (packages.isEmpty()) {
            status.text = "Pilih setidaknya satu aplikasi."
            return
        }
        runRootCommands(packages.toList(), true, "Whitelist Doze diterapkan ke ${packages.size} aplikasi.")
    }

    private fun runRootCommands(packages: List<String>, enable: Boolean, successMessage: String) {
        if (packages.isEmpty()) {
            status.text = "Pilih setidaknya satu aplikasi."
            return
        }
        val commands = packages.map { packageName ->
            require(PACKAGE_NAME.matches(packageName)) { "Nama paket tidak valid: $packageName" }
            if (enable) {
                "cmd deviceidle whitelist +$packageName && am set-inactive $packageName false"
            } else {
                "cmd deviceidle whitelist -$packageName"
            }
        }.joinToString(" && ")
        Thread {
            try {
                val output = ProcessBuilder("su", "-c", commands)
                    .redirectErrorStream(true)
                    .start()
                val result = output.inputStream.bufferedReader().readText()
                val exitCode = output.waitFor()
                runOnUiThread {
                    status.text = if (exitCode == 0) {
                        successMessage
                    } else {
                        "Gagal (kode $exitCode). Pastikan perangkat root dan izin diberikan. $result"
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { status.text = "Tidak dapat menjalankan perintah: ${e.message}" }
            }
        }.start()
    }

    companion object {
        private val PACKAGE_NAME = Regex("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+")
    }
}
