package com.sylvie.recomendaciones.service;

import com.sylvie.recomendaciones.dto.*;
import com.sylvie.recomendaciones.entity.Recomendacion;
import com.sylvie.recomendaciones.repository.RecomendacionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Objects;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class RecomendacionService {

    private final RestTemplate restTemplate;
    private final RecomendacionRepository recomendacionRepository;

    @Value("${ms.usuarios.url:http://ms-usuarios:8082}")
    private String usuariosUrl;

    @Value("${ms.analisis.url:http://ms-analisis:8083}")
    private String analisisUrl;

    @Value("${ms.productos.url:http://ms-productos:8081}")
    private String productosUrl;

    public RecomendacionService(RecomendacionRepository recomendacionRepository, RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
        this.recomendacionRepository = recomendacionRepository;
    }

    public RecomendacionResponseDTO generarRecomendacion(RecomendacionRequestDTO request) {
        Long usuarioId = request.getUsuarioId();
        String codigoBarras = request.getCodigoBarras() == null ? "" : request.getCodigoBarras().trim();
        if (usuarioId == null || codigoBarras.isEmpty()) {
            throw new IllegalArgumentException("usuarioId y codigoBarras son obligatorios");
        }

        List<RestriccionDTO> restricciones = obtenerRestricciones(usuarioId);
        AnalisisResultadoDTO analisis = obtenerAnalisis(codigoBarras);
        List<String> ingredientes = obtenerIngredientes(codigoBarras);

        // Restricciones del usuario que el producto realmente contiene
        String alergia = null;
        String intolerancia = null;
        List<String> preferencias = new ArrayList<>();
        for (RestriccionDTO r : restricciones) {
            String encontrado = buscarIngrediente(ingredientes, r.getIngrediente());
            if (encontrado == null || r.getTipo() == null) continue;
            switch (r.getTipo().toUpperCase(Locale.ROOT)) {
                case "ALERGIA" -> { if (alergia == null) alergia = encontrado; }
                case "INTOLERANCIA" -> { if (intolerancia == null) intolerancia = encontrado; }
                case "PREFERENCIA" -> preferencias.add(encontrado);
                default -> { }
            }
        }

        int puntuacion = analisis.getPuntuacion() == null ? 0 : analisis.getPuntuacion();
        String resultado;
        String motivo;
        if (alergia != null) {
            resultado = "NO_APTO";
            motivo = "Contiene un ingrediente al que eres alérgico: " + alergia;
        } else if (intolerancia != null) {
            resultado = "USAR_CON_PRECAUCION";
            motivo = "Contiene un ingrediente que puede causarte intolerancia: " + intolerancia;
        } else if (puntuacion >= 80) {
            resultado = "APTO";
            motivo = "Producto de alta calidad, seguro para tu perfil";
        } else if (puntuacion >= 60) {
            resultado = "APTO";
            motivo = "Producto aceptable, riesgo bajo";
        } else if (puntuacion >= 40) {
            resultado = "USAR_CON_PRECAUCION";
            motivo = "Producto con ingredientes cuestionables";
        } else if (puntuacion >= 20) {
            resultado = "USAR_CON_PRECAUCION";
            motivo = "Producto riesgoso, evalúa alternativas";
        } else {
            resultado = "NO_APTO";
            motivo = "Producto dañino, no recomendado para ningún perfil";
        }
        if (!preferencias.isEmpty()) {
            motivo += ". Contiene ingredientes que prefieres evitar: " + String.join(", ", preferencias);
        }

        Recomendacion recomendacion = new Recomendacion();
        recomendacion.setUsuarioId(usuarioId);
        recomendacion.setCodigoBarras(codigoBarras);
        recomendacion.setResultado(resultado);
        recomendacion.setMotivo(motivo);
        recomendacionRepository.save(recomendacion);

        return new RecomendacionResponseDTO(resultado, motivo, puntuacion, analisis.getClasificacion());
    }

    public List<Recomendacion> obtenerHistorial(Long usuarioId) {
        return recomendacionRepository.findByUsuarioIdOrderByFechaDesc(usuarioId);
    }

    // -------------------------------------------------------------------------
    // Llamadas a otros microservicios
    // -------------------------------------------------------------------------

    private List<RestriccionDTO> obtenerRestricciones(Long usuarioId) {
        try {
            RestriccionDTO[] arr = restTemplate.getForObject(
                usuariosUrl + "/api/usuarios/restricciones/{id}", RestriccionDTO[].class, usuarioId);
            return arr != null ? List.of(arr) : List.of();
        } catch (HttpClientErrorException.NotFound e) {
            throw new IllegalArgumentException("Usuario no encontrado: " + usuarioId);
        } catch (RestClientException e) {
            throw new IllegalStateException("El servicio de usuarios no está disponible", e);
        }
    }

    private AnalisisResultadoDTO obtenerAnalisis(String codigoBarras) {
        AnalisisRequestDTO req = new AnalisisRequestDTO();
        req.setCodigoBarras(codigoBarras);
        try {
            AnalisisResultadoDTO analisis = restTemplate.postForObject(
                analisisUrl + "/api/analisis/analizar", req, AnalisisResultadoDTO.class);
            if (analisis == null) throw new ProductoNoEncontradoException(codigoBarras);
            return analisis;
        } catch (HttpClientErrorException.NotFound e) {
            throw new ProductoNoEncontradoException(codigoBarras);
        } catch (RestClientException e) {
            throw new IllegalStateException("El servicio de análisis no está disponible", e);
        }
    }

    private List<String> obtenerIngredientes(String codigoBarras) {
        try {
            ProductoDTO producto = restTemplate.getForObject(
                productosUrl + "/api/productos/barras/{codigo}", ProductoDTO.class, codigoBarras);
            if (producto == null || producto.getIngredientes() == null) return List.of();
            return producto.getIngredientes().stream()
                .map(ProductoDTO.IngredienteDTO::getNombre)
                .filter(Objects::nonNull)
                .toList();
        } catch (HttpClientErrorException.NotFound e) {
            throw new ProductoNoEncontradoException(codigoBarras);
        } catch (RestClientException e) {
            throw new IllegalStateException("El servicio de productos no está disponible", e);
        }
    }

    // -------------------------------------------------------------------------
    // Coincidencia de ingredientes
    // -------------------------------------------------------------------------

    /** Devuelve el ingrediente del producto que coincide con la restricción, o null. */
    static String buscarIngrediente(List<String> ingredientes, String restriccion) {
        if (restriccion == null || restriccion.isBlank()) return null;
        String buscado = normalizar(restriccion);
        for (String ing : ingredientes) {
            if (normalizar(ing).contains(buscado)) return ing;
        }
        return null;
    }

    /** Minúsculas y sin tildes: "Maní" == "mani", "Azúcar" == "azucar". */
    static String normalizar(String texto) {
        return Normalizer.normalize(texto.trim(), Normalizer.Form.NFD)
            .replaceAll("\\p{M}", "")
            .toLowerCase(Locale.ROOT);
    }
}
