package com.zenkit.health

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.mutableIntStateOf
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.zenkit.health.ui.HealthApp
import com.zenkit.health.ui.HealthViewModel
import com.zenkit.health.widget.HealthWidgetProvider
import java.io.ByteArrayOutputStream
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private val container get() = (application as HealthApplication).container
    private val openTodaySignal = mutableIntStateOf(0)

    private val viewModel: HealthViewModel by viewModels {
        HealthViewModel.factory(container)
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onPermissionResult(granted)
        if (granted) requestNotificationPermissionIfNeeded()
    }

    // Android 13+ 通知权限：在用户授予计步权限后顺带请求一次，结果不阻塞计步，拒绝时仅不发送达成通知。
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    // 导出 / 导入本地备份：经由系统文件选择器，不申请存储权限，不联网。
    private val exportBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        val ok = runCatching {
            val text = viewModel.exportBackup()
            val stream = contentResolver.openOutputStream(uri, "wt")
                ?: contentResolver.openOutputStream(uri, "w")
                ?: error("backup output stream unavailable")
            stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
        }.isSuccess
        viewModel.notifyBackupExported(ok)
    }

    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        val text = runCatching { readBackupText(uri) }.getOrNull()
        viewModel.importBackup(text)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handleOpenIntent(intent)
        setContent {
            HealthApp(
                viewModel = viewModel,
                onRequestPermission = ::requestStepPermission,
                onOpenSystemSettings = ::openAppSettings,
                onExportBackup = ::requestExportBackup,
                onImportBackup = ::requestImportBackup,
                openTodaySignal = openTodaySignal.intValue,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOpenIntent(intent)
    }

    /** 小组件点击携带 EXTRA_OPEN_TODAY 时切回今日页（无论应用停在哪个 Tab）。 */
    private fun handleOpenIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(HealthWidgetProvider.EXTRA_OPEN_TODAY, false) == true) {
            openTodaySignal.intValue++
            intent.removeExtra(HealthWidgetProvider.EXTRA_OPEN_TODAY)
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppForegrounded(hasStepPermission())
    }

    override fun onStop() {
        super.onStop()
        viewModel.onAppBackgrounded()
    }

    private fun hasStepPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true
        return checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun requestStepPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        } else {
            viewModel.onPermissionResult(true)
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        runCatching { notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
    }

    private fun requestExportBackup() {
        runCatching {
            exportBackupLauncher.launch("zenkit-health-backup-${LocalDate.now()}.txt")
        }.onFailure { viewModel.notifyBackupExported(false) }
    }

    private fun requestImportBackup() {
        runCatching {
            importBackupLauncher.launch(arrayOf("text/plain", "text/*", "application/octet-stream"))
        }.onFailure { viewModel.importBackup(null) }
    }

    /** 读取备份文件文本；超过上限或流不可用时返回 null，按无效备份处理。 */
    private fun readBackupText(uri: Uri): String? {
        val input = contentResolver.openInputStream(uri) ?: return null
        return input.use { stream ->
            val buffer = ByteArrayOutputStream()
            val chunk = ByteArray(8 * 1024)
            while (true) {
                val read = stream.read(chunk)
                if (read < 0) break
                if (buffer.size() + read > MAX_BACKUP_BYTES) return null
                buffer.write(chunk, 0, read)
            }
            String(buffer.toByteArray(), Charsets.UTF_8)
        }
    }

    private fun openAppSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:$packageName"),
        )
        runCatching { startActivity(intent) }
    }

    private companion object {
        const val MAX_BACKUP_BYTES = 512 * 1024
    }
}
