package io.legado.app.help

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import io.legado.app.R
import io.legado.app.utils.toastOnUi
import splitties.init.appCtx
import java.io.File
import java.io.FileOutputStream

/**
 * Created by GKF on 2018/2/27.
 * 更换图标
 */
object LauncherIconHelp {
    private const val launcherComponentPrefix = "io.legado.app.ui.welcome"
    private val packageManager: PackageManager = appCtx.packageManager
    private val defaultComponentName =
        ComponentName(appCtx, "$launcherComponentPrefix.WelcomeActivity")
    private val componentNames = (1..7).mapTo(arrayListOf()) { index ->
        ComponentName(appCtx, "$launcherComponentPrefix.Launcher$index")
    }

    fun changeIcon(icon: String?) {
        if (icon.isNullOrEmpty()) return
        if (Build.VERSION.SDK_INT < 26) {
            appCtx.toastOnUi(R.string.change_icon_error)
            return
        }
        var hasEnabled = false
        componentNames.forEach {
            if (icon.equals(it.className.substringAfterLast("."), true)) {
                hasEnabled = true
                //启用
                packageManager.setComponentEnabledSetting(
                    it,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            } else {
                //禁用
                packageManager.setComponentEnabledSetting(
                    it,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
        if (hasEnabled) {
            packageManager.setComponentEnabledSetting(
                defaultComponentName,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        } else {
            packageManager.setComponentEnabledSetting(
                defaultComponentName,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
        }
    }
}

/**
 * 用户自主上传的自定义图标。
 * Android 不允许运行时把任意图片直接写入桌面启动器 Activity 的图标资源，
 * 因此保存为应用内部图片，供「切换图标」选择、外观预览，并可生成带该图片的桌面快捷方式。
 */
object CustomLauncherIcon {
    const val VALUE = "custom_launcher_icon"
    private const val FILE_NAME = "custom_launcher_icon.png"
    private const val SHORTCUT_ID = "custom_launcher_icon_shortcut"
    private const val TARGET_SIZE = 512

    val file: File get() = File(appCtx.filesDir, FILE_NAME)

    fun loadBitmap(): Bitmap? = runCatching {
        file.takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }
    }.getOrNull()

    fun save(context: Context, uri: Uri): Boolean = runCatching {
        val source = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it)
        } ?: return false
        val side = minOf(source.width, source.height)
        val x = (source.width - side) / 2
        val y = (source.height - side) / 2
        val cropped = Bitmap.createBitmap(source, x, y, side, side)
        val scaled = if (side == TARGET_SIZE) cropped else {
            Bitmap.createScaledBitmap(cropped, TARGET_SIZE, TARGET_SIZE, true)
        }
        FileOutputStream(file).use { out ->
            scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        if (scaled !== cropped && !cropped.isRecycled) cropped.recycle()
        if (scaled !== source && !source.isRecycled) source.recycle()
        true
    }.getOrDefault(false)

    fun requestPinShortcut(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return
        val bitmap = loadBitmap() ?: return
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: return
        val manager = context.getSystemService(ShortcutManager::class.java) ?: return
        if (!manager.isRequestPinShortcutSupported) {
            context.toastOnUi(R.string.custom_icon_saved)
            return
        }
        val shortcut = ShortcutInfo.Builder(context, SHORTCUT_ID)
            .setShortLabel(context.getString(R.string.app_name))
            .setLongLabel(context.getString(R.string.app_name))
            .setIcon(Icon.createWithBitmap(bitmap))
            .setIntent(launchIntent)
            .build()
        runCatching { manager.requestPinShortcut(shortcut, null) }
    }
}
