package com.sylvie.recomendaciones.dto;

import lombok.Data;

import java.util.List;

/** Respuesta de ms-productos (solo los campos que usa este servicio). */
@Data
public class ProductoDTO {
    private String codigoBarras;
    private String nombre;
    private List<IngredienteDTO> ingredientes;

    @Data
    public static class IngredienteDTO {
        private String nombre;
    }
}
