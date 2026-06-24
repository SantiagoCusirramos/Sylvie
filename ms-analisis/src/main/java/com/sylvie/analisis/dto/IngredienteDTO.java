package com.sylvie.analisis.dto;

public class IngredienteDTO {
    private Long id;
    private String nombre;
    private String tipo;
    private String descripcion;
    private String nivelRiesgo;

    // Constructores
    public IngredienteDTO() {}

    public IngredienteDTO(Long id, String nombre, String tipo, String descripcion, String nivelRiesgo) {
        this.id = id;
        this.nombre = nombre;
        this.tipo = tipo;
        this.descripcion = descripcion;
        this.nivelRiesgo = nivelRiesgo;
    }

    // Getters y Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getNivelRiesgo() { return nivelRiesgo; }
    public void setNivelRiesgo(String nivelRiesgo) { this.nivelRiesgo = nivelRiesgo; }
}