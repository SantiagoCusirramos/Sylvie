package com.sylvie.app.ui.history

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.sylvie.app.data.database.DatabaseHelper
import com.sylvie.app.data.models.RecomendacionHistorial
import com.sylvie.app.data.repository.LocalRepository
import com.sylvie.app.databinding.FragmentHistoryBinding
import com.sylvie.app.utils.SharedPrefsManager
import kotlinx.coroutines.launch
import android.util.Log

class HistoryFragment : Fragment() {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!
    private lateinit var localRepository: LocalRepository
    private lateinit var prefsManager: SharedPrefsManager
    private lateinit var adapter: HistoryAdapter

    companion object {
        private const val TAG = "HistoryFragment"
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        localRepository = LocalRepository(requireContext())
        prefsManager = SharedPrefsManager(requireContext())

        adapter = HistoryAdapter()
        binding.rvHistorial.layoutManager = LinearLayoutManager(requireContext())
        binding.rvHistorial.adapter = adapter

        binding.swipeRefresh.setOnRefreshListener {
            cargarHistorialLocal()
        }

        cargarHistorialLocal()
    }

    override fun onResume() {
        super.onResume()
        cargarHistorialLocal()
    }

    private fun cargarHistorialLocal() {
        val usuarioId = prefsManager.obtenerUsuarioId()
        if (usuarioId == -1L) {
            binding.tvEmpty.visibility = View.VISIBLE
            binding.tvEmpty.text = "Inicia sesión para ver historial"
            return
        }

        lifecycleScope.launch {
            binding.progressBar.visibility = View.VISIBLE
            binding.swipeRefresh.isRefreshing = true

            val analisisLocal = localRepository.obtenerTodosAnalisis()
            Log.d(TAG, "Análisis encontrados: ${analisisLocal.size}")

            binding.progressBar.visibility = View.GONE
            binding.swipeRefresh.isRefreshing = false

            if (analisisLocal.isEmpty()) {
                Log.d(TAG, "No hay análisis")
                binding.tvEmpty.visibility = View.VISIBLE
                binding.tvEmpty.text = "No hay análisis realizados. Escanea un producto."
                binding.rvHistorial.visibility = View.GONE
            } else {
                Log.d(TAG, "Mostrando ${analisisLocal.size} análisis")
                binding.tvEmpty.visibility = View.GONE
                binding.rvHistorial.visibility = View.VISIBLE

                val historialLocal = analisisLocal.mapNotNull { analisis ->
                    val codigoBarras = analisis[DatabaseHelper.COLUMN_CODIGO_BARRAS] as? String ?: return@mapNotNull null

                    // ✅ Obtener nombre del producto desde la BD local
                    val producto = localRepository.obtenerProducto(codigoBarras)
                    val nombreProducto = if (producto != null) {
                        producto[DatabaseHelper.COLUMN_NOMBRE_PRODUCTO] as? String ?: codigoBarras
                    } else {
                        codigoBarras
                    }

                    // ✅ Obtener el mensaje del análisis (que puede contener alertas de restricciones)
                    val mensaje = analisis[DatabaseHelper.COLUMN_MENSAJE] as? String ?: ""

                    // Detectar si hay alertas de restricciones en el mensaje
                    val tieneAlerta = mensaje.contains("ALERGIA") ||
                            mensaje.contains("INTOLERANCIA") ||
                            mensaje.contains("PREFERENCIA")

                    RecomendacionHistorial(
                        id = (analisis[DatabaseHelper.COLUMN_ID] as Long),
                        usuarioId = prefsManager.obtenerUsuarioId(),
                        codigoBarras = codigoBarras,
                        resultado = analisis[DatabaseHelper.COLUMN_CLASIFICACION] as? String ?: "REGULAR",
                        motivo = mensaje,
                        fecha = analisis[DatabaseHelper.COLUMN_FECHA]?.toString() ?: "",
                        nombre = nombreProducto,
                        tieneAlerta = tieneAlerta  // ✅ Nuevo campo para mostrar alerta en el historial
                    )
                }

                Log.d(TAG, "Historial convertido: ${historialLocal.size} items")
                adapter.submitList(historialLocal.reversed())

                Toast.makeText(requireContext(), "${historialLocal.size} productos en historial", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}