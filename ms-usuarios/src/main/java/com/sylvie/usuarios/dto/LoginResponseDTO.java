package com.sylvie.usuarios.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class LoginResponseDTO {
    /** id del usuario: la app lo necesita para restricciones, historial y recomendaciones. */
    private Long id;
    private String token;
    private String email;
    private String nombre;
}
