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
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Inicializa los datos base de la aplicación.
 * Al arrancar contra una BD vacía (como una RDS de AWS recién creada),
 * inserta los roles y estados mínimos que el sistema necesita para funcionar.
 */
@Configuration
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    // 👇 AHORA INYECTAMOS TAMBIÉN EL REPOSITORIO DE ESTADOS
    @Bean
    CommandLineRunner seedData(RoleRepository roleRepository,
            AppointmentStatusRepository statusRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${ADMIN_EMAIL:}") String adminEmail,
            @Value("${ADMIN_PASSWORD:}") String adminPassword) {
        return args -> {
            // 1. Crear Roles
            List<String> rolesRequeridos = List.of("ADMIN", "RECEPCIONISTA", "VETERINARIO", "CLIENTE");
            for (String nombre : rolesRequeridos) {
                if (roleRepository.findByName(nombre).isEmpty()) {
                    Role role = new Role();
                    role.setName(nombre);
                    roleRepository.save(role);
                    log.info("Rol creado: {}", nombre);
                }
            }
            log.info("✅ Roles base verificados. Total en BD: {}", roleRepository.count());

            // 2. Crear Estados de Cita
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
}