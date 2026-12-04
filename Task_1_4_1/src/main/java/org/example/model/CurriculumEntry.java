package org.example.model;

import lombok.NonNull;

/**
 * Запись учебного плана о виде контроля по дисциплине.
 *
 * @param subject название дисциплины
 * @param semester номер семестра
 * @param assessmentType вид контроля
 */
public record CurriculumEntry(
        @NonNull String subject,
        int semester,
        @NonNull AssessmentType assessmentType
) {
    /** Создаёт запись учебного плана с указанной дисциплиной и семестром. */
    public CurriculumEntry {
        if (subject.isBlank()) {
            throw new IllegalArgumentException(
                    "Название дисциплины не должно быть пустым"
                            + " или состоять только из пробельных символов.");
        }
        if (semester < 1 || semester > 8) {
            throw new IllegalArgumentException(
                    "Номер семестра должен быть от 1 до 8 включительно.");
        }
    }
}
