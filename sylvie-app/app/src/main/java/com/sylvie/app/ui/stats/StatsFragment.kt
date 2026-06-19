package com.sylvie.app.ui.stats

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.sylvie.app.data.database.DatabaseHelper
import com.sylvie.app.data.repository.LocalRepository
import com.sylvie.app.databinding.FragmentStatsBinding
import kotlinx.coroutines.launch

class StatsFragment : Fragment() {

    private var _binding: FragmentStatsBinding? = null
    private val binding get() = _binding!!
    private lateinit var localRepository: LocalRepository

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStatsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        localRepository = LocalRepository(requireContext())
        cargarEstadisticas()
    }

    private fun cargarEstadisticas() {
        lifecycleScope.launch {
            binding.progressBar.visibility = View.VISIBLE

            val analisis = localRepository.obtenerTodosAnalisis()
            val productos = localRepository.obtenerTodosProductos()

            binding.progressBar.visibility = View.GONE

            if (analisis.isEmpty()) {
                binding.tvEmpty.visibility = View.VISIBLE
                binding.tvEmpty.text = getString(com.sylvie.app.R.string.stats_empty)
                binding.statsContainer.visibility = View.GONE
                return@launch
            }

            binding.tvEmpty.visibility = View.GONE
            binding.statsContainer.visibility = View.VISIBLE

            // Total productos
            binding.tvTotalProductos.text = "${productos.size}"

            // Puntuación media
            val puntuaciones = analisis.map { (it[DatabaseHelper.COLUMN_PUNTUACION] as Long).toInt() }
            val puntuacionMedia = puntuaciones.average().toInt()
            binding.tvPuntuacionMedia.text = "$puntuacionMedia / 100"

            // Clasificaciones
            val clasificaciones = analisis.groupBy {
                it[DatabaseHelper.COLUMN_CLASIFICACION] as String
            }.mapValues { it.value.size }

            binding.tvBuenos.text = "${clasificaciones["BUENO"] ?: 0}"
            binding.tvRiesgoBajo.text = "${clasificaciones["RIESGO_BAJO"] ?: 0}"
            binding.tvRegular.text = "${clasificaciones["REGULAR"] ?: 0}"
            binding.tvRiesgoAlto.text = "${clasificaciones["RIESGO_ALTO"] ?: 0}"
            binding.tvMalo.text = "${clasificaciones["MALO"] ?: 0}"

            // Top 5 productos
            val productosEscaneados = analisis.groupBy {
                it[DatabaseHelper.COLUMN_CODIGO_BARRAS] as String
            }.mapValues { it.value.size }
                .entries.sortedByDescending { it.value }
                .take(5)

            binding.tvTopProductos.text = if (productosEscaneados.isNotEmpty()) {
                productosEscaneados.joinToString("\n") { entry ->
                    val producto = localRepository.obtenerProducto(entry.key)
                    val nombre = producto?.get(DatabaseHelper.COLUMN_NOMBRE_PRODUCTO) as? String ?: entry.key.take(10)
                    "$nombre: ${entry.value} veces"
                }
            } else {
                getString(com.sylvie.app.R.string.stats_no_data)
            }

            // Mejor y peor producto
            val mejor = analisis.maxByOrNull { (it[DatabaseHelper.COLUMN_PUNTUACION] as Long).toInt() }
            val peor = analisis.minByOrNull { (it[DatabaseHelper.COLUMN_PUNTUACION] as Long).toInt() }

            mejor?.let {
                val codigo = it[DatabaseHelper.COLUMN_CODIGO_BARRAS] as String
                val producto = localRepository.obtenerProducto(codigo)
                val nombre = producto?.get(DatabaseHelper.COLUMN_NOMBRE_PRODUCTO) as? String ?: codigo
                val puntuacion = it[DatabaseHelper.COLUMN_PUNTUACION] as Long
                binding.tvMejorProducto.text = "$nombre ($puntuacion/100)"
            } ?: run {
                binding.tvMejorProducto.text = getString(com.sylvie.app.R.string.stats_no_data)
            }

            peor?.let {
                val codigo = it[DatabaseHelper.COLUMN_CODIGO_BARRAS] as String
                val producto = localRepository.obtenerProducto(codigo)
                val nombre = producto?.get(DatabaseHelper.COLUMN_NOMBRE_PRODUCTO) as? String ?: codigo
                val puntuacion = it[DatabaseHelper.COLUMN_PUNTUACION] as Long
                binding.tvPeorProducto.text = "$nombre ($puntuacion/100)"
            } ?: run {
                binding.tvPeorProducto.text = getString(com.sylvie.app.R.string.stats_no_data)
            }

            // Resumen
            val total = analisis.size
            val buenosTotal = (clasificaciones["BUENO"] ?: 0) + (clasificaciones["RIESGO_BAJO"] ?: 0)
            val porcentajeBuenos = if (total > 0) (buenosTotal * 100 / total) else 0

            binding.tvResumen.text = when {
                porcentajeBuenos >= 70 -> "🌟 Excelente! La mayoría de tus productos son seguros"
                porcentajeBuenos >= 50 -> "👍 Moderado. Busca productos más saludables"
                porcentajeBuenos >= 30 -> "⚠️ Alerta! Mejora tus hábitos de consumo"
                else -> "🚨 Crítico! Revisa urgentemente tus productos"
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
