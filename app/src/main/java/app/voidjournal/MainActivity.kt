package app.voidjournal

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import app.voidjournal.data.Mode
import app.voidjournal.ui.EditorScreen
import app.voidjournal.ui.HomeScreen
import app.voidjournal.ui.LockScreen
import app.voidjournal.ui.SettingsScreen
import app.voidjournal.ui.VoidColors
import app.voidjournal.ui.VoidTheme

class MainActivity : FragmentActivity() {
    private val vm: JournalViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Pure black bars + edge-to-edge: on the S25's AMOLED panel black pixels are off,
        // so the UI floats on the glass and costs almost no power.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        applyPrivacy()
        app.voidjournal.ui.Haptics.enabled = vm.hapticsEnabled
        if (savedInstanceState == null) handleIntent(intent)

        setContent {
            VoidTheme {
                Box(Modifier.fillMaxSize().background(VoidColors.Black)) {
                    if (vm.locked) {
                        LockScreen(onUnlock = ::unlock)
                    } else {
                        BackHandler(enabled = vm.screen != Screen.Home) { vm.screen = Screen.Home }
                        AnimatedContent(
                            targetState = vm.screen,
                            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                            label = "screen",
                        ) { s ->
                            when (s) {
                                Screen.Home -> HomeScreen(vm)
                                is Screen.Editor -> EditorScreen(vm, s.id)
                                Screen.Settings -> SettingsScreen(vm, onToggleLock = ::toggleLock)
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    override fun onStop() {
        super.onStop()
        if (vm.lockEnabled && !isChangingConfigurations) vm.locked = true
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == ACTION_NEW) {
            Mode.from(intent.getStringExtra("mode"))?.let { vm.openNew(it) }
        }
    }

    /** With the lock on, the Recents thumbnail is blanked (screenshots still work). */
    private fun applyPrivacy() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) setRecentsScreenshotEnabled(!vm.lockEnabled)
    }

    private val authenticators = BIOMETRIC_STRONG or DEVICE_CREDENTIAL

    private fun canAuth() =
        BiometricManager.from(this).canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS

    private fun prompt(title: String, onOk: () -> Unit) {
        val p = BiometricPrompt(this, ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onOk()
            })
        p.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle("Fingerprint or screen lock")
                .setAllowedAuthenticators(authenticators)
                .build()
        )
    }

    private fun unlock() {
        if (!canAuth()) { vm.locked = false; return }
        prompt("Unlock Void") { vm.locked = false }
    }

    private fun toggleLock() {
        if (vm.lockEnabled) {
            prompt("Turn off lock") { vm.setLock(false); applyPrivacy() }
        } else if (!canAuth()) {
            Toast.makeText(this, "Set up a fingerprint or screen lock first", Toast.LENGTH_LONG).show()
        } else {
            prompt("Turn on lock") { vm.setLock(true); applyPrivacy() }
        }
    }

    companion object { const val ACTION_NEW = "app.voidjournal.NEW" }
}
