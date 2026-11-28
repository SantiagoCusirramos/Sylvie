package com.sylvie.app.data.repository

import android.content.Context
import android.util.Log
import com.sylvie.app.data.database.DatabaseHelper

class LocalRepository(context: Context) {

    private val dbHelper = DatabaseHelper(context)
    private val TAG = "LocalRepository"

    init {
        try {
            val db = dbHelper.writableDatabase
            Log.d(TAG, "Base de datos creada/abierta correctamente")
        } catch (e: Exception) {
            Log.e(TAG, "Error al crear la base de datos: ${e.message}")
        }
    }

    // ========== USUARIO ==========
    fun guardarUsuario(serverId: Long, nombre: String, email: String) = dbHelper.guardarUsuario(serverId, nombre, email)
    fun obtenerUsuario() = dbHelper.obtenerUsuario()
    fun limpiarUsuario() = dbHelper.limpiarUsuario()

    // ========== PRODUCTO ==========
    fun guardarProducto(codigoBarras: String, nombre: String, marca: String? = null, categoria: String? = null) =
        dbHelper.guardarProducto(codigoBarras, nombre, marca, categoria)

    fun existeProductoLocal(codigoBarras: String): Boolean = dbHelper.existeProductoLocal(codigoBarras)

    fun obtenerProducto(codigoBarras: String) = dbHelper.obtenerProducto(codigoBarras)

    fun obtenerTodosProductos() = dbHelper.obtenerTodosProductos()

    // ========== INGREDIENTES ==========
    fun guardarIngrediente(codigoBarras: String, nombre: String, nivelRiesgo: String) =
        dbHelper.guardarIngrediente(codigoBarras, nombre, nivelRiesgo)

    fun reemplazarIngredientes(codigoBarras: String, ingredientes: List<Pair<String, String>>) =
        dbHelper.reemplazarIngredientes(codigoBarras, ingredientes)

    fun obtenerIngredientes(codigoBarras: String) = dbHelper.obtenerIngredientes(codigoBarras)

    fun obtenerTodosIngredientes() = dbHelper.obtenerTodosIngredientes()

    // ========== ANALISIS ==========
    fun guardarAnalisis(
        codigoBarras: String,
        puntuacion: Int,
        clasificacion: String,
        mensaje: String? = null,
        sincronizado: Int = 0
    ) = dbHelper.guardarAnalisis(codigoBarras, puntuacion, clasificacion, mensaje, sincronizado)

    fun obtenerAnalisisPorProducto(codigoBarras: String) = dbHelper.obtenerAnalisisPorProducto(codigoBarras)

    fun obtenerTodosAnalisis() = dbHelper.obtenerTodosAnalisis()

    fun obtenerAnalisisPendientes() = dbHelper.obtenerAnalisisPendientes()

    fun marcarAnalisisSincronizado(id: Long) = dbHelper.marcarAnalisisSincronizado(id)

    // ========== RECOMENDACION ==========
    fun guardarRecomendacion(codigoBarras: String, resultado: String, motivo: String? = null) =
        dbHelper.guardarRecomendacion(codigoBarras, resultado, motivo)

    fun obtenerRecomendaciones() = dbHelper.obtenerRecomendaciones()
}