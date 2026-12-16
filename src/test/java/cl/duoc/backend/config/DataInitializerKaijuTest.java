package cl.duoc.backend.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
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
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class DataInitializerKaijuTest {

    private final DataInitializer initializer = new DataInitializer();
    private final RoleRepository roleRepository = mock(RoleRepository.class);
    private final AppointmentStatusRepository statusRepository = mock(AppointmentStatusRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Test
    void createsEncargadoAndVendedorRolesWhenMissing() throws Exception {
        when(roleRepository.findByName(anyString())).thenReturn(Optional.empty());
        when(statusRepository.findByName(anyString())).thenReturn(Optional.of(new AppointmentStatus()));

        CommandLineRunner runner = initializer.seedData(
                roleRepository, statusRepository, userRepository, passwordEncoder, "", "");
        runner.run();

        ArgumentCaptor<Role> captor = ArgumentCaptor.forClass(Role.class);
        verify(roleRepository, atLeastOnce()).save(captor.capture());
        List<String> nombres = captor.getAllValues().stream().map(Role::getName).toList();
        assertTrue(nombres.contains("ENCARGADO"));
        assertTrue(nombres.contains("VENDEDOR"));
    }

    @Test
    void seedsKaijuUsersWithEncodedPasswordWhenConfigured() throws Exception {
        Role encargado = new Role();
        encargado.setName("ENCARGADO");
        Role vendedor = new Role();
        vendedor.setName("VENDEDOR");
        when(roleRepository.findByName("ENCARGADO")).thenReturn(Optional.of(encargado));
        when(roleRepository.findByName("VENDEDOR")).thenReturn(Optional.of(vendedor));
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(userRepository.existsByUsername(anyString())).thenReturn(false);

        CommandLineRunner runner = initializer.seedKaijuUsers(
                roleRepository, userRepository, passwordEncoder,
                "encargado@example.com", "clave-encargado",
                "vendedor@example.com", "clave-vendedor");
        runner.run();

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository, org.mockito.Mockito.times(2)).save(captor.capture());
        User primero = captor.getAllValues().get(0);
        User segundo = captor.getAllValues().get(1);
        assertEquals("ENCARGADO", primero.getRole().getName());
        assertEquals("VENDEDOR", segundo.getRole().getName());
        assertTrue(passwordEncoder.matches("clave-encargado", primero.getPassword()));
        assertNotEquals("clave-vendedor", segundo.getPassword());
    }

    @Test
    void skipsKaijuUsersWhenCredentialsAreMissing() throws Exception {
        CommandLineRunner runner = initializer.seedKaijuUsers(
                roleRepository, userRepository, passwordEncoder, "", "", "", "");
        runner.run();

        verify(userRepository, never()).save(any(User.class));
    }
}
