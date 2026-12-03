package com.mido.ai

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File

/**
 * Dependency-free native Android View crash viewer running in an isolated `:crash` process.
 * Cannot fail from Compose/Theme/ViewModel/Room/Firebase issues, so startup crashes are always visible & copyable.
 */
class CrashFallbackActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val crashText = intent?.getStringExtra(EXTRA_CRASH_REPORT)
            ?.takeIf { it.isNotBlank() }
            ?: runCatching { File(filesDir, CRASH_FILE_NAME).takeIf { it.isFile }?.readText() }.getOrNull()
            ?: getSharedPreferences(CRASH_PREFS, Context.MODE_PRIVATE).getString(KEY_LAST_CRASH, null)
            ?: "Unknown error occurred on startup (no stacktrace captured)."

        val dp = resources.displayMetrics.density
        fun px(v: Int): Int = (v * dp).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0B0B0E"))
            setPadding(px(18), px(44), px(18), px(28))
        }

        val titleView = TextView(this).apply {
            text = "Mido-Ai Crash Diagnostic / تقرير الخطأ"
            setTextColor(Color.parseColor("#F87171"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setTypeface(Typeface.DEFAULT_BOLD)
        }
        root.addView(titleView)

        val subtitleView = TextView(this).apply {
            text = "انسخ التقرير التالي وأرسله للمطور لإصلاح الخطأ فوراً:"
            setTextColor(Color.parseColor("#C7C7D1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            setPadding(0, px(6), 0, px(12))
        }
        root.addView(subtitleView)

        val scrollView = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#16161C"))
            setPadding(px(12), px(12), px(12), px(12))
        }
        val stackView = TextView(this).apply {
            text = crashText
            setTextColor(Color.parseColor("#F5F5F7"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
        }
        scrollView.addView(stackView)

        val scrollLp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0,
            1f
        )
        root.addView(scrollView, scrollLp)

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, px(14), 0, 0)
        }

        val copyBtn = Button(this).apply {
            text = "نسخ التقرير / Copy"
            setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("Mido Crash Log", crashText))
                Toast.makeText(this@CrashFallbackActivity, "تم نسخ التقرير", Toast.LENGTH_SHORT).show()
            }
        }
        val retryBtn = Button(this).apply {
            text = "إعادة فتح / Retry"
            setOnClickListener {
                clearSavedCrashState(this@CrashFallbackActivity)
                val launch = Intent(this@CrashFallbackActivity, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
                startActivity(launch)
                finish()
            }
        }

        val btnLp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginEnd = px(8)
        }
        val retryLp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = px(8)
        }
        btnRow.addView(copyBtn, btnLp)
        btnRow.addView(retryBtn, retryLp)
        root.addView(btnRow)

        setContentView(root)
    }

    companion object {
        const val EXTRA_CRASH_REPORT = "crash_report"
        const val CRASH_PREFS = "mido_crash_diag"
        const val KEY_LAST_CRASH = "last_crash_trace"
        const val CRASH_FILE_NAME = "mido_last_crash.txt"

        fun clearSavedCrashState(context: Context) {
            runCatching { File(context.filesDir, CRASH_FILE_NAME).delete() }
            runCatching {
                context.getSharedPreferences(CRASH_PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .remove(KEY_LAST_CRASH)
                    .commit()
            }
        }
    }
}
