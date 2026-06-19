package com.sylvie.app.utils

import android.content.Context
import android.util.Log
import com.sylvie.app.data.api.RetrofitInstance
import com.sylvie.app.data.database.DatabaseHelper
import com.sylvie.app.data.models.AnalisisRequest
import com.sylvie.app.data.repository.LocalRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SyncManager(private val context: Context) {

    private val localRepository = LocalRepository(context)
    private val TAG = "SyncManager"

    suspend fun sincronizarAnalisisPendientes() {
        withContext(Dispatchers.IO) {
            try {
                val pendientes = localRepository.obtenerAnalisisPendientes()
                if (pendientes.isEmpty()) {
                    Log.d(TAG, "No hay análisis pendientes de sincronizar")
                    return@withContext
                }

                Log.d(TAG, "Sincronizando ${pendientes.size} análisis pendientes")

                for (analisis in pendientes) {
                    val codigoBarras = analisis[DatabaseHelper.COLUMN_CODIGO_BARRAS] as String
                    val request = AnalisisRequest(codigoBarras)
                    
                    try {
                        val response = RetrofitInstance.api.guardarAnalisisRemoto(request)
                        if (response.isSuccessful) {
                            val id = analisis[DatabaseHelper.COLUMN_ID] as Long
                            localRepository.marcarAnalisisSincronizado(id)
                            Log.d(TAG, "Análisis $codigoBarras sincronizado correctamente")
                        } else {
                            Log.e(TAG, "Error al sincronizar $codigoBarras: ${response.code()}")
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error al sincronizar $codigoBarras: ${e.message}")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error en sincronización: ${e.message}")
            }
        }
    }
}
