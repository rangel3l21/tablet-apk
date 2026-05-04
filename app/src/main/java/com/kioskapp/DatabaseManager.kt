package com.kioskapp

import android.util.Log
import java.sql.Connection
import java.sql.DriverManager
import kotlin.concurrent.thread

class DatabaseManager {

    // Credenciais do Supabase passadas por você
    private val url = "jdbc:postgresql://db.ckrrypxymijilztdbkmt.supabase.co:5432/postgres"
    private val user = "postgres"
    private val pass = "2026pjtTI*"

    interface SyncCallback {
        fun onSuccess(blockedApps: Set<String>, availableApps: Set<String>)
        fun onError(error: String)
    }

    fun fetchConfigurations(callback: SyncCallback) {
        thread {
            var connection: Connection? = null
            try {
                // Carrega o driver JDBC do PostgreSQL
                Class.forName("org.postgresql.Driver")
                connection = DriverManager.getConnection(url, user, pass)

                val blockedApps = mutableSetOf<String>()
                val availableApps = mutableSetOf<String>()

                // Buscar aplicativos que devem ser ocultos do aluno
                try {
                    val stmt1 = connection.createStatement()
                    // Tabela hipotética "apk_bloqueados" com coluna "package_name"
                    val rs1 = stmt1.executeQuery("SELECT package_name FROM apk_bloqueados")
                    while (rs1.next()) {
                        blockedApps.add(rs1.getString("package_name"))
                    }
                    rs1.close()
                    stmt1.close()
                } catch (e: Exception) {
                    Log.e("DB", "Erro na tabela apk_bloqueados: ${e.message}")
                }

                // Buscar aplicativos que devem ser instalados
                try {
                    val stmt2 = connection.createStatement()
                    // Tabela hipotética "apk_disponiveis" com coluna "url_download"
                    val rs2 = stmt2.executeQuery("SELECT url_download FROM apk_disponiveis")
                    while (rs2.next()) {
                        availableApps.add(rs2.getString("url_download"))
                    }
                    rs2.close()
                    stmt2.close()
                } catch (e: Exception) {
                    Log.e("DB", "Erro na tabela apk_disponiveis: ${e.message}")
                }

                callback.onSuccess(blockedApps, availableApps)

            } catch (e: Exception) {
                e.printStackTrace()
                callback.onError(e.message ?: "Erro ao conectar no Supabase via JDBC.")
            } finally {
                connection?.close()
            }
        }
    }
}
