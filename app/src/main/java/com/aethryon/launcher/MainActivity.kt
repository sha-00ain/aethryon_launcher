package com.aethryon.launcher

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import com.aethryon.launcher.ui.AuthUi
import com.aethryon.launcher.ui.LauncherRoot
import com.aethryon.launcher.ui.MainViewModel
import com.aethryon.launcher.ui.WidgetUi
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity(), WidgetUi, AuthUi {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        vm.widgetUi = this
        vm.authUi = this
        setContent { LauncherRoot(vm) }
    }

    override fun onStart() {
        super.onStart()
        vm.widgets.start()
    }

    override fun onStop() {
        vm.widgets.stop()
        vm.authed = false              // protected areas lock again when the screen is left
        super.onStop()
    }

    override fun onResume() {
        vm.perf.resumeBegin()
        super.onResume()
        vm.refreshPermissions()
        window.decorView.post { vm.perf.resumeEnd() }
    }

    override fun onDestroy() {
        if (vm.widgetUi === this) vm.widgetUi = null   // never leak the activity through the ViewModel
        if (vm.authUi === this) vm.authUi = null
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // HOME pressed while already running: return to the home surface.
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) vm.onHomePressed()
    }

    // ---- authentication (biometric with device-credential fallback) ----
    override fun authenticate(title: String, onResult: (Boolean) -> Unit) {
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if (BiometricManager.from(this).canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) { onResult(false); return }
        val prompt = BiometricPrompt(this, ContextCompat.getMainExecutor(this), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { onResult(true) }
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) { onResult(false) }
        })
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder().setTitle(title).setAllowedAuthenticators(authenticators).build()
        )
    }

    // ---- widget binding / configuration (system flows that need an Activity result) ----
    override fun requestBind(id: Int, provider: ComponentName) {
        val i = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
        try { startActivityForResult(i, MainViewModel.REQ_BIND) }
        catch (e: Exception) { vm.onWidgetResult(MainViewModel.REQ_BIND, Activity.RESULT_CANCELED) }
    }

    override fun requestConfigure(id: Int) {
        try { vm.widgets.configure(this, id, MainViewModel.REQ_CONFIG) }
        catch (e: Exception) { vm.onWidgetResult(MainViewModel.REQ_CONFIG, Activity.RESULT_CANCELED) }
    }

    @Deprecated("Required by AppWidgetHost configure/bind flows")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == MainViewModel.REQ_BIND || requestCode == MainViewModel.REQ_CONFIG) vm.onWidgetResult(requestCode, resultCode)
    }
}
