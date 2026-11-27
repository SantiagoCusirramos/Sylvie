package com.sylvie.usuarios.entity;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;

class UsuarioJsonTest {
    @Test
    void elHashDeLaContrasenaNoSaleEnElJson() {
        Usuario u = new Usuario();
        u.setId(1L);
        u.setNombre("Ana");
        u.setEmail("ana@test.com");
        u.setPassword("$2a$10$hash");
        String json = JsonMapper.builder().findAndAddModules().build().writeValueAsString(u);
        assertFalse(json.contains("password"), json);
        assertFalse(json.contains("$2a$"), json);
        assertTrue(json.contains("ana@test.com"));
    }
}
