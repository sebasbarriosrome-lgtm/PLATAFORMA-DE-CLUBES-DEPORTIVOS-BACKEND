
package backend.integration.descendente;

import backend.config.SecurityConfig;
import backend.controller.UsuarioController;
import backend.entity.Usuario;
import backend.repository.PerfilUsuarioRepository;
import backend.service.UsuarioService;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Collections;

import static org.mockito.Mockito.*;

@SpringBootTest(
    classes = PID03ServidorTest.Configuracion.class,
    webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT,
    properties = {
        "server.port=8080",
        "server.address=127.0.0.1",
        "spring.sql.init.mode=never",
        "spring.data.jpa.repositories.enabled=false"
    }
)
class PID03ServidorTest {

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
        UsuarioController.class,
        SecurityConfig.class
    })
    static class Configuracion {
    }

    private void configurarStubs() {

        Usuario usuario = new Usuario(
            "Carlos",
            "Perez",
            "pid03@example.com",
            "password-simulado",
            Usuario.RolGlobal.usuario
        );

        usuario.setId(1L);

        // Registro valido
        doNothing().when(usuarioService).registrarUsuario(
            "Carlos",
            "Perez",
            "pid03@example.com",
            "Prueba123"
        );

        // Correo duplicado
        doThrow(new RuntimeException(
            "El correo ya está registrado"
        )).when(usuarioService).registrarUsuario(
            anyString(),
            anyString(),
            eq("duplicado@example.com"),
            anyString()
        );

        // Error general durante el registro
        doThrow(new RuntimeException(
            "Error simulado del servicio"
        )).when(usuarioService).registrarUsuario(
            anyString(),
            anyString(),
            eq("error@example.com"),
            anyString()
        );

        // Credenciales incorrectas
        when(usuarioService.login(
            anyString(),
            anyString()
        )).thenThrow(new RuntimeException(
            "Credenciales incorrectas"
        ));

        // Credenciales correctas
        doReturn(usuario).when(usuarioService).login(
            "pid03@example.com",
            "Prueba123"
        );

        // Consulta del perfil
        when(usuarioService.obtenerPorEmail(
            "pid03@example.com"
        )).thenReturn(usuario);

        // Validacion del rol
        when(usuarioService.validarRol(
            "pid03@example.com"
        )).thenReturn(Map.of(
            "rol", "usuario"
        ));

        // Invitaciones
        when(usuarioService.obtenerInvitaciones(
            "pid03@example.com"
        )).thenReturn(Collections.emptyList());
    }

    @Test
    void mantenerServidorDePruebas() throws Exception {

        configurarStubs();

        Path finalizar = Path.of(
            "target",
            "pid03-finalizar"
        );

        Files.deleteIfExists(finalizar);

        System.out.println("========================================");
        System.out.println("SERVIDOR PID-03 DISPONIBLE");
        System.out.println("URL: http://localhost:8080");
        System.out.println("UsuarioController: REAL");
        System.out.println("SecurityConfig: REAL");
        System.out.println("JwtFilter: REAL");
        System.out.println("JwtUtil: REAL");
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

        System.out.println("Servidor PID-03 finalizado");
    }
}
