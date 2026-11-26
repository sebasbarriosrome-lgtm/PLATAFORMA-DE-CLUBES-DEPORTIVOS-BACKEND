package backend.integration;

import backend.repository.UsuarioRepository;
import backend.service.ClubService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class ClubServiceIntegrationTest {

    @Autowired
    private ClubService clubService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void verificarBaseDeDatos() {

        assertEquals(
            "plataformaclubes_test",
            jdbcTemplate.queryForObject(
                "SELECT DATABASE()", String.class
            )
        );
    }

    private String generarCodigo() {
        return UUID.randomUUID()
            .toString().substring(0, 8);
    }

    private void crearClub(String nombre, String email) {

        clubService.crearClub(
            nombre,
            "Valledupar",
            "Club de pruebas de integracion",
            "https://example.com/logo.png",
            "https://example.com/banner.png",
            "#1477f8",
            "#22c55e",
            "3001234567",
            email
        );
    }

    @Test
    @Transactional
    void crearClubYAsignarAdministrador() {

        String codigo = generarCodigo();

        String email = "pia03-" + codigo + "@example.com";
        String nombreClub = "Club Servicio " + codigo;

        String password = new BCryptPasswordEncoder()
            .encode("ClubZone2026*");

        // Crear usuario de prueba
        usuarioRepository.registrarUsuario(
            "Carlos",
            "Perez",
            email,
            password
        );

        Long usuarioId = usuarioRepository
            .buscarPorEmail(email)
            .orElseThrow()
            .getId();

        // Crear club mediante el servicio real
        crearClub(nombreClub, email);

        // Consultar el club registrado
        Map<String, Object> club = jdbcTemplate.queryForMap(
            "SELECT id, nombre, slug, estado FROM club WHERE nombre = ?",
            nombreClub
        );

        Long clubId = ((Number) club.get("id")).longValue();

        assertNotNull(clubId);
        assertEquals(nombreClub, club.get("nombre"));
        assertEquals("activo", club.get("estado"));

        String slugEsperado = nombreClub.trim()
            .toLowerCase(Locale.ROOT)
            .replace(" ", "-");

        assertEquals(slugEsperado, club.get("slug"));

        // Consultar la relacion usuario-club
        Map<String, Object> relacion = jdbcTemplate.queryForMap(
            """
            SELECT usuario_id, club_id, rol, estado
            FROM usuario_club
            WHERE usuario_id = ? AND club_id = ?
            """,
            usuarioId,
            clubId
        );

        assertEquals(
            usuarioId,
            ((Number) relacion.get("usuario_id")).longValue()
        );

        assertEquals(
            clubId,
            ((Number) relacion.get("club_id")).longValue()
        );

        assertEquals("admin", relacion.get("rol"));
        assertEquals("activo", relacion.get("estado"));

        System.out.println("PIA-03 - Creacion y asignacion");
        System.out.println("Usuario ID: " + usuarioId);
        System.out.println("Club ID: " + clubId);
        System.out.println("Club: " + nombreClub);
        System.out.println("Slug: " + club.get("slug"));
        System.out.println("Rol: " + relacion.get("rol"));
        System.out.println("Estado: " + relacion.get("estado"));
        System.out.println("Administrador asignado correctamente");
    }

    @Test
    void rechazarUsuarioInexistente() {

        String codigo = generarCodigo();

        String email = "noexiste-" + codigo + "@example.com";
        String nombreClub = "Club Invalido " + codigo;

        assertTrue(
            usuarioRepository.buscarPorEmail(email).isEmpty()
        );

        // Intentar crear un club sin usuario existente
        RuntimeException excepcion = assertThrows(
            RuntimeException.class,
            () -> crearClub(nombreClub, email)
        );

        assertEquals(
            "Usuario no encontrado",
            excepcion.getMessage()
        );

        // Comprobar que se revirtio la creacion
        Integer cantidad = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM club WHERE nombre = ?",
            Integer.class,
            nombreClub
        );

        assertEquals(0, cantidad);

        System.out.println("PIA-03 - Usuario inexistente");
        System.out.println("Correo: " + email);
        System.out.println("Excepcion: " + excepcion.getMessage());
        System.out.println("Clubes invalidos registrados: " + cantidad);
        System.out.println("Reversion de la operacion correcta");
    }

    @Test
    @Transactional
    void rechazarClubDuplicado() {

        String codigo = generarCodigo();

        String email = "dup03-" + codigo + "@example.com";
        String nombreClub = "Club Duplicado " + codigo;

        String password = new BCryptPasswordEncoder()
            .encode("ClubZone2026*");

        usuarioRepository.registrarUsuario(
            "Juan",
            "Lopez",
            email,
            password
        );

        // Crear el primer club
        crearClub(nombreClub, email);

        Integer cantidad = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM club WHERE nombre = ?",
            Integer.class,
            nombreClub
        );

        assertEquals(1, cantidad);

        // Intentar crear nuevamente el mismo club
        RuntimeException excepcion = assertThrows(
            RuntimeException.class,
            () -> crearClub(nombreClub, email)
        );

        assertTrue(
            excepcion.getMessage()
                .contains("El club ya existe en esa ciudad")
        );

        System.out.println("PIA-03 - Club duplicado");
        System.out.println("Club: " + nombreClub);
        System.out.println("Registro duplicado rechazado");
        System.out.println("Excepcion: " + excepcion.getMessage());
    }
}