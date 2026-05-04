package com.kioskapp

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

object InstallQueueManager {
    private val queue = mutableListOf<String>()
    private var isProcessing = false
    private lateinit var context: Context
    private var statusCallback: ((String) -> Unit)? = null

    fun init(ctx: Context) {
        context = ctx.applicationContext
    }

    fun setCallback(callback: (String) -> Unit) {
        statusCallback = callback
    }

    fun addAllToQueue(urls: Set<String>) {
        queue.addAll(urls)
        processQueue()
    }

    fun onInstallComplete() {
        Log.d("Queue", "Instalação finalizada, indo para o próximo.")
        isProcessing = false
        processQueue()
    }

    private fun processQueue() {
        if (isProcessing || queue.isEmpty()) {
            if (queue.isEmpty() && !isProcessing) {
                statusCallback?.invoke("Fila concluída.")
            }
            return
        }
        
        isProcessing = true
        val urlToDownload = queue.removeAt(0)
        statusCallback?.invoke("Baixando: $urlToDownload")
        
        thread {
            try {
                val url = URL(urlToDownload)
                val connection = url.openConnection() as HttpURLConnection
                connection.connect()

                val file = File(context.cacheDir, "temp_queue_app.apk")
                val inputStream: InputStream = connection.inputStream
                val outputStream = FileOutputStream(file)

                val buffer = ByteArray(1024)
                var bytesRead: Int
                while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                    outputStream.write(buffer, 0, bytesRead)
                }

                outputStream.close()
                inputStream.close()

                Handler(Looper.getMainLooper()).post {
                    statusCallback?.invoke("Instalando silenciosamente...")
                    installApkSilently(file)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Handler(Looper.getMainLooper()).post {
                    statusCallback?.invoke("Erro ao baixar: ${e.message}")
                    onInstallComplete() // Falhou, mas vai pro próximo
                }
            }
        }
    }

    private fun installApkSilently(apkFile: File) {
        try {
            val packageInstaller = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            val sessionId = packageInstaller.createSession(params)
            val session = packageInstaller.openSession(sessionId)

            val out = session.openWrite("package", 0, -1)
            val inputStream = apkFile.inputStream()
            val buffer = ByteArray(65536)
            var c: Int
            while (inputStream.read(buffer).also { c = it } != -1) {
                out.write(buffer, 0, c)
            }
            session.fsync(out)
            inputStream.close()
            out.close()

            val intent = Intent(context, InstallReceiver::class.java)
            intent.action = "com.kioskapp.INSTALL_COMPLETE"
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                sessionId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            
            session.commit(pendingIntent.intentSender)
        } catch (e: Exception) {
            e.printStackTrace()
            onInstallComplete() // erro na instalação, vai pro próximo
        }
    }
}
