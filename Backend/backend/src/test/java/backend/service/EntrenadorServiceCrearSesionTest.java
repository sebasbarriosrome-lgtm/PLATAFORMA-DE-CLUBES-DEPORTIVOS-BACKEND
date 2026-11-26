package backend.service;

import jakarta.persistence.EntityManager; // Si usas Spring Boot 2: javax.persistence
import jakarta.persistence.Query;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import backend.entity.Usuario;
import backend.repository.UsuarioRepository;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.*;

/**
 * Pruebas de caja blanca (camino básico) para EntrenadorService.crearSesion
 * CP-M6-C1: camino 1 -> 1-2-4-5-7-8-9-11-12
 * CP-M6-C2: camino 2 -> 1-2-3-5-7-8-9-11-12
 * CP-M6-C3: camino 3 -> 1-2-4-5-6-8-9-11-12
 * CP-M6-C4: camino 4 -> 1-2-4-5-7-8-9-10-12
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EntrenadorServiceCrearSesionTest {

    private static final String EMAIL = "entrenador@test.com";
    private static final Long ENTRENADOR_ID = 5L;
    private static final Long SESION_ID = 99L;

    @Mock
    private EntityManager entityManager;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private Usuario usuario;

    private EntrenadorService entrenadorService;

    private Query entrenadorQuery; // resuelve getEntrenadorId(email)
    private Query insertQuery;     // INSERT INTO sesion_entrenamiento
    private Query idQuery;         // SELECT LAST_INSERT_ID()

    @BeforeEach
    void setUp() {
        // El servicio recibe el repositorio por constructor y el EntityManager por @PersistenceContext
        entrenadorService = new EntrenadorService(usuarioRepository);
        ReflectionTestUtils.setField(entrenadorService, "entityManager", entityManager);

        // getEntrenadorId: primero busca el usuario por email
        when(usuario.getId()).thenReturn(1L);
        when(usuarioRepository.buscarPorEmail(EMAIL)).thenReturn(Optional.of(usuario));

        // RETURNS_SELF => setParameter(...) devuelve el mismo Query (encadenamiento)
        entrenadorQuery = mock(Query.class, Mockito.RETURNS_SELF);
        insertQuery = mock(Query.class, Mockito.RETURNS_SELF);
        idQuery = mock(Query.class, Mockito.RETURNS_SELF);

        // Cualquier query nativa (la de getEntrenadorId) devuelve el id del entrenador
        when(entrenadorQuery.getSingleResult()).thenReturn(ENTRENADOR_ID);
        when(entrenadorQuery.getResultList()).thenReturn(List.of(ENTRENADOR_ID));
        when(entityManager.createNativeQuery(anyString())).thenReturn(entrenadorQuery);

        // Los stubs más específicos sobrescriben al genérico
        when(entityManager.createNativeQuery(startsWith("INSERT INTO sesion_entrenamiento")))
                .thenReturn(insertQuery);
        when(insertQuery.executeUpdate()).thenReturn(1);

        when(entityManager.createNativeQuery(eq("SELECT LAST_INSERT_ID()")))
                .thenReturn(idQuery);
        when(idQuery.getResultList()).thenReturn(List.of(SESION_ID));
    }

    private Map<String, Object> body(String horaInicio, String horaFin) {
        Map<String, Object> body = new HashMap<>();
        body.put("grupoId", 3);
        body.put("fecha", "2026-11-10");
        body.put("horaInicio", horaInicio);
        body.put("horaFin", horaFin);
        body.put("descripcion", "Entrenamiento de resistencia");
        return body;
    }

    // ---------------------------------------------------------------
    // CP-M6-C1: grupo, fecha y ambas horas (camino 1: 1-2-4-5-7-8-9-11-12)
    // ---------------------------------------------------------------
    @Test
    @DisplayName("CP-M6-C1 - Crear sesión con grupo, fecha y ambas horas")
    void crearSesion_conAmbasHoras_exitoso() {
        Map<String, Object> result = entrenadorService.crearSesion(EMAIL, body("08:00", "10:00"));

        verify(insertQuery).setParameter(1, 3L);
        verify(insertQuery).setParameter(2, ENTRENADOR_ID);
        verify(insertQuery).setParameter(3, "2026-11-10");
        verify(insertQuery).setParameter(4, "08:00");
        verify(insertQuery).setParameter(5, "10:00");
        verify(insertQuery).setParameter(6, "Entrenamiento de resistencia");
        verify(insertQuery).executeUpdate();

        assertEquals(SESION_ID, result.get("sesionId"));
        assertEquals("Sesión creada correctamente", result.get("message"));
    }

    // ---------------------------------------------------------------
    // CP-M6-C2: hora de inicio vacía (camino 2: 1-2-3-5-7-8-9-11-12)
    // ---------------------------------------------------------------
    @Test
    @DisplayName("CP-M6-C2 - Crear sesión con la hora de inicio vacía")
    void crearSesion_horaInicioVacia_guardaNull() {
        Map<String, Object> result = entrenadorService.crearSesion(EMAIL, body("", "10:00"));

        verify(insertQuery).setParameter(eq(4), ArgumentMatchers.<Object>isNull());
        verify(insertQuery).setParameter(5, "10:00");
        verify(insertQuery).executeUpdate();

        assertEquals(SESION_ID, result.get("sesionId"));
        assertEquals("Sesión creada correctamente", result.get("message"));
    }

    // ---------------------------------------------------------------
    // CP-M6-C3: hora de fin vacía (camino 3: 1-2-4-5-6-8-9-11-12)
    // ---------------------------------------------------------------
    @Test
    @DisplayName("CP-M6-C3 - Crear sesión con la hora de fin vacía")
    void crearSesion_horaFinVacia_guardaNull() {
        Map<String, Object> result = entrenadorService.crearSesion(EMAIL, body("08:00", ""));

        verify(insertQuery).setParameter(4, "08:00");
        verify(insertQuery).setParameter(eq(5), ArgumentMatchers.<Object>isNull());
        verify(insertQuery).executeUpdate();

        assertEquals(SESION_ID, result.get("sesionId"));
        assertEquals("Sesión creada correctamente", result.get("message"));
    }

    // ---------------------------------------------------------------
    // CP-M6-C4: no se obtiene el id generado (camino 4: 1-2-4-5-7-8-9-10-12)
    // ---------------------------------------------------------------
    @Test
    @DisplayName("CP-M6-C4 - Crear sesión cuando no se obtiene el id generado")
    void crearSesion_sinIdGenerado_devuelveSesionIdNull() {
        when(idQuery.getResultList()).thenReturn(List.of()); // idRows.isEmpty() == true

        Map<String, Object> result = entrenadorService.crearSesion(EMAIL, body("08:00", "10:00"));

        verify(insertQuery).executeUpdate();

        assertTrue(result.containsKey("sesionId"));
        assertNull(result.get("sesionId"));
        assertEquals("Sesión creada correctamente", result.get("message"));
    }
}