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

/**
 * Tests for CourseRepository.
 *
 * WHY test this?
 * - Course is a core entity. Teachers create courses, students enroll in them.
 * - We must verify that saving, retrieving, and deleting courses works correctly.
 * - We also verify the @ManyToOne relationship between Course and User (teacher).
 */
@DataJpaTest
class CourseRepositoryTest {

    @Autowired
    private CourseRepository courseRepo;

    @Autowired
    private UserRepository userRepo;

    /**
     * Helper method: creates and saves a teacher user.
     * WHY: Many tests need a teacher, so we avoid repeating this code.
     */
    private User createTeacher(String username) {
        User teacher = new User();
        teacher.setUsername(username);
        teacher.setPassword("pass");
        teacher.setRole(Role.ROLE_TEACHER);
        return userRepo.save(teacher);
    }

    /**
     * Test: save a course and find it by ID.
     * WHY: Verifies basic CRUD works for Course entity.
     */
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

    /**
     * Test: findAll returns all courses.
     * WHY: The home page displays all courses to both teachers and students.
     *      This must return the correct count.
     */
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

    /**
     * Test: deleting a course removes it from the database.
     * WHY: Teachers can delete their own courses.
     *      After deletion, findById should return empty.
     */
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

    /**
     * Test: a course's teacher relationship is correctly persisted.
     * WHY: When we display a course, we show the teacher's name.
     *      The @ManyToOne relationship must load the teacher correctly.
     */
    @Test
    void courseTeacherRelationship() {
        User teacher = createTeacher("dr_smith");

        Course course = new Course();
        course.setTitle("Physics 101");
        course.setDescription("Physics basics");
        course.setTeacher(teacher);
        courseRepo.save(course);

        Course found = courseRepo.findAll().get(0);
        assertNotNull(found.getTeacher());
        assertEquals("dr_smith", found.getTeacher().getUsername());
        assertEquals(Role.ROLE_TEACHER, found.getTeacher().getRole());
    }
}
