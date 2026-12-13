package cl.duoc.backend.config;

import cl.duoc.backend.entity.AppointmentStatus;
import cl.duoc.backend.entity.Role;
import cl.duoc.backend.entity.ServiceCategory;
import cl.duoc.backend.entity.User;
import cl.duoc.backend.entity.VeterinaryService;
import cl.duoc.backend.repository.AppointmentStatusRepository;
import cl.duoc.backend.repository.RoleRepository;
import cl.duoc.backend.repository.ServiceCategoryRepository;
import cl.duoc.backend.repository.UserRepository;
import cl.duoc.backend.repository.VeterinaryServiceRepository;
import java.math.BigDecimal;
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
     * Catálogo base de servicios. Solo se siembra si la tabla de servicios está vacía,
     * para no duplicar el catálogo que ya carga script_final.sql en Postgres.
     */
    @Bean
    @Order(1)
    CommandLineRunner seedServices(
            ServiceCategoryRepository categoryRepository,
            VeterinaryServiceRepository serviceRepository) {
        return args -> {
            if (serviceRepository.count() > 0) {
                log.info("Seed de servicios omitido: ya existen servicios en la BD");
                return;
            }
            String[][] catalogo = {
                    { "Consulta", "Consultas", "20000" },
                    { "Control de peso", "Consultas", "12000" },
                    { "Vacunación", "Vacunación", "25000" },
                    { "Desparasitación", "Desparasitación", "15000" },
                    { "Cirugía menor", "Cirugía", "60000" }
            };
            for (String[] fila : catalogo) {
                String nombreCategoria = fila[1];
                ServiceCategory categoria = categoryRepository.findByName(nombreCategoria).orElseGet(() -> {
                    ServiceCategory nueva = new ServiceCategory();
                    nueva.setName(nombreCategoria);
                    return categoryRepository.save(nueva);
                });
                VeterinaryService service = new VeterinaryService();
                service.setName(fila[0]);
                service.setDescription("Servicio de " + fila[0].toLowerCase());
                service.setPrice(new BigDecimal(fila[2]));
                service.setCategory(categoria);
                service.setAvailable(true);
                serviceRepository.save(service);
                log.info("Servicio creado: {}", fila[0]);
            }
        };
    }
}
