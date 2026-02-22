package edu.example.studentapp.repository;

import edu.example.studentapp.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;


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


    @Test
    void existsByStudentAndCourse_true() {
        Enrollment e = new Enrollment();
        e.setStudent(student);
        e.setCourse(course1);
        enrollRepo.save(e);

        assertTrue(enrollRepo.existsByStudentAndCourse(student, course1));
    }


    @Test
    void existsByStudentAndCourse_false() {
        assertFalse(enrollRepo.existsByStudentAndCourse(student, course1));
    }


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
