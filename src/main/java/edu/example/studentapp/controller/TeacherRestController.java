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
@RequestMapping("/teacher")
public class TeacherRestController {

    private final CourseRepository courseRepo;
    private final EnrollmentRepository enrollRepo;
    private final UserRepository userRepo;
    private final PasswordEncoder passwordEncoder;

    public TeacherRestController(CourseRepository courseRepo,
                                 EnrollmentRepository enrollRepo,
                                 UserRepository userRepo,
                                 PasswordEncoder passwordEncoder) {
        this.courseRepo = courseRepo;
        this.enrollRepo = enrollRepo;
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
    }

    // Web page: teacher dashboard
    @GetMapping("/courses")
    public String teacherPage(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(required = false, defaultValue = "courses") String tab,
            Model model
    ) {
        model.addAttribute("userDetails", userDetails);
        model.addAttribute("tab", tab);
        model.addAttribute("courses", courseRepo.findAll());
        model.addAttribute("students", userRepo.findByRole(Role.ROLE_STUDENT));
        model.addAttribute("teachers", userRepo.findByRole(Role.ROLE_TEACHER));
        return "teacher-courses";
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
        return "redirect:/teacher/courses?tab=profile";
    }

    // Teacher can delete a student
    @PostMapping("/students/delete/{id}")
    public String deleteStudent(@PathVariable Long id) {
        User student = userRepo.findById(id).orElse(null);
        if (student != null && student.getRole() == Role.ROLE_STUDENT) {
            enrollRepo.deleteByStudent(student);
            userRepo.delete(student);
        }
        return "redirect:/teacher/courses?tab=students";
    }

    // REST API: create course (JSON)
    @PostMapping(value = "/courses", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public Course createCourseJson(
            @RequestBody Course c,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        c.setTeacher(userDetails.getUser());
        return courseRepo.save(c);
    }

    // Web form: create course
    @PostMapping(value = "/courses", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public String createCourseForm(
            @RequestParam String title,
            @RequestParam String description,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        Course course = new Course();
        course.setTitle(title);
        course.setDescription(description);
        course.setTeacher(userDetails.getUser());
        courseRepo.save(course);
        return "redirect:/teacher/courses?tab=courses";
    }

    // REST API: delete course (JSON)
    @DeleteMapping("/courses/{id}")
    @ResponseBody
    public String deleteCourseJson(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        Course course = courseRepo.findById(id).orElse(null);
        if (course != null && course.getTeacher() != null
                && course.getTeacher().getId().equals(userDetails.getUser().getId())) {
            enrollRepo.deleteByCourse(course);
            courseRepo.delete(course);
            return "Deleted";
        }
        return "Not allowed";
    }

    // Web form: delete course
    @PostMapping("/courses/delete/{id}")
    public String deleteCourseForm(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        Course course = courseRepo.findById(id).orElse(null);
        if (course != null && course.getTeacher() != null
                && course.getTeacher().getId().equals(userDetails.getUser().getId())) {
            enrollRepo.deleteByCourse(course);
            courseRepo.delete(course);
        }
        return "redirect:/teacher/courses?tab=courses";
    }
}
