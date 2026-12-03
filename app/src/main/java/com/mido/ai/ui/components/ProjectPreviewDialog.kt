package com.mido.ai.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mido.ai.ui.theme.LocalAppStrings
import com.mido.ai.ui.theme.MidoColors
import com.mido.ai.ui.theme.liquidGlassClickable
import com.mido.ai.ui.theme.liquidGlassSurface
import com.mido.ai.util.AttachmentHelper

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ProjectPreviewDialog(
    language: String,
    code: String,
    title: String = "",
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val isWebRunnable = remember(language) { isRunnableWebLanguage(language) }
    var showSourceCode by remember(language, code) { mutableStateOf(!isWebRunnable) }
    var desktopMode by remember { mutableStateOf(false) }
    var showConsole by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var copiedCode by remember { mutableStateOf(false) }
    val consoleLogs = remember { mutableStateListOf<String>() }

    val wrappedHtml = remember(language, code, desktopMode, isWebRunnable) {
        if (isWebRunnable) {
            buildRunnableHtml(language = language, rawCode = code, desktopViewport = desktopMode)
        } else {
            ""
        }
    }
    val exportFileName = remember(title, language) {
        suggestArtifactFileName(title, language)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MidoColors.OledBlack)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Liquid Glass Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .liquidGlassSurface(CircleShape)
                        .liquidGlassClickable(CircleShape, onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.closeDesc,
                        tint = MidoColors.TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Text(
                    text = title.ifBlank { if (isWebRunnable) strings.sandboxTitle else exportFileName },
                    color = MidoColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (isWebRunnable) {
                    // Toggle Live Preview vs Source Code
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .liquidGlassSurface(CircleShape, selected = showSourceCode)
                            .liquidGlassClickable(CircleShape) { showSourceCode = !showSourceCode },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (showSourceCode) Icons.Rounded.PlayArrow else Icons.Rounded.Code,
                            contentDescription = null,
                            tint = if (showSourceCode) MidoColors.PurpleAccent else MidoColors.TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (!showSourceCode) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .liquidGlassSurface(CircleShape, selected = desktopMode)
                                .liquidGlassClickable(CircleShape) { desktopMode = !desktopMode },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (desktopMode) Icons.Rounded.DesktopWindows else Icons.Rounded.PhoneAndroid,
                                contentDescription = if (desktopMode) strings.sandboxDesktopView else strings.sandboxMobileView,
                                tint = if (desktopMode) MidoColors.PurpleAccent else MidoColors.TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .liquidGlassSurface(CircleShape, selected = showConsole)
                                .liquidGlassClickable(CircleShape) { showConsole = !showConsole },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Terminal,
                                contentDescription = strings.sandboxConsole,
                                tint = if (showConsole) MidoColors.PurpleAccent else MidoColors.TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .liquidGlassSurface(CircleShape)
                                .liquidGlassClickable(CircleShape) {
                                    consoleLogs.clear()
                                    reloadKey++
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = strings.sandboxRefresh,
                                tint = MidoColors.TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Copy code
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .liquidGlassSurface(CircleShape)
                        .liquidGlassClickable(CircleShape) {
                            clipboard.setText(AnnotatedString(code))
                            copiedCode = true
                            Toast.makeText(context, strings.copied, Toast.LENGTH_SHORT).show()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (copiedCode) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = strings.copy,
                        tint = if (copiedCode) MidoColors.SuccessGreen else MidoColors.TextPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }

                // Share / Export file
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .liquidGlassSurface(CircleShape)
                        .liquidGlassClickable(CircleShape) {
                            val exportContent = if (isWebRunnable && !showSourceCode) wrappedHtml else code
                            val intent = AttachmentHelper.createArtifactShareIntent(context, exportFileName, exportContent)
                            if (intent != null) {
                                context.startActivity(Intent.createChooser(intent, strings.artifactSaveAction))
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = strings.artifactSaveAction,
                        tint = MidoColors.TextPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            if (showSourceCode || !isWebRunnable) {
                // Scrollable Source / Artifact Code Reader
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .liquidGlassSurface(RoundedCornerShape(20.dp), tintColor = MidoColors.CodeBlockBg, baseAlpha = 0.96f)
                ) {
                    SelectionContainer {
                        Text(
                            text = remember(code) { highlightCodeSyntax(code) },
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.5.sp,
                            lineHeight = 19.sp,
                            color = Color(0xFFEAEAF0),
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .horizontalScroll(rememberScrollState())
                                .padding(14.dp)
                        )
                    }
                }
            } else {
                // Live WebView Sandbox Area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp)
                        .liquidGlassSurface(RoundedCornerShape(20.dp), tintColor = Color(0xFF101014))
                ) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                setBackgroundColor(android.graphics.Color.parseColor("#0B0B0F"))
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                settings.loadWithOverviewMode = true
                                settings.useWideViewPort = true
                                settings.builtInZoomControls = true
                                settings.displayZoomControls = false
                                settings.cacheMode = WebSettings.LOAD_NO_CACHE
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val url = request?.url?.toString().orEmpty()
                                        if (url.startsWith("http://") || url.startsWith("https://")) {
                                            runCatching {
                                                ctx.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)))
                                            }
                                            return true
                                        }
                                        return false
                                    }
                                }
                                webChromeClient = object : WebChromeClient() {
                                    override fun onConsoleMessage(msg: ConsoleMessage?): Boolean {
                                        if (msg != null) {
                                            val prefix = when (msg.messageLevel()) {
                                                ConsoleMessage.MessageLevel.ERROR -> "[ERR]"
                                                ConsoleMessage.MessageLevel.WARNING -> "[WARN]"
                                                else -> "[LOG]"
                                            }
                                            consoleLogs.add("$prefix ${msg.message()}")
                                            if (consoleLogs.size > 80) consoleLogs.removeAt(0)
                                        }
                                        return true
                                    }
                                }
                            }
                        },
                        update = { webView ->
                            val tagKey = "$reloadKey:${wrappedHtml.hashCode()}"
                            if (webView.tag != tagKey) {
                                webView.tag = tagKey
                                webView.loadDataWithBaseURL(
                                    "https://mido-ai.local/",
                                    wrappedHtml,
                                    "text/html",
                                    "utf-8",
                                    null
                                )
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Optional Console Drawer + Termux Launcher Footer
            AnimatedVisibility(visible = showConsole) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .liquidGlassSurface(RoundedCornerShape(16.dp), tintColor = Color(0xFF0E0E12))
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.sandboxConsole,
                            color = MidoColors.PurpleAccent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier
                                .liquidGlassSurface(RoundedCornerShape(10.dp))
                                .liquidGlassClickable(RoundedCornerShape(10.dp)) {
                                    val launchIntent = context.packageManager.getLaunchIntentForPackage("com.termux")
                                    if (launchIntent != null) {
                                        runCatching { context.startActivity(launchIntent) }
                                    } else {
                                        Toast.makeText(context, strings.sandboxTermuxMissing, Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Terminal, null, tint = MidoColors.TextPrimary, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(strings.sandboxOpenTermux, color = MidoColors.TextPrimary, fontSize = 11.5.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (consoleLogs.isEmpty()) {
                            Text("—", color = MidoColors.TextSecondary, fontSize = 11.5.sp, fontFamily = FontFamily.Monospace)
                        } else {
                            consoleLogs.forEach { entry ->
                                val col = when {
                                    entry.startsWith("[ERR]") -> MidoColors.ErrorRed
                                    entry.startsWith("[WARN]") -> MidoColors.WarningAmber
                                    else -> MidoColors.TextSecondary
                                }
                                Text(entry, color = col, fontSize = 11.5.sp, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

fun isRunnableWebLanguage(language: String): Boolean {
    val clean = language.trim().lowercase()
    return clean in setOf("html", "htm", "svg", "javascript", "js", "css")
}

private fun buildRunnableHtml(
    language: String,
    rawCode: String,
    desktopViewport: Boolean
): String {
    val lang = language.trim().lowercase()
    val viewportMeta = if (desktopViewport) {
        """<meta name="viewport" content="width=1024, initial-scale=0.5">"""
    } else {
        """<meta name="viewport" content="width=device-width, initial-scale=1.0">"""
    }

    if (lang == "html" || lang == "htm") {
        val trimmed = rawCode.trim()
        if (trimmed.contains("<html", ignoreCase = true) || trimmed.contains("<!doctype", ignoreCase = true)) {
            return rawCode
        }
        return """
            <!DOCTYPE html>
            <html>
            <head>
            <meta charset="utf-8">
            $viewportMeta
            <style>
              body { background: #0B0B0F; color: #F5F5F7; font-family: system-ui, -apple-system, sans-serif; margin: 16px; }
            </style>
            </head>
            <body>
            $rawCode
            </body>
            </html>
        """.trimIndent()
    }

    if (lang == "svg") {
        return """
            <!DOCTYPE html>
            <html><head><meta charset="utf-8">$viewportMeta
            <style>
              html, body { height: 100%; margin: 0; background: #0B0B0F; display: flex; align-items: center; justify-content: center; }
              svg { max-width: 94%; max-height: 94%; }
            </style></head>
            <body>$rawCode</body></html>
        """.trimIndent()
    }

    if (lang == "css") {
        return """
            <!DOCTYPE html>
            <html><head><meta charset="utf-8">$viewportMeta
            <style>
              body { background: #0B0B0F; color: #F5F5F7; font-family: system-ui, sans-serif; padding: 20px; }
              $rawCode
            </style></head>
            <body>
              <div class="card container box">
                <h2>CSS Live Preview</h2>
                <p>Sample paragraph inside live preview.</p>
                <button class="btn">Button</button>
              </div>
            </body></html>
        """.trimIndent()
    }

    // JavaScript snippet
    return """
        <!DOCTYPE html>
        <html><head><meta charset="utf-8">$viewportMeta
        <style>
          body { background: #0B0B0F; color: #F5F5F7; font-family: system-ui, monospace; padding: 16px; line-height: 1.6; }
          pre { background: #16161B; padding: 12px; border-radius: 12px; border: 1px solid #2A2A32; white-space: pre-wrap; }
        </style></head>
        <body>
          <div id="app"></div>
          <pre id="output"></pre>
          <script>
            (function() {
              const outEl = document.getElementById('output');
              const origLog = console.log;
              console.log = function(...args) {
                origLog.apply(console, args);
                outEl.textContent += args.map(a => typeof a === 'object' ? JSON.stringify(a, null, 2) : String(a)).join(' ') + '\n';
              };
            })();
            try {
              $rawCode
            } catch (e) {
              console.error(e);
              document.getElementById('output').textContent += 'Error: ' + e.message;
            }
          </script>
        </body></html>
    """.trimIndent()
}

fun suggestArtifactFileName(title: String, language: String): String {
    val cleanTitle = title.trim()
        .removePrefix("#").removePrefix("//").trim()
        .replace(Regex("[^a-zA-Z0-9._-]"), "_")
    val ext = when (language.trim().lowercase()) {
        "python", "py" -> "py"
        "kotlin", "kt" -> "kt"
        "javascript", "js" -> "js"
        "typescript", "ts" -> "ts"
        "html", "htm" -> "html"
        "css" -> "css"
        "json" -> "json"
        "svg" -> "svg"
        "markdown", "md" -> "md"
        "bash", "sh", "shell" -> "sh"
        "java" -> "java"
        "sql" -> "sql"
        "xml" -> "xml"
        "yaml", "yml" -> "yml"
        "csv" -> "csv"
        else -> "txt"
    }
    return when {
        cleanTitle.contains('.') && cleanTitle.substringAfterLast('.').length in 1..6 -> cleanTitle
        cleanTitle.isNotBlank() -> "${cleanTitle}.$ext"
        else -> "mido_file.$ext"
    }
}
