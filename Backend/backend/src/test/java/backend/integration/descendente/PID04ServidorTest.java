
package backend.integration.descendente;

import backend.config.SecurityConfig;
import backend.controller.ClubController;
import backend.controller.UsuarioController;
import backend.entity.Usuario;
import backend.repository.PerfilUsuarioRepository;
import backend.service.ClubService;
import backend.service.UsuarioService;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Map;

import static org.mockito.Mockito.*;

@SpringBootTest(
    classes = PID04ServidorTest.Configuracion.class,
    webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT,
    properties = {
        "server.port=8080",
        "server.address=127.0.0.1",
        "spring.sql.init.mode=never",
        "spring.data.jpa.repositories.enabled=false"
    }
)
class PID04ServidorTest {

    @MockitoBean
    private ClubService clubService;

    @MockitoBean
    private UsuarioService usuarioService;

    @MockitoBean
    private PerfilUsuarioRepository perfilUsuarioRepository;

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration(excludeName = {
        "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration",
        "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration"
    })
    @Import({
        ClubController.class,
        UsuarioController.class,
        SecurityConfig.class
    })
    static class Configuracion {
    }

    private void configurarStubs() {

        // Usuario auxiliar para generar un JWT real
        Usuario usuario = new Usuario(
            "Carlos",
            "Perez",
            "pid04@example.com",
            "password-simulado",
            Usuario.RolGlobal.usuario
        );

        usuario.setId(1L);

        when(usuarioService.login(anyString(), anyString()))
            .thenThrow(new RuntimeException(
                "Credenciales incorrectas"
            ));

        doReturn(usuario).when(usuarioService).login(
            "pid04@example.com",
            "Prueba123"
        );

        when(usuarioService.obtenerPorEmail(
            "pid04@example.com"
        )).thenReturn(usuario);

        when(usuarioService.validarRol(
            "pid04@example.com"
        )).thenReturn(Map.of("rol", "usuario"));

        when(usuarioService.obtenerInvitaciones(
            "pid04@example.com"
        )).thenReturn(Collections.emptyList());

        // Creacion valida del club
        doNothing().when(clubService).crearClub(
            eq("Club Deportivo PID04"),
            eq("Valledupar"),
            eq("Club para pruebas de integracion descendente"),
            eq("https://example.com/logo.png"),
            eq("https://example.com/banner.png"),
            eq("#1477f8"),
            eq("#22c55e"),
            eq("3001234567"),
            eq("pid04@example.com")
        );

        // Club duplicado
        doThrow(new RuntimeException(
            "Club duplicado"
        )).when(clubService).crearClub(
            eq("Club Duplicado"),
            anyString(),
            anyString(),
            anyString(),
            anyString(),
            anyString(),
            anyString(),
            anyString(),
            anyString()
        );

        // Excepcion general del servicio
        doThrow(new RuntimeException(
            "Error simulado del servicio"
        )).when(clubService).crearClub(
            eq("Club Error"),
            anyString(),
            anyString(),
            anyString(),
            anyString(),
            anyString(),
            anyString(),
            anyString(),
            anyString()
        );

        // Verificar argumentos recibidos por el servicio
        doAnswer(invocation -> {

            Object[] argumentos = invocation.getArguments();

            Object[] esperados = {
                "Club Verificacion PID04",
                "Valledupar",
                "Club para pruebas de integracion descendente",
                "https://example.com/logo.png",
                "https://example.com/banner.png",
                "#ff0000",
                "#0000ff",
                "3001234567",
                "pid04@example.com"
            };

            if (!java.util.Arrays.equals(argumentos, esperados)) {
                throw new IllegalArgumentException(
                    "Los argumentos recibidos no coinciden"
                );
            }

            System.out.println(
                "PID-04.6: NUEVE ARGUMENTOS VERIFICADOS"
            );

            for (int i = 0; i < argumentos.length; i++) {
                System.out.println(
                    "Argumento " + (i + 1) + ": " + argumentos[i]
                );
            }

            return null;

        }).when(clubService).crearClub(
            eq("Club Verificacion PID04"),
            any(),
            any(),
            any(),
            any(),
            any(),
            any(),
            any(),
            any()
        );
    }

    @Test
    void mantenerServidorDePruebas() throws Exception {

        configurarStubs();

        Path finalizar = Path.of(
            "target",
            "pid04-finalizar"
        );

        Files.deleteIfExists(finalizar);

        System.out.println("========================================");
        System.out.println("SERVIDOR PID-04 DISPONIBLE");
        System.out.println("URL: http://localhost:8080");
        System.out.println("ClubController: REAL");
        System.out.println("UsuarioController: REAL");
        System.out.println("SecurityConfig: REAL");
        System.out.println("JwtFilter: REAL");
        System.out.println("JwtUtil: REAL");
        System.out.println("ClubService: SIMULADO");
        System.out.println("UsuarioService: SIMULADO");
        System.out.println("PerfilUsuarioRepository: SIMULADO");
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

        System.out.println("Servidor PID-04 finalizado");
    }
}
