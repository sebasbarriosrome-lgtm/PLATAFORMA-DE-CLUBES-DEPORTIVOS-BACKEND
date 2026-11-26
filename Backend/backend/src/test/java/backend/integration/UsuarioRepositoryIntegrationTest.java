package backend.integration;

import backend.entity.Usuario;
import backend.repository.UsuarioRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class UsuarioRepositoryIntegrationTest {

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

    @Test
    void registrarYConsultarUsuario() {

        String nombre = "Carlos";
        String apellido = "Perez";

        String email = "pi-" +
            UUID.randomUUID().toString().substring(0, 8)
            + "@example.com";

        BCryptPasswordEncoder encoder =
            new BCryptPasswordEncoder();

        String password =
            encoder.encode("ClubZone2026*");

        // Verificar que el usuario no existe
        assertTrue(
            usuarioRepository.buscarPorEmail(email).isEmpty()
        );

        // Registrar mediante el repositorio real
        usuarioRepository.registrarUsuario(
            nombre,
            apellido,
            email,
            password
        );

        // Consultar mediante el repositorio real
        Optional<Usuario> resultado =
            usuarioRepository.buscarPorEmail(email);

        assertTrue(resultado.isPresent());

        Usuario usuario = resultado.orElseThrow();

        assertNotNull(usuario.getId());
        assertEquals(nombre, usuario.getNombre());
        assertEquals(apellido, usuario.getApellido());
        assertEquals(email, usuario.getEmail());

        assertEquals(
            Usuario.RolGlobal.usuario,
            usuario.getRolGlobal()
        );

        assertTrue(
            encoder.matches(
                "ClubZone2026*",
                usuario.getPassword()
            )
        );

        // Verificar directamente en MySQL
        Integer cantidad = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM usuario WHERE email = ?",
            Integer.class,
            email
        );

        assertEquals(1, cantidad);

        System.out.println("PIA-01 - Registro y consulta");
        System.out.println("Usuario ID: " + usuario.getId());
        System.out.println("Nombre: " + usuario.getNombre());
        System.out.println("Apellido: " + usuario.getApellido());
        System.out.println("Correo: " + usuario.getEmail());
        System.out.println("Rol: " + usuario.getRolGlobal());
        System.out.println("Registros encontrados: " + cantidad);
    }

    @Test
void rechazarCorreoDuplicado() {

    String email = "dup-" +
        UUID.randomUUID().toString().substring(0, 8)
        + "@example.com";

    BCryptPasswordEncoder encoder =
        new BCryptPasswordEncoder();

    String password =
        encoder.encode("ClubZone2026*");

    // Registrar el primer usuario
    usuarioRepository.registrarUsuario(
        "Carlos",
        "Perez",
        email,
        password
    );

    // Verificar que el primer registro existe
    Integer cantidad = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM usuario WHERE email = ?",
        Integer.class,
        email
    );

    assertEquals(1, cantidad);

    // Intentar registrar un correo duplicado
    RuntimeException excepcion = assertThrows(
        RuntimeException.class,
        () -> usuarioRepository.registrarUsuario(
            "Juan",
            "Lopez",
            email,
            password
        )
    );

    System.out.println("PIA-01 - Correo duplicado");
    System.out.println("Correo: " + email);
    System.out.println("Registro duplicado rechazado");
    System.out.println("Excepcion: " + excepcion.getMessage());
}
    
}