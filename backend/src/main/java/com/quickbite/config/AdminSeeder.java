package com.quickbite.config;

import com.quickbite.user.User;
import com.quickbite.user.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Set;

@Configuration
public class AdminSeeder {

    @Bean
    CommandLineRunner seedAdmin(UserRepository userRepository, PasswordEncoder encoder) {
        return args -> {
            String adminEmail = "admin@quickbite.local";
            if (userRepository.existsByEmail(adminEmail)) return;
            User admin = User.builder()
                    .email(adminEmail)
                    .passwordHash(encoder.encode("Admin@123"))
                    .name("Super Admin")
                    .roles(Set.of("ROLE_ADMIN","ROLE_USER"))
                    .enabled(true)
                    .build();
            userRepository.save(admin);
            System.out.println("Seeded default admin: " + adminEmail + " / Admin@123");
        };
    }
}
