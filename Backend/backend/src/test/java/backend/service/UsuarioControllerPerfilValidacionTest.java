package backend.service;

import backend.controller.UsuarioController;
import backend.entity.Usuario;
import backend.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.ResponseEntity;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Pruebas del endpoint PUT /perfil (UsuarioController.actualizarPerfil).
 *
 * El UsuarioService se simula con Mockito, por lo que estas pruebas validan lo que hace
 * el CONTROLLER (validaciones, normalización, mapeo de errores). El comportamiento real
 * de la BD (truncar o rechazar) solo se puede comprobar con una prueba de integración.
 *
 * CPI-06, CPI-07, CPI-08 y CPI-09 verifican el comportamiento ESPERADO (HTTP 400).
 * Hoy el controller no valida esos campos, así que esos cuatro tests FALLAN a propósito:
 * el test en rojo es la evidencia del defecto.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UsuarioControllerPerfilValidacionTest {

    private static final String EMAIL_ACTUAL = "alex@test.com";

    @Mock
    private UsuarioService usuarioService;

    @Mock
    private HttpServletRequest request;

    @InjectMocks
    private UsuarioController controller;

    private Usuario usuarioActualizado;

    @BeforeEach
    void setUp() {
        when(request.getAttribute("email")).thenReturn(EMAIL_ACTUAL);

        usuarioActualizado = new Usuario("Alex", "Perez", "alex@nuevo.com", "x", Usuario.RolGlobal.usuario);
        usuarioActualizado.setId(1L);

        when(usuarioService.actualizarPerfil(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(usuarioActualizado);
    }

    /** Body con todos los campos válidos. */
    private Map<String, String> bodyValido() {
        Map<String, String> body = new HashMap<>();
        body.put("name", "Alex");
        body.put("apellido", "Perez");
        body.put("email", "alex@nuevo.com");
        body.put("telefono", "3001234567");
        body.put("birthDate", "2000-05-10");
        body.put("photoUrl", "https://img.test/foto.png");
        return body;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> cuerpo(ResponseEntity<?> response) {
        return (Map<String, Object>) response.getBody();
    }

    // ---------------------------------------------------------------
    // CP-01: todos los campos válidos
    // ---------------------------------------------------------------
    @Test
    @DisplayName("CP-01 - Todos los campos válidos")
    void actualizarPerfil_camposValidos_exitoso() {
        ResponseEntity<?> response = controller.actualizarPerfil(bodyValido(), request);

        assertEquals(200, response.getStatusCode().value());
        assertEquals("Perfil actualizado", cuerpo(response).get("message"));
        assertNotNull(cuerpo(response).get("token"), "Debe regenerarse el token");

        verify(usuarioService).actualizarPerfil(EMAIL_ACTUAL, "Alex", "Perez", "alex@nuevo.com",
                "3001234567", "2000-05-10", "https://img.test/foto.png");
    }

    // ---------------------------------------------------------------
    // CPI-01: nombre de 21 caracteres (el controller no valida longitud;
    // se simula que la BD rechaza el valor)
    // ---------------------------------------------------------------
    @Test
    @DisplayName("CPI-01 - Nombre de 21 caracteres")
    void actualizarPerfil_nombre21Caracteres_laBdRechaza() {
        String nombre21 = "N".repeat(21);
        Map<String, String> body = bodyValido();
        body.put("name", nombre21);

        when(usuarioService.actualizarPerfil(any(), any(), any(), any(), any(), any(), any()))
                .thenThrow(new RuntimeException("Data too long for column 'p_nombre' at row 1 (sp_update_usuario)"));

        ResponseEntity<?> response = controller.actualizarPerfil(body, request);

        // El controller no recortó ni validó: envió los 21 caracteres al servicio
        verify(usuarioService).actualizarPerfil(EMAIL_ACTUAL, nombre21, "Perez", "alex@nuevo.com",
                "3001234567", "2000-05-10", "https://img.test/foto.png");
        assertEquals(400, response.getStatusCode().value());
        // Comportamiento actual: "update" contiene "date" y el controller lo interpreta como fecha
        assertEquals("Fecha de nacimiento inválida", cuerpo(response).get("message"));
    }

    // ---------------------------------------------------------------
    // CPI-02: apellido de 21 caracteres
    // ---------------------------------------------------------------
    @Test
    @DisplayName("CPI-02 - Apellido de 21 caracteres")
    void actualizarPerfil_apellido21Caracteres_laBdRechaza() {
        String apellido21 = "A".repeat(21);
        Map<String, String> body = bodyValido();
        body.put("apellido", apellido21);

        when(usuarioService.actualizarPerfil(any(), any(), any(), any(), any(), any(), any()))
                .thenThrow(new RuntimeException("Data too long for column 'p_apellido' at row 1 (sp_update_usuario)"));

        ResponseEntity<?> response = controller.actualizarPerfil(body, request);

        verify(usuarioService).actualizarPerfil(EMAIL_ACTUAL, "Alex", apellido21, "alex@nuevo.com",
                "3001234567", "2000-05-10", "https://img.test/foto.png");
        assertEquals(400, response.getStatusCode().value());
        assertEquals("Fecha de nacimiento inválida", cuerpo(response).get("message"));
    }

    // ---------------------------------------------------------------
    // CPI-03: nombre y apellido vacíos (también solo espacios)
    // ---------------------------------------------------------------
    @Test
    @DisplayName("CPI-03 - Nombre y apellido vacíos")
    void actualizarPerfil_nombreYApellidoVacios_badRequest() {
        Map<String, String> vacios = bodyValido();
        vacios.put("name", "");
        vacios.put("apellido", "");

        ResponseEntity<?> response = controller.actualizarPerfil(vacios, request);

        assertEquals(400, response.getStatusCode().value());
        assertEquals("El nombre es requerido", cuerpo(response).get("message"));

        // Solo espacios: el trim() también lo rechaza
        Map<String, String> espacios = bodyValido();
        espacios.put("name", "   ");
        espacios.put("apellido", "   ");

        ResponseEntity<?> response2 = controller.actualizarPerfil(espacios, request);

        assertEquals(400, response2.getStatusCode().value());
        assertEquals("El nombre es requerido", cuerpo(response2).get("message"));

        verifyNoInteractions(usuarioService);
    }

    // ---------------------------------------------------------------
    // CPI-04: correo ya registrado por otro usuario
    // ---------------------------------------------------------------
    @Test
    @DisplayName("CPI-04 - Correo ya registrado por otro usuario")
    void actualizarPerfil_correoDuplicado_badRequest() {
        when(usuarioService.actualizarPerfil(any(), any(), any(), any(), any(), any(), any()))
                .thenThrow(new RuntimeException("El correo ya está registrado"));

        ResponseEntity<?> response = controller.actualizarPerfil(bodyValido(), request);

        assertEquals(400, response.getStatusCode().value());
        assertEquals("El correo ya está registrado", cuerpo(response).get("message"));
    }

    // ---------------------------------------------------------------
    // CPI-05: email de 36 caracteres (el controller no valida longitud;
    // se simula que la BD rechaza el valor)
    // ---------------------------------------------------------------
    @Test
    @DisplayName("CPI-05 - Email de 36 caracteres")
    void actualizarPerfil_email36Caracteres_laBdRechaza() {
        String email36 = "a".repeat(27) + "@test.com"; // 36 caracteres
        assertEquals(36, email36.length());
        Map<String, String> body = bodyValido();
        body.put("email", email36);

        when(usuarioService.actualizarPerfil(any(), any(), any(), any(), any(), any(), any()))
                .thenThrow(new RuntimeException("Data too long for column 'p_email' at row 1"));

        ResponseEntity<?> response = controller.actualizarPerfil(body, request);

        verify(usuarioService).actualizarPerfil(EMAIL_ACTUAL, "Alex", "Perez", email36,
                "3001234567", "2000-05-10", "https://img.test/foto.png");
        assertEquals(400, response.getStatusCode().value());
        // Comportamiento actual: el texto contiene "email" y se traduce a un mensaje engañoso
        assertEquals("El correo ya está registrado", cuerpo(response).get("message"));
    }

    // ---------------------------------------------------------------
    // CPI-06: email sin @  -> ESPERADO: HTTP 400 (hoy responde 200)
    // ---------------------------------------------------------------
    @Test
    @DisplayName("CPI-06 - Email sin @")
    void actualizarPerfil_emailSinArroba_deberiaRechazar() {
        Map<String, String> body = bodyValido();
        body.put("email", "alexgmail.com");

        ResponseEntity<?> response = controller.actualizarPerfil(body, request);

        assertEquals(400, response.getStatusCode().value(),
                "Se esperaba rechazo por formato de correo inválido");
        verify(usuarioService, never()).actualizarPerfil(any(), any(), any(), any(), any(), any(), any());
    }

    // ---------------------------------------------------------------
    // CPI-07: teléfono con letras -> ESPERADO: HTTP 400 (hoy responde 200)
    // ---------------------------------------------------------------
    @Test
    @DisplayName("CPI-07 - Teléfono con letras")
    void actualizarPerfil_telefonoConLetras_deberiaRechazar() {
        Map<String, String> body = bodyValido();
        body.put("telefono", "abc123");

        ResponseEntity<?> response = controller.actualizarPerfil(body, request);

        assertEquals(400, response.getStatusCode().value(),
                "Se esperaba rechazo por teléfono con letras");
        verify(usuarioService, never()).actualizarPerfil(any(), any(), any(), any(), any(), any(), any());
    }

    // ---------------------------------------------------------------
    // CPI-08: fecha de nacimiento futura -> ESPERADO: HTTP 400 (hoy responde 200)
    // ---------------------------------------------------------------
    @Test
    @DisplayName("CPI-08 - Fecha de nacimiento futura")
    void actualizarPerfil_fechaFutura_deberiaRechazar() {
        Map<String, String> body = bodyValido();
        body.put("birthDate", "2099-01-01");

        ResponseEntity<?> response = controller.actualizarPerfil(body, request);

        assertEquals(400, response.getStatusCode().value(),
                "Se esperaba rechazo por fecha futura");
        verify(usuarioService, never()).actualizarPerfil(any(), any(), any(), any(), any(), any(), any());
    }

    // ---------------------------------------------------------------
    // CPI-09: URL de foto inválida -> ESPERADO: HTTP 400 (hoy responde 200)
    // ---------------------------------------------------------------
    @Test
    @DisplayName("CPI-09 - URL de foto inválida")
    void actualizarPerfil_urlFotoInvalida_deberiaRechazar() {
        Map<String, String> body = bodyValido();
        body.put("photoUrl", "sin-url");

        ResponseEntity<?> response = controller.actualizarPerfil(body, request);

        assertEquals(400, response.getStatusCode().value(),
                "Se esperaba rechazo por URL inválida");
        verify(usuarioService, never()).actualizarPerfil(any(), any(), any(), any(), any(), any(), any());
    }
}