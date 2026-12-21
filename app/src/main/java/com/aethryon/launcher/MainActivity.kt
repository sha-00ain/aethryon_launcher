package com.aethryon.launcher

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.aethryon.launcher.ui.LauncherRoot
import com.aethryon.launcher.ui.MainViewModel
import com.aethryon.launcher.ui.WidgetUi
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity(), WidgetUi {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        vm.widgetUi = this
        setContent { LauncherRoot(vm) }
    }

    override fun onStart() {
        super.onStart()
        vm.widgets.start()
    }

    override fun onStop() {
        vm.widgets.stop()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        vm.refreshPermissions()
    }

    override fun onDestroy() {
        if (vm.widgetUi === this) vm.widgetUi = null   // do not leak the activity through the ViewModel
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // HOME pressed while already running: return to the home surface.
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) vm.onHomePressed()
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
