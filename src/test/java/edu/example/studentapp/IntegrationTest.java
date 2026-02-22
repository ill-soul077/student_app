package edu.example.studentapp;

import edu.example.studentapp.model.*;
import edu.example.studentapp.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import org.springframework.http.MediaType;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepo;

    @Autowired
    private CourseRepository courseRepo;

    @Autowired
    private EnrollmentRepository enrollRepo;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // ============================
    // 1. REGISTRATION FLOW
    // ============================


    @Test
    @Order(1)
    void registerTeacher() throws Exception {
        mockMvc.perform(post("/register")
                        .param("username", "intTeacher")
                        .param("password", "teacherPass")
                        .param("role", "teacher"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered"));

        User teacher = userRepo.findByUsername("intTeacher").orElse(null);
        assertNotNull(teacher);
        assertEquals(Role.ROLE_TEACHER, teacher.getRole());
        assertTrue(passwordEncoder.matches("teacherPass", teacher.getPassword()));
    }


    @Test
    @Order(2)
    void registerStudent() throws Exception {
        mockMvc.perform(post("/register")
                        .param("username", "intStudent")
                        .param("password", "studentPass")
                        .param("role", "student"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered"));

        User student = userRepo.findByUsername("intStudent").orElse(null);
        assertNotNull(student);
        assertEquals(Role.ROLE_STUDENT, student.getRole());
    }


    // 2. SECURITY / ACCESS CONTROL



    @Test
    @Order(3)
    void unauthenticatedRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }


    @Test
    @Order(4)
    void studentCannotAccessTeacherPages() throws Exception {
        mockMvc.perform(get("/teacher/courses")
                        .with(httpBasic("intStudent", "studentPass")))
                .andExpect(status().isForbidden());
    }


    @Test
    @Order(5)
    void teacherCannotAccessStudentPages() throws Exception {
        mockMvc.perform(get("/student/courses")
                        .with(httpBasic("intTeacher", "teacherPass")))
                .andExpect(status().isForbidden());
    }

    // 3. TEACHER: CREATE COURSE



    @Test
    @Order(6)
    void teacherCreatesCourse() throws Exception {
        mockMvc.perform(post("/teacher/courses")
                        .with(httpBasic("intTeacher", "teacherPass"))
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("title", "CSE 303")
                        .param("description", "Integration Testing"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/teacher/courses?tab=courses"));

        // Verify course exists in DB with correct teacher
        Course course = courseRepo.findAll().stream()
                .filter(c -> "CSE 303".equals(c.getTitle()))
                .findFirst().orElse(null);
        assertNotNull(course);
        assertEquals("Integration Testing", course.getDescription());
        assertEquals("intTeacher", course.getTeacher().getUsername());
    }


    @Test
    @Order(7)
    void teacherCanViewDashboard() throws Exception {
        mockMvc.perform(get("/teacher/courses")
                        .with(httpBasic("intTeacher", "teacherPass")))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher-courses"))
                .andExpect(model().attributeExists("courses", "students", "teachers"));
    }


    // 4. STUDENT: ENROLL IN COURSE

    @Test
    @Order(8)
    void studentEnrollsInCourse() throws Exception {
        Course course = courseRepo.findAll().stream()
                .filter(c -> "CSE 303".equals(c.getTitle()))
                .findFirst().orElseThrow();

        mockMvc.perform(post("/student/enroll/" + course.getId())
                        .with(httpBasic("intStudent", "studentPass")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/courses?tab=courses"));

        // Verify enrollment exists in DB
        User student = userRepo.findByUsername("intStudent").orElseThrow();
        assertTrue(enrollRepo.existsByStudentAndCourse(student, course));
    }


    @Test
    @Order(9)
    void studentCanViewDashboard() throws Exception {
        mockMvc.perform(get("/student/courses")
                        .with(httpBasic("intStudent", "studentPass")))
                .andExpect(status().isOk())
                .andExpect(view().name("student-courses"))
                .andExpect(model().attributeExists("courses", "enrollments", "teachers"));
    }


    // 5. TEACHER: DELETE COURSE


    @Test
    @Order(10)
    void teacherDeletesCourse() throws Exception {
        Course course = courseRepo.findAll().stream()
                .filter(c -> "CSE 303".equals(c.getTitle()))
                .findFirst().orElseThrow();

        mockMvc.perform(post("/teacher/courses/delete/" + course.getId())
                        .with(httpBasic("intTeacher", "teacherPass")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/teacher/courses?tab=courses"));

        // Course and its enrollments should be gone
        assertTrue(courseRepo.findAll().stream()
                .noneMatch(c -> "CSE 303".equals(c.getTitle())));
    }
}
