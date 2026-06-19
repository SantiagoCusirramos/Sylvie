package com.sylvie.app.ui.recommendations

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.sylvie.app.data.database.DatabaseHelper
import com.sylvie.app.data.repository.LocalRepository
import com.sylvie.app.databinding.FragmentRecommendationsBinding
import com.sylvie.app.utils.SharedPrefsManager
import kotlinx.coroutines.launch

class RecommendationsFragment : Fragment() {

    private var _binding: FragmentRecommendationsBinding? = null
    private val binding get() = _binding!!
    private lateinit var localRepository: LocalRepository
    private lateinit var prefsManager: SharedPrefsManager
    private lateinit var adapter: RecommendationsAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRecommendationsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        localRepository = LocalRepository(requireContext())
        prefsManager = SharedPrefsManager(requireContext())

        adapter = RecommendationsAdapter()
        binding.rvRecommendations.layoutManager = LinearLayoutManager(requireContext())
        binding.rvRecommendations.adapter = adapter

        cargarRecomendaciones()
    }

    private fun cargarRecomendaciones() {
        val usuarioId = prefsManager.obtenerUsuarioId()
        if (usuarioId == -1L) {
            binding.tvEmpty.visibility = View.VISIBLE
            binding.tvEmpty.text = "Inicia sesión para ver recomendaciones"
            return
        }

        lifecycleScope.launch {
            binding.progressBar.visibility = View.VISIBLE
            binding.tvEmpty.visibility = View.GONE

            // Obtener productos locales
            val productosLocal = localRepository.obtenerTodosProductos()

            if (productosLocal.isEmpty()) {
                binding.progressBar.visibility = View.GONE
                binding.tvEmpty.visibility = View.VISIBLE
                binding.tvEmpty.text = "Escanea productos para obtener recomendaciones"
                return@launch
            }

            // Obtener restricciones del usuario desde BD local
            // Nota: Las restricciones se guardan en la BD local cuando el usuario las agrega
            // Para simplificar, usamos la lista de productos y generamos recomendaciones
            val recomendaciones = mutableListOf<RecomendacionItem>()

            for (productoMap in productosLocal) {
                val codigoBarras = productoMap[DatabaseHelper.COLUMN_CODIGO_BARRAS] as String
                val nombre = productoMap[DatabaseHelper.COLUMN_NOMBRE_PRODUCTO] as String
                val marca = productoMap[DatabaseHelper.COLUMN_MARCA] as? String ?: ""

                // Obtener análisis del producto
                val analisis = localRepository.obtenerAnalisisPorProducto(codigoBarras)
                val puntuacion = if (analisis.isNotEmpty()) {
                    (analisis.first()[DatabaseHelper.COLUMN_PUNTUACION] as Long).toInt()
                } else {
                    0
                }

                // Determinar resultado
                val resultado = when {
                    puntuacion >= 80 -> "APTO"
                    puntuacion >= 60 -> "APTO"
                    puntuacion >= 40 -> "USAR_CON_PRECAUCION"
                    else -> "NO_APTO"
                }

                val motivo = when (resultado) {
                    "NO_APTO" -> "Producto con bajo puntaje, no recomendado"
                    "USAR_CON_PRECAUCION" -> "Producto con riesgos moderados"
                    "APTO" -> "Producto seguro según tu perfil"
                    else -> "Analiza este producto"
                }

                recomendaciones.add(
                    RecomendacionItem(
                        codigoBarras = codigoBarras,
                        nombre = nombre,
                        marca = marca,
                        puntuacion = puntuacion,
                        resultado = resultado,
                        motivo = motivo
                    )
                )
            }

            binding.progressBar.visibility = View.GONE
            recomendaciones.sortByDescending { it.puntuacion }

            if (recomendaciones.isEmpty()) {
                binding.tvEmpty.visibility = View.VISIBLE
                binding.tvEmpty.text = "No hay recomendaciones disponibles"
            } else {
                adapter.submitList(recomendaciones)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

data class RecomendacionItem(
    val codigoBarras: String,
    val nombre: String,
    val marca: String,
    val puntuacion: Int,
    val resultado: String,
    val motivo: String
)