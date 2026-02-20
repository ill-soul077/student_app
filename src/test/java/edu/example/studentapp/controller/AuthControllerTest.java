package edu.example.studentapp.controller;

import edu.example.studentapp.model.Role;
import edu.example.studentapp.model.User;
import edu.example.studentapp.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests for AuthController (register + login pages).
 *
 * WHY @SpringBootTest + @AutoConfigureMockMvc?
 * - @SpringBootTest loads the FULL application context (controllers, security, DB).
 * - @AutoConfigureMockMvc gives us a MockMvc object that simulates HTTP requests
 *   WITHOUT starting a real web server — tests run fast.
 * - We need the full context here because registration involves:
 *   controller → passwordEncoder → repository → H2 database.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTest {

    // MockMvc simulates browser requests (GET, POST) to our controllers
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepo;

    /**
     * Test: GET /login returns the login page.
     * WHY: When a user visits http://localhost:8080/login, they should see
     *      the login form (HTTP 200 OK, view name = "login").
     */
    @Test
    void loginPage_returns200() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"));
    }


    /**
     * Test: GET /register returns the register page.
     * WHY: The register page must be accessible without being logged in.
     */
    @Test
    void registerPage_returns200() throws Exception {
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"));
    }

    /**
     * Test: POST /register with valid data creates a student and redirects.
     * WHY: When someone fills the register form and selects "student",
     *      the app must:
     *      1. Save the user to the database with ROLE_STUDENT
     *      2. Hash the password (not store plain text)
     *      3. Redirect to /login?registered
     */
    @Test
    void registerStudent_success() throws Exception {
        mockMvc.perform(post("/register")
                        .param("username", "newstudent")
                        .param("password", "mypassword")
                        .param("role", "student"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered"));

        // Verify user was saved to database
        Optional<User> user = userRepo.findByUsername("newstudent");
        assertTrue(user.isPresent());
        assertEquals(Role.ROLE_STUDENT, user.get().getRole());

        // Password must be hashed — it should NOT equal the plain text
        assertNotEquals("mypassword", user.get().getPassword());
        // BCrypt hashes always start with "$2a$"
        assertTrue(user.get().getPassword().startsWith("$2a$"));
    }

    /**
     * Test: POST /register with role=teacher creates a teacher.
     * WHY: The register form has a dropdown with "student" and "teacher".
     *      Selecting "teacher" must save the user with ROLE_TEACHER.
     */
    @Test
    void registerTeacher_success() throws Exception {
        mockMvc.perform(post("/register")
                        .param("username", "newteacher")
                        .param("password", "pass123")
                        .param("role", "teacher"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered"));

        Optional<User> user = userRepo.findByUsername("newteacher");
        assertTrue(user.isPresent());
        assertEquals(Role.ROLE_TEACHER, user.get().getRole());
    }

    /**
     * Test: POST /register with duplicate username shows error.
     * WHY: Usernames must be unique. If someone tries to register
     *      with an existing username, the form should show an error
     *      message instead of crashing with a database constraint violation.
     */
    @Test
    void registerDuplicateUsername_showsError() throws Exception {
        // First registration — should succeed
        mockMvc.perform(post("/register")
                        .param("username", "duplicate")
                        .param("password", "pass1")
                        .param("role", "student"))
                .andExpect(status().is3xxRedirection());

        // Second registration with SAME username — should show error
        mockMvc.perform(post("/register")
                        .param("username", "duplicate")
                        .param("password", "pass2")
                        .param("role", "student"))
                .andExpect(status().isOk())         // stays on register page (no redirect)
                .andExpect(view().name("register")) // re-renders the register template
                .andExpect(model().attributeExists("error")); // error message is set
    }

    /**
     * Test: GET / without login redirects to /login.
     * WHY: Unauthenticated users must not see the dashboard.
     *      The app should redirect them to the login page.
     */
    @Test
    void homePage_redirectsToLogin_whenNotAuthenticated() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }
}
