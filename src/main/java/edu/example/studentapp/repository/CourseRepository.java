package edu.example.studentapp.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import edu.example.studentapp.model.Course;

public interface CourseRepository extends JpaRepository<Course, Long> {
}
