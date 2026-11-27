package com.sylvie.recomendaciones.service;

import com.sylvie.recomendaciones.dto.RecomendacionRequestDTO;
import com.sylvie.recomendaciones.dto.RecomendacionResponseDTO;
import com.sylvie.recomendaciones.entity.Recomendacion;
import com.sylvie.recomendaciones.repository.RecomendacionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.ExpectedCount.manyTimes;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class RecomendacionServiceTest {

    private static final String AGUA = "7751731157350";
    private static final String NUTELLA = "3017620425035";

    private MockRestServiceServer server;
    private RecomendacionRepository repo;
    private RecomendacionService service;

    @BeforeEach
    void setUp() {
        RestTemplate rest = new RestTemplate();
        server = MockRestServiceServer.bindTo(rest).ignoreExpectOrder(true).build();
        repo = mock(RecomendacionRepository.class);
        service = new RecomendacionService(repo, rest);
        ReflectionTestUtils.setField(service, "usuariosUrl", "http://usuarios");
        ReflectionTestUtils.setField(service, "analisisUrl", "http://analisis");
        ReflectionTestUtils.setField(service, "productosUrl", "http://productos");
    }

    private void restricciones(String json) {
        server.expect(manyTimes(), requestTo("http://usuarios/api/usuarios/restricciones/1"))
            .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
    }

    private void producto(String codigo, int puntuacion, String clasificacion, String... ingredientes) {
        server.expect(manyTimes(), requestTo("http://analisis/api/analisis/analizar")).andExpect(method(HttpMethod.POST))
            .andRespond(withSuccess("{\"codigoBarras\":\"" + codigo + "\",\"puntuacion\":" + puntuacion
                + ",\"clasificacion\":\"" + clasificacion + "\"}", MediaType.APPLICATION_JSON));
        StringBuilder ings = new StringBuilder();
        for (String i : ingredientes) {
            if (ings.length() > 0) ings.append(',');
            ings.append("{\"nombre\":\"").append(i).append("\"}");
        }
        server.expect(manyTimes(), requestTo("http://productos/api/productos/barras/" + codigo))
            .andRespond(withSuccess("{\"codigoBarras\":\"" + codigo + "\",\"ingredientes\":[" + ings + "]}",
                MediaType.APPLICATION_JSON));
    }

    private RecomendacionResponseDTO generar(String codigo) {
        RecomendacionRequestDTO req = new RecomendacionRequestDTO();
        req.setUsuarioId(1L);
        req.setCodigoBarras(codigo);
        return service.generarRecomendacion(req);
    }

    // --- Regresión ---------------------------------------------------------

    @Test
    void sinRestriccionesManda_LaPuntuacion() {
        restricciones("[]");
        producto(AGUA, 100, "BUENO", "Agua");
        assertEquals("APTO", generar(AGUA).getResultado());
    }

    @Test
    void puntuacionBajaEsNoApto() {
        restricciones("[]");
        producto("9", 10, "MALO", "Parabenos");
        assertEquals("NO_APTO", generar("9").getResultado());
    }

    // --- Errores encontrados el 27/11/2026 ---------------------------------

    @Test
    void unaAlergiaQueElProductoNoContieneNoLoVuelveNoApto() {
        // Antes: agua (100 pts) salía NO_APTO "porque contiene Maní" para cualquier alérgico al maní
        restricciones("[{\"ingrediente\":\"Maní\",\"tipo\":\"ALERGIA\"}]");
        producto(AGUA, 100, "BUENO", "Agua");
        RecomendacionResponseDTO r = generar(AGUA);
        assertEquals("APTO", r.getResultado());
        assertFalse(r.getMotivo().contains("Maní"));
    }

    @Test
    void alergiaAUnIngredienteQueSiContieneEsNoApto() {
        restricciones("[{\"ingrediente\":\"avellanas\",\"tipo\":\"ALERGIA\"}]");
        producto(NUTELLA, 25, "RIESGO_ALTO", "Azúcar", "Aceite de Palma", "Avellanas");
        RecomendacionResponseDTO r = generar(NUTELLA);
        assertEquals("NO_APTO", r.getResultado());
        assertTrue(r.getMotivo().contains("Avellanas"), r.getMotivo());
    }

    @Test
    void lasCoincidenciasIgnoranTildesYMayusculas() {
        restricciones("[{\"ingrediente\":\"azucar\",\"tipo\":\"INTOLERANCIA\"}]");
        producto(NUTELLA, 85, "BUENO", "Azúcar", "Avellanas");
        assertEquals("USAR_CON_PRECAUCION", generar(NUTELLA).getResultado());
    }

    @Test
    void laAlergiaPesaMasQueLaIntoleranciaAunqueVengaDespues() {
        restricciones("[{\"ingrediente\":\"Azúcar\",\"tipo\":\"INTOLERANCIA\"},{\"ingrediente\":\"Avellanas\",\"tipo\":\"ALERGIA\"}]");
        producto(NUTELLA, 85, "BUENO", "Azúcar", "Avellanas");
        assertEquals("NO_APTO", generar(NUTELLA).getResultado());
    }

    @Test
    void unaPreferenciaSoloSeMencionaEnElMotivo() {
        restricciones("[{\"ingrediente\":\"Aceite de Palma\",\"tipo\":\"PREFERENCIA\"}]");
        producto(NUTELLA, 85, "BUENO", "Azúcar", "Aceite de Palma");
        RecomendacionResponseDTO r = generar(NUTELLA);
        assertEquals("APTO", r.getResultado());
        assertTrue(r.getMotivo().contains("Aceite de Palma"), r.getMotivo());
    }

    @Test
    void restriccionSinTipoNoRevienta() {
        restricciones("[{\"ingrediente\":\"Agua\"}]");
        producto(AGUA, 100, "BUENO", "Agua");
        assertDoesNotThrow(() -> generar(AGUA));
    }

    @Test
    void productoInexistenteLanzaProductoNoEncontrado() {
        restricciones("[]");
        server.expect(manyTimes(), requestTo("http://analisis/api/analisis/analizar"))
            .andRespond(withStatus(HttpStatus.NOT_FOUND));
        assertThrows(ProductoNoEncontradoException.class, () -> generar("000"));
    }

    @Test
    void elHistorialVieneDelMasRecienteAlMasAntiguo() {
        Recomendacion vieja = new Recomendacion();
        vieja.setFecha(LocalDateTime.now().minusDays(2));
        Recomendacion nueva = new Recomendacion();
        nueva.setFecha(LocalDateTime.now());
        when(repo.findByUsuarioIdOrderByFechaDesc(1L)).thenReturn(List.of(nueva, vieja));
        assertSame(nueva, service.obtenerHistorial(1L).get(0));
    }
}
