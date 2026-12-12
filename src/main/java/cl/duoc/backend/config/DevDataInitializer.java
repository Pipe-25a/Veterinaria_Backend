package cl.duoc.backend.config;

import cl.duoc.backend.entity.Appointment;
import cl.duoc.backend.entity.AppointmentStatus;
import cl.duoc.backend.entity.Pet;
import cl.duoc.backend.entity.Role;
import cl.duoc.backend.entity.User;
import cl.duoc.backend.entity.Vaccination;
import cl.duoc.backend.entity.VeterinaryService;
import cl.duoc.backend.repository.AppointmentRepository;
import cl.duoc.backend.repository.AppointmentStatusRepository;
import cl.duoc.backend.repository.PetRepository;
import cl.duoc.backend.repository.RoleRepository;
import cl.duoc.backend.repository.UserRepository;
import cl.duoc.backend.repository.VaccinationRepository;
import cl.duoc.backend.repository.VeterinaryServiceRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Datos ficticios de desarrollo (solo perfil dev).
 * Se ejecuta después de DataInitializer y es idempotente.
 */
@Configuration
@Profile("dev")
public class DevDataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DevDataInitializer.class);

    @Bean
    @Order(2)
    CommandLineRunner seedDevData(
            RoleRepository roleRepository,
            UserRepository userRepository,
            PetRepository petRepository,
            AppointmentStatusRepository statusRepository,
            VeterinaryServiceRepository serviceRepository,
            AppointmentRepository appointmentRepository,
            VaccinationRepository vaccinationRepository,
            PasswordEncoder passwordEncoder) {
        return args -> {
            Role vetRole = roleRepository.findByName("VETERINARIO")
                    .orElseThrow(() -> new IllegalStateException("Rol VETERINARIO no configurado"));
            Role clientRole = roleRepository.findByName("CLIENTE")
                    .orElseThrow(() -> new IllegalStateException("Rol CLIENTE no configurado"));

            User vet = ensureUser(userRepository, passwordEncoder, "vet@clinica.cl", "Vet12345!", vetRole);
            User cliente1 = ensureUser(userRepository, passwordEncoder, "cliente1@clinica.cl", "Cliente123!", clientRole);
            User cliente2 = ensureUser(userRepository, passwordEncoder, "cliente2@clinica.cl", "Cliente123!", clientRole);

            if (petRepository.count() == 0) {
                Pet luna = new Pet();
                luna.setName("Luna");
                luna.setSpecies("Perro");
                luna.setBreed("Mestizo");
                luna.setAge(3);
                luna.setOwner(cliente1);
                luna = petRepository.save(luna);

                Pet michi = new Pet();
                michi.setName("Michi");
                michi.setSpecies("Gato");
                michi.setBreed("Siamés");
                michi.setAge(2);
                michi.setOwner(cliente2);
                michi = petRepository.save(michi);

                if (appointmentRepository.count() == 0) {
                    AppointmentStatus pendiente = statusRepository.findByName("PENDIENTE").orElse(null);
                    AppointmentStatus confirmada = statusRepository.findByName("CONFIRMADA").orElse(null);
                    VeterinaryService consulta = serviceRepository.findByName("Consulta").orElse(null);
                    VeterinaryService vacunacion = serviceRepository.findByName("Vacunación").orElse(null);

                    Appointment cita1 = new Appointment();
                    cita1.setPet(luna);
                    cita1.setUser(vet);
                    cita1.setService(consulta);
                    cita1.setScheduledAt(LocalDateTime.now().plusDays(2).withHour(10).withMinute(0).withSecond(0).withNano(0));
                    cita1.setStatus(pendiente);
                    appointmentRepository.save(cita1);

                    Appointment cita2 = new Appointment();
                    cita2.setPet(michi);
                    cita2.setUser(vet);
                    cita2.setService(vacunacion);
                    cita2.setScheduledAt(LocalDateTime.now().plusDays(3).withHour(11).withMinute(30).withSecond(0).withNano(0));
                    cita2.setStatus(confirmada);
                    appointmentRepository.save(cita2);
                }

                if (vaccinationRepository.count() == 0) {
                    Vaccination vacLuna = new Vaccination();
                    vacLuna.setPet(luna);
                    vacLuna.setName("Séxtuple");
                    vacLuna.setAppliedAt(LocalDate.now().minusMonths(11));
                    vacLuna.setNextDueDate(LocalDate.now().plusDays(10));
                    vaccinationRepository.save(vacLuna);

                    Vaccination vacMichi = new Vaccination();
                    vacMichi.setPet(michi);
                    vacMichi.setName("Triple Felina");
                    vacMichi.setAppliedAt(LocalDate.now().minusMonths(10));
                    vacMichi.setNextDueDate(LocalDate.now().plusDays(25));
                    vaccinationRepository.save(vacMichi);
                }

                log.info("✅ Datos ficticios dev inicializados (mascotas, citas y vacunas).");
            }
        };
    }

    private User ensureUser(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            String email,
            String rawPassword,
            Role role) {
        return userRepository.findByUsernameOrEmail(email, email)
                .orElseGet(() -> {
                    User user = new User();
                    user.setUsername(email);
                    user.setEmail(email);
                    user.setPassword(passwordEncoder.encode(rawPassword));
                    user.setActive(true);
                    user.setRole(role);
                    return userRepository.save(user);
                });
    }
}
