package com.kioskapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == "com.kioskapp.INSTALL_COMPLETE") {
            Log.d("Install", "Instalação do APK concluída!")
            // Chama o próximo da fila
            InstallQueueManager.onInstallComplete()
        }
    }
}
