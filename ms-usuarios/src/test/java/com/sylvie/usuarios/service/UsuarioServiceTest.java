package com.sylvie.usuarios.service;

import com.sylvie.usuarios.dto.LoginRequestDTO;
import com.sylvie.usuarios.dto.LoginResponseDTO;
import com.sylvie.usuarios.dto.RestriccionDTO;
import com.sylvie.usuarios.dto.UsuarioRegistroDTO;
import com.sylvie.usuarios.entity.Usuario;
import com.sylvie.usuarios.repository.RestriccionRepository;
import com.sylvie.usuarios.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class UsuarioServiceTest {

    private UsuarioRepository usuarios;
    private RestriccionRepository restricciones;
    private UsuarioService service;

    @BeforeEach
    void setUp() {
        usuarios = mock(UsuarioRepository.class);
        restricciones = mock(RestriccionRepository.class);
        service = new UsuarioService(usuarios, restricciones);
        when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(7L);
            return u;
        });
    }

    private static UsuarioRegistroDTO registro(String nombre, String email, String password) {
        UsuarioRegistroDTO dto = new UsuarioRegistroDTO();
        dto.setNombre(nombre);
        dto.setEmail(email);
        dto.setPassword(password);
        return dto;
    }

    private Usuario existente() {
        Usuario u = new Usuario();
        u.setId(7L);
        u.setNombre("Ana");
        u.setEmail("ana@test.com");
        u.setPassword(new BCryptPasswordEncoder().encode("secreto1"));
        return u;
    }

    // --- Regresión ---------------------------------------------------------

    @Test
    void registroGuardaHashBcrypt() {
        Usuario u = service.registrar(registro("Ana", "ana@test.com", "secreto1"));
        assertTrue(u.getPassword().startsWith("$2a$"));
    }

    @Test
    void loginConClaveIncorrectaFalla() {
        when(usuarios.findByEmail("ana@test.com")).thenReturn(Optional.of(existente()));
        LoginRequestDTO req = new LoginRequestDTO();
        req.setEmail("ana@test.com");
        req.setPassword("otra");
        assertThrows(RuntimeException.class, () -> service.login(req));
    }

    // --- Errores encontrados el 27/11/2026 ---------------------------------

    @Test
    void loginDevuelveElIdDelUsuario() {
        // Sin el id la app nunca podía pedir restricciones ni historial tras un login
        when(usuarios.findByEmail("ana@test.com")).thenReturn(Optional.of(existente()));
        LoginRequestDTO req = new LoginRequestDTO();
        req.setEmail("ana@test.com");
        req.setPassword("secreto1");
        LoginResponseDTO resp = service.login(req);
        assertEquals(7L, resp.getId());
    }

    @Test
    void loginIgnoraMayusculasDelEmail() {
        when(usuarios.findByEmail("ana@test.com")).thenReturn(Optional.of(existente()));
        LoginRequestDTO req = new LoginRequestDTO();
        req.setEmail(" Ana@Test.com ");
        req.setPassword("secreto1");
        assertEquals("ana@test.com", service.login(req).getEmail());
    }

    @Test
    void registroSinDatosDaUnMensajeClaro() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
            () -> service.registrar(registro("Ana", null, null)));
        assertEquals("El email es obligatorio", e.getMessage());
        assertThrows(IllegalArgumentException.class, () -> service.registrar(registro("", "a@b.com", "secreto1")));
        assertThrows(IllegalArgumentException.class, () -> service.registrar(registro("Ana", "a@b.com", "123")));
    }

    @Test
    void restriccionConTipoInvalidoSeRechaza() {
        when(usuarios.findById(7L)).thenReturn(Optional.of(existente()));
        RestriccionDTO dto = new RestriccionDTO();
        dto.setIngrediente("Maní");
        dto.setTipo("ODIO");
        assertThrows(IllegalArgumentException.class, () -> service.agregarRestriccion(7L, dto));
    }

    @Test
    void eliminarRestriccionCorreEnUnaTransaccion() throws Exception {
        // Los deleteBy... derivados de Spring Data fallan sin transacción
        // ("No EntityManager with actual transaction available") y el endpoint respondía 404.
        assertNotNull(UsuarioService.class
            .getMethod("eliminarRestriccion", Long.class, String.class)
            .getAnnotation(Transactional.class));
    }

    @Test
    void eliminarRestriccionInexistenteFalla() {
        when(restricciones.deleteByUsuarioIdAndIngrediente(7L, "Nada")).thenReturn(0L);
        assertThrows(RuntimeException.class, () -> service.eliminarRestriccion(7L, "Nada"));
    }
}
