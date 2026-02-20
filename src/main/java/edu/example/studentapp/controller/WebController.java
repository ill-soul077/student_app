package edu.example.studentapp.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import edu.example.studentapp.security.CustomUserDetails;

@Controller
public class WebController {

    @GetMapping("/")
    public String home(@AuthenticationPrincipal CustomUserDetails userDetails) {
        if (userDetails == null) {
            return "redirect:/login";
        }
        String role = userDetails.getUser().getRole().name();
        if ("ROLE_TEACHER".equals(role)) {
            return "redirect:/teacher/courses";
        }
        return "redirect:/student/courses";
    }
}
