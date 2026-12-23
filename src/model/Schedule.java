package model;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;

/** When a course meets: one day and a time range, for example SUN 10:00-11:30. */
public class Schedule {

    private static final List<String> VALID_DAYS =
            Arrays.asList("SAT", "SUN", "MON", "TUE", "WED", "THU", "FRI");

    private final String day;
    private final LocalTime start;
    private final LocalTime end;

    /**
     * @param day   day name, for example "SUN"
     * @param start start time in HH:MM format, for example "10:00"
     * @param end   end time in HH:MM format, for example "11:30"
     * @throws IllegalArgumentException if the day or a time is not valid or end is not after start
     */
    public Schedule(String day, String start, String end) {
        if (day == null || day.trim().isEmpty()) {
            throw new IllegalArgumentException("Day is required.");
        }
        try {
            this.start = LocalTime.parse(start.trim());
            this.end = LocalTime.parse(end.trim());
        } catch (DateTimeParseException | NullPointerException e) {
            throw new IllegalArgumentException("Time must be in HH:MM format, for example 09:30.");
        }
        if (!this.end.isAfter(this.start)) {
            throw new IllegalArgumentException("End time must be after start time.");
        }
        String d = day.trim().toUpperCase();
        if (!VALID_DAYS.contains(d)) {
            throw new IllegalArgumentException("Day must be one of: " + VALID_DAYS + ".");
        }
        this.day = d;
    }

    /** True if both are on the same day and each one starts before the other ends. */
    public boolean conflictsWith(Schedule other) {
        if (other == null || !day.equals(other.day)) {
            return false;
        }
        return start.isBefore(other.end) && other.start.isBefore(end);
    }

    public String getDay() { return day; }
    public LocalTime getStart() { return start; }
    public LocalTime getEnd() { return end; }

    @Override
    public String toString() {
        return day + " " + start + "-" + end;
    }
}
