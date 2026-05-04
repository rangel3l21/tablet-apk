package com.kioskapp

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.os.UserManager
import android.util.Log

class PolicyManager(private val context: Context) {

    private val dpm: DevicePolicyManager = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    private val adminComponent: ComponentName = ComponentName(context, AdminReceiver::class.java)
    private val prefs = LocalPreferences(context)

    fun isDeviceOwner(): Boolean {
        return dpm.isDeviceOwnerApp(context.packageName)
    }

    fun applyPolicies() {
        if (!isDeviceOwner()) return

        // 1. Ocultar apps base (Configurações e Play Store)
        setAppHidden("com.android.settings", true)
        setAppHidden("com.android.vending", true)

        // 2. Ocultar apps bloqueados vindos do banco de dados
        val blockedApps = prefs.getBlockedApps()
        for (pkg in blockedApps) {
            setAppHidden(pkg, true)
        }

        // 3. Restrições do Android (sem modo de segurança, sem resetar)
        dpm.addUserRestriction(adminComponent, UserManager.DISALLOW_FACTORY_RESET)
        dpm.addUserRestriction(adminComponent, UserManager.DISALLOW_SAFE_BOOT)
        dpm.addUserRestriction(adminComponent, UserManager.DISALLOW_CONFIG_BLUETOOTH)
    }

    fun unhidePlayStore() {
        if (!isDeviceOwner()) return
        setAppHidden("com.android.vending", false)
    }

    fun unhideSettings() {
        if (!isDeviceOwner()) return
        setAppHidden("com.android.settings", false)
    }

    fun setUninstallBlocked(packageName: String, blocked: Boolean) {
        if (!isDeviceOwner()) return
        try {
            dpm.setUninstallBlocked(adminComponent, packageName, blocked)
            Log.d("Policy", "Uninstall Blocked for $packageName: $blocked")
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun setAppHidden(packageName: String, hidden: Boolean) {
        try {
            dpm.setApplicationHidden(adminComponent, packageName, hidden)
            Log.d("Policy", "App $packageName hidden=$hidden")
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
