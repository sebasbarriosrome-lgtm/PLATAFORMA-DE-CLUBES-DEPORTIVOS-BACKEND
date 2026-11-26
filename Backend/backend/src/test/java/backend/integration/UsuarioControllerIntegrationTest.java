package backend.integration;

import backend.entity.Usuario;
import backend.repository.UsuarioRepository;
import backend.security.JwtUtil;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.UUID;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UsuarioControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> usuariosPrueba = new ArrayList<>();

    private boolean baseVerificada = false;

    @BeforeEach
    void verificarBaseDeDatos() {

        assertEquals(
            "plataformaclubes_test",
            jdbcTemplate.queryForObject(
                "SELECT DATABASE()", String.class
            )
        );

        baseVerificada = true;
    }

    private String generarCodigo() {
        return UUID.randomUUID()
            .toString().substring(0, 8);
    }

    private Usuario crearUsuario() {

        String email = "pia05-" + generarCodigo()
            + "@example.com";

        String password = new BCryptPasswordEncoder()
            .encode("ClubZone2026*");

        jdbcTemplate.update(
            """
            INSERT INTO usuario
                (nombre, apellido, email, password)
            VALUES (?, ?, ?, ?)
            """,
            "Carlos",
            "Perez",
            email,
            password
        );

        Long usuarioId = jdbcTemplate.queryForObject(
            "SELECT id FROM usuario WHERE email = ?",
            Long.class,
            email
        );

        usuariosPrueba.add(usuarioId);

        jdbcTemplate.update(
            """
            INSERT INTO perfil_usuario
                (usuario_id, telefono, fecha_nacimiento, foto_url)
            VALUES (?, ?, ?, ?)
            """,
            usuarioId,
            null,
            null,
            null
        );

        return usuarioRepository.buscarPorEmail(email)
            .orElseThrow();
    }

    private String generarToken(Usuario usuario) {
        return JwtUtil.generarToken(usuario);
    }

    private String datosPerfil(
            String nombre,
            String apellido,
            String email,
            String fecha) {

        return """
            {
                "name": "%s",
                "apellido": "%s",
                "email": "%s",
                "telefono": "3001234567",
                "birthDate": "%s",
                "photoUrl": "https://example.com/perfil.png"
            }
            """.formatted(
                nombre, apellido, email, fecha
            );
    }

    private Map<String, Object> consultarPerfil(Long usuarioId) {

        return jdbcTemplate.queryForMap(
            """
            SELECT
                u.id,
                u.nombre,
                u.apellido,
                u.email,
                p.telefono,
                DATE_FORMAT(
                    p.fecha_nacimiento, '%Y-%m-%d'
                ) AS fecha_nacimiento,
                p.foto_url
            FROM usuario u
            INNER JOIN perfil_usuario p
                ON u.id = p.usuario_id
            WHERE u.id = ?
            """,
            usuarioId
        );
    }

    @Test
    void actualizarPerfilValido() throws Exception {

        Usuario usuario = crearUsuario();

        String token = generarToken(usuario);

        String body = datosPerfil(
            "Andres",
            "Lopez",
            usuario.getEmail(),
            "2000-05-10"
        );

        mockMvc.perform(
            put("/usuarios/perfil")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message")
            .value("Perfil actualizado"))
        .andExpect(jsonPath("$.token").isNotEmpty());

        Map<String, Object> perfil =
            consultarPerfil(usuario.getId());

        assertEquals("Andres", perfil.get("nombre"));
        assertEquals("Lopez", perfil.get("apellido"));
        assertEquals(usuario.getEmail(), perfil.get("email"));
        assertEquals("3001234567", perfil.get("telefono"));

        assertEquals(
            "2000-05-10",
            perfil.get("fecha_nacimiento")
        );

        assertEquals(
            "https://example.com/perfil.png",
            perfil.get("foto_url")
        );

        System.out.println("PIA-05 - Actualizacion valida");
        System.out.println("HTTP: 200");
        System.out.println("Nombre: " + perfil.get("nombre"));
        System.out.println("Apellido: " + perfil.get("apellido"));
        System.out.println("Telefono: " + perfil.get("telefono"));
        System.out.println("Fecha: " + perfil.get("fecha_nacimiento"));
        System.out.println("Foto: " + perfil.get("foto_url"));
        System.out.println("Datos actualizados correctamente");
    }

    @Test
    void actualizarCorreoElectronico() throws Exception {

        Usuario usuario = crearUsuario();

        String correoAnterior = usuario.getEmail();

        String correoNuevo = "nuevo-" + generarCodigo()
            + "@example.com";

        mockMvc.perform(
            put("/usuarios/perfil")
                .header(
                    "Authorization",
                    "Bearer " + generarToken(usuario)
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content(datosPerfil(
                    "Carlos",
                    "Perez",
                    correoNuevo,
                    "2000-05-10"
                ))
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message")
            .value("Perfil actualizado"))
        .andExpect(jsonPath("$.token").isNotEmpty());

        Map<String, Object> perfil =
            consultarPerfil(usuario.getId());

        assertEquals(correoNuevo, perfil.get("email"));

        assertTrue(
            usuarioRepository.buscarPorEmail(
                correoAnterior
            ).isEmpty()
        );

        assertEquals(
            usuario.getId(),
            usuarioRepository.buscarPorEmail(correoNuevo)
                .orElseThrow()
                .getId()
        );

        System.out.println("PIA-05 - Cambio de correo");
        System.out.println("Correo anterior: " + correoAnterior);
        System.out.println("Correo nuevo: " + correoNuevo);
        System.out.println("HTTP: 200");
        System.out.println("Nuevo token recibido");
    }

    @Test
    void rechazarCorreoDuplicado() throws Exception {

        Usuario usuario = crearUsuario();
        Usuario otroUsuario = crearUsuario();

        Map<String, Object> perfilAnterior =
            consultarPerfil(usuario.getId());

        Map<String, Object> otroPerfilAnterior =
            consultarPerfil(otroUsuario.getId());

        mockMvc.perform(
            put("/usuarios/perfil")
                .header(
                    "Authorization",
                    "Bearer " + generarToken(usuario)
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content(datosPerfil(
                    "Carlos",
                    "Perez",
                    otroUsuario.getEmail(),
                    "2000-05-10"
                ))
        )
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message")
            .value("El correo ya est\u00e1 registrado"));

        assertEquals(
            perfilAnterior,
            consultarPerfil(usuario.getId())
        );

        assertEquals(
            otroPerfilAnterior,
            consultarPerfil(otroUsuario.getId())
        );

        System.out.println("PIA-05 - Correo duplicado");
        System.out.println("HTTP: 400");
        System.out.println("Correo duplicado rechazado");
        System.out.println("Datos originales conservados");
    }

    @Test
    void rechazarNombreYApellidoVacios() throws Exception {

        Usuario usuario = crearUsuario();

        Map<String, Object> perfilAnterior =
            consultarPerfil(usuario.getId());

        mockMvc.perform(
            put("/usuarios/perfil")
                .header(
                    "Authorization",
                    "Bearer " + generarToken(usuario)
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content(datosPerfil(
                    "",
                    "",
                    usuario.getEmail(),
                    "2000-05-10"
                ))
        )
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message")
            .value("El nombre es requerido"));

        assertEquals(
            perfilAnterior,
            consultarPerfil(usuario.getId())
        );

        System.out.println("PIA-05 - Nombre y apellido vacios");
        System.out.println("HTTP: 400");
        System.out.println("El nombre es requerido");
    }

    @Test
    void rechazarFechaInvalida() throws Exception {

        Usuario usuario = crearUsuario();

        Map<String, Object> perfilAnterior =
            consultarPerfil(usuario.getId());

        mockMvc.perform(
            put("/usuarios/perfil")
                .header(
                    "Authorization",
                    "Bearer " + generarToken(usuario)
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content(datosPerfil(
                    "Andres",
                    "Lopez",
                    usuario.getEmail(),
                    "fecha-invalida"
                ))
        )
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").isNotEmpty());

        assertEquals(
            perfilAnterior,
            consultarPerfil(usuario.getId())
        );

        System.out.println("PIA-05 - Fecha invalida");
        System.out.println("HTTP: 400");
        System.out.println("Datos originales conservados");
    }

    @Test
    void rechazarSolicitudSinAutenticacion() throws Exception {

        Usuario usuario = crearUsuario();

        Map<String, Object> perfilAnterior =
            consultarPerfil(usuario.getId());

        MvcResult resultado = mockMvc.perform(
            put("/usuarios/perfil")
                .contentType(MediaType.APPLICATION_JSON)
                .content(datosPerfil(
                    "Andres",
                    "Lopez",
                    usuario.getEmail(),
                    "2000-05-10"
                ))
        ).andReturn();

        int codigo = resultado.getResponse().getStatus();

        assertTrue(
            codigo == 401 || codigo == 403,
            "Se esperaba HTTP 401 o 403, pero se obtuvo " + codigo
        );

        assertEquals(
            perfilAnterior,
            consultarPerfil(usuario.getId())
        );

        System.out.println("PIA-05 - Sin autenticacion");
        System.out.println("HTTP: " + codigo);
        System.out.println("Acceso rechazado correctamente");
        System.out.println("Datos originales conservados");
    }

    @AfterEach
    void limpiarDatosDePrueba() {

        if (!baseVerificada) {
            return;
        }

        for (Long usuarioId : usuariosPrueba) {

            jdbcTemplate.update(
                "DELETE FROM perfil_usuario WHERE usuario_id = ?",
                usuarioId
            );

            jdbcTemplate.update(
                "DELETE FROM usuario WHERE id = ?",
                usuarioId
            );
        }

        usuariosPrueba.clear();

        System.out.println("Datos auxiliares eliminados");
    }
}