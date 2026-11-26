package backend.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.entity.Usuario;
import backend.repository.ClubRepository;
import backend.repository.UsuarioRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Pruebas del camino básico - Módulo 4: ClubService.crearSolicitud (POST /clubs/solicitud)
 *
 * Camino 1: 1-3-4-5-8     rol deportista
 * Camino 2: 1-3-4-6-7-8   rol entrenador
 * Camino 3: 1-3-4-6-8     rol distinto (ni deportista ni entrenador)
 * Camino 4: 1-2-8         usuario no encontrado
 */
@ExtendWith(MockitoExtension.class)
class ClubServiceCrearSolicitudTest {

    private static final String EMAIL = "alexander@gmail.com";
    private static final Long CLUB_ID = 3L;
    private static final Long USUARIO_ID = 7L;
    private static final Long SOLICITUD_ID = 10L;

    @Mock
    private ClubRepository clubRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    private ClubService clubService;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        clubService = new ClubService(clubRepository, usuarioRepository);
        usuario = new Usuario();
        usuario.setId(USUARIO_ID);
    }

    @Test
    @DisplayName("CP-M4-C1 - Camino 1: solicitud de deportista guarda peso y estatura")
    void camino1_deportista() {
        String mensaje = "Deseo unirme al club";
        when(usuarioRepository.buscarPorEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(clubRepository.crearSolicitud(USUARIO_ID, CLUB_ID, "deportista", mensaje))
                .thenReturn(SOLICITUD_ID);

        assertDoesNotThrow(() -> clubService.crearSolicitud(
                EMAIL, CLUB_ID, "deportista", mensaje, 70.0, 175L, null, null));

        verify(clubRepository).crearSolicitud(USUARIO_ID, CLUB_ID, "deportista", mensaje);
        verify(clubRepository).crearSolicitudDeportiva(SOLICITUD_ID, 70.0, 175L, null, null);
    }

    @Test
    @DisplayName("CP-M4-C2 - Camino 2: solicitud de entrenador guarda experiencia y especialidad")
    void camino2_entrenador() {
        String mensaje = "Deseo entrenar un grupo";
        String experiencia = "5 años entrenando fútbol juvenil";
        String especialidad = "Fútbol, preparación física";
        when(usuarioRepository.buscarPorEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(clubRepository.crearSolicitud(USUARIO_ID, CLUB_ID, "entrenador", mensaje))
                .thenReturn(SOLICITUD_ID);

        assertDoesNotThrow(() -> clubService.crearSolicitud(
                EMAIL, CLUB_ID, "entrenador", mensaje, null, null, experiencia, especialidad));

        verify(clubRepository).crearSolicitud(USUARIO_ID, CLUB_ID, "entrenador", mensaje);
        verify(clubRepository).crearSolicitudDeportiva(SOLICITUD_ID, null, null, experiencia, especialidad);
    }

    @Test
    @DisplayName("CP-M4-C3 - Camino 3: rol distinto solo crea la solicitud, sin detalle")
    void camino3_rolDistinto() {
        String mensaje = "Quiero colaborar";
        when(usuarioRepository.buscarPorEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(clubRepository.crearSolicitud(USUARIO_ID, CLUB_ID, "arbitro", mensaje))
                .thenReturn(SOLICITUD_ID);

        assertDoesNotThrow(() -> clubService.crearSolicitud(
                EMAIL, CLUB_ID, "arbitro", mensaje, null, null, null, null));

        verify(clubRepository).crearSolicitud(USUARIO_ID, CLUB_ID, "arbitro", mensaje);
        // No se registra ningún detalle deportivo
        verify(clubRepository, never()).crearSolicitudDeportiva(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("CP-M4-C4 - Camino 4: usuario no encontrado lanza excepción")
    void camino4_usuarioNoEncontrado() {
        String email = "noexiste@correo.com";
        when(usuarioRepository.buscarPorEmail(email)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class, () -> clubService.crearSolicitud(
                email, CLUB_ID, "deportista", "Deseo unirme al club", 70.0, 175L, null, null));

        assertEquals("Usuario no encontrado", ex.getMessage());
        verify(clubRepository, never()).crearSolicitud(any(), any(), any(), any());
        verify(clubRepository, never()).crearSolicitudDeportiva(any(), any(), any(), any(), any());
    }
}