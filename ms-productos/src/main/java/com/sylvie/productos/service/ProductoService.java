package com.sylvie.productos.service;

import com.sylvie.productos.entity.Producto;
import com.sylvie.productos.entity.Ingrediente;
import com.sylvie.productos.repository.ProductoRepository;
import com.sylvie.productos.repository.IngredienteRepository;
import com.sylvie.productos.repository.ProductoIngredienteRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final IngredienteRepository ingredienteRepository;
    private final ProductoIngredienteRepository productoIngredienteRepository;

    public ProductoService(ProductoRepository productoRepository,
                           IngredienteRepository ingredienteRepository,
                           ProductoIngredienteRepository productoIngredienteRepository) {
        this.productoRepository = productoRepository;
        this.ingredienteRepository = ingredienteRepository;
        this.productoIngredienteRepository = productoIngredienteRepository;
    }

    public Producto findByCodigoBarras(String codigoBarras) {
        Optional<Producto> producto = productoRepository.findByCodigoBarras(codigoBarras);
        return producto.orElse(null);
    }

    public List<Ingrediente> getIngredientesByProductoId(Long productoId) {
        // Obtener los IDs de ingredientes relacionados
        List<Long> ingredienteIds = productoIngredienteRepository.findIngredienteIdsByProductoId(productoId);
        if (ingredienteIds.isEmpty()) {
            return new ArrayList<>();
        }
        return ingredienteRepository.findAllById(ingredienteIds);
    }
}