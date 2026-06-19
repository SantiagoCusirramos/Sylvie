package com.sylvie.app.data.database

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "sylvie_local.db"
        private const val DATABASE_VERSION = 2  // Versión actualizada

        // Tablas
        const val TABLE_USUARIO = "usuario"
        const val TABLE_PRODUCTO = "producto"
        const val TABLE_ANALISIS = "analisis"
        const val TABLE_RECOMENDACION = "recomendacion"

        // Columnas comunes
        const val COLUMN_ID = "id"
        const val COLUMN_FECHA = "fecha"

        // Tabla Usuario
        const val COLUMN_NOMBRE = "nombre"
        const val COLUMN_EMAIL = "email"
        const val COLUMN_SERVER_ID = "server_id"

        // Tabla Producto
        const val COLUMN_CODIGO_BARRAS = "codigo_barras"
        const val COLUMN_NOMBRE_PRODUCTO = "nombre"
        const val COLUMN_MARCA = "marca"
        const val COLUMN_CATEGORIA = "categoria"

        // Tabla Analisis
        const val COLUMN_PUNTUACION = "puntuacion"
        const val COLUMN_CLASIFICACION = "clasificacion"
        const val COLUMN_MENSAJE = "mensaje"
        const val COLUMN_SINCRONIZADO = "sincronizado"

        // Tabla Recomendacion
        const val COLUMN_RESULTADO = "resultado"
        const val COLUMN_MOTIVO = "motivo"
    }

    override fun onCreate(db: SQLiteDatabase) {
        // Tabla Usuario
        val createUsuarioTable = """
            CREATE TABLE $TABLE_USUARIO (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_SERVER_ID INTEGER UNIQUE,
                $COLUMN_NOMBRE TEXT NOT NULL,
                $COLUMN_EMAIL TEXT NOT NULL UNIQUE
            )
        """.trimIndent()

        // Tabla Producto
        val createProductoTable = """
            CREATE TABLE $TABLE_PRODUCTO (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_CODIGO_BARRAS TEXT NOT NULL UNIQUE,
                $COLUMN_NOMBRE_PRODUCTO TEXT NOT NULL,
                $COLUMN_MARCA TEXT,
                $COLUMN_CATEGORIA TEXT,
                $COLUMN_FECHA INTEGER DEFAULT (strftime('%s', 'now'))
            )
        """.trimIndent()

        // Tabla Analisis
        val createAnalisisTable = """
            CREATE TABLE $TABLE_ANALISIS (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_CODIGO_BARRAS TEXT NOT NULL,
                $COLUMN_PUNTUACION INTEGER NOT NULL,
                $COLUMN_CLASIFICACION TEXT NOT NULL,
                $COLUMN_MENSAJE TEXT,
                $COLUMN_FECHA INTEGER DEFAULT (strftime('%s', 'now')),
                $COLUMN_SINCRONIZADO INTEGER DEFAULT 0,
                FOREIGN KEY ($COLUMN_CODIGO_BARRAS) REFERENCES $TABLE_PRODUCTO($COLUMN_CODIGO_BARRAS)
            )
        """.trimIndent()

        // Tabla Recomendacion
        val createRecomendacionTable = """
            CREATE TABLE $TABLE_RECOMENDACION (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_CODIGO_BARRAS TEXT NOT NULL,
                $COLUMN_RESULTADO TEXT NOT NULL,
                $COLUMN_MOTIVO TEXT,
                $COLUMN_FECHA INTEGER DEFAULT (strftime('%s', 'now')),
                $COLUMN_SINCRONIZADO INTEGER DEFAULT 0,
                FOREIGN KEY ($COLUMN_CODIGO_BARRAS) REFERENCES $TABLE_PRODUCTO($COLUMN_CODIGO_BARRAS)
            )
        """.trimIndent()

        db.execSQL(createUsuarioTable)
        db.execSQL(createProductoTable)
        db.execSQL(createAnalisisTable)
        db.execSQL(createRecomendacionTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_RECOMENDACION")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_ANALISIS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_PRODUCTO")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_USUARIO")
        onCreate(db)
    }

    private fun cursorToMap(cursor: Cursor): Map<String, Any> {
        val result = mutableMapOf<String, Any>()
        for (i in 0 until cursor.columnCount) {
            val columnName = cursor.getColumnName(i)
            when (cursor.getType(i)) {
                Cursor.FIELD_TYPE_INTEGER -> result[columnName] = cursor.getLong(i)
                Cursor.FIELD_TYPE_FLOAT -> result[columnName] = cursor.getDouble(i)
                Cursor.FIELD_TYPE_STRING -> result[columnName] = cursor.getString(i)
                else -> result[columnName] = cursor.getString(i)
            }
        }
        return result
    }

    private fun cursorToList(cursor: Cursor): List<Map<String, Any>> {
        val list = mutableListOf<Map<String, Any>>()
        while (cursor.moveToNext()) {
            list.add(cursorToMap(cursor))
        }
        return list
    }

    // ========== USUARIO ==========
    fun guardarUsuario(serverId: Long, nombre: String, email: String): Boolean {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_SERVER_ID, serverId)
            put(COLUMN_NOMBRE, nombre)
            put(COLUMN_EMAIL, email)
        }
        return db.insert(TABLE_USUARIO, null, values) != -1L
    }

    fun obtenerUsuario(): Map<String, Any>? {
        val db = readableDatabase
        val cursor = db.query(TABLE_USUARIO, null, null, null, null, null, null)
        return if (cursor.moveToFirst()) {
            val result = cursorToMap(cursor)
            cursor.close()
            result
        } else {
            cursor.close()
            null
        }
    }

    fun limpiarUsuario() {
        val db = writableDatabase
        db.delete(TABLE_USUARIO, null, null)
    }

    // ========== PRODUCTO ==========
    fun guardarProducto(codigoBarras: String, nombre: String, marca: String?, categoria: String?): Boolean {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_CODIGO_BARRAS, codigoBarras)
            put(COLUMN_NOMBRE_PRODUCTO, nombre)
            put(COLUMN_MARCA, marca)
            put(COLUMN_CATEGORIA, categoria)
        }
        return db.replace(TABLE_PRODUCTO, null, values) != -1L
    }

    fun existeProductoLocal(codigoBarras: String): Boolean {
        val db = readableDatabase
        val cursor = db.query(
            TABLE_PRODUCTO, arrayOf(COLUMN_CODIGO_BARRAS),
            "$COLUMN_CODIGO_BARRAS = ?", arrayOf(codigoBarras),
            null, null, null
        )
        val existe = cursor.count > 0
        cursor.close()
        return existe
    }

    fun obtenerProducto(codigoBarras: String): Map<String, Any>? {
        val db = readableDatabase
        val cursor = db.query(
            TABLE_PRODUCTO, null,
            "$COLUMN_CODIGO_BARRAS = ?", arrayOf(codigoBarras),
            null, null, null
        )
        return if (cursor.moveToFirst()) {
            val result = cursorToMap(cursor)
            cursor.close()
            result
        } else {
            cursor.close()
            null
        }
    }

    fun obtenerTodosProductos(): List<Map<String, Any>> {
        val db = readableDatabase
        val cursor = db.query(TABLE_PRODUCTO, null, null, null, null, null, "$COLUMN_FECHA DESC")
        return cursorToList(cursor).also { cursor.close() }
    }

    // ========== ANALISIS ==========
    fun guardarAnalisis(codigoBarras: String, puntuacion: Int, clasificacion: String, mensaje: String?, sincronizado: Int = 0): Boolean {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_CODIGO_BARRAS, codigoBarras)
            put(COLUMN_PUNTUACION, puntuacion)
            put(COLUMN_CLASIFICACION, clasificacion)
            put(COLUMN_MENSAJE, mensaje)
            put(COLUMN_SINCRONIZADO, sincronizado)
        }
        return db.insert(TABLE_ANALISIS, null, values) != -1L
    }

    fun obtenerAnalisisPorProducto(codigoBarras: String): List<Map<String, Any>> {
        val db = readableDatabase
        val cursor = db.query(
            TABLE_ANALISIS, null,
            "$COLUMN_CODIGO_BARRAS = ?", arrayOf(codigoBarras),
            null, null, "$COLUMN_FECHA DESC"
        )
        return cursorToList(cursor).also { cursor.close() }
    }

    fun obtenerTodosAnalisis(): List<Map<String, Any>> {
        val db = readableDatabase
        val cursor = db.query(TABLE_ANALISIS, null, null, null, null, null, "$COLUMN_FECHA DESC")
        return cursorToList(cursor).also { cursor.close() }
    }

    fun obtenerAnalisisPendientes(): List<Map<String, Any>> {
        val db = readableDatabase
        val cursor = db.query(
            TABLE_ANALISIS, null,
            "$COLUMN_SINCRONIZADO = 0", null,
            null, null, "$COLUMN_FECHA ASC"
        )
        return cursorToList(cursor).also { cursor.close() }
    }

    fun marcarAnalisisSincronizado(id: Long) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_SINCRONIZADO, 1)
        }
        db.update(TABLE_ANALISIS, values, "$COLUMN_ID = ?", arrayOf(id.toString()))
    }

    // ========== RECOMENDACION ==========
    fun guardarRecomendacion(codigoBarras: String, resultado: String, motivo: String?, sincronizado: Int = 0): Boolean {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_CODIGO_BARRAS, codigoBarras)
            put(COLUMN_RESULTADO, resultado)
            put(COLUMN_MOTIVO, motivo)
            put(COLUMN_SINCRONIZADO, sincronizado)
        }
        return db.insert(TABLE_RECOMENDACION, null, values) != -1L
    }

    fun obtenerRecomendaciones(): List<Map<String, Any>> {
        val db = readableDatabase
        val cursor = db.query(TABLE_RECOMENDACION, null, null, null, null, null, "$COLUMN_FECHA DESC")
        return cursorToList(cursor).also { cursor.close() }
    }
}
