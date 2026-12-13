package com.nutrice.sheets

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.nutrice.sheetdata.Transfer
import com.nutrice.sheetdata.TransferContract as Contract
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ImportActivity : MainActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri = intent.data
        if (callingPackage != Contract.POS || packageManager.checkSignatures(packageName, Contract.POS) != PackageManager.SIGNATURE_MATCH ||
            intent.action != Contract.ACTION || intent.type != Contract.MIME || uri?.scheme != "content" ||
            uri.authority != "${Contract.POS}.files" || uri.pathSegments.firstOrNull() != "sheet_transfers"
        ) {
            finish()
            return
        }
        if (savedInstanceState?.getBoolean("imported") == true) {
            importedDate = savedInstanceState.getString("importedDate")?.let(LocalDate::parse)
            setResult(RESULT_OK)
            return
        }
        busy = true
        lifecycleScope.launch {
            try {
                val (report, source) = withContext(Dispatchers.IO) {
                    val report = checkNotNull(contentResolver.openInputStream(uri)).use(Transfer::read)
                    report to archive.source()
                }
                previousSource = source
                if (source == null || source == report.source) {
                    withContext(Dispatchers.IO) { archive.save(report) }
                    importedDate = report.days.last().date
                    setResult(RESULT_OK)
                } else pending = report
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                setResult(RESULT_CANCELED, Intent().putExtra(Contract.ERROR, "Couldn’t import the statement. Update both apps or send the dates again."))
                finish()
            } finally {
                busy = false
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        importedDate?.let {
            outState.putBoolean("imported", true)
            outState.putString("importedDate", it.toString())
        }
    }
}

open class MainActivity : ComponentActivity() {
    internal val archive by lazy { Archive(applicationContext) }
    internal var busy by mutableStateOf(false)
    internal var pending by mutableStateOf<Transfer?>(null)
    internal var previousSource: UUID? = null
    internal var importedDate by mutableStateOf<LocalDate?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        setContent {
            val colors = if (isSystemInDarkTheme()) darkColorScheme(
                primary = Color(0xFFDFB6F4), background = Color(0xFF17131B),
            ) else lightColorScheme(primary = Color(0xFF6B2A8F), background = Color(0xFFFFF9F2))
            MaterialTheme(colorScheme = colors) {
                Surface(Modifier.fillMaxSize(), color = colors.background) {
                    Column(Modifier.safeDrawingPadding()) {
                        val report = pending
                        when {
                            busy -> Intro("Saving statement…")
                            report != null -> {
                                Intro("A different Nutrice POS installation sent this statement.")
                                AlertDialog(
                                    onDismissRequest = { finish() }, title = { Text("Replace saved reports?") },
                                    text = { Text("This removes the old Sheets archive and imports the selected dates from this POS. You can send older dates again from POS.") },
                                    confirmButton = { Button(onClick = { save(report, previousSource) }) { Text("Replace archive") } },
                                    dismissButton = { TextButton(onClick = { finish() }) { Text("Cancel") } },
                                )
                            }
                            else -> Dashboard(archive, importedDate)
                        }
                    }
                }
            }
        }
    }

    private fun save(report: Transfer, replace: UUID? = null) {
        busy = true
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) { archive.save(report, replace) }
                pending = null
                importedDate = report.days.last().date
                setResult(RESULT_OK)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                setResult(RESULT_CANCELED, Intent().putExtra(Contract.ERROR, "Couldn’t save the statement. Try exporting again."))
                finish()
            } finally {
                busy = false
            }
        }
    }
}

@Composable
private fun Intro(message: String) {
    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Nutrice Sheets", style = MaterialTheme.typography.headlineMedium)
        Text(message)
    }
}

