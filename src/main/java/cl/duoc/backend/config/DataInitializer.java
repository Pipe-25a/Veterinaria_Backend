package cl.duoc.backend.config;

import cl.duoc.backend.entity.AppointmentStatus;
import cl.duoc.backend.entity.Role;
import cl.duoc.backend.entity.User;
import cl.duoc.backend.repository.AppointmentStatusRepository;
import cl.duoc.backend.repository.RoleRepository;
import cl.duoc.backend.repository.UserRepository;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    @Order(1)
    CommandLineRunner seedData(RoleRepository roleRepository,
            AppointmentStatusRepository statusRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${ADMIN_EMAIL:}") String adminEmail,
            @Value("${ADMIN_PASSWORD:}") String adminPassword) {
        return args -> {
            List<String> rolesRequeridos = List.of("ADMIN", "RECEPCIONISTA", "VETERINARIO", "CLIENTE",
                    // Perfiles de la app móvil Kaiju (inventario)
                    "ENCARGADO", "VENDEDOR");
            for (String nombre : rolesRequeridos) {
                if (roleRepository.findByName(nombre).isEmpty()) {
                    Role role = new Role();
                    role.setName(nombre);
                    roleRepository.save(role);
                    log.info("Rol creado: {}", nombre);
                }
            }
            log.info("✅ Roles base verificados. Total en BD: {}", roleRepository.count());

            List<String> estadosRequeridos = List.of("PENDIENTE", "CONFIRMADA", "REAGENDADA", "COMPLETADA",
                    "CANCELADA");
            for (String nombre : estadosRequeridos) {
                if (statusRepository.findByName(nombre).isEmpty()) {
                    AppointmentStatus status = new AppointmentStatus();
                    status.setName(nombre);
                    statusRepository.save(status);
                    log.info("Estado de cita creado: {}", nombre);
                }
            }
            log.info("✅ Estados base verificados. Total en BD: {}", statusRepository.count());

            if (adminEmail.isBlank() || adminPassword.isBlank()) {
                log.info("Seed de ADMIN omitido: ADMIN_EMAIL y ADMIN_PASSWORD no están configuradas");
                return;
            }

            if (userRepository.existsByEmail(adminEmail) || userRepository.existsByUsername(adminEmail)) {
                log.info("Seed de ADMIN omitido: ya existe un usuario con email/username {}", adminEmail);
                return;
            }

            User admin = new User();
            admin.setUsername(adminEmail);
            admin.setEmail(adminEmail);
            admin.setPassword(passwordEncoder.encode(adminPassword));
            admin.setActive(true);
            admin.setRole(roleRepository.findByName("ADMIN")
                    .orElseThrow(() -> new IllegalStateException("Rol ADMIN no configurado")));
            userRepository.save(admin);
            log.info("Usuario ADMIN inicial creado para {}", adminEmail);
        };
    }

    /**
     * Cuentas de prueba para la app Kaiju (perfiles ENCARGADO y VENDEDOR).
     * Solo se crean si se definen las variables de entorno correspondientes;
     * las contraseñas nunca van escritas en el código.
     */
    @Bean
    @Order(2)
    CommandLineRunner seedKaijuUsers(RoleRepository roleRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${ENCARGADO_EMAIL:}") String encargadoEmail,
            @Value("${ENCARGADO_PASSWORD:}") String encargadoPassword,
            @Value("${VENDEDOR_EMAIL:}") String vendedorEmail,
            @Value("${VENDEDOR_PASSWORD:}") String vendedorPassword) {
        return args -> {
            crearUsuarioSiCorresponde("ENCARGADO", encargadoEmail, encargadoPassword,
                    roleRepository, userRepository, passwordEncoder);
            crearUsuarioSiCorresponde("VENDEDOR", vendedorEmail, vendedorPassword,
                    roleRepository, userRepository, passwordEncoder);
        };
    }

    private void crearUsuarioSiCorresponde(String nombreRol, String email, String password,
            RoleRepository roleRepository, UserRepository userRepository, PasswordEncoder passwordEncoder) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            log.info("Seed de {} omitido: {}_EMAIL y {}_PASSWORD no están configuradas", nombreRol, nombreRol, nombreRol);
            return;
        }
        if (userRepository.existsByEmail(email) || userRepository.existsByUsername(email)) {
            log.info("Seed de {} omitido: ya existe un usuario con email/username {}", nombreRol, email);
            return;
        }
        User user = new User();
        user.setUsername(email);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        user.setActive(true);
        user.setRole(roleRepository.findByName(nombreRol)
                .orElseThrow(() -> new IllegalStateException("Rol " + nombreRol + " no configurado")));
        userRepository.save(user);
        log.info("Usuario {} inicial creado para {}", nombreRol, email);
    }
}
