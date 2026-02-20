package edu.example.studentapp.controller;

import org.springframework.web.bind.annotation.*;
import java.util.List;
import edu.example.studentapp.model.Course;
import edu.example.studentapp.repository.CourseRepository;

@RestController
@RequestMapping("/courses")
public class CourseRestController {

    private final CourseRepository courseRepo;

    public CourseRestController(CourseRepository courseRepo) {
        this.courseRepo = courseRepo;
    }

    @GetMapping
    public List<Course> listAll() {
        return courseRepo.findAll();
    }
}
