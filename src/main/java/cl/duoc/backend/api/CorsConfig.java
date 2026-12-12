package cl.duoc.backend.api;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Autowired
    private LoggingFilter loggingFilter;

    // Orígenes extra (el frontend desplegado), separados por coma.
    // Si la variable no existe, queda vacío y solo se usan los locales.
    @Value("${app.cors.allowed-origins:}")
    private String extraOriginsString; // Lo recibimos como String

    @Override
    public void addCorsMappings(CorsRegistry registry) {
            String[] localOrigins = {
                            "http://localhost:3000",
                            "http://localhost:4200",
                            "http://localhost:5173",
                            "http://localhost:5174",
                                "http://54.175.51.200:5173"
            };
            
            // Separamos manualmente por comas y limpiamos espacios en blanco
            String[] extra = java.util.Arrays.stream(extraOriginsString.split(","))
                            .map(String::trim)
                            .filter(o -> !o.isBlank())
                            .toArray(String[]::new);
            System.out.println("👉 Orígenes extra cargados: " + java.util.Arrays.toString(extra));
            String[] allOrigins = java.util.stream.Stream
                            .concat(java.util.Arrays.stream(localOrigins), java.util.Arrays.stream(extra))
                            .toArray(String[]::new);

            registry.addMapping("/**")
                            .allowedOrigins(allOrigins)
                            .allowedMethods("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS")
                            .allowedHeaders("*")
                            .allowCredentials(true)
                            .maxAge(3600);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loggingFilter)
                .addPathPatterns("/**");
    }
}