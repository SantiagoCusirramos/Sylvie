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
import com.sylvie.app.data.repository.LocalRepository
import com.sylvie.app.data.repository.SylvieRepository
import com.sylvie.app.databinding.FragmentHistoryBinding
import com.sylvie.app.utils.SharedPrefsManager
import kotlinx.coroutines.launch
import java.io.IOException
import retrofit2.HttpException

class HistoryFragment : Fragment() {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!
    private lateinit var repository: SylvieRepository
    private lateinit var localRepository: LocalRepository
    private lateinit var prefsManager: SharedPrefsManager
    private lateinit var adapter: HistoryAdapter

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

        repository = SylvieRepository()
        localRepository = LocalRepository(requireContext())
        prefsManager = SharedPrefsManager(requireContext())

        adapter = HistoryAdapter()
        binding.rvHistorial.layoutManager = LinearLayoutManager(requireContext())
        binding.rvHistorial.adapter = adapter

        // ✅ Pull to Refresh
        binding.swipeRefresh.setOnRefreshListener {
            cargarHistorial(forceRefresh = true)
        }

        cargarHistorial()
    }

    private fun cargarHistorial(forceRefresh: Boolean = false) {
        val usuarioId = prefsManager.obtenerUsuarioId()
        if (usuarioId == -1L) {
            binding.tvEmpty.visibility = View.VISIBLE
            return
        }

        lifecycleScope.launch {
            if (!forceRefresh) {
                binding.progressBar.visibility = View.VISIBLE
            }

            val result = try {
                repository.obtenerHistorial(usuarioId)
            } catch (e: IOException) {
                mostrarHistorialLocal()
                return@launch
            } catch (e: HttpException) {
                mostrarHistorialLocal()
                return@launch
            }

            binding.progressBar.visibility = View.GONE
            binding.swipeRefresh.isRefreshing = false

            result.onSuccess { historial ->
                if (historial.isEmpty()) {
                    mostrarHistorialLocal()
                } else {
                    binding.tvEmpty.visibility = View.GONE
                    binding.rvHistorial.visibility = View.VISIBLE
                    adapter.submitList(historial)
                }
            }.onFailure { error ->
                mostrarHistorialLocal()
            }
        }
    }

    private fun mostrarHistorialLocal() {
        val analisisLocal = localRepository.obtenerTodosAnalisis()

        binding.progressBar.visibility = View.GONE
        binding.swipeRefresh.isRefreshing = false

        if (analisisLocal.isEmpty()) {
            binding.tvEmpty.visibility = View.VISIBLE
            binding.tvEmpty.text = "No hay análisis realizados. Escanea un producto."
            binding.rvHistorial.visibility = View.GONE
        } else {
            binding.tvEmpty.visibility = View.GONE
            binding.rvHistorial.visibility = View.VISIBLE

            val historialLocal = analisisLocal.map { analisis ->
                com.sylvie.app.data.models.RecomendacionHistorial(
                    id = (analisis[DatabaseHelper.COLUMN_ID] as Long),
                    usuarioId = prefsManager.obtenerUsuarioId(),
                    codigoBarras = analisis[DatabaseHelper.COLUMN_CODIGO_BARRAS] as String,
                    resultado = analisis[DatabaseHelper.COLUMN_CLASIFICACION] as String,
                    motivo = analisis[DatabaseHelper.COLUMN_MENSAJE] as? String ?: "",
                    fecha = analisis[DatabaseHelper.COLUMN_FECHA]?.toString() ?: ""
                )
            }
            adapter.submitList(historialLocal.reversed())
            if (analisisLocal.size > 0) {
                Toast.makeText(requireContext(), "Mostrando datos locales (sin conexión)", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
