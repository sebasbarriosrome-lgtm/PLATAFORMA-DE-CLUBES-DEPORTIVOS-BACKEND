
package backend.integration.descendente;

import backend.config.PasswordConfig;
import backend.config.SecurityConfig;
import backend.controller.ClubController;
import backend.controller.UsuarioController;
import backend.entity.Usuario;
import backend.repository.*;
import backend.service.ClubService;
import backend.service.UsuarioService;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Optional;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
    classes = PID05ServidorTest.Configuracion.class,
    webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT,
    properties = {
        "server.port=8080",
        "server.address=127.0.0.1",
        "spring.sql.init.mode=never",
        "spring.data.jpa.repositories.enabled=false"
    }
)
class PID05ServidorTest {

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    @MockitoBean
    private ClubRepository clubRepository;

    @MockitoBean
    private UsuarioClubRepository usuarioClubRepository;

    @MockitoBean
    private InvitacionRepository invitacionRepository;

    @MockitoBean
    private PerfilUsuarioRepository perfilUsuarioRepository;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private ClubService clubService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final EntityManager entityManager =
        mock(EntityManager.class);

    private final Query consultaClub =
        mock(Query.class);

    private final Query consultaPanel =
        mock(Query.class);

    private final Map<String, Usuario> usuarios =
        new ConcurrentHashMap<>();

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration(excludeName = {
        "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration",
        "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration"
    })
    @Import({
        UsuarioController.class,
        ClubController.class,
        UsuarioService.class,
        ClubService.class,
        SecurityConfig.class,
        PasswordConfig.class
    })
    static class Configuracion {

        // Evitar la inyeccion automatica de persistencia
        // exclusivamente en el contexto de pruebas
        @Bean
        static BeanFactoryPostProcessor desactivarPersistencia() {
            return beanFactory -> {

                String nombre =
                    "org.springframework.context.annotation." +
                    "internalPersistenceAnnotationProcessor";

                if (beanFactory.containsBeanDefinition(nombre)
                    && beanFactory instanceof
                    org.springframework.beans.factory.support.BeanDefinitionRegistry registro) {

                    registro.removeBeanDefinition(nombre);
                }
            };
        }
    }

    private void configurarStubs() {

        // Inyectar EntityManager simulado
        ReflectionTestUtils.setField(
            usuarioService,
            "entityManager",
            entityManager
        );

        ReflectionTestUtils.setField(
            clubService,
            "entityManager",
            entityManager
        );

        // Usuario auxiliar
        Usuario usuario = new Usuario(
            "Carlos",
            "Perez",
            "pid05@example.com",
            passwordEncoder.encode("Prueba123"),
            Usuario.RolGlobal.usuario
        );

        usuario.setId(7L);

        usuarios.put(usuario.getEmail(), usuario);

        // Simular almacenamiento de usuarios en memoria
        doAnswer(invocation -> {

            String nombre = invocation.getArgument(0);
            String apellido = invocation.getArgument(1);
            String email = invocation.getArgument(2);
            String password = invocation.getArgument(3);

            // Verificar que la contrasena llega encriptada
            if (password.equals("Prueba123")
                || !passwordEncoder.matches(
                    "Prueba123", password
                )) {

                throw new IllegalArgumentException(
                    "La contrasena no fue encriptada correctamente"
                );
            }

            Usuario nuevo = new Usuario(
                nombre,
                apellido,
                email,
                password,
                Usuario.RolGlobal.usuario
            );

            nuevo.setId(8L);

            usuarios.put(email, nuevo);

            System.out.println(
                "PID-05.1: BCRYPT VERIFICADO"
            );

            System.out.println(
                "Contrasena almacenada como hash: SI"
            );

            System.out.println(
                "Correo recibido: " + email
            );

            return null;

        }).when(usuarioRepository).registrarUsuario(
            anyString(),
            anyString(),
            anyString(),
            anyString()
        );

        // Buscar usuarios en memoria
        when(usuarioRepository.buscarPorEmail(
            anyString()
        )).thenAnswer(invocation -> {

            String email = invocation.getArgument(0);

            return Optional.ofNullable(
                usuarios.get(email)
            );
        });

        // Dependencias auxiliares del perfil
        when(usuarioClubRepository.findFirstByUsuarioEmail(
            anyString()
        )).thenReturn(Optional.empty());

        when(invitacionRepository.findInvitacionesByUsuarioEmail(
            anyString()
        )).thenReturn(Collections.emptyList());

        // Simular consulta del identificador del club
        when(entityManager.createNativeQuery(
            "SELECT id FROM club ORDER BY id DESC LIMIT 1"
        )).thenReturn(consultaClub);

        when(consultaClub.getSingleResult())
            .thenReturn(15L);

        // Simular consulta auxiliar del panel
        when(entityManager.createNativeQuery(
            "CALL sp_get_panel_club(?)"
        )).thenReturn(consultaPanel);

        when(consultaPanel.setParameter(
            anyInt(),
            any()
        )).thenReturn(consultaPanel);

        when(consultaPanel.getResultList())
            .thenReturn(Collections.emptyList());

        // Verificar los datos recibidos por el repositorio
        doAnswer(invocation -> {

            Object[] esperados = {
                "Club Deportivo PID05",
                "Valledupar",
                "Club para pruebas de integracion descendente",
                "https://example.com/logo.png",
                "https://example.com/banner.png",
                "#1477f8",
                "#22c55e",
                "3001234567"
            };

            if (!java.util.Arrays.equals(
                esperados,
                invocation.getArguments()
            )) {
                throw new IllegalArgumentException(
                    "Datos del club incorrectos"
                );
            }

            System.out.println(
                "PID-05.5: DATOS DEL CLUB VERIFICADOS"
            );

            return null;

        }).when(clubRepository).crearClub(
            any(), any(), any(), any(),
            any(), any(), any(), any()
        );

        // Verificar la asignacion del administrador
        doAnswer(invocation -> {

            Long usuarioId = invocation.getArgument(0);
            Long clubId = invocation.getArgument(1);
            String rol = invocation.getArgument(2);

            if (!Long.valueOf(7L).equals(usuarioId)
                || !Long.valueOf(15L).equals(clubId)
                || !"admin".equals(rol)) {

                throw new IllegalArgumentException(
                    "Asignacion de administrador incorrecta"
                );
            }

            System.out.println(
                "PID-05.6: ADMINISTRADOR ASIGNADO"
            );

            System.out.println(
                "Usuario ID: " + usuarioId
            );

            System.out.println(
                "Club ID: " + clubId
            );

            System.out.println(
                "Rol: " + rol
            );

            return null;

        }).when(clubRepository).crearUsuarioClub(
            any(), any(), any()
        );
    }

    @Test
    void mantenerServidorDePruebas() throws Exception {

        configurarStubs();

        Path finalizar = Path.of(
            "target",
            "pid05-finalizar"
        );

        Files.deleteIfExists(finalizar);

        System.out.println("========================================");
        System.out.println("SERVIDOR PID-05 DISPONIBLE");
        System.out.println("URL: http://localhost:8080");
        System.out.println("UsuarioController: REAL");
        System.out.println("ClubController: REAL");
        System.out.println("UsuarioService: REAL");
        System.out.println("ClubService: REAL");
        System.out.println("BCrypt: REAL");
        System.out.println("SecurityConfig: REAL");
        System.out.println("JwtFilter: REAL");
        System.out.println("JwtUtil: REAL");
        System.out.println("Repositorios: SIMULADOS");
        System.out.println("EntityManager: SIMULADO");
        System.out.println("MySQL: NO INCORPORADO");
        System.out.println("========================================");

        long limite = System.currentTimeMillis() + 900000;

        while (
            !Files.exists(finalizar) &&
            System.currentTimeMillis() < limite
        ) {
            Thread.sleep(500);
        }

        Files.deleteIfExists(finalizar);

        // Verificaciones adicionales de Mockito
        verify(usuarioRepository, atLeastOnce())
            .registrarUsuario(
                anyString(),
                anyString(),
                anyString(),
                anyString()
            );

        verify(clubRepository, atLeastOnce())
            .crearClub(
                any(), any(), any(), any(),
                any(), any(), any(), any()
            );

        verify(entityManager, atLeastOnce())
            .createNativeQuery(
                "SELECT id FROM club ORDER BY id DESC LIMIT 1"
            );

        verify(clubRepository, atLeastOnce())
            .crearUsuarioClub(7L, 15L, "admin");

        assertTrue(
            usuarios.containsKey("registro05@example.com")
        );

        System.out.println(
            "VERIFICACIONES MOCKITO COMPLETADAS"
        );

        System.out.println(
            "Servidor PID-05 finalizado"
        );
    }
}
