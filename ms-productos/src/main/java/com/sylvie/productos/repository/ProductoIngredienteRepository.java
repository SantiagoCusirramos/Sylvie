package com.sylvie.productos.repository;

import com.sylvie.productos.entity.ProductoIngrediente;
import com.sylvie.productos.entity.ProductoIngredienteId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductoIngredienteRepository extends JpaRepository<ProductoIngrediente, ProductoIngredienteId> {

    @Query("SELECT pi.ingrediente.id FROM ProductoIngrediente pi WHERE pi.producto.id = :productoId")
    List<Long> findIngredienteIdsByProductoId(@Param("productoId") Long productoId);
}
