package edu.example.studentapp.repository;

import edu.example.studentapp.model.Course;
import edu.example.studentapp.model.Role;
import edu.example.studentapp.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;


@DataJpaTest
class CourseRepositoryTest {

    @Autowired
    private CourseRepository courseRepo;

    @Autowired
    private UserRepository userRepo;


    private User createTeacher(String username) {
        User teacher = new User();
        teacher.setUsername(username);
        teacher.setPassword("pass");
        teacher.setRole(Role.ROLE_TEACHER);
        return userRepo.save(teacher);
    }


    @Test
    void saveAndFindById() {
        User teacher = createTeacher("prof1");

        Course course = new Course();
        course.setTitle("CSE 101");
        course.setDescription("Intro to CS");
        course.setTeacher(teacher);

        Course saved = courseRepo.save(course);

        assertNotNull(saved.getId());

        Optional<Course> found = courseRepo.findById(saved.getId());
        assertTrue(found.isPresent());
        assertEquals("CSE 101", found.get().getTitle());
        assertEquals("Intro to CS", found.get().getDescription());
        assertEquals("prof1", found.get().getTeacher().getUsername());
    }


    @Test
    void findAll() {
        User teacher = createTeacher("prof2");

        Course c1 = new Course();
        c1.setTitle("CSE 101");
        c1.setDescription("Intro");
        c1.setTeacher(teacher);

        Course c2 = new Course();
        c2.setTitle("CSE 201");
        c2.setDescription("Advanced");
        c2.setTeacher(teacher);

        courseRepo.save(c1);
        courseRepo.save(c2);

        List<Course> all = courseRepo.findAll();
        assertEquals(2, all.size());
    }


    @Test
    void deleteCourse() {
        User teacher = createTeacher("prof3");

        Course course = new Course();
        course.setTitle("Temp Course");
        course.setDescription("To be deleted");
        course.setTeacher(teacher);
        Course saved = courseRepo.save(course);

        courseRepo.deleteById(saved.getId());

        assertTrue(courseRepo.findById(saved.getId()).isEmpty());
    }


}
