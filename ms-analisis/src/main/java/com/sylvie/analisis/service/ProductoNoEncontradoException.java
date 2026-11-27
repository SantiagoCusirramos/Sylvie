package com.sylvie.analisis.service;

/** El código de barras no existe en ms-productos. El controlador lo traduce a HTTP 404. */
public class ProductoNoEncontradoException extends RuntimeException {
    public ProductoNoEncontradoException(String codigoBarras) {
        super("Producto no encontrado: " + codigoBarras);
    }
}
