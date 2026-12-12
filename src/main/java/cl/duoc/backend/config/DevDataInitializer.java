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
import java.time.DayOfWeek;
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
 * Datos ficticios de desarrollo (solo perfil dev; no se ejecuta en postgres).
 * Se ejecuta después de {@link DataInitializer} y es idempotente.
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
            Role receptionistRole = roleRepository.findByName("RECEPCIONISTA")
                    .orElseThrow(() -> new IllegalStateException("Rol RECEPCIONISTA no configurado"));
            Role vetRole = roleRepository.findByName("VETERINARIO")
                    .orElseThrow(() -> new IllegalStateException("Rol VETERINARIO no configurado"));
            Role clientRole = roleRepository.findByName("CLIENTE")
                    .orElseThrow(() -> new IllegalStateException("Rol CLIENTE no configurado"));

            ensureUser(userRepository, passwordEncoder, "recepcionista@clinica.cl", "Recepcion123!", receptionistRole);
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

                    LocalDate dia1 = nextOpenDay(LocalDate.now().plusDays(2));
                    LocalDate dia2 = nextOpenDay(dia1.plusDays(1));

                    Appointment cita1 = new Appointment();
                    cita1.setPet(luna);
                    cita1.setUser(cliente1);
                    cita1.setService(consulta);
                    cita1.setScheduledAt(LocalDateTime.of(dia1.getYear(), dia1.getMonth(), dia1.getDayOfMonth(), 10, 0));
                    cita1.setStatus(pendiente);
                    cita1.setReason("Control general");
                    cita1.setReceiptCode("CIT-DEV-000001");
                    appointmentRepository.save(cita1);

                    Appointment cita2 = new Appointment();
                    cita2.setPet(michi);
                    cita2.setUser(cliente2);
                    cita2.setService(vacunacion);
                    cita2.setScheduledAt(LocalDateTime.of(dia2.getYear(), dia2.getMonth(), dia2.getDayOfMonth(), 11, 30));
                    cita2.setStatus(confirmada);
                    cita2.setReason("Vacunación anual");
                    cita2.setReceiptCode("CIT-DEV-000002");
                    appointmentRepository.save(cita2);
                }

                if (vaccinationRepository.count() == 0) {
                    Vaccination vacLuna = new Vaccination();
                    vacLuna.setPet(luna);
                    vacLuna.setName("Séxtuple");
                    vacLuna.setAppliedAt(LocalDate.now().minusMonths(11));
                    vacLuna.setExpiresAt(LocalDate.now().plusDays(10));
                    vacLuna.setNotes("Refuerzo anual");
                    vacLuna.setRegisteredBy(vet);
                    vaccinationRepository.save(vacLuna);

                    Vaccination vacMichi = new Vaccination();
                    vacMichi.setPet(michi);
                    vacMichi.setName("Triple Felina");
                    vacMichi.setAppliedAt(LocalDate.now().minusMonths(10));
                    vacMichi.setExpiresAt(LocalDate.now().plusDays(25));
                    vacMichi.setNotes("Control preventivo");
                    vacMichi.setRegisteredBy(vet);
                    vaccinationRepository.save(vacMichi);
                }

                log.info("✅ Datos ficticios dev inicializados (usuarios, mascotas, citas y vacunas).");
            }
        };
    }

    private LocalDate nextOpenDay(LocalDate date) {
        return date.getDayOfWeek() == DayOfWeek.SUNDAY ? date.plusDays(1) : date;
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
