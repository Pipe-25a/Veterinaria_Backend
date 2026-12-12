package cl.duoc.backend.config;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.backend.entity.AppointmentStatus;
import cl.duoc.backend.entity.Role;
import cl.duoc.backend.entity.User;
import cl.duoc.backend.repository.AppointmentStatusRepository;
import cl.duoc.backend.repository.RoleRepository;
import cl.duoc.backend.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class DataInitializerTest {

    private final DataInitializer initializer = new DataInitializer();
    private final RoleRepository roleRepository = mock(RoleRepository.class);
    private final AppointmentStatusRepository statusRepository = mock(AppointmentStatusRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Test
    void seedsAdminWithEncodedPasswordWhenConfigured() throws Exception {
        Role adminRole = new Role();
        adminRole.setName("ADMIN");
        when(roleRepository.findByName(anyString())).thenReturn(Optional.of(adminRole));
        when(statusRepository.findByName(anyString())).thenReturn(Optional.of(new AppointmentStatus()));
        when(userRepository.existsByEmail("admin@example.com")).thenReturn(false);
        when(userRepository.existsByUsername("admin@example.com")).thenReturn(false);

        CommandLineRunner runner = initializer.seedData(
                roleRepository,
                statusRepository,
                userRepository,
                passwordEncoder,
                "admin@example.com",
                "strong-password");

        runner.run();

        var userCaptor = org.mockito.ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User admin = userCaptor.getValue();
        assertTrue(passwordEncoder.matches("strong-password", admin.getPassword()));
        assertNotEquals("strong-password", admin.getPassword());
        assertTrue(admin.isActive());
        assertTrue(admin.getRole() == adminRole);
    }

    @Test
    void skipsAdminSeedWhenCredentialsAreMissing() throws Exception {
        when(roleRepository.findByName(anyString())).thenReturn(Optional.of(new Role()));
        when(statusRepository.findByName(anyString())).thenReturn(Optional.of(new AppointmentStatus()));

        CommandLineRunner runner = initializer.seedData(
                roleRepository,
                statusRepository,
                userRepository,
                passwordEncoder,
                "",
                "");

        runner.run();

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void skipsAdminSeedWhenEmailAlreadyExists() throws Exception {
        when(roleRepository.findByName(anyString())).thenReturn(Optional.of(new Role()));
        when(statusRepository.findByName(anyString())).thenReturn(Optional.of(new AppointmentStatus()));
        when(userRepository.existsByEmail("admin@example.com")).thenReturn(true);

        CommandLineRunner runner = initializer.seedData(
                roleRepository,
                statusRepository,
                userRepository,
                passwordEncoder,
                "admin@example.com",
                "strong-password");

        runner.run();

        verify(userRepository, never()).save(any(User.class));
    }
}
