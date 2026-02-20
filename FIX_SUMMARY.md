# Fix Summary — What Was Changed and Why

## Problem 1: Creating a course showed JSON instead of redirecting

### What happened:
When a teacher clicked "Create Course", the browser went to
`http://localhost:8080/teacher/courses` and showed raw JSON like:
```json
{"id":1,"title":"CSE 101","description":"hello all students","teacher":{...}}
```

### Root cause:
There were **two controllers** handling the same URL `POST /teacher/courses`:

| File | Line | What it did |
|------|------|-------------|
| `WebController.java` | `@PostMapping("/teacher/courses")` | Accepted form data, returned `redirect:/` |
| `TeacherRestController.java` | `@PostMapping("/teacher/courses", consumes=FORM_URLENCODED)` | Accepted form data, returned `redirect:/index` |

Spring got confused because **two handlers** matched the same form POST.
Even though `TeacherRestController` specified `consumes = APPLICATION_FORM_URLENCODED_VALUE`,
`WebController` had **no** `consumes` filter — so it also matched form requests.
Spring sometimes picked the wrong one, or the ambiguity caused unexpected behavior.

### Fix:
**Removed the duplicate** `POST /teacher/courses` and `POST /teacher/courses/delete/{id}`
and `POST /web/student/enroll/{id}` from `WebController.java`.

Now each URL is handled by exactly one controller:
- `/teacher/courses` → `TeacherRestController.java` (form + JSON)
- `/teacher/courses/delete/{id}` → `TeacherRestController.java` (form + JSON)
- `/student/enroll/{id}` → `StudentRestController.java` (form + JSON)
- `/` (home page) → `WebController.java` (HTML only)

### Files changed:

#### 1. `WebController.java`
- **Removed:** `createCourse()`, `deleteCourse()`, `enrollStudent()` methods
- **Added:** Loading enrolled courses for students in `home()` method
- **Why:** These duplicated what the REST controllers already do. Removing them
  eliminates the ambiguity that caused the JSON redirect.

#### 2. `TeacherRestController.java`
- **Changed:** `createCourseForm()` now uses `@RequestParam` instead of `@ModelAttribute`
  and redirects to `/` instead of `/index`
- **Added:** `deleteCourseJson()` — REST API delete (for Postman)
- **Added:** `deleteCourseForm()` — Form-based delete (for browser)
- **Why:** The delete button in `index.html` needs a POST endpoint.
  The redirect was going to `/index` which doesn't exist — the home page is `/`.

#### 3. `StudentRestController.java`
- **Changed:** `@RestController` → `@Controller` (so it can return redirects)
- **Added `@ResponseBody`** on the JSON endpoint (to still return JSON for API)
- **Added:** `enrollForm()` — Form-based enroll that redirects to `/`
- **Why:** `@RestController` makes ALL methods return JSON. Changing to `@Controller`
  lets us have both: JSON endpoints (with `@ResponseBody`) and redirect endpoints.

---

## Problem 2: Student had no enrolled courses list

### What happened:
After a student enrolled in courses, there was no way to see which courses
they were enrolled in. The home page only showed "Available Courses".

### Root cause:
- `WebController.home()` only passed `courses` (all courses) to the template
- It never queried the `enrollment` table for the logged-in student
- `index.html` had no HTML section to display enrolled courses

### Fix:

#### 4. `EnrollmentRepository.java`
- **Added:** `List<Enrollment> findByStudent(User student)`
- **Why:** We need to query all enrollments for a specific student.
  Spring Data JPA auto-generates the SQL from the method name.

#### 5. `WebController.java` (home method)
- **Added:** If the logged-in user is a student, query their enrollments
  and pass them to the template as `enrollments`
- **Why:** The template needs this data to display the enrolled courses list.

#### 6. `index.html`
- **Changed:** Enroll form URL from `/web/student/enroll/{id}` to `/student/enroll/{id}`
  (to match `StudentRestController` which uses `/student/enroll/{id}`)
- **Added:** "My Enrolled Courses" section that shows:
  - Count of enrolled courses
  - Each enrolled course with title, description, and instructor name
  - Message when no courses are enrolled yet
- **Why:** Students need to see what they've enrolled in.

---

## Summary of all files changed

| # | File | What changed |
|---|------|-------------|
| 1 | `controller/WebController.java` | Removed duplicate handlers, added enrollment loading |
| 2 | `controller/TeacherRestController.java` | Fixed redirect URL, added delete endpoints |
| 3 | `controller/StudentRestController.java` | Changed to @Controller, added form redirect endpoint |
| 4 | `repository/EnrollmentRepository.java` | Added `findByStudent()` method |
| 5 | `templates/index.html` | Fixed form URLs, added enrolled courses section |

## How to run

```bash
.\mvnw.cmd clean spring-boot:run
```

Then open: http://localhost:8080
