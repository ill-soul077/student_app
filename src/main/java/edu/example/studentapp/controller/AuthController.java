package edu.example.studentapp.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import edu.example.studentapp.model.User;
import edu.example.studentapp.model.Role;
import edu.example.studentapp.repository.UserRepository;

@Controller
public class AuthController {

    private final UserRepository userRepo;
    private final PasswordEncoder passwordEncoder;

    public AuthController(UserRepository userRepo,
                          PasswordEncoder passwordEncoder) {
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/register")
    public String registerForm() {
        return "register";
    }

    @PostMapping("/register")
    public String registerSubmit(@RequestParam String username,
                                 @RequestParam String password,
                                 @RequestParam String role,
                                 Model model) {

        if (userRepo.findByUsername(username).isPresent()) {
            model.addAttribute("error", "Username '" + username + "' is already taken.");
            return "register";
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));

        if ("teacher".equalsIgnoreCase(role)) {
            user.setRole(Role.ROLE_TEACHER);
        } else {
            user.setRole(Role.ROLE_STUDENT);
        }

        userRepo.save(user);
        return "redirect:/login?registered";
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }
}
