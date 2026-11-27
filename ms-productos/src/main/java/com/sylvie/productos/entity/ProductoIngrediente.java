package com.sylvie.productos.entity;

import jakarta.persistence.*;
import lombok.Data;

/** Tabla puente con clave compuesta (producto_id, ingrediente_id), igual que en init.sql. */
@Data
@Entity
@Table(name = "producto_ingrediente", schema = "productos")
public class ProductoIngrediente {

    @EmbeddedId
    private ProductoIngredienteId id = new ProductoIngredienteId();

    @MapsId("productoId")
    @ManyToOne
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @MapsId("ingredienteId")
    @ManyToOne
    @JoinColumn(name = "ingrediente_id", nullable = false)
    private Ingrediente ingrediente;

    private String concentracion;
}
