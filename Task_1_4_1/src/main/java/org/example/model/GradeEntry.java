package org.example.model;

import lombok.NonNull;

/**
 * Запись об оценке по дисциплине.
 *
 * @param subject название дисциплины
 * @param semester номер семестра
 * @param assessmentType вид контроля
 * @param grade полученная оценка
 */
public record GradeEntry(
        @NonNull String subject,
        int semester,
        @NonNull AssessmentType assessmentType,
        @NonNull Grade grade
) {
    /** Создаёт запись об оценке и проверяет её соответствие виду контроля. */
    public GradeEntry {
        if (subject.isBlank()) {
            throw new IllegalArgumentException(
                    "Название дисциплины не должно быть пустым"
                            + " или состоять только из пробельных символов.");
        }
        if (semester < 1 || semester > 8) {
            throw new IllegalArgumentException(
                    "Номер семестра должен быть от 1 до 8 включительно.");
        }
        if (assessmentType == AssessmentType.CREDIT && grade.isNumeric()) {
            throw new IllegalArgumentException(
                    "Для зачёта допустимы только оценки PASSED и NOT_PASSED.");
        }
        if (assessmentType != AssessmentType.CREDIT && !grade.isNumeric()) {
            throw new IllegalArgumentException(
                    "Для вида контроля " + assessmentType + " требуется числовая оценка.");
        }
    }
}
