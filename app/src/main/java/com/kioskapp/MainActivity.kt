package com.kioskapp

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var policyManager: PolicyManager
    private lateinit var dbManager: DatabaseManager
    private lateinit var prefs: LocalPreferences
    private lateinit var tvStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        policyManager = PolicyManager(this)
        dbManager = DatabaseManager()
        prefs = LocalPreferences(this)
        InstallQueueManager.init(this)

        tvStatus = findViewById(R.id.tvStatus)

        InstallQueueManager.setCallback { status ->
            runOnUiThread {
                tvStatus.text = status
            }
        }

        // Aplica politicas salvas caso o app seja aberto
        if (policyManager.isDeviceOwner()) {
            policyManager.applyPolicies()
        }

        findViewById<Button>(R.id.btnUpdate).setOnClickListener {
            if (!policyManager.isDeviceOwner()) {
                Toast.makeText(this, "Não é Device Owner via ADB. Regras ignoradas.", Toast.LENGTH_LONG).show()
            }
            tvStatus.text = "Conectando ao banco de dados..."
            dbManager.fetchConfigurations(object : DatabaseManager.SyncCallback {
                override fun onSuccess(blockedApps: Set<String>, availableApps: Set<String>) {
                    runOnUiThread {
                        tvStatus.text = "Dados recebidos. Ocultando apps..."
                        // Salva as listas no SharedPreferences
                        prefs.saveBlockedApps(blockedApps)
                        prefs.saveAvailableApps(availableApps)
                        
                        // Oculta os indesejados
                        policyManager.applyPolicies()

                        // Adiciona as URLs de download na Fila
                        tvStatus.text = "Iniciando fila de downloads..."
                        InstallQueueManager.addAllToQueue(availableApps)
                    }
                }

                override fun onError(error: String) {
                    runOnUiThread {
                        tvStatus.text = "Erro: $error"
                    }
                }
            })
        }

        findViewById<Button>(R.id.btnPlayStore).setOnClickListener {
            showPasswordDialog {
                policyManager.unhidePlayStore()
                try {
                    val intent = packageManager.getLaunchIntentForPackage("com.android.vending")
                    if (intent != null) {
                        startActivity(intent)
                    } else {
                        Toast.makeText(this, "Play Store não encontrada", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        findViewById<Button>(R.id.btnSettings).setOnClickListener {
            showPasswordDialog {
                policyManager.unhideSettings()
                startActivity(Intent(Settings.ACTION_SETTINGS))
            }
        }
    }

    private fun showPasswordDialog(onSuccess: () -> Unit) {
        val input = EditText(this)
        input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD

        AlertDialog.Builder(this)
            .setTitle("Acesso Restrito")
            .setMessage("Digite a senha do administrador:")
            .setView(input)
            .setPositiveButton("Desbloquear") { _, _ ->
                if (input.text.toString() == "1234") {
                    onSuccess()
                } else {
                    Toast.makeText(this, "Senha incorreta", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
