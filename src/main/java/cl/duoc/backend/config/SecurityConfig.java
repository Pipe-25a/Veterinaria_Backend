package cl.duoc.backend.config;

import cl.duoc.backend.security.RestAccessDeniedHandler;
import cl.duoc.backend.security.RestAuthenticationEntryPoint;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
        private final RestAuthenticationEntryPoint authenticationEntryPoint;
        private final RestAccessDeniedHandler accessDeniedHandler;
        private final JwtRoleConverter jwtRoleConverter;

        public SecurityConfig(
                        RestAuthenticationEntryPoint authenticationEntryPoint,
                        RestAccessDeniedHandler accessDeniedHandler,
                        JwtRoleConverter jwtRoleConverter) {
                this.authenticationEntryPoint = authenticationEntryPoint;
                this.accessDeniedHandler = accessDeniedHandler;
                this.jwtRoleConverter = jwtRoleConverter;
        }

        @Bean
        SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
                return http
                                .csrf(AbstractHttpConfigurer::disable)
                                .cors(Customizer.withDefaults())
                                .sessionManagement(session -> session
                                                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                                .authorizeHttpRequests(authorize -> authorize
                                                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                                                .requestMatchers(
                                                                "/api/v1/auth/register",
                                                                "/api/v1/auth/login")
                                                .permitAll()

                                                // Formulario de contacto público
                                                .requestMatchers(HttpMethod.POST, "/api/v1/contact")
                                                .permitAll()

                                                .requestMatchers(
                                                                "/v3/api-docs/**",
                                                                "/swagger-ui/**",
                                                                "/swagger-ui.html")
                                                .permitAll()

                                                // RESTRICCIÓN POR ROL: Solo ADMIN puede tocar usuarios y roles
                                                .requestMatchers("/api/v1/users/**", "/api/v1/roles/**")
                                                .hasRole("ADMIN")

                                                // CATÁLOGOS: lectura pública (vistas públicas) y escritura solo ADMIN;
                                                // servicios no disponibles restringidos al personal
                                                .requestMatchers(HttpMethod.GET, "/api/v1/services/unavailable")
                                                .hasAnyRole("ADMIN", "VETERINARIO", "RECEPCIONISTA")
                                                .requestMatchers(HttpMethod.GET,
                                                                "/api/v1/services/**",
                                                                "/api/v1/service-categories/**")
                                                .permitAll()
                                                .requestMatchers(HttpMethod.GET, "/api/v1/appointment-statuses/**")
                                                .authenticated()
                                                .requestMatchers(HttpMethod.GET, "/api/v1/medicines/critical")
                                                .hasAnyRole("ADMIN", "VETERINARIO", "RECEPCIONISTA")
                                                .requestMatchers(HttpMethod.GET, "/api/v1/medicines/**",
                                                                "/api/v1/medicine-categories/**")
                                                .permitAll()
                                                .requestMatchers(HttpMethod.GET,
                                                                "/api/v1/medicines/**",
                                                                "/api/v1/medicine-categories/**",
                                                                "/api/v1/reports/**")
                                                .hasAnyRole("ADMIN", "VETERINARIO", "RECEPCIONISTA")
                                                .requestMatchers(
                                                                "/api/v1/services/**",
                                                                "/api/v1/service-categories/**",
                                                                "/api/v1/appointment-statuses/**",
                                                                "/api/v1/medicines/**",
                                                                "/api/v1/medicine-categories/**",
                                                                "/api/v1/reports/**")
                                                .hasRole("ADMIN")

                                                // Citas, mascotas, atenciones, vacunas y medicamentos de cita:
                                                // el control fino (por rol y por dueño) está en @PreAuthorize
                                                // y en los controllers/servicios.
                                                .anyRequest().authenticated())
                                .exceptionHandling(ex -> ex
                                                .authenticationEntryPoint(authenticationEntryPoint)
                                                .accessDeniedHandler(accessDeniedHandler))
                                .oauth2ResourceServer(resourceServer -> resourceServer
                                                .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtRoleConverter))
                                                .authenticationEntryPoint(authenticationEntryPoint))
                                .build();
        }
}