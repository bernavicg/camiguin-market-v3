package com.camiguinmarket

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.camiguinmarket.ui.CamiguinMarketApp
import com.camiguinmarket.ui.theme.CamiguinMarketTheme
import com.camiguinmarket.ui.theme.IslandSand

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        CrashReporter.init(this)
        super.onCreate(savedInstanceState)
        android.widget.Toast.makeText(this, "Camiguin Market v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})", android.widget.Toast.LENGTH_LONG).show()
        setContent {
            CamiguinMarketTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = IslandSand,
                ) {
                    val context = LocalContext.current
                    var crashLog by remember { mutableStateOf(CrashReporter.lastCrash(context)) }
                    val lastStep = CrashReporter.lastStep(context)
                    val hasLog = CrashReporter.hasReport(context)
                    if (hasLog) {
                        val display = buildString {
                            if (lastStep != null) append("Last step before crash: $lastStep\n\n")
                            if (crashLog != null) append(crashLog)
                            if (crashLog == null && lastStep != null) append("(No stack trace captured - likely native crash or ANR)")
                        }
                        CrashLogScreen(
                            text = display,
                            onCopy = { CrashReporter.copyToClipboard(context, display) },
                            onDismiss = {
                                CrashReporter.markCleanExit(context)
                                CrashReporter.clear(context)
                                crashLog = null
                            },
                        )
                    } else {
                        CamiguinMarketApp()
                    }
                }
            }
        }
    }
}

@Composable
private fun CrashLogScreen(
    text: String,
    onCopy: () -> Unit,
    onDismiss: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text = "Last crash info", fontSize = 18.sp)
        Text(
            text = text,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        )
        Button(onClick = onCopy) { Text("Copy") }
        Button(onClick = onDismiss) { Text("Dismiss and open app") }
    }
}