package com.sylvie.app.data.models

/** Respuesta de GET /api/productos/barras/{codigo}. Gson puede dejar null los campos ausentes. */
data class Producto(
    val id: Long,
    val nombre: String,
    val marca: String?,
    val categoria: String?,
    val codigoBarras: String,
    val descripcion: String?,
    val ingredientes: List<IngredienteProducto>?
)

data class IngredienteProducto(
    val nombre: String,
    val nivelRiesgo: String?
)
