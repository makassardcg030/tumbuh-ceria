package com.example.tumbuhceria.kunci

import android.app.Activity
import android.app.ActivityManager
import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.UserManager
import android.telecom.TelecomManager

class AdminReceiver : DeviceAdminReceiver()

/** Penguncian memakai mode Device Owner. Tanpa mode itu semua fungsi di sini tidak berbuat apa-apa. */
object Pengunci {
    private fun dpm(c: Context) =
        c.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager

    private fun admin(c: Context) = ComponentName(c, AdminReceiver::class.java)

    private fun beranda(c: Context) = ComponentName(c.packageName, "${c.packageName}.kunci.Beranda")

    fun pemilik(c: Context) = dpm(c).isDeviceOwnerApp(c.packageName)

    /** Dipanggil saat pembatasan dinyalakan/dimatikan: cegah mode aman dan paksa berhenti. */
    fun terapkanPembatasan(c: Context, aktif: Boolean) {
        if (!pemilik(c)) return
        val d = dpm(c)
        if (aktif) {
            // Mikrofon untuk latihan ucapkan huruf diizinkan langsung.
            d.setPermissionGrantState(
                admin(c), c.packageName, android.Manifest.permission.RECORD_AUDIO,
                DevicePolicyManager.PERMISSION_GRANT_STATE_GRANTED
            )
        }
        if (aktif) d.addUserRestriction(admin(c), UserManager.DISALLOW_SAFE_BOOT)
        else d.clearUserRestriction(admin(c), UserManager.DISALLOW_SAFE_BOOT)
        if (Build.VERSION.SDK_INT >= 30) {
            d.setUserControlDisabledPackages(admin(c), if (aktif) listOf(c.packageName) else emptyList())
        }
    }

    /** Selama belajar, tombol Home dan HP yang baru menyala langsung menuju layar belajar. */
    fun kunci(activity: Activity) {
        if (!pemilik(activity)) return
        val d = dpm(activity)
        val a = admin(activity)

        // Aplikasi telepon tetap diizinkan agar panggilan masuk dari orang tua bisa dijawab.
        val telepon = (activity.getSystemService(Context.TELECOM_SERVICE) as TelecomManager).defaultDialerPackage
        d.setLockTaskPackages(a, listOfNotNull(activity.packageName, telepon).toTypedArray())
        if (Build.VERSION.SDK_INT >= 28) {
            d.setLockTaskFeatures(a, DevicePolicyManager.LOCK_TASK_FEATURE_GLOBAL_ACTIONS)
        }

        activity.packageManager.setComponentEnabledSetting(
            beranda(activity), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP
        )
        val filter = IntentFilter(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addCategory(Intent.CATEGORY_DEFAULT)
        }
        d.addPersistentPreferredActivity(a, filter, beranda(activity))

        val am = activity.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        if (am.lockTaskModeState == ActivityManager.LOCK_TASK_MODE_NONE) activity.startLockTask()
    }

    fun buka(activity: Activity) {
        if (!pemilik(activity)) return
        val am = activity.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        if (am.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE) activity.stopLockTask()
        lepasBeranda(activity)
    }

    fun lepasBeranda(c: Context) {
        if (!pemilik(c)) return
        dpm(c).clearPackagePersistentPreferredActivities(admin(c), c.packageName)
        c.packageManager.setComponentEnabledSetting(
            beranda(c), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP
        )
    }

    /** Melepas Device Owner supaya aplikasi bisa dihapus. */
    @Suppress("DEPRECATION")
    fun lepasPemilik(c: Context) {
        if (!pemilik(c)) return
        terapkanPembatasan(c, false)
        lepasBeranda(c)
        dpm(c).clearDeviceOwnerApp(c.packageName)
    }
}
