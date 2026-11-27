package com.sylvie.analisis.controller;

import com.sylvie.analisis.dto.AnalisisRequestDTO;
import com.sylvie.analisis.dto.AnalisisResponseDTO;
import com.sylvie.analisis.service.AnalisisService;
import com.sylvie.analisis.service.ProductoNoEncontradoException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/analisis")
public class AnalisisController {

    private final AnalisisService analisisService;

    public AnalisisController(AnalisisService analisisService) {
        this.analisisService = analisisService;
    }

    // POST /api/analisis/analizar
    // Body: { "codigoBarras": "7501234567890" }
    @PostMapping("/analizar")
    public ResponseEntity<?> analizarProducto(@RequestBody AnalisisRequestDTO request) {
        try {
            return ResponseEntity.ok(analisisService.analizarProducto(request));
        } catch (ProductoNoEncontradoException e) {
            return ResponseEntity.status(404).body(e.getMessage());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (IllegalStateException e) {
            return ResponseEntity.status(503).body(e.getMessage());
        }
    }

    // GET /api/analisis/health - para verificar que el servicio está vivo
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("ms-analisis funcionando correctamente");
    }
}