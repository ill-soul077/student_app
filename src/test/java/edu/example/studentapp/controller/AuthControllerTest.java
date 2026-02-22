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


@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTest {

    // MockMvc simulates browser requests (GET, POST) to our controllers
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepo;


    @Test
    void loginPage_returns200() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"));
    }



    @Test
    void registerPage_returns200() throws Exception {
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"));
    }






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


    @Test
    void homePage_redirectsToLogin_whenNotAuthenticated() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }
}
