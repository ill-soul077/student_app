# Student App - Bug Fixes Summary

## Issues Fixed (sexxxx)

### 1. Registration Error (400 Bad Request)
**Problem:** When registering, the form was binding the `role` field directly to the `User.role` enum, causing a type conversion error.

**Solution:** 
- Changed `register.html` to use simple form fields instead of `th:object` binding
- Changed `AuthController.registerSubmit()` to use `@RequestParam` instead of `@ModelAttribute User`

### 2. Login Redirect Not Working
**Problem:** After login, users were not redirected to the index page.

**Solution:**
- Updated `SecurityConfig` to add explicit `loginProcessingUrl("/login")`
- Added `failureUrl("/login?error=true")` for error handling
- Removed `/` from `permitAll()` so authentication is required
- Updated `login.html` to show error/logout messages

### 3. Added Course Delete Functionality
**Problem:** Teachers could create courses but not delete them.

**Solution:**
- Added `deleteCourse()` endpoint in `WebController`
- Added `deleteByCourse()` method in `EnrollmentRepository`
- Updated `index.html` with delete button for course owners

## How to Test

### Start the Application
```powershell
cd E:\3_2\Lab\SWE\studentapp
.\mvnw.cmd spring-boot:run
```

Wait for: `Started StudentappApplication in ... seconds`

### Test Registration
1. Go to `http://localhost:8080/register`
2. Enter username, password, select role (Student or Teacher)
3. Click Register → should redirect to login page

### Test Login
1. Go to `http://localhost:8080/login`
2. Login with:
   - **Teacher:** `teacher1` / `pass`
   - **Student:** `student1` / `pass`
3. After login → should redirect to home page (`/`)

### Test Features

**As Teacher:**
- See all courses
- Create new courses (form at bottom)
- Delete your own courses (red Delete button)

**As Student:**
- See all courses
- Enroll in courses (green Enroll button)

### Test Logout
- Click Logout → redirects to login page with success message

## Files Changed

1. `AuthController.java` - Fixed registration to use @RequestParam
2. `SecurityConfig.java` - Fixed login redirect configuration
3. `WebController.java` - Added delete course endpoint
4. `EnrollmentRepository.java` - Added deleteByCourse method
5. `register.html` - Fixed form to not use th:object binding
6. `login.html` - Added error/logout messages
7. `index.html` - Added delete button, improved UI
