package com.PassageAI.backend.entity;

/**
 * Kind of real-world appointment an applicant books for one application (F17).
 * The values match the CHECK constraint in {@code V11__create_appointments.sql}.
 */
public enum AppointmentType {
    EMBASSY,
    BIOMETRICS,
    LANGUAGE_TEST,
    MEDICAL,
    UNIVERSITY_INTERVIEW,
    OTHER;

    /** Title used when the applicant leaves the title blank. */
    public String defaultTitle() {
        return switch (this) {
            case EMBASSY -> "Embassy interview";
            case BIOMETRICS -> "Biometrics appointment";
            case LANGUAGE_TEST -> "Language test";
            case MEDICAL -> "Medical examination";
            case UNIVERSITY_INTERVIEW -> "University interview";
            case OTHER -> "Appointment";
        };
    }
}
