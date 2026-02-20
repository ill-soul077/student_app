package edu.example.studentapp.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.MediaType;
import edu.example.studentapp.security.CustomUserDetails;
import edu.example.studentapp.model.*;
import edu.example.studentapp.repository.*;

@Controller
@RequestMapping("/student")
public class StudentRestController {

    private final CourseRepository courseRepo;
    private final EnrollmentRepository enrollRepo;
    private final UserRepository userRepo;
    private final PasswordEncoder passwordEncoder;

    public StudentRestController(
            CourseRepository courseRepo,
            EnrollmentRepository enrollRepo,
            UserRepository userRepo,
            PasswordEncoder passwordEncoder
    ) {
        this.courseRepo = courseRepo;
        this.enrollRepo = enrollRepo;
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
    }

    // Web page: student dashboard
    @GetMapping("/courses")
    public String studentPage(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(required = false, defaultValue = "courses") String tab,
            Model model
    ) {
        model.addAttribute("userDetails", userDetails);
        model.addAttribute("tab", tab);
        model.addAttribute("courses", courseRepo.findAll());
        model.addAttribute("enrollments", enrollRepo.findByStudent(userDetails.getUser()));
        model.addAttribute("teachers", userRepo.findByRole(Role.ROLE_TEACHER));
        return "student-courses";
    }

    // Profile update
    @PostMapping("/profile")
    public String updateProfile(
            @RequestParam String username,
            @RequestParam(required = false) String password,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        User user = userDetails.getUser();
        user.setUsername(username);
        if (password != null && !password.isBlank()) {
            user.setPassword(passwordEncoder.encode(password));
        }
        userRepo.save(user);
        return "redirect:/student/courses?tab=profile";
    }

    // REST API: enroll (JSON)
    @PostMapping(value = "/enroll/{courseId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public String enrollJson(
            @PathVariable Long courseId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        User student = userDetails.getUser();
        Course course = courseRepo.findById(courseId).orElseThrow();
        if (enrollRepo.existsByStudentAndCourse(student, course)) {
            return "Already enrolled";
        }
        Enrollment e = new Enrollment();
        e.setStudent(student);
        e.setCourse(course);
        enrollRepo.save(e);
        return "Enrolled successfully";
    }

    // Web form: enroll
    @PostMapping(value = "/enroll/{courseId}")
    public String enrollForm(
            @PathVariable Long courseId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        User student = userDetails.getUser();
        Course course = courseRepo.findById(courseId).orElseThrow();
        if (!enrollRepo.existsByStudentAndCourse(student, course)) {
            Enrollment e = new Enrollment();
            e.setStudent(student);
            e.setCourse(course);
            enrollRepo.save(e);
        }
        return "redirect:/student/courses?tab=courses";
    }
}
