package edu.example.studentapp.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;
import edu.example.studentapp.model.Enrollment;
import edu.example.studentapp.model.User;
import edu.example.studentapp.model.Course;
import java.util.List;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    boolean existsByStudentAndCourse(User student, Course course);

    List<Enrollment> findByStudent(User student);

    @Transactional
    void deleteByCourse(Course course);

    @Transactional
    void deleteByStudent(User student);
}
