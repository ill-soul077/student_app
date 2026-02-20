package edu.example.studentapp.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import edu.example.studentapp.model.*;
import edu.example.studentapp.repository.UserRepository;

/**
 * Seeds the database with default users on startup.
 * Separated from StudentappApplication so that @DataJpaTest
 * (which only loads JPA components) doesn't fail trying to
 * create this bean without a PasswordEncoder.
 */
@Configuration
public class DataSeedConfig {

    @Bean
    public CommandLineRunner seed(UserRepository userRepo, PasswordEncoder encoder) {
        return args -> {
            if (userRepo.findByUsername("teacher1").isEmpty()) {
                User t = new User();
                t.setUsername("teacher1");
                t.setPassword(encoder.encode("pass"));
                t.setRole(Role.ROLE_TEACHER);
                userRepo.save(t);
            }
            if (userRepo.findByUsername("student1").isEmpty()) {
                User s = new User();
                s.setUsername("student1");
                s.setPassword(encoder.encode("pass"));
                s.setRole(Role.ROLE_STUDENT);
                userRepo.save(s);
            }
        };
    }
}
