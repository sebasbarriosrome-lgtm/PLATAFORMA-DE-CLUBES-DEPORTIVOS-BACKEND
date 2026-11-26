package backend.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.entity.Usuario;
import backend.repository.ClubRepository;
import backend.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Pruebas del camino básico - Módulo 2: ClubService.crearClub
 * Camino 1: 1-2-4-5-6 (usuario encontrado)
 * Camino 2: 1-2-3-6   (usuario no encontrado)
 */
@ExtendWith(MockitoExtension.class)
class ClubServiceCrearClubTest {

    @Mock
    private ClubRepository clubRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private EntityManager entityManager;

    @Mock
    private Query query;

    @Mock
    private Usuario usuario;

    private ClubService clubService;

    @BeforeEach
    void setUp() {
        clubService = new ClubService(clubRepository, usuarioRepository);
        // El EntityManager se inyecta con @PersistenceContext (campo), no por constructor
        ReflectionTestUtils.setField(clubService, "entityManager", entityManager);
    }

    @Test
    @DisplayName("CP-M2-C1 - Camino 1: usuario encontrado, club creado y asignado como admin")
    void crearClub_usuarioExiste_creaClubYAsignaAdmin() {
        // Arrange
        String email = "admin.club@gmail.com";
        when(usuario.getId()).thenReturn(7L);
        when(usuarioRepository.buscarPorEmail(email)).thenReturn(Optional.of(usuario));
        when(entityManager.createNativeQuery(anyString())).thenReturn(query);
        when(query.getSingleResult()).thenReturn(15L);

        // Act + Assert (paso 1)
        assertDoesNotThrow(() -> clubService.crearClub(
                "Club Atlético Valledupar", "Valledupar", "Club de formación deportiva",
                "", "", "#1477f8", "#22c55e", "3001234567", email));

        // Paso 2: se llamó al SP con los datos ingresados
        verify(clubRepository).crearClub(
                "Club Atlético Valledupar", "Valledupar", "Club de formación deportiva",
                "", "", "#1477f8", "#22c55e", "3001234567");

        // Paso 3: se consultó el usuario por email
        verify(usuarioRepository).buscarPorEmail(email);

        // Paso 4: el usuario queda como admin del club 15
        verify(clubRepository).crearUsuarioClub(7L, 15L, "admin");
    }

    @Test
    @DisplayName("CP-M2-C2 - Camino 2: usuario no encontrado lanza excepción")
    void crearClub_usuarioNoExiste_lanzaExcepcion() {
        // Arrange
        String email = "noexiste@correo.com";
        when(usuarioRepository.buscarPorEmail(email)).thenReturn(Optional.empty());

        // Act + Assert (paso 1)
        RuntimeException ex = assertThrows(RuntimeException.class, () -> clubService.crearClub(
                "Club Atlético Valledupar", "Valledupar", "Club de formación deportiva",
                "", "", "#1477f8", "#22c55e", "3001234567", email));
        assertEquals("Usuario no encontrado", ex.getMessage());

        // Paso 2: nunca se asigna administrador
        verify(clubRepository, never()).crearUsuarioClub(any(), any(), anyString());

        // Paso 3: nunca se consulta el id del club
        verify(entityManager, never()).createNativeQuery(anyString());
    }
}