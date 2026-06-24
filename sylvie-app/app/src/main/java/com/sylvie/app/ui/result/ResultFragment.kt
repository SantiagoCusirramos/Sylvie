package com.sylvie.app.ui.result

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.sylvie.app.R
import com.sylvie.app.data.api.RetrofitInstance
import com.sylvie.app.data.database.DatabaseHelper
import com.sylvie.app.data.models.AnalisisRequest
import com.sylvie.app.data.models.AnalisisResponse
import com.sylvie.app.data.repository.LocalRepository
import com.sylvie.app.data.repository.SylvieRepository
import com.sylvie.app.databinding.DialogCrearProductoBinding
import com.sylvie.app.databinding.FragmentResultBinding
import com.sylvie.app.utils.SharedPrefsManager
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import android.util.Log
import org.json.JSONObject

class ResultFragment : Fragment() {

    private var _binding: FragmentResultBinding? = null
    private val binding get() = _binding!!
    private lateinit var localRepository: LocalRepository
    private lateinit var repository: SylvieRepository
    private lateinit var prefsManager: SharedPrefsManager
    private var codigoBarrasActual: String = ""

    companion object {
        private const val TAG = "ResultFragment"
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentResultBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        localRepository = LocalRepository(requireContext())
        repository = SylvieRepository()
        prefsManager = SharedPrefsManager(requireContext())

        codigoBarrasActual = arguments?.getString("codigoBarras") ?: ""
        if (codigoBarrasActual.isNotEmpty()) {
            Log.d(TAG, "Escaneado código: $codigoBarrasActual")
            val analisisLocal = localRepository.obtenerAnalisisPorProducto(codigoBarrasActual)
            if (analisisLocal.isNotEmpty()) {
                Log.d(TAG, "Análisis encontrado localmente")
                val ultimoAnalisis = analisisLocal.first()
                val analisis = AnalisisResponse(
                    codigoBarras = codigoBarrasActual,
                    puntuacion = (ultimoAnalisis[DatabaseHelper.COLUMN_PUNTUACION] as Long).toInt(),
                    clasificacion = ultimoAnalisis[DatabaseHelper.COLUMN_CLASIFICACION] as String,
                    mensaje = ultimoAnalisis[DatabaseHelper.COLUMN_MENSAJE] as? String ?: ""
                )
                mostrarResultado(analisis)
                return
            }
            Log.d(TAG, "Consultando servidor...")
            analizarProducto(codigoBarrasActual)
        }
    }

    private fun analizarProducto(codigoBarras: String) {
        lifecycleScope.launch {
            binding.progressBar.visibility = View.VISIBLE
            try {
                val request = AnalisisRequest(codigoBarras)
                val response = RetrofitInstance.api.analizarProducto(request)

                if (response.isSuccessful) {
                    response.body()?.let { analisis ->
                        Log.d(TAG, "Análisis exitoso")
                        val nombreProducto = obtenerNombreProducto(codigoBarras)

                        // ✅ Guardar producto localmente
                        localRepository.guardarProducto(
                            codigoBarras = codigoBarras,
                            nombre = nombreProducto,
                            marca = null,
                            categoria = null
                        )

                        // ✅ Guardar análisis
                        localRepository.guardarAnalisis(
                            codigoBarras = analisis.codigoBarras,
                            puntuacion = analisis.puntuacion,
                            clasificacion = analisis.clasificacion,
                            mensaje = analisis.mensaje,
                            sincronizado = 1
                        )

                        // ✅ Guardar ingredientes (simulados por ahora)
                        // En producción, esto vendría del servidor
                        val ingredientesSimulados = listOf(
                            "Agua" to "BAJO",
                            "Parabenos" to "ALTO",
                            "Glicerina" to "BAJO"
                        )
                        for ((nombre, riesgo) in ingredientesSimulados) {
                            localRepository.guardarIngrediente(codigoBarras, nombre, riesgo)
                        }

                        // ✅ Verificar restricciones
                        val resultadoPersonalizado = verificarRestricciones(codigoBarras, nombreProducto, analisis)
                        mostrarResultado(resultadoPersonalizado)

                        Toast.makeText(requireContext(), "Producto guardado en historial", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    binding.progressBar.visibility = View.GONE
                    Log.w(TAG, "Error en análisis: ${response.code()}")
                    when (response.code()) {
                        400, 404 -> mostrarDialogoCrearProducto(codigoBarras)
                        else -> {
                            Toast.makeText(requireContext(), "Error inesperado", Toast.LENGTH_SHORT).show()
                            binding.tvMensaje.text = "Error inesperado"
                        }
                    }
                }
            } catch (e: IOException) {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(requireContext(), "Sin conexión a internet", Toast.LENGTH_LONG).show()
                binding.tvMensaje.text = "Sin conexión"
            } catch (e: HttpException) {
                binding.progressBar.visibility = View.GONE
                Log.e(TAG, "HTTP Error: ${e.code()}")
                when (e.code()) {
                    400, 404 -> mostrarDialogoCrearProducto(codigoBarras)
                    else -> {
                        Toast.makeText(requireContext(), "Error de comunicación", Toast.LENGTH_SHORT).show()
                        binding.tvMensaje.text = "Error de comunicación"
                    }
                }
            } catch (e: Exception) {
                binding.progressBar.visibility = View.GONE
                Log.e(TAG, "Error: ${e.message}")
                Toast.makeText(requireContext(), "Error inesperado", Toast.LENGTH_SHORT).show()
                binding.tvMensaje.text = "Error"
            } finally {
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    private suspend fun obtenerNombreProducto(codigoBarras: String): String {
        return try {
            val response = RetrofitInstance.api.buscarProducto(codigoBarras)
            if (response.isSuccessful && response.body() != null) {
                response.body()!!.nombre
            } else {
                "Producto $codigoBarras"
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error al obtener nombre: ${e.message}")
            "Producto $codigoBarras"
        }
    }

    private suspend fun verificarRestricciones(
        codigoBarras: String,
        nombreProducto: String,
        analisis: AnalisisResponse
    ): AnalisisResponse {
        val usuarioId = prefsManager.obtenerUsuarioId()
        if (usuarioId == -1L) {
            return analisis
        }

        // Obtener ingredientes del producto desde BD local
        val ingredientesLocal = localRepository.obtenerIngredientes(codigoBarras)
        val ingredientesProducto = ingredientesLocal.mapNotNull {
            it[DatabaseHelper.COLUMN_INGREDIENTE_NOMBRE] as? String
        }

        if (ingredientesProducto.isEmpty()) {
            Log.d(TAG, "No hay ingredientes guardados para este producto")
            return analisis
        }

        // Obtener restricciones del usuario
        val restriccionesResult = repository.obtenerRestricciones(usuarioId)
        var mensajeAdicional = ""
        var clasificacionFinal = analisis.clasificacion
        var tieneAlerta = false

        restriccionesResult.onSuccess { restricciones ->
            for (restriccion in restricciones) {
                for (ingrediente in ingredientesProducto) {
                    if (ingrediente.contains(restriccion.ingrediente, ignoreCase = true)) {
                        when (restriccion.tipo) {
                            "ALERGIA" -> {
                                mensajeAdicional += "⚠️ ALERGIA: $nombreProducto contiene ${restriccion.ingrediente}\n"
                                clasificacionFinal = "NO_APTO"
                                tieneAlerta = true
                            }
                            "INTOLERANCIA" -> {
                                mensajeAdicional += "⚠️ INTOLERANCIA: $nombreProducto contiene ${restriccion.ingrediente}\n"
                                if (clasificacionFinal != "NO_APTO") {
                                    clasificacionFinal = "USAR_CON_PRECAUCION"
                                }
                                tieneAlerta = true
                            }
                            "PREFERENCIA" -> {
                                mensajeAdicional += "ℹ️ PREFERENCIA: $nombreProducto contiene ${restriccion.ingrediente}\n"
                                tieneAlerta = true
                            }
                        }
                    }
                }
            }
        }

        // Si hay alertas, mostrar diálogo
        if (tieneAlerta) {
            val mensajeDialog = mensajeAdicional + "\n¿Deseas continuar con el análisis?"
            AlertDialog.Builder(requireContext())
                .setTitle("⚠️ Alerta de Restricción")
                .setMessage(mensajeDialog)
                .setPositiveButton("Continuar", null)
                .setNegativeButton("Cancelar") { dialog, _ ->
                    dialog.dismiss()
                    requireActivity().onBackPressedDispatcher.onBackPressed()
                }
                .show()
        }

        // Actualizar análisis con mensaje personalizado
        val mensajeFinal = if (tieneAlerta) {
            "$mensajeAdicional\n${analisis.mensaje}"
        } else {
            analisis.mensaje
        }

        // Guardar análisis actualizado
        localRepository.guardarAnalisis(
            codigoBarras = codigoBarras,
            puntuacion = analisis.puntuacion,
            clasificacion = clasificacionFinal,
            mensaje = mensajeFinal,
            sincronizado = 1
        )

        return AnalisisResponse(
            codigoBarras = analisis.codigoBarras,
            puntuacion = analisis.puntuacion,
            clasificacion = clasificacionFinal,
            mensaje = mensajeFinal
        )
    }

    private fun mostrarDialogoCrearProducto(codigoBarras: String) {
        Log.d(TAG, "Mostrando diálogo para crear producto")
        val dialogBinding = DialogCrearProductoBinding.inflate(layoutInflater)

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogBinding.root)
            .setCancelable(false)
            .create()

        dialogBinding.tvDialogTitulo.text = "Nuevo Producto: $codigoBarras"

        dialogBinding.btnCancelar.setOnClickListener {
            dialog.dismiss()
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

        dialogBinding.btnGuardar.setOnClickListener {
            val nombre = dialogBinding.etNombreProducto.text.toString().trim()
            if (nombre.isEmpty()) {
                Toast.makeText(requireContext(), "El nombre del producto es obligatorio", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val marca = dialogBinding.etMarca.text.toString().trim().takeIf { it.isNotEmpty() }
            val categoria = dialogBinding.etCategoria.text.toString().trim().takeIf { it.isNotEmpty() }
            val ingredientesText = dialogBinding.etIngredientes.text.toString().trim()
            val ingredientesList = if (ingredientesText.isNotEmpty()) {
                ingredientesText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            } else {
                emptyList()
            }

            if (ingredientesList.isEmpty()) {
                Toast.makeText(requireContext(), "Ingresa al menos un ingrediente", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            guardarProductoLocal(codigoBarras, nombre, marca, categoria, ingredientesList, dialog)
        }

        dialog.show()
    }

    private fun guardarProductoLocal(
        codigoBarras: String,
        nombre: String,
        marca: String?,
        categoria: String?,
        ingredientes: List<String>,
        dialog: AlertDialog
    ) {
        Log.d(TAG, "Guardando producto localmente: $nombre")

        localRepository.guardarProducto(codigoBarras, nombre, marca, categoria)

        // Guardar ingredientes
        for (ingrediente in ingredientes) {
            localRepository.guardarIngrediente(codigoBarras, ingrediente, "BAJO")
        }

        val puntuacion = calcularPuntuacionLocal(ingredientes)
        val clasificacion = determinarClasificacion(puntuacion)
        val mensaje = "Producto con ${ingredientes.size} ingredientes. ${generarMensaje(clasificacion)}"

        val analisisManual = AnalisisResponse(
            codigoBarras = codigoBarras,
            puntuacion = puntuacion,
            clasificacion = clasificacion,
            mensaje = mensaje
        )

        localRepository.guardarAnalisis(
            codigoBarras = codigoBarras,
            puntuacion = puntuacion,
            clasificacion = clasificacion,
            mensaje = mensaje,
            sincronizado = 0
        )

        Toast.makeText(requireContext(), "Producto guardado: $nombre", Toast.LENGTH_LONG).show()
        dialog.dismiss()
        mostrarResultado(analisisManual)
        findNavController().popBackStack(R.id.nav_history, inclusive = false)
    }

    private fun calcularPuntuacionLocal(ingredientes: List<String>): Int {
        val riesgoMap = mapOf(
            "agua" to "BAJO",
            "minerales" to "BAJO",
            "sal" to "MEDIO",
            "azúcar" to "MEDIO",
            "parabenos" to "ALTO",
            "sulfato" to "MEDIO",
            "formaldehido" to "ALTO",
            "gluten" to "ALTO",
            "lactosa" to "ALTO"
        )

        var puntuacion = 100
        var penalizacionAlto = 0
        var penalizacionMedio = 0

        for (ingrediente in ingredientes) {
            val nombreLower = ingrediente.lowercase()
            val riesgo = riesgoMap.entries.find { nombreLower.contains(it.key) }?.value ?: "BAJO"

            when (riesgo) {
                "ALTO" -> penalizacionAlto += 25
                "MEDIO" -> penalizacionMedio += 10
            }
        }

        puntuacion = puntuacion - penalizacionAlto - penalizacionMedio
        return puntuacion.coerceIn(0, 100)
    }

    private fun determinarClasificacion(puntuacion: Int): String {
        return when {
            puntuacion >= 80 -> "BUENO"
            puntuacion >= 60 -> "RIESGO_BAJO"
            puntuacion >= 40 -> "REGULAR"
            puntuacion >= 20 -> "RIESGO_ALTO"
            else -> "MALO"
        }
    }

    private fun generarMensaje(clasificacion: String): String {
        return when (clasificacion) {
            "BUENO" -> "Producto seguro, bajo riesgo para la salud"
            "RIESGO_BAJO" -> "Producto aceptable, precaución mínima"
            "REGULAR" -> "Producto con ingredientes cuestionables"
            "RIESGO_ALTO" -> "Producto riesgoso, evitar su uso frecuente"
            "MALO" -> "Producto dañino, no recomendado"
            else -> "Análisis completado"
        }
    }

    private fun mostrarResultado(analisis: AnalisisResponse) {
        binding.tvPuntuacion.text = "${analisis.puntuacion} / 100"
        binding.tvClasificacion.text = analisis.clasificacion
        binding.tvMensaje.text = analisis.mensaje

        when (analisis.clasificacion) {
            "BUENO" -> binding.cardResult.setCardBackgroundColor(0xFF4CAF50.toInt())
            "RIESGO_BAJO" -> binding.cardResult.setCardBackgroundColor(0xFF8BC34A.toInt())
            "REGULAR" -> binding.cardResult.setCardBackgroundColor(0xFFFFC107.toInt())
            "RIESGO_ALTO" -> binding.cardResult.setCardBackgroundColor(0xFFFF9800.toInt())
            "MALO" -> binding.cardResult.setCardBackgroundColor(0xFFF44336.toInt())
            "NO_APTO" -> binding.cardResult.setCardBackgroundColor(0xFFF44336.toInt())
            "USAR_CON_PRECAUCION" -> binding.cardResult.setCardBackgroundColor(0xFFFF9800.toInt())
            else -> binding.cardResult.setCardBackgroundColor(0xFF9E9E9E.toInt())
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}