package com.sylvie.recomendaciones.service;

/** El producto no existe. El controlador lo traduce a HTTP 404. */
public class ProductoNoEncontradoException extends RuntimeException {
    public ProductoNoEncontradoException(String codigoBarras) {
        super("Producto no encontrado: " + codigoBarras);
    }
}
