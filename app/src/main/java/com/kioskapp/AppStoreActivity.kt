package com.kioskapp

import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class AppStoreActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_appstore)

        tvStatus = findViewById(R.id.tvStatus)

        findViewById<Button>(R.id.btnInstallSampleApp).setOnClickListener {
            tvStatus.text = "Status: Baixando..."
            // URL de exemplo para um APK pequeno. Substitua pelos seus APKs reais.
            val apkUrl = "https://f-droid.org/F-Droid.apk" 
            downloadAndInstallApk(apkUrl)
        }
    }

    private fun downloadAndInstallApk(apkUrl: String) {
        thread {
            try {
                val url = URL(apkUrl)
                val connection = url.openConnection() as HttpURLConnection
                connection.connect()

                val file = File(cacheDir, "temp_app.apk")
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
                    tvStatus.text = "Status: Instalando silenciosamente..."
                    installApkSilently(file)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Handler(Looper.getMainLooper()).post {
                    tvStatus.text = "Status: Erro ao baixar (${e.message})"
                }
            }
        }
    }

    private fun installApkSilently(apkFile: File) {
        try {
            val packageInstaller = packageManager.packageInstaller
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

            // Dispara a instalação
            val intent = Intent("com.kioskapp.INSTALL_COMPLETE")
            val pendingIntent = PendingIntent.getBroadcast(
                this,
                sessionId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            
            session.commit(pendingIntent.intentSender)
            
            tvStatus.text = "Status: Instalação iniciada. O App vai aparecer no seu Launcher."

        } catch (e: Exception) {
            e.printStackTrace()
            tvStatus.text = "Status: Erro ao instalar (${e.message})"
        }
    }
}
