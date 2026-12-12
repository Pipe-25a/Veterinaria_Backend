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
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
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
    @Order(1)
    CommandLineRunner seedData(RoleRepository roleRepository,
            AppointmentStatusRepository statusRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${ADMIN_EMAIL:}") String adminEmail,
            @Value("${ADMIN_PASSWORD:}") String adminPassword) {
        return args -> {
            // 1. Crear Roles
            List<String> rolesRequeridos = List.of("ADMIN", "VETERINARIO", "CLIENTE");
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
            List<String> estadosRequeridos = List.of("PENDIENTE", "CONFIRMADA", "COMPLETADA", "CANCELADA");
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

    @Bean
    @Order(1)
    CommandLineRunner seedServices(
            ServiceCategoryRepository categoryRepository,
            VeterinaryServiceRepository serviceRepository) {
        return args -> {
            // Categorías base de servicios veterinarios (idempotente)
            List<String> categoriasRequeridas = List.of("Consultas", "Medicina Preventiva", "Cirugía");
            for (String nombreCategoria : categoriasRequeridas) {
                if (categoryRepository.findByName(nombreCategoria).isEmpty()) {
                    ServiceCategory category = new ServiceCategory();
                    category.setName(nombreCategoria);
                    categoryRepository.save(category);
                    log.info("Categoría de servicio creada: {}", nombreCategoria);
                }
            }

            Map<String, String> serviciosPorCategoria = Map.of(
                    "Consulta", "Consultas",
                    "Control de peso", "Consultas",
                    "Vacunación", "Medicina Preventiva",
                    "Desparasitación", "Medicina Preventiva",
                    "Cirugía menor", "Cirugía");

            for (Map.Entry<String, String> entry : serviciosPorCategoria.entrySet()) {
                String nombreServicio = entry.getKey();
                String nombreCategoria = entry.getValue();
                if (serviceRepository.findByName(nombreServicio).isEmpty()) {
                    ServiceCategory categoria = categoryRepository.findByName(nombreCategoria)
                            .orElseThrow(() -> new IllegalStateException("Categoría no configurada: " + nombreCategoria));
                    VeterinaryService service = new VeterinaryService();
                    service.setName(nombreServicio);
                    service.setDescription("Servicio de " + nombreServicio.toLowerCase());
                    service.setCategory(categoria);
                    service.setAvailable(true);
                    serviceRepository.save(service);
                    log.info("Servicio creado: {}", nombreServicio);
                }
            }
            log.info("✅ Categorías ({}) y servicios ({}) verificados.",
                    categoryRepository.count(), serviceRepository.count());
        };
    }
}