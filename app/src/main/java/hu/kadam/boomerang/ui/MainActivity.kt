package hu.kadam.boomerang.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings as AndroidSettings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import hu.kadam.boomerang.BuildConfig
import hu.kadam.boomerang.R
import hu.kadam.boomerang.app
import hu.kadam.boomerang.data.Thought
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** A lista nézet: nyitott gondolatok felül, kipipáltak alul áthúzva. */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            BoomerangTheme {
                ListScreen()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Biztonsági háló: ha bármi elveszett (pl. az app erőszakos leállítása törölte az
        // ébresztőt), itt pótlódik.
        app.appScope.launch { app.repository.processDue() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ListScreen() {
    val context = LocalContext.current
    val repo = context.app.repository
    val scope = rememberCoroutineScope()
    val thoughtsFlow = remember { repo.observeAll() }
    val thoughts by thoughtsFlow.collectAsState(initial = null)

    var notificationsOk by remember { mutableStateOf(true) }
    var batteryOk by remember { mutableStateOf(true) }
    var confirmDelete by remember { mutableStateOf(false) }
    var shortDelay by remember { mutableStateOf(context.app.settings.shortDelay) }

    // Minden visszatéréskor (pl. a beállításokból) újraellenőrizzük az engedélyeket.
    LifecycleResumeEffect(Unit) {
        notificationsOk = context.app.notifier.canPost()
        batteryOk = isIgnoringBatteryOptimizations(context)
        onPauseOrDispose { }
    }

    // Első induláskor (és amíg nincs megadva) elkérjük az értesítési engedélyt.
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { notificationsOk = context.app.notifier.canPost() }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !context.app.notifier.canPost()) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val open = thoughts.orEmpty().filter { !it.done }
    val done = thoughts.orEmpty().filter { it.done }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (!notificationsOk) {
                item {
                    Banner(
                        text = stringResource(R.string.banner_notifications),
                        button = stringResource(R.string.banner_notifications_button),
                        onClick = { openNotificationSettings(context) },
                    )
                }
            }
            if (!batteryOk) {
                item {
                    Banner(
                        text = stringResource(R.string.banner_battery),
                        button = stringResource(R.string.banner_battery_button),
                        onClick = { requestIgnoreBatteryOptimizations(context) },
                    )
                }
            }

            if (thoughts != null && open.isEmpty() && done.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.list_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 48.dp),
                    )
                }
            }

            if (open.isNotEmpty()) {
                item { SectionHeader(stringResource(R.string.list_open)) }
                items(open, key = { it.id }) { thought ->
                    ThoughtRow(thought, onCheck = { scope.launch { repo.markDone(thought.id) } })
                }
            }

            if (done.isNotEmpty()) {
                item { SectionHeader(stringResource(R.string.list_done)) }
                items(done, key = { it.id }) { thought -> ThoughtRow(thought, onCheck = null) }
                item {
                    Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                        OutlinedButton(onClick = { confirmDelete = true }) {
                            Text(stringResource(R.string.delete_done))
                        }
                    }
                }
            }

            if (BuildConfig.DEBUG) {
                item {
                    HorizontalDivider(Modifier.padding(top = 16.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    ) {
                        Text(
                            stringResource(R.string.debug_short_delay),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = shortDelay,
                            onCheckedChange = {
                                shortDelay = it
                                context.app.settings.shortDelay = it
                            },
                        )
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_done_confirm_title)) },
            text = { Text(stringResource(R.string.delete_done_confirm_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    scope.launch { repo.deleteDone() }
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp, start = 4.dp),
    )
}

/** Egy gondolat sora. Nyitottnál az egész sorra bökve kipipálható ([onCheck]). */
@Composable
private fun ThoughtRow(thought: Thought, onCheck: (() -> Unit)?) {
    val isDone = thought.done
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isDone) MaterialTheme.colorScheme.surface
            else MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onCheck != null) Modifier.clickable(onClick = onCheck) else Modifier),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp, end = 16.dp)) {
            // Fix 48 dp-s doboz, hogy a kész (nem kattintható) elemek pipája is ugyanott legyen.
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                Checkbox(checked = isDone, onCheckedChange = onCheck?.let { { _: Boolean -> it() } })
            }
            Column(Modifier.weight(1f).padding(vertical = 12.dp)) {
                Text(
                    text = thought.text,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (isDone) TextDecoration.LineThrough else null,
                    color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = formatTime(LocalContext.current, thought.createdAt),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Banner(text: String, button: String, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(text, color = MaterialTheme.colorScheme.onErrorContainer)
            FilledTonalButton(onClick = onClick, modifier = Modifier.padding(top = 8.dp)) { Text(button) }
        }
    }
}

private val HU = Locale.forLanguageTag("hu-HU")
private val TIME = DateTimeFormatter.ofPattern("HH:mm", HU)
private val DATE_TIME = DateTimeFormatter.ofPattern("MMM d. HH:mm", HU)
private val DATE_YEAR_TIME = DateTimeFormatter.ofPattern("yyyy. MMM d. HH:mm", HU)

/** "ma 14:05", "dec. 9. 18:30" vagy régebbi évben "2025. dec. 9. 18:30". */
private fun formatTime(context: Context, millis: Long): String {
    val zone = ZoneId.systemDefault()
    val time = Instant.ofEpochMilli(millis).atZone(zone)
    val today = LocalDate.now(zone)
    return when {
        time.toLocalDate() == today -> "${context.getString(R.string.today)} ${TIME.format(time)}"
        time.year == today.year -> DATE_TIME.format(time)
        else -> DATE_YEAR_TIME.format(time)
    }
}

private fun isIgnoringBatteryOptimizations(context: Context): Boolean =
    context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)

@SuppressLint("BatteryLife")
private fun requestIgnoreBatteryOptimizations(context: Context) {
    val intent = Intent(AndroidSettings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
        .setData("package:${context.packageName}".toUri())
    runCatching { context.startActivity(intent) }.onFailure {
        // Ha a gyártó letiltotta a közvetlen párbeszédablakot, a teljes listát nyitjuk meg.
        context.startActivity(Intent(AndroidSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }
}

private fun openNotificationSettings(context: Context) {
    context.startActivity(
        Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName),
    )
}
