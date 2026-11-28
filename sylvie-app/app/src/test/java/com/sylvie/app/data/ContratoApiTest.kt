package com.sylvie.app.data

import com.google.gson.Gson
import com.sylvie.app.data.models.LoginResponse
import com.sylvie.app.data.models.Producto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Verifica que los modelos de la app entienden el JSON que devuelve el backend real. */
class ContratoApiTest {

    private val gson = Gson()

    @Test
    fun loginTraeElIdDelUsuario() {
        // Respuesta real de POST /api/usuarios/login (27/11/2026)
        val json = """{"id":1,"token":"9610fc71","email":"ana@test.com","nombre":"Ana"}"""
        assertEquals(1L, gson.fromJson(json, LoginResponse::class.java).id)
    }

    @Test
    fun productoTraeSusIngredientesReales() {
        val json = """{"categoria":"Bebidas","codigoBarras":"7751731157350","descripcion":null,"id":41,
            "ingredientes":[{"id":1,"nombre":"Agua","nivelRiesgo":"BAJO","tipo":"Solvente"}],
            "marca":"Cielo","nombre":"Agua Cielo Mesa Sin Gas"}"""
        val p = gson.fromJson(json, Producto::class.java)
        assertEquals(listOf("Agua"), p.ingredientes!!.map { it.nombre })
        assertNull(p.descripcion)
    }
}
