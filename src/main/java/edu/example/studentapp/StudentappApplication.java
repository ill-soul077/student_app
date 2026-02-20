package edu.example.studentapp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;
import edu.example.studentapp.model.*;
import edu.example.studentapp.repository.UserRepository;

@SpringBootApplication
public class StudentappApplication {

	public static void main(String[] args) {
		SpringApplication.run(StudentappApplication.class, args);
	}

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
