package backend.service;

import backend.entity.Usuario;
import backend.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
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
 * Pruebas de caja blanca (camino básico) para EntrenadorService.registrarMetrica
 * CP-M7-C1: camino 1 -> los cinco valores presentes
 * CP-M7-C2: camino 2 -> sin tiempo
 * CP-M7-C3: camino 3 -> sin distancia
 * CP-M7-C4: camino 4 -> sin velocidad
 * CP-M7-C5: camino 5 -> sin técnica
 * CP-M7-C6: camino 6 -> sin rendimiento físico
 * CP-M7-C7: camino 7 -> no se obtiene el id generado
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EntrenadorServiceRegistrarMetricaTest {

    private static final String EMAIL = "entrenador@test.com";
    private static final Long ENTRENADOR_ID = 5L;
    private static final Long SESION_ID = 10L;
    private static final Long DEPORTISTA_ID = 7L;
    private static final Long SESION_ACTIVIDAD_ID = 20L;
    private static final Long METRICA_ID = 99L;

    @Mock
    private EntityManager entityManager;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private Usuario usuario;

    private EntrenadorService entrenadorService;

    private Query entrenadorQuery; // resuelve getEntrenadorId(email)
    private Query insertQuery;     // INSERT INTO metricas_sesion
    private Query idQuery;         // SELECT LAST_INSERT_ID()

    @BeforeEach
    void setUp() {
        entrenadorService = new EntrenadorService(usuarioRepository);
        ReflectionTestUtils.setField(entrenadorService, "entityManager", entityManager);

        when(usuario.getId()).thenReturn(1L);
        when(usuarioRepository.buscarPorEmail(EMAIL)).thenReturn(Optional.of(usuario));

        entrenadorQuery = mock(Query.class, Mockito.RETURNS_SELF);
        insertQuery = mock(Query.class, Mockito.RETURNS_SELF);
        idQuery = mock(Query.class, Mockito.RETURNS_SELF);

        when(entrenadorQuery.getResultList()).thenReturn(List.of(ENTRENADOR_ID));
        when(entityManager.createNativeQuery(anyString())).thenReturn(entrenadorQuery);

        when(entityManager.createNativeQuery(startsWith("INSERT INTO metricas_sesion")))
                .thenReturn(insertQuery);
        when(insertQuery.executeUpdate()).thenReturn(1);

        when(entityManager.createNativeQuery(eq("SELECT LAST_INSERT_ID()")))
                .thenReturn(idQuery);
        when(idQuery.getResultList()).thenReturn(List.of(METRICA_ID));
    }

    /** Body con los cinco valores presentes (camino 1). */
    private Map<String, Object> bodyCompleto() {
        Map<String, Object> body = new HashMap<>();
        body.put("deportistaId", 7);
        body.put("sesionActividadId", 20);
        body.put("tiempo", "12.5");
        body.put("distancia", "100");
        body.put("velocidad", "8.0");
        body.put("tecnica", "8");
        body.put("rendimientoFisico", "9");
        body.put("observaciones", "Buen desempeño");
        return body;
    }

    private void verificarComunes() {
        verify(insertQuery).setParameter(1, DEPORTISTA_ID);
        verify(insertQuery).setParameter(2, ENTRENADOR_ID);
        verify(insertQuery).setParameter(3, SESION_ID);
        verify(insertQuery).setParameter(4, SESION_ACTIVIDAD_ID);
        verify(insertQuery).setParameter(10, "Buen desempeño");
        verify(insertQuery).executeUpdate();
    }

    private void verificarRespuestaExitosa(Map<String, Object> result) {
        assertEquals(METRICA_ID, result.get("metricaId"));
        assertEquals("Métrica registrada correctamente", result.get("message"));
    }

    // ---------------------------------------------------------------
    // CP-M7-C1: los cinco valores presentes (camino 1)
    // ---------------------------------------------------------------
    @Test
    @DisplayName("CP-M7-C1 - Registrar una métrica con los cinco valores")
    void registrarMetrica_conCincoValores_exitoso() {
        Map<String, Object> result = entrenadorService.registrarMetrica(EMAIL, SESION_ID, bodyCompleto());

        verificarComunes();
        verify(insertQuery).setParameter(5, 12.5);
        verify(insertQuery).setParameter(6, 100.0);
        verify(insertQuery).setParameter(7, 8.0);
        verify(insertQuery).setParameter(8, 8);
        verify(insertQuery).setParameter(9, 9);
        verificarRespuestaExitosa(result);
    }

    // ---------------------------------------------------------------
    // CP-M7-C2: sin tiempo (camino 2)
    // ---------------------------------------------------------------
    @Test
    @DisplayName("CP-M7-C2 - Registrar una métrica sin tiempo")
    void registrarMetrica_sinTiempo_guardaNull() {
        Map<String, Object> body = bodyCompleto();
        body.put("tiempo", "");

        Map<String, Object> result = entrenadorService.registrarMetrica(EMAIL, SESION_ID, body);

        verificarComunes();
        verify(insertQuery).setParameter(eq(5), ArgumentMatchers.<Object>isNull());
        verify(insertQuery).setParameter(6, 100.0);
        verify(insertQuery).setParameter(7, 8.0);
        verify(insertQuery).setParameter(8, 8);
        verify(insertQuery).setParameter(9, 9);
        verificarRespuestaExitosa(result);
    }

    // ---------------------------------------------------------------
    // CP-M7-C3: sin distancia (camino 3)
    // ---------------------------------------------------------------
    @Test
    @DisplayName("CP-M7-C3 - Registrar una métrica sin distancia")
    void registrarMetrica_sinDistancia_guardaNull() {
        Map<String, Object> body = bodyCompleto();
        body.put("distancia", "");

        Map<String, Object> result = entrenadorService.registrarMetrica(EMAIL, SESION_ID, body);

        verificarComunes();
        verify(insertQuery).setParameter(5, 12.5);
        verify(insertQuery).setParameter(eq(6), ArgumentMatchers.<Object>isNull());
        verify(insertQuery).setParameter(7, 8.0);
        verify(insertQuery).setParameter(8, 8);
        verify(insertQuery).setParameter(9, 9);
        verificarRespuestaExitosa(result);
    }

    // ---------------------------------------------------------------
    // CP-M7-C4: sin velocidad (camino 4)
    // ---------------------------------------------------------------
    @Test
    @DisplayName("CP-M7-C4 - Registrar una métrica sin velocidad")
    void registrarMetrica_sinVelocidad_guardaNull() {
        Map<String, Object> body = bodyCompleto();
        body.put("velocidad", "");

        Map<String, Object> result = entrenadorService.registrarMetrica(EMAIL, SESION_ID, body);

        verificarComunes();
        verify(insertQuery).setParameter(5, 12.5);
        verify(insertQuery).setParameter(6, 100.0);
        verify(insertQuery).setParameter(eq(7), ArgumentMatchers.<Object>isNull());
        verify(insertQuery).setParameter(8, 8);
        verify(insertQuery).setParameter(9, 9);
        verificarRespuestaExitosa(result);
    }

    // ---------------------------------------------------------------
    // CP-M7-C5: sin técnica (camino 5)
    // ---------------------------------------------------------------
    @Test
    @DisplayName("CP-M7-C5 - Registrar una métrica sin técnica")
    void registrarMetrica_sinTecnica_guardaNull() {
        Map<String, Object> body = bodyCompleto();
        body.put("tecnica", "");

        Map<String, Object> result = entrenadorService.registrarMetrica(EMAIL, SESION_ID, body);

        verificarComunes();
        verify(insertQuery).setParameter(5, 12.5);
        verify(insertQuery).setParameter(6, 100.0);
        verify(insertQuery).setParameter(7, 8.0);
        verify(insertQuery).setParameter(eq(8), ArgumentMatchers.<Object>isNull());
        verify(insertQuery).setParameter(9, 9);
        verificarRespuestaExitosa(result);
    }

    // ---------------------------------------------------------------
    // CP-M7-C6: sin rendimiento físico (camino 6)
    // ---------------------------------------------------------------
    @Test
    @DisplayName("CP-M7-C6 - Registrar una métrica sin rendimiento físico")
    void registrarMetrica_sinRendimientoFisico_guardaNull() {
        Map<String, Object> body = bodyCompleto();
        body.put("rendimientoFisico", "");

        Map<String, Object> result = entrenadorService.registrarMetrica(EMAIL, SESION_ID, body);

        verificarComunes();
        verify(insertQuery).setParameter(5, 12.5);
        verify(insertQuery).setParameter(6, 100.0);
        verify(insertQuery).setParameter(7, 8.0);
        verify(insertQuery).setParameter(8, 8);
        verify(insertQuery).setParameter(eq(9), ArgumentMatchers.<Object>isNull());
        verificarRespuestaExitosa(result);
    }

    // ---------------------------------------------------------------
    // CP-M7-C7: no se obtiene el id generado (camino 7)
    // ---------------------------------------------------------------
    @Test
    @DisplayName("CP-M7-C7 - Registrar una métrica sin obtener el id generado")
    void registrarMetrica_sinIdGenerado_devuelveMetricaIdNull() {
        when(idQuery.getResultList()).thenReturn(List.of()); // idRows.isEmpty() == true

        Map<String, Object> result = entrenadorService.registrarMetrica(EMAIL, SESION_ID, bodyCompleto());

        verificarComunes();
        assertTrue(result.containsKey("metricaId"));
        assertNull(result.get("metricaId"));
        assertEquals("Métrica registrada correctamente", result.get("message"));
    }
}