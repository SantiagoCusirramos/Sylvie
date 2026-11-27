package com.sylvie.usuarios.service;

import com.sylvie.usuarios.dto.LoginRequestDTO;
import com.sylvie.usuarios.dto.LoginResponseDTO;
import com.sylvie.usuarios.dto.RestriccionDTO;
import com.sylvie.usuarios.dto.UsuarioRegistroDTO;
import com.sylvie.usuarios.entity.Restriccion;
import com.sylvie.usuarios.entity.Usuario;
import com.sylvie.usuarios.repository.RestriccionRepository;
import com.sylvie.usuarios.repository.UsuarioRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class UsuarioService {

    static final Set<String> TIPOS_RESTRICCION = Set.of("ALERGIA", "INTOLERANCIA", "PREFERENCIA");
    static final int MIN_PASSWORD = 6;

    private final UsuarioRepository usuarioRepository;
    private final RestriccionRepository restriccionRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UsuarioService(UsuarioRepository usuarioRepository, RestriccionRepository restriccionRepository) {
        this.usuarioRepository = usuarioRepository;
        this.restriccionRepository = restriccionRepository;
    }

    public Usuario registrar(UsuarioRegistroDTO registroDTO) {
        String nombre = obligatorio(registroDTO.getNombre(), "El nombre es obligatorio");
        String email = normalizarEmail(obligatorio(registroDTO.getEmail(), "El email es obligatorio"));
        String password = registroDTO.getPassword();
        if (password == null || password.length() < MIN_PASSWORD) {
            throw new IllegalArgumentException(
                "La contraseña debe tener al menos " + MIN_PASSWORD + " caracteres");
        }
        if (usuarioRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("El email ya está registrado");
        }

        Usuario usuario = new Usuario();
        usuario.setNombre(nombre);
        usuario.setEmail(email);
        usuario.setPassword(passwordEncoder.encode(password));
        return usuarioRepository.save(usuario);
    }

    public LoginResponseDTO login(LoginRequestDTO loginDTO) {
        String email = loginDTO.getEmail() == null ? "" : normalizarEmail(loginDTO.getEmail());
        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Email o contraseña incorrectos"));

        if (loginDTO.getPassword() == null
                || !passwordEncoder.matches(loginDTO.getPassword(), usuario.getPassword())) {
            throw new RuntimeException("Email o contraseña incorrectos");
        }

        // Token opaco de sesión. Todavía no es un JWT ni se valida en el gateway (ver ROADMAP.md).
        String token = UUID.randomUUID().toString();
        return new LoginResponseDTO(usuario.getId(), token, usuario.getEmail(), usuario.getNombre());
    }

    public Usuario buscarPorId(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
    }

    public Usuario buscarPorEmail(String email) {
        return usuarioRepository.findByEmail(normalizarEmail(email))
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
    }

    public Restriccion agregarRestriccion(Long usuarioId, RestriccionDTO restriccionDTO) {
        buscarPorId(usuarioId);
        String ingrediente = obligatorio(restriccionDTO.getIngrediente(), "El ingrediente es obligatorio");
        String tipo = restriccionDTO.getTipo() == null ? "" : restriccionDTO.getTipo().trim().toUpperCase(Locale.ROOT);
        if (!TIPOS_RESTRICCION.contains(tipo)) {
            throw new IllegalArgumentException("Tipo de restricción inválido. Valores: " + TIPOS_RESTRICCION);
        }

        Restriccion restriccion = new Restriccion();
        restriccion.setUsuarioId(usuarioId);
        restriccion.setIngrediente(ingrediente);
        restriccion.setTipo(tipo);
        return restriccionRepository.save(restriccion);
    }

    public List<RestriccionDTO> listarRestricciones(Long usuarioId) {
        buscarPorId(usuarioId);

        return restriccionRepository.findByUsuarioId(usuarioId)
                .stream()
                .map(r -> {
                    RestriccionDTO dto = new RestriccionDTO();
                    dto.setIngrediente(r.getIngrediente());
                    dto.setTipo(r.getTipo());
                    return dto;
                })
                .toList();
    }

    /** Los deleteBy... derivados de Spring Data necesitan una transacción activa. */
    @Transactional
    public void eliminarRestriccion(Long usuarioId, String ingrediente) {
        if (restriccionRepository.deleteByUsuarioIdAndIngrediente(usuarioId, ingrediente) == 0) {
            throw new RuntimeException("Restricción no encontrada");
        }
    }

    private static String obligatorio(String valor, String mensaje) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensaje);
        }
        return valor.trim();
    }

    private static String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
