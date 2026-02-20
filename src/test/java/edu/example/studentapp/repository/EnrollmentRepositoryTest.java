package edu.example.studentapp.repository;

import edu.example.studentapp.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for EnrollmentRepository.
 *
 * WHY test this?
 * - Enrollment links students to courses (the many-to-many join table).
 * - The app uses custom queries: existsByStudentAndCourse, findByStudent,
 *   deleteByCourse, deleteByStudent.
 * - These are NOT simple findById — Spring Data JPA auto-generates them
 *   from method names, so we must verify they produce correct SQL.
 */
@DataJpaTest
class EnrollmentRepositoryTest {

    @Autowired
    private EnrollmentRepository enrollRepo;

    @Autowired
    private UserRepository userRepo;

    @Autowired
    private CourseRepository courseRepo;

    // Shared test data — created fresh before each test
    private User student;
    private User teacher;
    private Course course1;
    private Course course2;

    /**
     * WHY @BeforeEach?
     * - Creates a clean set of test data before every test method.
     * - Each test runs in its own transaction (rolled back at end),
     *   so this data is always fresh.
     */
    @BeforeEach
    void setUp() {
        teacher = new User();
        teacher.setUsername("teacher1");
        teacher.setPassword("p");
        teacher.setRole(Role.ROLE_TEACHER);
        teacher = userRepo.save(teacher);

        student = new User();
        student.setUsername("student1");
        student.setPassword("p");
        student.setRole(Role.ROLE_STUDENT);
        student = userRepo.save(student);

        course1 = new Course();
        course1.setTitle("CSE 101");
        course1.setDescription("Intro");
        course1.setTeacher(teacher);
        course1 = courseRepo.save(course1);

        course2 = new Course();
        course2.setTitle("CSE 201");
        course2.setDescription("Advanced");
        course2.setTeacher(teacher);
        course2 = courseRepo.save(course2);
    }

    /**
     * Test: existsByStudentAndCourse returns true when enrolled.
     * WHY: Before enrolling, the app checks if the student is already enrolled
     *      to prevent duplicate enrollments. This query must work correctly.
     */
    @Test
    void existsByStudentAndCourse_true() {
        Enrollment e = new Enrollment();
        e.setStudent(student);
        e.setCourse(course1);
        enrollRepo.save(e);

        assertTrue(enrollRepo.existsByStudentAndCourse(student, course1));
    }

    /**
     * Test: existsByStudentAndCourse returns false when NOT enrolled.
     * WHY: If the student hasn't enrolled yet, the app should allow enrollment.
     */
    @Test
    void existsByStudentAndCourse_false() {
        assertFalse(enrollRepo.existsByStudentAndCourse(student, course1));
    }

    /**
     * Test: findByStudent returns all enrollments for a specific student.
     * WHY: The student dashboard shows "My Enrolled Courses".
     *      This query must return only this student's enrollments, not others.
     */
    @Test
    void findByStudent() {
        // Enroll student in both courses
        Enrollment e1 = new Enrollment();
        e1.setStudent(student);
        e1.setCourse(course1);
        enrollRepo.save(e1);

        Enrollment e2 = new Enrollment();
        e2.setStudent(student);
        e2.setCourse(course2);
        enrollRepo.save(e2);

        // Create another student with no enrollments
        User otherStudent = new User();
        otherStudent.setUsername("other");
        otherStudent.setPassword("p");
        otherStudent.setRole(Role.ROLE_STUDENT);
        otherStudent = userRepo.save(otherStudent);

        List<Enrollment> studentEnrollments = enrollRepo.findByStudent(student);
        List<Enrollment> otherEnrollments = enrollRepo.findByStudent(otherStudent);

        // student1 has 2 enrollments, otherStudent has 0
        assertEquals(2, studentEnrollments.size());
        assertEquals(0, otherEnrollments.size());
    }

    /**
     * Test: deleteByCourse removes all enrollments for that course.
     * WHY: When a teacher deletes a course, all enrollments referencing
     *      that course must be deleted FIRST (foreign key constraint).
     *      If this doesn't work, course deletion will fail with a DB error.
     */
    @Test
    void deleteByCourse() {
        // Enroll student in course1
        Enrollment e = new Enrollment();
        e.setStudent(student);
        e.setCourse(course1);
        enrollRepo.save(e);

        assertEquals(1, enrollRepo.findAll().size());

        enrollRepo.deleteByCourse(course1);

        // Enrollment should be gone
        assertEquals(0, enrollRepo.findAll().size());
    }

    /**
     * Test: deleteByStudent removes all enrollments for that student.
     * WHY: When a teacher deletes a student, all their enrollments must
     *      be deleted first. Without this, student deletion would fail
     *      because the enrollment table still references the student.
     */
    @Test
    void deleteByStudent() {
        // Enroll student in both courses
        Enrollment e1 = new Enrollment();
        e1.setStudent(student);
        e1.setCourse(course1);
        enrollRepo.save(e1);

        Enrollment e2 = new Enrollment();
        e2.setStudent(student);
        e2.setCourse(course2);
        enrollRepo.save(e2);

        assertEquals(2, enrollRepo.findAll().size());

        enrollRepo.deleteByStudent(student);

        // Both enrollments should be gone
        assertEquals(0, enrollRepo.findAll().size());
    }

    /**
     * Test: saving an enrollment correctly links student and course.
     * WHY: Verifies the @ManyToOne relationships on Enrollment are persisted.
     *      The enrolled courses list reads enrollment.course.title — so the
     *      relationship must be loaded correctly.
     */
    @Test
    void enrollmentRelationships() {
        Enrollment e = new Enrollment();
        e.setStudent(student);
        e.setCourse(course1);
        Enrollment saved = enrollRepo.save(e);

        assertNotNull(saved.getId());
        assertEquals("student1", saved.getStudent().getUsername());
        assertEquals("CSE 101", saved.getCourse().getTitle());
        assertEquals("teacher1", saved.getCourse().getTeacher().getUsername());
    }
}
