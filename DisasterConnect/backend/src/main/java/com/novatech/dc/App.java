package com.novatech.dc;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@SpringBootApplication
public class App {
    public static void main(String[] args) { SpringApplication.run(App.class, args); }

    @Bean BCryptPasswordEncoder encoder() { return new BCryptPasswordEncoder(); }

    @Bean WebMvcConfigurer cors(@Value("${app.cors}") String origins) {
        return new WebMvcConfigurer() {
            public void addCorsMappings(CorsRegistry r) {
                r.addMapping("/api/**").allowedOrigins(origins.split(",")).allowedMethods("GET", "POST", "PUT", "DELETE");
            }
        };
    }

    // First run only: creates the 3 staff accounts. Set ADMIN_PASS, VOLUNTEER_PASS, NGO_PASS to choose your own passwords.
    @Bean CommandLineRunner seed(Users users, BCryptPasswordEncoder enc,
                                @Value("${ADMIN_PASS:admin123}") String adminPass,
                                @Value("${VOLUNTEER_PASS:volunteer123}") String volunteerPass,
                                @Value("${NGO_PASS:ngo123}") String ngoPass) {
        return x -> {
            if (users.count() > 0) return;
            users.save(new AppUser("admin", "Admin", "ADMIN", enc.encode(adminPass)));
            users.save(new AppUser("volunteer", "Volunteer", "VOLUNTEER", enc.encode(volunteerPass)));
            users.save(new AppUser("ngo", "Relief NGO", "NGO", enc.encode(ngoPass)));
        };
    }
}
