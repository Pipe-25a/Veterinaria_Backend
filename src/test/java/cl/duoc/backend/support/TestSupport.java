package cl.duoc.backend.support;

import cl.duoc.backend.entity.Appointment;
import cl.duoc.backend.entity.Pet;
import cl.duoc.backend.entity.User;
import cl.duoc.backend.entity.VeterinaryService;
import cl.duoc.backend.repository.AppointmentMedicineRepository;
import cl.duoc.backend.repository.AppointmentRepository;
import cl.duoc.backend.repository.AppointmentStatusRepository;
import cl.duoc.backend.repository.AttentionRepository;
import cl.duoc.backend.repository.PetRepository;
import cl.duoc.backend.repository.RoleRepository;
import cl.duoc.backend.repository.UserRepository;
import cl.duoc.backend.repository.VaccinationRepository;
import cl.duoc.backend.repository.VeterinaryServiceRepository;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

/**
 * Utilidades compartidas por los tests de integración (perfil dev, H2 en
 * memoria).
 * El perfil dev siembra mascotas, citas y vacunas, así que antes de cada test
 * hay que
 * limpiar en orden de claves foráneas.
 */
@Component
public class TestSupport {

    private final VaccinationRepository vaccinationRepository;
    private final AppointmentMedicineRepository appointmentMedicineRepository;
    private final AttentionRepository attentionRepository;
    private final AppointmentRepository appointmentRepository;
    private final PetRepository petRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AppointmentStatusRepository statusRepository;
    private final VeterinaryServiceRepository serviceRepository;
    private final JwtEncoder jwtEncoder;

    public TestSupport(
            VaccinationRepository vaccinationRepository,
            AppointmentMedicineRepository appointmentMedicineRepository,
            AttentionRepository attentionRepository,
            AppointmentRepository appointmentRepository,
            PetRepository petRepository,
            UserRepository userRepository,
            RoleRepository roleRepository,
            AppointmentStatusRepository statusRepository,
            VeterinaryServiceRepository serviceRepository,
            JwtEncoder jwtEncoder) {
        this.vaccinationRepository = vaccinationRepository;
        this.appointmentMedicineRepository = appointmentMedicineRepository;
        this.attentionRepository = attentionRepository;
        this.appointmentRepository = appointmentRepository;
        this.petRepository = petRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.statusRepository = statusRepository;
        this.serviceRepository = serviceRepository;
        this.jwtEncoder = jwtEncoder;
    }

    /**
     * Borra datos de negocio en orden de claves foráneas (no toca roles, estados ni
     * servicios).
     */
    public void cleanDatabase() {
        vaccinationRepository.deleteAll();
        appointmentMedicineRepository.deleteAll();
        attentionRepository.deleteAll();
        appointmentRepository.deleteAll();
        petRepository.deleteAll();
        userRepository.deleteAll();
        ensureConsultaService();
    }

    /**
     * Las pruebas de citas necesitan el servicio "Consulta" y nadie lo siembra en
     * H2.
     */
    private void ensureConsultaService() {
        if (serviceRepository.findByName("Consulta").isEmpty()) {
            VeterinaryService service = new VeterinaryService();
            service.setName("Consulta");
            service.setPrice(new BigDecimal("15000"));
            service.setAvailable(true);
            serviceRepository.save(service);
        }
    }

    public User createUser(String email, String roleName, boolean active) {
        User user = new User();
        user.setUsername(email);
        user.setEmail(email);
        user.setPassword("not-used-by-this-test");
        user.setActive(active);
        user.setRole(roleRepository.findByName(roleName).orElseThrow());
        return userRepository.save(user);
    }

    public Pet createPet(String name, User owner) {
        Pet pet = new Pet();
        pet.setName(name);
        pet.setSpecies("Perro");
        pet.setBreed("Mestizo");
        pet.setOwner(owner);
        return petRepository.save(pet);
    }

    public Appointment createAppointment(Pet pet, User owner, LocalDateTime at, String statusName) {
        Appointment appointment = new Appointment();
        appointment.setPet(pet);
        appointment.setUser(owner);
        appointment.setService(serviceRepository.findByName("Consulta").orElseThrow());
        appointment.setScheduledAt(at);
        appointment.setStatus(statusRepository.findByName(statusName).orElseThrow());
        return appointmentRepository.save(appointment);
    }

    /**
     * Primer día hábil (no domingo) a una semana de hoy, en la zona de la agenda.
     */
    public LocalDate nextOpenDay() {
        LocalDate day = LocalDate.now(ZoneId.of("America/Santiago")).plusDays(7);
        while (day.getDayOfWeek() == DayOfWeek.SUNDAY) {
            day = day.plusDays(1);
        }
        return day;
    }

    public String bearer(String subject, String role) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(subject)
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .claim("roles", List.of(role))
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return "Bearer " + token;
    }
}
