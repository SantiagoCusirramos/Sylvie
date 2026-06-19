package com.sylvie.app.ui.recommendations

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.sylvie.app.data.repository.SylvieRepository
import com.sylvie.app.databinding.FragmentRecommendationsBinding
import com.sylvie.app.utils.SharedPrefsManager
import kotlinx.coroutines.launch

class RecommendationsFragment : Fragment(



) {

    private var _binding: FragmentRecommendationsBinding? = null
    private val binding get() = _binding!!
    private lateinit var repository: SylvieRepository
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

        repository = SylvieRepository()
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
            return
        }

        lifecycleScope.launch {
            binding.progressBar.visibility = View.VISIBLE
            // TODO: Llamar endpoint de recomendaciones personalizadas
            // Por ahora mostramos mensaje de carga
            binding.progressBar.visibility = View.GONE
            binding.tvEmpty.visibility = View.VISIBLE
            binding.tvEmpty.text = "Próximamente: recomendaciones basadas en tu perfil"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
