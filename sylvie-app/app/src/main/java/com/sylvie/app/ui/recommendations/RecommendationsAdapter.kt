package com.sylvie.app.ui.recommendations

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.sylvie.app.databinding.ItemRecommendationBinding

class RecommendationsAdapter : RecyclerView.Adapter<RecommendationsAdapter.ViewHolder>() {

    private var items = listOf<RecomendacionItem>()

    fun submitList(list: List<RecomendacionItem>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemRecommendationBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ViewHolder(private val binding: ItemRecommendationBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: RecomendacionItem) {
            // Mostrar nombre y marca
            binding.tvNombre.text = item.nombre
            binding.tvMarca.text = item.marca

            // Mostrar puntuación y resultado
            binding.tvPuntuacion.text = "${item.puntuacion}/100"
            binding.tvResultado.text = item.resultado

            // Mostrar motivo
            binding.tvMotivo.text = item.motivo

            // Colores según resultado
            when (item.resultado) {
                "APTO" -> {
                    binding.tvResultado.setTextColor(0xFF4CAF50.toInt())
                    binding.cardRecommendation.setCardBackgroundColor(0xFFE8F5E9.toInt())
                }
                "NO_APTO" -> {
                    binding.tvResultado.setTextColor(0xFFF44336.toInt())
                    binding.cardRecommendation.setCardBackgroundColor(0xFFFFEBEE.toInt())
                }
                "USAR_CON_PRECAUCION" -> {
                    binding.tvResultado.setTextColor(0xFFFF9800.toInt())
                    binding.cardRecommendation.setCardBackgroundColor(0xFFFFF8E1.toInt())
                }
                else -> {
                    binding.tvResultado.setTextColor(0xFF9E9E9E.toInt())
                    binding.cardRecommendation.setCardBackgroundColor(0xFFF5F5F5.toInt())
                }
            }
        }
    }
}
