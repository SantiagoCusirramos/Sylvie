package com.sylvie.productos.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Embeddable
@NoArgsConstructor
@AllArgsConstructor
public class ProductoIngredienteId implements Serializable {
    @Column(name = "producto_id")
    private Long productoId;

    @Column(name = "ingrediente_id")
    private Long ingredienteId;
}
