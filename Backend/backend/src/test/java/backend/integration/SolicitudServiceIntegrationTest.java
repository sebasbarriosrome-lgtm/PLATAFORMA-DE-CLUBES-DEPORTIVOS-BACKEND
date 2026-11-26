package backend.integration;

import backend.repository.UsuarioRepository;
import backend.repository.ClubRepository;
import backend.service.ClubService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.UUID;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class SolicitudServiceIntegrationTest {

    @Autowired
    private ClubService clubService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ClubRepository clubRepository;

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

    private String crearUsuario() {

        String email = "pia04-" + generarCodigo()
            + "@example.com";

        String password = new BCryptPasswordEncoder()
            .encode("ClubZone2026*");

        usuarioRepository.registrarUsuario(
            "Carlos", "Perez", email, password
        );

        return email;
    }

    private Long crearClub() {

        String nombre = "Club Solicitud " + generarCodigo();

        clubRepository.crearClub(
            nombre,
            "Valledupar",
            "Club de pruebas de integracion",
            "https://example.com/logo.png",
            "https://example.com/banner.png",
            "#1477f8",
            "#22c55e",
            "3001234567"
        );

        return jdbcTemplate.queryForObject(
            "SELECT id FROM club WHERE nombre = ?",
            Long.class,
            nombre
        );
    }

    private Long obtenerUsuarioId(String email) {

        return usuarioRepository.buscarPorEmail(email)
            .orElseThrow()
            .getId();
    }

    private Map<String, Object> consultarSolicitud(
            Long usuarioId, Long clubId) {

        return jdbcTemplate.queryForMap(
            """
            SELECT
                s.id AS solicitud_id,
                s.usuario_id,
                s.club_id,
                s.rol_solicitado,
                s.mensaje,
                s.estado,
                sd.solicitud_id AS detalle_solicitud_id,
                sd.peso,
                sd.estatura,
                sd.experiencia,
                sd.especialidad
            FROM solicitud s
            INNER JOIN solicitud_deportiva sd
                ON s.id = sd.solicitud_id
            WHERE s.usuario_id = ?
            AND s.club_id = ?
            """,
            usuarioId,
            clubId
        );
    }

    private boolean contieneMensaje(
            Throwable excepcion, String mensaje) {

        Throwable causa = excepcion;

        while (causa != null) {

            if (causa.getMessage() != null &&
                causa.getMessage().contains(mensaje)) {
                return true;
            }

            causa = causa.getCause();
        }

        return false;
    }

    @Test
    @Transactional
    void crearSolicitudDeportista() {

        String email = crearUsuario();
        Long usuarioId = obtenerUsuarioId(email);
        Long clubId = crearClub();

        clubService.crearSolicitud(
            email,
            clubId,
            "deportista",
            "Deseo ingresar al club",
            70.0,
            175L,
            null,
            null
        );

        Map<String, Object> solicitud =
            consultarSolicitud(usuarioId, clubId);

        assertEquals("deportista",
            solicitud.get("rol_solicitado"));

        assertEquals("pendiente",
            solicitud.get("estado"));

        assertEquals("Deseo ingresar al club",
            solicitud.get("mensaje"));

        assertEquals(
            70.0,
            ((Number) solicitud.get("peso")).doubleValue(),
            0.001
        );

        assertEquals(
            175L,
            ((Number) solicitud.get("estatura")).longValue()
        );

        assertNull(solicitud.get("experiencia"));
        assertNull(solicitud.get("especialidad"));

        assertEquals(
            solicitud.get("solicitud_id"),
            solicitud.get("detalle_solicitud_id")
        );

        System.out.println("PIA-04 - Solicitud deportista");
        System.out.println("Solicitud ID: "
            + solicitud.get("solicitud_id"));
        System.out.println("Usuario ID: " + usuarioId);
        System.out.println("Club ID: " + clubId);
        System.out.println("Rol: "
            + solicitud.get("rol_solicitado"));
        System.out.println("Estado: "
            + solicitud.get("estado"));
        System.out.println("Peso: "
            + solicitud.get("peso"));
        System.out.println("Estatura: "
            + solicitud.get("estatura"));
        System.out.println("Relacion entre tablas correcta");
    }

    @Test
    @Transactional
    void crearSolicitudEntrenador() {

        String email = crearUsuario();
        Long usuarioId = obtenerUsuarioId(email);
        Long clubId = crearClub();

        clubService.crearSolicitud(
            email,
            clubId,
            "entrenador",
            "Deseo trabajar como entrenador",
            null,
            null,
            "5 anios de experiencia",
            "Futbol"
        );

        Map<String, Object> solicitud =
            consultarSolicitud(usuarioId, clubId);

        assertEquals("entrenador",
            solicitud.get("rol_solicitado"));

        assertEquals("pendiente",
            solicitud.get("estado"));

        assertEquals("Deseo trabajar como entrenador",
            solicitud.get("mensaje"));

        assertEquals("5 anios de experiencia",
            solicitud.get("experiencia"));

        assertEquals("Futbol",
            solicitud.get("especialidad"));

        assertNull(solicitud.get("peso"));
        assertNull(solicitud.get("estatura"));

        assertEquals(
            solicitud.get("solicitud_id"),
            solicitud.get("detalle_solicitud_id")
        );

        System.out.println("PIA-04 - Solicitud entrenador");
        System.out.println("Solicitud ID: "
            + solicitud.get("solicitud_id"));
        System.out.println("Rol: "
            + solicitud.get("rol_solicitado"));
        System.out.println("Estado: "
            + solicitud.get("estado"));
        System.out.println("Experiencia: "
            + solicitud.get("experiencia"));
        System.out.println("Especialidad: "
            + solicitud.get("especialidad"));
        System.out.println("Relacion entre tablas correcta");
    }

    @Test
    @Transactional
    void rechazarSolicitudDuplicada() {

        String email = crearUsuario();
        Long usuarioId = obtenerUsuarioId(email);
        Long clubId = crearClub();

        clubService.crearSolicitud(
            email, clubId, "deportista",
            "Primera solicitud",
            70.0, 175L, null, null
        );

        RuntimeException excepcion = assertThrows(
            RuntimeException.class,
            () -> clubService.crearSolicitud(
                email, clubId, "deportista",
                "Solicitud duplicada",
                70.0, 175L, null, null
            )
        );

        assertTrue(contieneMensaje(
            excepcion,
            "Ya existe una solicitud pendiente"
        ));

        Integer cantidad = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM solicitud WHERE usuario_id = ?",
            Integer.class,
            usuarioId
        );

        assertEquals(1, cantidad);

        System.out.println("PIA-04 - Solicitud duplicada");
        System.out.println("Solicitudes encontradas: "
            + cantidad);
        System.out.println("Solicitud duplicada rechazada");
        System.out.println("Excepcion: "
            + excepcion.getMessage());
    }

    @Test
    @Transactional
    void rechazarUsuarioConClubActivo() {

        String email = crearUsuario();
        Long usuarioId = obtenerUsuarioId(email);

        Long clubActual = crearClub();
        Long clubDestino = crearClub();

        clubRepository.crearUsuarioClub(
            usuarioId,
            clubActual,
            "deportista"
        );

        RuntimeException excepcion = assertThrows(
            RuntimeException.class,
            () -> clubService.crearSolicitud(
                email, clubDestino, "deportista",
                "Nueva solicitud",
                70.0, 175L, null, null
            )
        );

        assertTrue(contieneMensaje(
            excepcion,
            "El usuario ya pertenece a un club"
        ));

        Integer cantidad = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM solicitud WHERE usuario_id = ?",
            Integer.class,
            usuarioId
        );

        assertEquals(0, cantidad);

        System.out.println("PIA-04 - Usuario con club activo");
        System.out.println("Solicitudes registradas: "
            + cantidad);
        System.out.println("Solicitud rechazada correctamente");
        System.out.println("Excepcion: "
            + excepcion.getMessage());
    }

    @Test
    @Transactional
    void rechazarUsuarioInexistente() {

        Long clubId = crearClub();

        String email = "noexiste-" + generarCodigo()
            + "@example.com";

        assertTrue(
            usuarioRepository.buscarPorEmail(email).isEmpty()
        );

        RuntimeException excepcion = assertThrows(
            RuntimeException.class,
            () -> clubService.crearSolicitud(
                email, clubId, "deportista",
                "Solicitud invalida",
                70.0, 175L, null, null
            )
        );

        assertEquals(
            "Usuario no encontrado",
            excepcion.getMessage()
        );

        Integer cantidad = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM solicitud WHERE club_id = ?",
            Integer.class,
            clubId
        );

        assertEquals(0, cantidad);

        System.out.println("PIA-04 - Usuario inexistente");
        System.out.println("Solicitudes registradas: "
            + cantidad);
        System.out.println("Excepcion: "
            + excepcion.getMessage());
    }

    @Test
    @Transactional
    void rechazarClubInexistente() {

        String email = crearUsuario();
        Long usuarioId = obtenerUsuarioId(email);

        Long clubId = Long.MAX_VALUE;

        assertEquals(
            0,
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM club WHERE id = ?",
                Integer.class,
                clubId
            )
        );

        RuntimeException excepcion = assertThrows(
            RuntimeException.class,
            () -> clubService.crearSolicitud(
                email, clubId, "deportista",
                "Solicitud invalida",
                70.0, 175L, null, null
            )
        );

        assertTrue(contieneMensaje(
            excepcion,
            "foreign key constraint fails"
        ));

        Integer cantidad = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM solicitud WHERE usuario_id = ?",
            Integer.class,
            usuarioId
        );

        assertEquals(0, cantidad);

        System.out.println("PIA-04 - Club inexistente");
        System.out.println("Solicitudes registradas: "
            + cantidad);
        System.out.println("Excepcion: "
            + excepcion.getMessage());
    }

    @Test
    void revertirSolicitudConPesoInvalido() {

        String codigo = generarCodigo();
        String email = "rollback-" + codigo + "@example.com";
        String nombreClub = "Club Rollback " + codigo;

        try {

            // Preparar datos independientes de la transaccion
            // del servicio que se va a comprobar.

            jdbcTemplate.update(
                """
                INSERT INTO usuario
                    (nombre, apellido, email, password)
                VALUES (?, ?, ?, ?)
                """,
                "Carlos",
                "Perez",
                email,
                new BCryptPasswordEncoder()
                    .encode("ClubZone2026*")
            );

            jdbcTemplate.update(
                """
                INSERT INTO club
                    (nombre, slug, ciudad)
                VALUES (?, ?, ?)
                """,
                nombreClub,
                "club-rollback-" + codigo,
                "Valledupar"
            );

            Long usuarioId = obtenerUsuarioId(email);

            Long clubId = jdbcTemplate.queryForObject(
                "SELECT id FROM club WHERE nombre = ?",
                Long.class,
                nombreClub
            );

            RuntimeException excepcion = assertThrows(
                RuntimeException.class,
                () -> clubService.crearSolicitud(
                    email, clubId, "deportista",
                    "Solicitud con peso invalido",
                    -1.0, 175L, null, null
                )
            );

            assertTrue(contieneMensaje(
                excepcion,
                "chk_solicitud_deportiva_peso"
            ));

            Integer cantidad = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM solicitud
                WHERE usuario_id = ? AND club_id = ?
                """,
                Integer.class,
                usuarioId,
                clubId
            );

            assertEquals(0, cantidad);

            System.out.println("PIA-04 - Reversion de solicitud");
            System.out.println("Peso enviado: -1.0");
            System.out.println("Solicitudes registradas: "
                + cantidad);
            System.out.println("Reversion correcta");
            System.out.println("Excepcion: "
                + excepcion.getMessage());

        } finally {

            // Eliminar exclusivamente los datos de este escenario.

            jdbcTemplate.update(
                """
                DELETE sd FROM solicitud_deportiva sd
                INNER JOIN solicitud s
                    ON sd.solicitud_id = s.id
                INNER JOIN usuario u
                    ON s.usuario_id = u.id
                WHERE u.email = ?
                """,
                email
            );

            jdbcTemplate.update(
                """
                DELETE s FROM solicitud s
                INNER JOIN usuario u
                    ON s.usuario_id = u.id
                WHERE u.email = ?
                """,
                email
            );

            jdbcTemplate.update(
                "DELETE FROM club WHERE nombre = ?",
                nombreClub
            );

            jdbcTemplate.update(
                "DELETE FROM usuario WHERE email = ?",
                email
            );
        }
    }
}