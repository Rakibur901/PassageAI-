package com.PassageAI.backend.service;

import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Education;
import com.PassageAI.backend.entity.LanguageTest;
import com.PassageAI.backend.entity.LanguageTestType;
import com.PassageAI.backend.entity.Program;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Evaluates a programme's GPA and English requirements against an applicant.
 *
 * <p>Eligibility is deliberately tri-state: {@code true} when every requirement
 * is met, {@code false} when a known value fails one, and {@code null} when the
 * profile is missing the value needed to decide. Missing data must never look
 * like a rejection, so the gap list says what to add instead.
 *
 * <p>GPA is normalised to a 4.0 scale because profiles may use a different
 * grading scale. English scores are converted to an approximate IELTS band,
 * which is the scale stored on programmes; the conversion is intentionally
 * coarse and only used to compare against a minimum, never displayed as the
 * applicant's real score.
 */
final class EligibilityEvaluator {

    private static final BigDecimal FOUR = new BigDecimal("4.0");
    private static final BigDecimal MAX_IELTS = new BigDecimal("9.0");

    private EligibilityEvaluator() {
    }

    record Result(Boolean eligible, List<String> gaps) {
    }

    static Result evaluate(Program program, Optional<ApplicantProfile> profile) {
        if (program.getMinGpa() == null && program.getMinLanguageScore() == null) {
            return new Result(true, List.of());
        }
        if (profile.isEmpty()) {
            return new Result(null,
                    List.of("Add your profile, GPA and English score to check eligibility."));
        }

        ApplicantProfile applicant = profile.get();
        BigDecimal gpa = bestGpa(applicant);
        BigDecimal english = bestEnglishBand(applicant);

        boolean decided = true;
        boolean met = true;
        List<String> gaps = new ArrayList<>();

        if (program.getMinGpa() != null) {
            if (gpa == null) {
                decided = false;
                gaps.add("Add your GPA to check the " + plain(program.getMinGpa())
                        + " minimum.");
            } else if (gpa.compareTo(program.getMinGpa()) < 0) {
                met = false;
                gaps.add("GPA is below the " + plain(program.getMinGpa())
                        + " minimum (yours is " + plain(gpa) + " / 4.0).");
            }
        }

        if (program.getMinLanguageScore() != null) {
            if (english == null) {
                decided = false;
                gaps.add("Add an English test score to check the "
                        + plain(program.getMinLanguageScore()) + " minimum.");
            } else if (english.compareTo(program.getMinLanguageScore()) < 0) {
                met = false;
                gaps.add("English score is below IELTS " + plain(program.getMinLanguageScore())
                        + " (yours is equivalent to " + plain(english) + ").");
            }
        }

        Boolean eligible = !met ? Boolean.FALSE : decided ? Boolean.TRUE : null;
        return new Result(eligible, gaps);
    }

    /** Best education GPA on a 4.0 scale; missing GPAs are skipped. */
    static BigDecimal bestGpa(ApplicantProfile profile) {
        return profile.getEducations().stream()
                .map(EligibilityEvaluator::normalisedGpa)
                .filter(Objects::nonNull)
                .max(BigDecimal::compareTo)
                .orElse(null);
    }

    /**
     * Best non-expired test converted to an approximate IELTS band. Tests of
     * type {@code OTHER} cannot be converted and are ignored.
     */
    static BigDecimal bestEnglishBand(ApplicantProfile profile) {
        LocalDate today = LocalDate.now();
        return profile.getLanguageTests().stream()
                .filter(test -> test.getExpiryDate() == null
                        || !test.getExpiryDate().isBefore(today))
                .map(EligibilityEvaluator::ieltsEquivalent)
                .filter(Objects::nonNull)
                .max(BigDecimal::compareTo)
                .orElse(null);
    }

    private static BigDecimal normalisedGpa(Education education) {
        if (education.getGpa() == null) {
            return null;
        }
        BigDecimal scale = education.getGradingScale();
        if (scale == null || scale.signum() <= 0) {
            scale = FOUR;
        }
        BigDecimal onFour = education.getGpa()
                .multiply(FOUR)
                .divide(scale, 2, RoundingMode.HALF_UP);
        return onFour.max(BigDecimal.ZERO).min(FOUR);
    }

    private static BigDecimal ieltsEquivalent(LanguageTest test) {
        if (test.getOverallScore() == null) {
            return null;
        }
        BigDecimal score = test.getOverallScore();
        LanguageTestType type = test.getTestType();
        if (type == LanguageTestType.IELTS) {
            return score.min(MAX_IELTS);
        }
        if (type == LanguageTestType.TOEFL) {
            return band(score, new String[]{ "46", "60", "79", "94", "102", "110", "115", "118" },
                    new String[]{ "5.5", "6.0", "6.5", "7.0", "7.5", "8.0", "8.5", "9.0" });
        }
        if (type == LanguageTestType.PTE) {
            return band(score, new String[]{ "42", "50", "58", "65", "73", "79", "86" },
                    new String[]{ "5.5", "6.0", "6.5", "7.0", "7.5", "8.0", "8.5" });
        }
        if (type == LanguageTestType.DUOLINGO) {
            return band(score, new String[]{ "85", "95", "105", "115", "125" },
                    new String[]{ "5.5", "6.0", "6.5", "7.0", "7.5" });
        }
        return null; // OTHER cannot be compared to an IELTS minimum.
    }

    private static BigDecimal band(BigDecimal score, String[] minimums, String[] bands) {
        BigDecimal result = new BigDecimal("5.0");
        for (int index = 0; index < minimums.length; index++) {
            if (score.compareTo(new BigDecimal(minimums[index])) >= 0) {
                result = new BigDecimal(bands[index]);
            }
        }
        return result;
    }

    private static String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}
