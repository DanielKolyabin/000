package ru.relabs.kurjer.utils

import android.annotation.SuppressLint
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import timber.log.Timber
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.util.Locale


/**
 * Created by Daniil Kurchanov on 19.08.2019.
 */

object XiaomiUtilities {

    // custom permissions
//    val OP_ACCESS_XIAOMI_ACCOUNT = 10015
//    val OP_AUTO_START = 10008
    const val OP_BACKGROUND_START_ACTIVITY = 10021
    const val OP_POPUPS = 24

    //    val OP_BLUETOOTH_CHANGE = 10002
//    val OP_BOOT_COMPLETED = 10007
//    val OP_DATA_CONNECT_CHANGE = 10003
//    val OP_DELETE_CALL_LOG = 10013
//    val OP_DELETE_CONTACTS = 10012
//    val OP_DELETE_MMS = 10011
//    val OP_DELETE_SMS = 10010
//    val OP_EXACT_ALARM = 10014
//    val OP_GET_INSTALLED_APPS = 10022
//    val OP_GET_TASKS = 10019
//    val OP_INSTALL_SHORTCUT = 10017
//    val OP_NFC = 10016
//    val OP_NFC_CHANGE = 10009
//    val OP_READ_MMS = 10005
//    val OP_READ_NOTIFICATION_SMS = 10018
//    val OP_SEND_MMS = 10004
//    val OP_SERVICE_FOREGROUND = 10023
    const val OP_SHOW_WHEN_LOCKED = 10020
//    val OP_WIFI_CHANGE = 10001
//    val OP_WRITE_MMS = 10006


    fun isMiui(appContext: Context, excludeHyperOS: Boolean = true): Boolean {
        // Check if the device is manufactured by Xiaomi, Redmi, or POCO.
        val brand = Build.BRAND.lowercase()
        if (!setOf("xiaomi", "redmi", "poco").contains(brand)) return false
        // This property is present in both MIUI and HyperOS.
        val isMiui = !getProperty("ro.miui.ui.version.name").isNullOrBlank()

        // This property is exclusive to HyperOS only and isn't present in MIUI.
        val isHyperOS = !getProperty("ro.mi.os.version.name").isNullOrBlank()
        val isGoEdition = isGoLauncherInstalled(appContext)
        return isMiui && (!excludeHyperOS || !isHyperOS) && !isGoEdition
    }

    @SuppressLint("PrivateApi")
    private fun getSystemProperty(key: String): String? {
        try {
            val props = Class.forName("android.os.SystemProperties")
            val result = props.getMethod("get", String::class.java).invoke(null, key) as String
            return result
        } catch (ignore: Exception) {
        }

        return null
    }


    private fun getSystemInfo(context: Context) {
        val androidVersion = Build.VERSION.RELEASE
        val sdkVersion = Build.VERSION.SDK_INT
        val manufacturer = Build.MANUFACTURER
        val model = Build.MODEL
        val device = Build.DEVICE
        val product = Build.PRODUCT
        val hardware = Build.HARDWARE

        // MIUI Version
        val miuiVersion = getSystemProperty("ro.miui.ui.version.name")
        val miuiBuildCode = getSystemProperty("ro.miui.build.number")

        // One UI Version
        val oneUiVersion = getSystemProperty("ro.build.version.oneui")

        // Current Launcher
        val launcherPackage = getLauncherPackage(context)

        // Language and region
        val locale = Locale.getDefault()
        val language = locale.language
        val region = locale.country

        // Power saving mode
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val isPowerSaveMode = powerManager.isPowerSaveMode

        // Log or use the data
        Timber.tag("SystemInfo").d("Android: $androidVersion (SDK: $sdkVersion)")
        Timber.tag("SystemInfo").d("Manufacturer: $manufacturer, Model: $model")
        Timber.tag("SystemInfo").d("Device: $device, Product: $product, Hardware: $hardware")
        Timber.tag("SystemInfo").d("MIUI Version: $miuiVersion, Build Code: $miuiBuildCode")
        Timber.tag("SystemInfo").d("One UI Version: $oneUiVersion")
        Timber.tag("SystemInfo").d("Launcher Package: $launcherPackage")
        Timber.tag("SystemInfo").d("Language: $language, Region: $region")
        Timber.tag("SystemInfo").d("Power Save Mode: $isPowerSaveMode")
    }

    private fun getLauncherPackage(context: Context): String {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME) // Главный экран
        }
        val resolveInfo =
            context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolveInfo?.activityInfo?.packageName
            ?: "Unknown" // Возвращает пакет лаунчера или "Unknown"
    }


    private fun isGoLauncherInstalled(context: Context): Boolean {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val resolveInfos = pm.queryIntentActivities(intent, 0)
        return resolveInfos.any { it.activityInfo.packageName == "com.gogo.launcher" }
    }

    // Private function to get the property value from build.prop.
    private fun getProperty(property: String): String? {
        return try {
            Runtime.getRuntime().exec("getprop $property").inputStream.use { input ->
                BufferedReader(InputStreamReader(input), 1024).readLine()
            }
        } catch (e: IOException) {
            e.printStackTrace()
            null
        }
    }


    fun getPermissionManagerIntent(appContext: Context): Intent {
        val intent = Intent("miui.intent.action.APP_PERM_EDITOR")
        intent.putExtra("extra_package_uid", android.os.Process.myUid())
        intent.putExtra("extra_pkgname", appContext.packageName)
        return intent
    }

    fun isCustomPermissionGranted(appContext: Context, permission: Int): Boolean {
        try {
            val mgr = appContext.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            val m = AppOpsManager::class.java.getMethod(
                "checkOpNoThrow",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                String::class.java
            )
            val result =
                m.invoke(mgr, permission, android.os.Process.myUid(), appContext.packageName) as Int
            return result == AppOpsManager.MODE_ALLOWED
        } catch (x: Exception) {
            //x.logError()
        }

        return true
    }
}