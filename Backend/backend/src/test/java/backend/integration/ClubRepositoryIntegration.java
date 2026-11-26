package backend.integration;

import backend.repository.ClubRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ClubRepositoryIntegrationTest {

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

    @Test
    void crearYConsultarClub() {

        String nombre = "Club Integracion " +
            UUID.randomUUID().toString().substring(0, 8);

        String ciudad = "Valledupar";
        String descripcion = "Club de pruebas de integracion";
        String logoUrl = "https://example.com/logo.png";
        String bannerUrl = "https://example.com/banner.png";
        String colorPrimario = "#1477f8";
        String colorSecundario = "#22c55e";
        String contacto = "3001234567";

        String slugEsperado = nombre.trim()
            .toLowerCase(Locale.ROOT)
            .replace(" ", "-");

        // Verificar que el club no existe
        Integer cantidadInicial = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM club WHERE slug = ?",
            Integer.class,
            slugEsperado
        );

        assertEquals(0, cantidadInicial);

        // Crear el club mediante el repositorio real
        clubRepository.crearClub(
            nombre,
            ciudad,
            descripcion,
            logoUrl,
            bannerUrl,
            colorPrimario,
            colorSecundario,
            contacto
        );

        // Consultar el club registrado en MySQL
        Map<String, Object> club = jdbcTemplate.queryForMap(
            "SELECT * FROM club WHERE slug = ?",
            slugEsperado
        );

        // Verificar los datos almacenados
        assertNotNull(club.get("id"));
        assertEquals(nombre, club.get("nombre"));
        assertEquals(ciudad, club.get("ciudad"));
        assertEquals(descripcion, club.get("descripcion"));
        assertEquals(logoUrl, club.get("logo_url"));
        assertEquals(bannerUrl, club.get("banner_url"));
        assertEquals(colorPrimario, club.get("color_primario"));
        assertEquals(colorSecundario, club.get("color_secundario"));
        assertEquals(contacto, club.get("contacto"));

        // Verificar los campos generados internamente
        assertEquals(slugEsperado, club.get("slug"));
        assertEquals("activo", club.get("estado"));

        assertNotNull(club.get("created_at"));
        assertNull(club.get("deleted_at"));

        System.out.println("PIA-02 - Creacion de club");
        System.out.println("ID: " + club.get("id"));
        System.out.println("Nombre: " + club.get("nombre"));
        System.out.println("Ciudad: " + club.get("ciudad"));
        System.out.println("Descripcion: " + club.get("descripcion"));
        System.out.println("Logo: " + club.get("logo_url"));
        System.out.println("Banner: " + club.get("banner_url"));
        System.out.println("Color primario: " + club.get("color_primario"));
        System.out.println("Color secundario: " + club.get("color_secundario"));
        System.out.println("Contacto: " + club.get("contacto"));
        System.out.println("Slug: " + club.get("slug"));
        System.out.println("Estado: " + club.get("estado"));
        System.out.println("Todos los datos coinciden");
    }

    @Test
    void rechazarClubDuplicado() {

        String nombre = "Club Duplicado " +
            UUID.randomUUID().toString().substring(0, 8);

        String ciudad = "Valledupar";

        // Registrar el primer club
        clubRepository.crearClub(
            nombre,
            ciudad,
            "Club original",
            "https://example.com/logo.png",
            "https://example.com/banner.png",
            "#1477f8",
            "#22c55e",
            "3001234567"
        );

        Integer cantidad = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM club WHERE nombre = ? AND ciudad = ?",
            Integer.class,
            nombre,
            ciudad
        );

        assertEquals(1, cantidad);

        // Intentar registrar el mismo club
        RuntimeException excepcion = assertThrows(
            RuntimeException.class,
            () -> clubRepository.crearClub(
                nombre,
                ciudad,
                "Club duplicado",
                "https://example.com/logo.png",
                "https://example.com/banner.png",
                "#1477f8",
                "#22c55e",
                "3001234567"
            )
        );

        System.out.println("PIA-02 - Club duplicado");
        System.out.println("Nombre: " + nombre);
        System.out.println("Ciudad: " + ciudad);
        System.out.println("Registro duplicado rechazado");
        System.out.println("Excepcion: " + excepcion.getMessage());
    }
}