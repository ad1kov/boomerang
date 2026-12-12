package hu.kadam.boomerang.ui

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import hu.kadam.boomerang.R
import hu.kadam.boomerang.app
import hu.kadam.boomerang.core.TimeCode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The small capture window opened from the tile. The keyboard's Enter/Send key saves, shows a short
 * confirmation ("✓ Back in 15 min") and closes; Back or a tap on the dimmed area closes without
 * saving.
 */
class CaptureActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Try to show above the lock screen (also set in the manifest).
        setShowWhenLocked(true)

        // With the background blurred (Android 12+, set in the theme) a lighter dim is enough.
        val blurred = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            windowManager.isCrossWindowBlurEnabled

        setContent {
            BoomerangTheme {
                CaptureScreen(
                    scrimAlpha = if (blurred) 0.25f else 0.45f,
                    onSave = ::save,
                    onCancel = ::finish,
                )
            }
        }
    }

    /** Saves the thought and returns the confirmation to show, or `null` if there was nothing to save. */
    private fun save(text: String): String? {
        val code = TimeCode.parse(text)
        // Nothing to save (empty, or only a time code like "+60"): keep the window open.
        if (code.text.isEmpty()) return null
        // Saved in the app-wide scope so it completes even after the window has closed.
        app.appScope.launch { app.repository.add(text) }

        val firstMinutes = code.firstMinutes ?: app.settings.returnDelayMinutes
        val back = formatCountdown(this, firstMinutes * 60_000L)
        return code.repeatMinutes
            ?.let { getString(R.string.saved_recurring, back, formatDuration(this, it)) }
            ?: getString(R.string.saved, back)
    }
}

@Composable
private fun CaptureScreen(scrimAlpha: Float, onSave: (String) -> String?, onCancel: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    // Once saved: the confirmation shown in place of the text field for a moment before closing.
    var saved by remember { mutableStateOf<String?>(null) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    // Tapping the dimmed background closes the window.
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = scrimAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onCancel,
            )
            // System bars and cutout only, NOT the keyboard (the IME insets would move the box).
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
            .padding(horizontal = 16.dp),
    ) {
        // Fixed position in the upper part of the screen, always above the keyboard. Because it
        // doesn't follow the keyboard, it doesn't jump when the keyboard appears late (lock screen).
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            shadowElevation = 12.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = maxHeight * 0.18f)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                // Taps on the box itself must not close the window.
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            val confirmation = saved
            if (confirmation != null) {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(horizontal = 20.dp),
                ) {
                    Text(
                        confirmation,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else TextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(stringResource(R.string.capture_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Send,
                ),
                keyboardActions = KeyboardActions(onSend = { saved = onSave(text) }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .focusRequester(focusRequester),
            )
        }
    }

    // Focus the field on open so the keyboard comes up.
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboard?.show()
    }

    // After saving: keyboard down, confirmation visible briefly, then close.
    LaunchedEffect(saved) {
        if (saved == null) return@LaunchedEffect
        keyboard?.hide()
        delay(900)
        onCancel()
    }
}
