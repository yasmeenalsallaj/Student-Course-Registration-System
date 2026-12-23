package service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import exception.RegistrationException;
import model.Course;
import model.Schedule;
import model.Student;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import repository.CourseRepository;
import repository.StudentRepository;

class RegistrationServiceTest {

    private RegistrationService service;
    private Student student;

    @BeforeEach
    void setUp() {
        service = new RegistrationService(new StudentRepository(), new CourseRepository());
        student = new Student("S1", "Test Student", "test@example.com");
    }

    private Course course(String code, int credits, int capacity, String day, String start, String end) {
        return new Course(code, code + " title", credits, capacity, new Schedule(day, start, end));
    }

    private void assertRejected(Student s, Course c, String expectedMessage) {
        int before = c.getEnrolledCount();
        RegistrationException e = assertThrows(RegistrationException.class, () -> service.register(s, c));
        assertTrue(e.getMessage().contains(expectedMessage), e.getMessage());
        assertEquals(before, c.getEnrolledCount(), "A failed registration must not take a seat");
    }

    @Test
    @DisplayName("TC01 valid registration takes a seat")
    void validRegistration() throws RegistrationException {
        Course c = course("CS101", 3, 30, "SUN", "08:00", "09:30");
        service.register(student, c);
        assertTrue(service.isRegistered(student, c));
        assertEquals(1, c.getEnrolledCount());
        assertEquals(3, service.totalCredits(student));
    }

    @Test
    @DisplayName("TC02 full course is rejected")
    void fullCourse() throws RegistrationException {
        Course c = course("DB301", 3, 1, "THU", "10:00", "11:30");
        service.register(new Student("S2", "Other", "o@example.com"), c);
        assertRejected(student, c, "Course is full");
    }

    @Test
    @DisplayName("TC03 duplicate registration is rejected")
    void duplicateRegistration() throws RegistrationException {
        Course c = course("CS101", 3, 30, "SUN", "08:00", "09:30");
        service.register(student, c);
        assertRejected(student, c, "Already registered");
    }

    @Test
    @DisplayName("TC04 exactly 18 credits is allowed, more is rejected")
    void creditLimit() throws RegistrationException {
        String[] days = {"SUN", "MON", "TUE", "WED", "THU", "SAT"};
        for (int i = 0; i < days.length; i++) {
            service.register(student, course("C" + i, 3, 30, days[i], "08:00", "09:00"));
        }
        assertEquals(18, service.totalCredits(student));
        assertRejected(student, course("X1", 1, 30, "SUN", "12:00", "13:00"), "Credit limit");
    }

    @Test
    @DisplayName("TC05 missing prerequisite is rejected")
    void missingPrerequisite() {
        Course c = course("CS201", 3, 30, "MON", "08:00", "09:30");
        c.addPrerequisite("CS101");
        assertRejected(student, c, "Missing prerequisite");
    }

    @Test
    @DisplayName("TC06 completed prerequisite is accepted")
    void completedPrerequisite() throws RegistrationException {
        Course c = course("CS201", 3, 30, "MON", "08:00", "09:30");
        c.addPrerequisite("CS101");
        student.addCompletedCourse("cs101");
        service.register(student, c);
        assertTrue(service.isRegistered(student, c));
    }

    @Test
    @DisplayName("TC07 overlapping times are rejected")
    void timeConflict() throws RegistrationException {
        service.register(student, course("CS101", 3, 30, "SUN", "08:00", "09:30"));
        assertRejected(student, course("SE301", 3, 30, "SUN", "08:30", "10:00"), "Time conflict");
    }

    @Test
    @DisplayName("TC08 back-to-back courses are allowed")
    void backToBack() throws RegistrationException {
        service.register(student, course("CS101", 3, 30, "SUN", "08:00", "09:30"));
        Course next = course("MA101", 3, 30, "SUN", "09:30", "11:00");
        service.register(student, next);
        assertTrue(service.isRegistered(student, next));
    }

    @Test
    @DisplayName("TC09 drop frees the seat")
    void dropCourse() throws RegistrationException {
        Course c = course("CS101", 3, 30, "SUN", "08:00", "09:30");
        service.register(student, c);
        service.drop(student, c);
        assertEquals(0, c.getEnrolledCount());
        assertEquals(0, service.totalCredits(student));
    }

    @Test
    @DisplayName("TC10 dropping an unregistered course is rejected")
    void dropNotRegistered() {
        Course c = course("CS101", 3, 30, "SUN", "08:00", "09:30");
        assertThrows(RegistrationException.class, () -> service.drop(student, c));
    }

    @Test
    @DisplayName("TC11 invalid day name is rejected")
    void invalidDay() {
        assertThrows(IllegalArgumentException.class, () -> new Schedule("SUNDAY", "08:00", "09:30"));
    }

    @Test
    @DisplayName("TC12 already completed course is rejected")
    void completedCourse() {
        student.addCompletedCourse("CS101");
        assertRejected(student, course("CS101", 3, 30, "SUN", "08:00", "09:30"), "already completed");
    }
}
