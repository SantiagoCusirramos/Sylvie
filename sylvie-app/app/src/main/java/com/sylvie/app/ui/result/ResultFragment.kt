package com.sylvie.app.ui.result

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.sylvie.app.data.api.RetrofitInstance
import com.sylvie.app.data.database.DatabaseHelper
import com.sylvie.app.data.models.AnalisisRequest
import com.sylvie.app.data.models.AnalisisResponse
import com.sylvie.app.data.repository.LocalRepository
import com.sylvie.app.databinding.DialogCrearProductoBinding
import com.sylvie.app.databinding.FragmentResultBinding
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import android.util.Log

class ResultFragment : Fragment() {

    private var _binding: FragmentResultBinding? = null
    private val binding get() = _binding!!
    private lateinit var localRepository: LocalRepository
    private var codigoBarrasActual: String = ""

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

        codigoBarrasActual = arguments?.getString("codigoBarras") ?: ""
        if (codigoBarrasActual.isNotEmpty()) {
            // Primero buscar en local
            val analisisLocal = localRepository.obtenerAnalisisPorProducto(codigoBarrasActual)
            if (analisisLocal.isNotEmpty()) {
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
            // Si no existe local, analizar desde servidor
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
                        // Guardar producto localmente
                        localRepository.guardarProducto(
                            codigoBarras = codigoBarras,
                            nombre = "Producto $codigoBarras",
                            marca = null,
                            categoria = null
                        )
                        // Guardar análisis en BD local
                        localRepository.guardarAnalisis(
                            codigoBarras = analisis.codigoBarras,
                            puntuacion = analisis.puntuacion,
                            clasificacion = analisis.clasificacion,
                            mensaje = analisis.mensaje,
                            sincronizado = 1
                        )
                        mostrarResultado(analisis)
                        Toast.makeText(requireContext(), "Producto guardado en historial", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    binding.progressBar.visibility = View.GONE
                    // ✅ CORREGIDO: Mostrar diálogo para CUALQUIER error, incluyendo 400
                    when (response.code()) {
                        400, 404 -> {
                            Log.d("ResultFragment", "Producto no encontrado (HTTP ${response.code()})")
                            mostrarDialogoCrearProducto(codigoBarras)
                        }
                        500 -> {
                            Toast.makeText(requireContext(), "Error interno del servidor. Intenta más tarde.", Toast.LENGTH_LONG).show()
                            binding.tvMensaje.text = "Error en el servidor"
                        }
                        else -> {
                            Toast.makeText(requireContext(), "Ocurrió un error inesperado (${response.code()})", Toast.LENGTH_SHORT).show()
                            binding.tvMensaje.text = "Error ${response.code()}"
                        }
                    }
                }
            } catch (e: IOException) {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(requireContext(), "Sin conexión a internet", Toast.LENGTH_LONG).show()
                binding.tvMensaje.text = "Sin conexión"
                // Guardar localmente para intentar después
                localRepository.guardarAnalisis(
                    codigoBarras = codigoBarras,
                    puntuacion = 0,
                    clasificacion = "PENDIENTE",
                    mensaje = "Sin conexión. Se sincronizará automáticamente.",
                    sincronizado = 0
                )
            } catch (e: HttpException) {
                binding.progressBar.visibility = View.GONE
                Log.e("ResultFragment", "HTTP Error: ${e.code()} - ${e.message}")
                // ✅ CORREGIDO: Mostrar diálogo para 400 y 404
                when (e.code()) {
                    400, 404 -> mostrarDialogoCrearProducto(codigoBarras)
                    500 -> {
                        Toast.makeText(requireContext(), "Error del servidor", Toast.LENGTH_SHORT).show()
                        binding.tvMensaje.text = "Error del servidor"
                    }
                    else -> {
                        Toast.makeText(requireContext(), "Error de comunicación", Toast.LENGTH_SHORT).show()
                        binding.tvMensaje.text = "Error de comunicación"
                    }
                }
            } catch (e: Exception) {
                binding.progressBar.visibility = View.GONE
                Log.e("ResultFragment", "Error: ${e.message}")
                Toast.makeText(requireContext(), "Error inesperado", Toast.LENGTH_SHORT).show()
                binding.tvMensaje.text = "Error"
            } finally {
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    private fun mostrarDialogoCrearProducto(codigoBarras: String) {
        val dialogBinding = DialogCrearProductoBinding.inflate(layoutInflater)

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogBinding.root)
            .setCancelable(false)
            .create()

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

            // Guardar producto localmente
            localRepository.guardarProducto(codigoBarras, nombre, marca, categoria)

            // Guardar análisis por defecto
            val analisisManual = AnalisisResponse(
                codigoBarras = codigoBarras,
                puntuacion = 50,
                clasificacion = "REGULAR",
                mensaje = "Producto creado manualmente. Pendiente de análisis completo."
            )
            localRepository.guardarAnalisis(
                codigoBarras = codigoBarras,
                puntuacion = 50,
                clasificacion = "REGULAR",
                mensaje = analisisManual.mensaje,
                sincronizado = 0
            )

            Toast.makeText(requireContext(), "Producto guardado en historial", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
            mostrarResultado(analisisManual)
        }

        dialog.show()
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
            "PENDIENTE" -> binding.cardResult.setCardBackgroundColor(0xFF9E9E9E.toInt())
            else -> binding.cardResult.setCardBackgroundColor(0xFF9E9E9E.toInt())
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
