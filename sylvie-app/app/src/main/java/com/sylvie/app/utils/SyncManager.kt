package com.sylvie.app.utils

import android.content.Context
import android.util.Log
import com.sylvie.app.data.api.RetrofitInstance
import com.sylvie.app.data.database.DatabaseHelper
import com.sylvie.app.data.models.AnalisisRequest
import com.sylvie.app.data.models.AnalisisResponse
import com.sylvie.app.data.models.RecomendacionRequest
import com.sylvie.app.data.repository.LocalRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

class SyncManager(private val context: Context) {

    private val localRepository = LocalRepository(context)
    private val TAG = "SyncManager"

    suspend fun sincronizarAnalisisPendientes() {
        withContext(Dispatchers.IO) {
            try {
                // Verificar conectividad
                if (!RetrofitInstance.isNetworkAvailable(context)) {
                    Log.d(TAG, "Sin conexión a internet. Sincronización diferida.")
                    return@withContext
                }

                val pendientes = localRepository.obtenerAnalisisPendientes()
                if (pendientes.isEmpty()) {
                    Log.d(TAG, "No hay análisis pendientes de sincronizar")
                    return@withContext
                }

                Log.d(TAG, "Sincronizando ${pendientes.size} análisis pendientes")

                for (analisis in pendientes) {
                    val id = analisis[DatabaseHelper.COLUMN_ID] as Long
                    val codigoBarras = analisis[DatabaseHelper.COLUMN_CODIGO_BARRAS] as String
                    val puntuacion = analisis[DatabaseHelper.COLUMN_PUNTUACION] as Long
                    val clasificacion = analisis[DatabaseHelper.COLUMN_CLASIFICACION] as String
                    val mensaje = analisis[DatabaseHelper.COLUMN_MENSAJE] as? String ?: ""

                    try {
                        // Intentar enviar al servidor
                        val request = AnalisisRequest(codigoBarras)
                        val response = RetrofitInstance.api.guardarAnalisisRemoto(request)

                        if (response.isSuccessful) {
                            // Marcar como sincronizado
                            localRepository.marcarAnalisisSincronizado(id)
                            Log.d(TAG, "Análisis $codigoBarras sincronizado correctamente")
                        } else {
                            Log.e(TAG, "Error al sincronizar $codigoBarras: ${response.code()}")
                        }
                    } catch (e: IOException) {
                        Log.e(TAG, "Error de red al sincronizar $codigoBarras: ${e.message}")
                        break // Salir si no hay conexión
                    } catch (e: HttpException) {
                        Log.e(TAG, "Error HTTP al sincronizar $codigoBarras: ${e.code()}")
                    } catch (e: Exception) {
                        Log.e(TAG, "Error al sincronizar $codigoBarras: ${e.message}")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error en sincronización: ${e.message}")
            }
        }
    }

    // Función para sincronizar recomendaciones pendientes
    suspend fun sincronizarRecomendacionesPendientes(usuarioId: Long) {
        withContext(Dispatchers.IO) {
            try {
                if (!RetrofitInstance.isNetworkAvailable(context)) {
                    Log.d(TAG, "Sin conexión a internet. Sincronización de recomendaciones diferida.")
                    return@withContext
                }

                val recomendaciones = localRepository.obtenerRecomendaciones()
                if (recomendaciones.isEmpty()) {
                    return@withContext
                }

                // Las recomendaciones se generan en el servidor, 
                // aquí solo verificamos si hay pendientes
                Log.d(TAG, "Verificando recomendaciones pendientes")
            } catch (e: Exception) {
                Log.e(TAG, "Error en sincronización de recomendaciones: ${e.message}")
            }
        }
    }
}
