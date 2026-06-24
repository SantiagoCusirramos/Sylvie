package com.sylvie.analisis.dto;

import java.util.List;

public class ProductoDTO {
    private Long id;
    private String nombre;
    private String marca;
    private String categoria;
    private String codigoBarras;
    private String descripcion;
    private List<IngredienteDTO> ingredientes;

    // Constructores
    public ProductoDTO() {}

    public ProductoDTO(Long id, String nombre, String marca, String categoria,
                       String codigoBarras, String descripcion, List<IngredienteDTO> ingredientes) {
        this.id = id;
        this.nombre = nombre;
        this.marca = marca;
        this.categoria = categoria;
        this.codigoBarras = codigoBarras;
        this.descripcion = descripcion;
        this.ingredientes = ingredientes;
    }

    // Getters y Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }

    public String getCodigoBarras() { return codigoBarras; }
    public void setCodigoBarras(String codigoBarras) { this.codigoBarras = codigoBarras; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public List<IngredienteDTO> getIngredientes() { return ingredientes; }
    public void setIngredientes(List<IngredienteDTO> ingredientes) { this.ingredientes = ingredientes; }
}