package com.sylvie.app.data.database

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "sylvie_local.db"
        private const val DATABASE_VERSION = 5
        private const val TAG = "DatabaseHelper"

        // Tablas
        const val TABLE_USUARIO = "usuario"
        const val TABLE_PRODUCTO = "producto"
        const val TABLE_ANALISIS = "analisis"
        const val TABLE_RECOMENDACION = "recomendacion"
        const val TABLE_INGREDIENTE = "ingrediente"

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

        // Tabla Ingrediente
        const val COLUMN_INGREDIENTE_NOMBRE = "nombre"
        const val COLUMN_NIVEL_RIESGO = "nivel_riesgo"
    }

    override fun onCreate(db: SQLiteDatabase) {
        Log.d(TAG, "onCreate: Creando base de datos local")

        val createUsuarioTable = """
            CREATE TABLE IF NOT EXISTS $TABLE_USUARIO (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_SERVER_ID INTEGER UNIQUE,
                $COLUMN_NOMBRE TEXT NOT NULL,
                $COLUMN_EMAIL TEXT NOT NULL UNIQUE
            )
        """.trimIndent()

        val createProductoTable = """
            CREATE TABLE IF NOT EXISTS $TABLE_PRODUCTO (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_CODIGO_BARRAS TEXT NOT NULL UNIQUE,
                $COLUMN_NOMBRE_PRODUCTO TEXT NOT NULL,
                $COLUMN_MARCA TEXT,
                $COLUMN_CATEGORIA TEXT,
                $COLUMN_FECHA INTEGER DEFAULT (strftime('%s', 'now'))
            )
        """.trimIndent()

        val createAnalisisTable = """
            CREATE TABLE IF NOT EXISTS $TABLE_ANALISIS (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_CODIGO_BARRAS TEXT NOT NULL,
                $COLUMN_PUNTUACION INTEGER NOT NULL,
                $COLUMN_CLASIFICACION TEXT NOT NULL,
                $COLUMN_MENSAJE TEXT,
                $COLUMN_FECHA INTEGER DEFAULT (strftime('%s', 'now')),
                $COLUMN_SINCRONIZADO INTEGER DEFAULT 0
            )
        """.trimIndent()

        val createRecomendacionTable = """
            CREATE TABLE IF NOT EXISTS $TABLE_RECOMENDACION (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_CODIGO_BARRAS TEXT NOT NULL,
                $COLUMN_RESULTADO TEXT NOT NULL,
                $COLUMN_MOTIVO TEXT,
                $COLUMN_FECHA INTEGER DEFAULT (strftime('%s', 'now')),
                $COLUMN_SINCRONIZADO INTEGER DEFAULT 0
            )
        """.trimIndent()

        val createIngredienteTable = """
            CREATE TABLE IF NOT EXISTS $TABLE_INGREDIENTE (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_CODIGO_BARRAS TEXT NOT NULL,
                $COLUMN_INGREDIENTE_NOMBRE TEXT NOT NULL,
                $COLUMN_NIVEL_RIESGO TEXT,
                FOREIGN KEY ($COLUMN_CODIGO_BARRAS) REFERENCES $TABLE_PRODUCTO($COLUMN_CODIGO_BARRAS)
            )
        """.trimIndent()

        db.execSQL(createUsuarioTable)
        db.execSQL(createProductoTable)
        db.execSQL(createAnalisisTable)
        db.execSQL(createRecomendacionTable)
        db.execSQL(createIngredienteTable)

        Log.d(TAG, "onCreate: Tablas creadas correctamente")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        Log.d(TAG, "onUpgrade: Actualizando BD de $oldVersion a $newVersion")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_INGREDIENTE")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_RECOMENDACION")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_ANALISIS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_PRODUCTO")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_USUARIO")
        onCreate(db)
    }

    // ✅ Función CORREGIDA con manejo de nulos
    private fun cursorToMap(cursor: Cursor): Map<String, Any> {
        val result = mutableMapOf<String, Any>()
        for (i in 0 until cursor.columnCount) {
            val columnName = cursor.getColumnName(i)
            when (cursor.getType(i)) {
                Cursor.FIELD_TYPE_INTEGER -> {
                    if (!cursor.isNull(i)) {
                        result[columnName] = cursor.getLong(i)
                    }
                }
                Cursor.FIELD_TYPE_FLOAT -> {
                    if (!cursor.isNull(i)) {
                        result[columnName] = cursor.getDouble(i)
                    }
                }
                Cursor.FIELD_TYPE_STRING -> {
                    cursor.getString(i)?.let { result[columnName] = it }
                }
                Cursor.FIELD_TYPE_NULL -> {
                    // No hacer nada, omitir valores nulos
                }
                else -> {
                    // Otros tipos, intentar obtener como String
                    cursor.getString(i)?.let { result[columnName] = it }
                }
            }
        }
        return result
    }

    private fun cursorToList(cursor: Cursor): List<Map<String, Any>> {
        val list = mutableListOf<Map<String, Any>>()
        while (cursor.moveToNext()) {
            list.add(cursorToMap(cursor))
        }
        cursor.close()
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
        return db.insert(TABLE_PRODUCTO, null, values) != -1L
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
        return cursorToList(cursor)
    }

    // ========== INGREDIENTES ==========
    fun guardarIngrediente(codigoBarras: String, nombre: String, nivelRiesgo: String): Boolean {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_CODIGO_BARRAS, codigoBarras)
            put(COLUMN_INGREDIENTE_NOMBRE, nombre)
            put(COLUMN_NIVEL_RIESGO, nivelRiesgo)
        }
        return db.insert(TABLE_INGREDIENTE, null, values) != -1L
    }

    /** Reemplaza los ingredientes de un producto (evita duplicados al volver a escanearlo). */
    fun reemplazarIngredientes(codigoBarras: String, ingredientes: List<Pair<String, String>>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_INGREDIENTE, "$COLUMN_CODIGO_BARRAS = ?", arrayOf(codigoBarras))
            for ((nombre, riesgo) in ingredientes) {
                val values = ContentValues().apply {
                    put(COLUMN_CODIGO_BARRAS, codigoBarras)
                    put(COLUMN_INGREDIENTE_NOMBRE, nombre)
                    put(COLUMN_NIVEL_RIESGO, riesgo)
                }
                db.insert(TABLE_INGREDIENTE, null, values)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun obtenerIngredientes(codigoBarras: String): List<Map<String, Any>> {
        val db = readableDatabase
        val cursor = db.query(
            TABLE_INGREDIENTE, null,
            "$COLUMN_CODIGO_BARRAS = ?", arrayOf(codigoBarras),
            null, null, null
        )
        return cursorToList(cursor)
    }

    fun obtenerTodosIngredientes(): List<Map<String, Any>> {
        val db = readableDatabase
        val cursor = db.query(TABLE_INGREDIENTE, null, null, null, null, null, null)
        return cursorToList(cursor)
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
        return cursorToList(cursor)
    }

    fun obtenerTodosAnalisis(): List<Map<String, Any>> {
        val db = readableDatabase
        val cursor = db.query(TABLE_ANALISIS, null, null, null, null, null, "$COLUMN_FECHA DESC")
        return cursorToList(cursor)
    }

    fun obtenerAnalisisPendientes(): List<Map<String, Any>> {
        val db = readableDatabase
        val cursor = db.query(
            TABLE_ANALISIS, null,
            "$COLUMN_SINCRONIZADO = 0", null,
            null, null, "$COLUMN_FECHA ASC"
        )
        return cursorToList(cursor)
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
        return cursorToList(cursor)
    }
}