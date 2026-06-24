package com.sylvie.productos.controller;

import com.sylvie.productos.dto.IngredienteDTO;
import com.sylvie.productos.dto.ProductoDTO;
import com.sylvie.productos.entity.Producto;
import com.sylvie.productos.entity.Ingrediente;
import com.sylvie.productos.service.ProductoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/productos")
public class ProductoController {

    private final ProductoService productoService;

    public ProductoController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @GetMapping("/barras/{codigoBarras}")
    public ResponseEntity<ProductoDTO> getProductoByCodigoBarras(@PathVariable String codigoBarras) {
        Producto producto = productoService.findByCodigoBarras(codigoBarras);
        if (producto == null) {
            return ResponseEntity.notFound().build();
        }

        // Convertir a DTO con ingredientes
        ProductoDTO dto = new ProductoDTO();
        dto.setId(producto.getId());
        dto.setNombre(producto.getNombre());
        dto.setMarca(producto.getMarca());
        dto.setCategoria(producto.getCategoria());
        dto.setCodigoBarras(producto.getCodigoBarras());
        dto.setDescripcion(producto.getDescripcion());

        // Obtener ingredientes y convertirlos a DTOs
        List<Ingrediente> ingredientes = productoService.getIngredientesByProductoId(producto.getId());
        List<IngredienteDTO> ingredientesDTO = ingredientes.stream()
                .map(ing -> {
                    IngredienteDTO ingDto = new IngredienteDTO();
                    ingDto.setId(ing.getId());
                    ingDto.setNombre(ing.getNombre());
                    ingDto.setTipo(ing.getTipo());
                    ingDto.setDescripcion(ing.getDescripcion());
                    ingDto.setNivelRiesgo(ing.getNivelRiesgo());
                    return ingDto;
                })
                .collect(Collectors.toList());

        dto.setIngredientes(ingredientesDTO);

        return ResponseEntity.ok(dto);
    }
}