package com.sylvie.analisis.service;

import com.sylvie.analisis.dto.AnalisisRequestDTO;
import com.sylvie.analisis.dto.AnalisisResponseDTO;
import com.sylvie.analisis.repository.AnalisisRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class AnalisisServiceTest {

    private MockRestServiceServer productos;
    private AnalisisService service;

    @BeforeEach
    void setUp() {
        RestTemplate rest = new RestTemplate();
        productos = MockRestServiceServer.bindTo(rest).build();
        service = new AnalisisService(mock(AnalisisRepository.class), rest);
        ReflectionTestUtils.setField(service, "productosUrl", "http://productos");
    }

    private AnalisisResponseDTO analizar(String codigo, String jsonIngredientes) {
        productos.expect(requestTo("http://productos/api/productos/barras/" + codigo))
            .andRespond(withSuccess("{\"codigoBarras\":\"" + codigo + "\",\"nombre\":\"X\",\"ingredientes\":" + jsonIngredientes + "}",
                MediaType.APPLICATION_JSON));
        AnalisisRequestDTO req = new AnalisisRequestDTO();
        req.setCodigoBarras(codigo);
        return service.analizarProducto(req);
    }

    private static String ing(String nombre, String riesgo) {
        return "{\"nombre\":\"" + nombre + "\",\"nivelRiesgo\":\"" + riesgo + "\"}";
    }

    // --- Regresión ---------------------------------------------------------

    @Test
    void soloIngredientesDeBajoRiesgoDan100() {
        AnalisisResponseDTO r = analizar("1", "[" + ing("Agua", "BAJO") + "]");
        assertEquals(100, r.getPuntuacion());
        assertEquals("BUENO", r.getClasificacion());
    }

    @Test
    void altoRestaVeinticincoYMedioDiez() {
        AnalisisResponseDTO r = analizar("2", "[" + ing("Azúcar", "ALTO") + "," + ing("Sal", "MEDIO") + "]");
        assertEquals(65, r.getPuntuacion());
        assertEquals("RIESGO_BAJO", r.getClasificacion());
    }

    @Test
    void lapuntuacionNuncaBajaDeCero() {
        String muchos = "[" + String.join(",", java.util.Collections.nCopies(6, ing("X", "ALTO"))) + "]";
        assertEquals(0, analizar("3", muchos).getPuntuacion());
    }

    // --- Errores encontrados el 27/11/2026 ---------------------------------

    @Test
    void productoInexistenteLanzaProductoNoEncontrado() {
        // Antes: RuntimeException "Error al consultar ms-productos: 404 ... http://ms-productos:8081/..." → HTTP 400
        productos.expect(requestTo("http://productos/api/productos/barras/000"))
            .andRespond(withStatus(HttpStatus.NOT_FOUND));
        AnalisisRequestDTO req = new AnalisisRequestDTO();
        req.setCodigoBarras("000");
        ProductoNoEncontradoException e = assertThrows(ProductoNoEncontradoException.class, () -> service.analizarProducto(req));
        assertFalse(e.getMessage().contains("http://"), "no debe filtrar URLs internas");
    }

    @Test
    void sinIngredientesElMensajeLoDice() {
        // Antes decía "Producto con ingredientes cuestionables" aunque no hubiera ninguno registrado
        AnalisisResponseDTO r = analizar("4", "[]");
        assertEquals(50, r.getPuntuacion());
        assertTrue(r.getMensaje().toLowerCase().contains("sin información de ingredientes"), r.getMensaje());
    }

    @Test
    void codigoVacioSeRechaza() {
        AnalisisRequestDTO req = new AnalisisRequestDTO();
        req.setCodigoBarras(" ");
        assertThrows(IllegalArgumentException.class, () -> service.analizarProducto(req));
    }
}
