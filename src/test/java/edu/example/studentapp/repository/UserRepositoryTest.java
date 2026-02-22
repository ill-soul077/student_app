package edu.example.studentapp.repository;

import edu.example.studentapp.model.Role;
import edu.example.studentapp.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;


@DataJpaTest
class UserRepositoryTest {

    // Spring injects the real repository backed by an in-memory H2 database
    @Autowired
    private UserRepository userRepo;


    @Test
    void saveAndFindById() {
        User user = new User();
        user.setUsername("alice");
        user.setPassword("pass123");
        user.setRole(Role.ROLE_STUDENT);

        User saved = userRepo.save(user);

        // The database should auto-generate an ID
        assertNotNull(saved.getId());

        // Finding by that ID should return the same user
        Optional<User> found = userRepo.findById(saved.getId());
        assertTrue(found.isPresent());
        assertEquals("alice", found.get().getUsername());
        assertEquals(Role.ROLE_STUDENT, found.get().getRole());
    }


    @Test
    void findByUsername_found() {
        User user = new User();
        user.setUsername("bob");
        user.setPassword("secret");
        user.setRole(Role.ROLE_TEACHER);
        userRepo.save(user);

        Optional<User> found = userRepo.findByUsername("bob");

        assertTrue(found.isPresent());
        assertEquals("bob", found.get().getUsername());
        assertEquals(Role.ROLE_TEACHER, found.get().getRole());
    }


    @Test
    void findByUsername_notFound() {
        Optional<User> found = userRepo.findByUsername("nonexistent");

        assertTrue(found.isEmpty());
    }


    @Test
    void findByRole() {
        User student1 = new User();
        student1.setUsername("s1");
        student1.setPassword("p");
        student1.setRole(Role.ROLE_STUDENT);

        User student2 = new User();
        student2.setUsername("s2");
        student2.setPassword("p");
        student2.setRole(Role.ROLE_STUDENT);

        User teacher1 = new User();
        teacher1.setUsername("t1");
        teacher1.setPassword("p");
        teacher1.setRole(Role.ROLE_TEACHER);

        userRepo.save(student1);
        userRepo.save(student2);
        userRepo.save(teacher1);

        List<User> students = userRepo.findByRole(Role.ROLE_STUDENT);
        List<User> teachers = userRepo.findByRole(Role.ROLE_TEACHER);

        // Should return exactly 2 students and 1 teacher
        assertEquals(2, students.size());
        assertEquals(1, teachers.size());
        assertEquals("t1", teachers.get(0).getUsername());
    }


}