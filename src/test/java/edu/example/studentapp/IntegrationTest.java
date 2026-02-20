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

/**
 * INTEGRATION TEST — tests the full flow: HTTP → Security → Controller → Repository → DB.
 *
 * WHY integration tests?
 * Unit tests check each piece in isolation (repository alone, controller alone).
 * Integration tests check that ALL pieces work TOGETHER as a real user would use them:
 *   - Can a user register, then login?
 *   - Can a teacher create/delete courses after logging in?
 *   - Can a student enroll in a course?
 *   - Does security block unauthorized access?
 *
 * @SpringBootTest  — loads the FULL application (all beans, DB, security).
 * @AutoConfigureMockMvc — provides MockMvc to simulate HTTP requests without a real server.
 * @TestMethodOrder — runs tests in order (register first, then login, then use features).
 * @TestInstance(PER_CLASS) — shares state between tests (so the user registered in test 1
 *                            is still in the DB for test 2).
 */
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

    /**
     * Register a teacher account via POST /register.
     * WHY: This is the first step — without registration, no one can use the app.
     * VERIFIES: User is saved to DB with ROLE_TEACHER and hashed password.
     */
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

    /**
     * Register a student account via POST /register.
     * WHY: We need both roles to test the full system.
     * VERIFIES: User is saved to DB with ROLE_STUDENT.
     */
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

    // ============================
    // 2. SECURITY / ACCESS CONTROL
    // ============================

    /**
     * Unauthenticated user visiting / is redirected to /login.
     * WHY: The home page must not be accessible without logging in.
     */
    @Test
    @Order(3)
    void unauthenticatedRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    /**
     * Student cannot access /teacher/courses.
     * WHY: Security rules say only ROLE_TEACHER can access /teacher/**.
     *      If a student tries, they should get 403 Forbidden.
     */
    @Test
    @Order(4)
    void studentCannotAccessTeacherPages() throws Exception {
        mockMvc.perform(get("/teacher/courses")
                        .with(httpBasic("intStudent", "studentPass")))
                .andExpect(status().isForbidden());
    }

    /**
     * Teacher cannot access /student/courses.
     * WHY: Security rules say only ROLE_STUDENT can access /student/**.
     */
    @Test
    @Order(5)
    void teacherCannotAccessStudentPages() throws Exception {
        mockMvc.perform(get("/student/courses")
                        .with(httpBasic("intTeacher", "teacherPass")))
                .andExpect(status().isForbidden());
    }

    // ============================
    // 3. TEACHER: CREATE COURSE
    // ============================

    /**
     * Teacher creates a course via the web form.
     * WHY: This is the core teacher feature. The form POST must:
     *   1. Save the course to the database
     *   2. Link it to the logged-in teacher
     *   3. Redirect back to the courses tab
     */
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

    /**
     * Teacher can view their dashboard.
     * WHY: After creating a course, the teacher dashboard must load successfully
     *      and show the courses tab.
     */
    @Test
    @Order(7)
    void teacherCanViewDashboard() throws Exception {
        mockMvc.perform(get("/teacher/courses")
                        .with(httpBasic("intTeacher", "teacherPass")))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher-courses"))
                .andExpect(model().attributeExists("courses", "students", "teachers"));
    }

    // ============================
    // 4. STUDENT: ENROLL IN COURSE
    // ============================

    /**
     * Student enrolls in a course.
     * WHY: This is the core student feature. The enroll POST must:
     *   1. Create an Enrollment linking the student to the course
     *   2. Redirect back to the courses tab
     */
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

    /**
     * Student can view their dashboard with enrolled courses.
     * WHY: After enrolling, the student dashboard must show the enrollment.
     */
    @Test
    @Order(9)
    void studentCanViewDashboard() throws Exception {
        mockMvc.perform(get("/student/courses")
                        .with(httpBasic("intStudent", "studentPass")))
                .andExpect(status().isOk())
                .andExpect(view().name("student-courses"))
                .andExpect(model().attributeExists("courses", "enrollments", "teachers"));
    }

    // ============================
    // 5. TEACHER: DELETE COURSE
    // ============================

    /**
     * Teacher deletes their own course.
     * WHY: When a teacher deletes a course:
     *   1. All enrollments for that course must be deleted first (FK constraint)
     *   2. The course itself must be deleted
     *   3. Redirect back to courses tab
     */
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
