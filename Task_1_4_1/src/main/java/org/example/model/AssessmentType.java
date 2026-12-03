package org.example.model;

/** Вид учебного контроля. */
public enum AssessmentType {
    ASSIGNMENT,
    TEST,
    COLLOQUIUM,
    EXAM,
    DIFFERENTIATED_CREDIT,
    CREDIT,
    PRACTICE_DEFENSE,
    THESIS_DEFENSE;

    /**
     * Определяет, учитывается ли этот вид контроля при расчёте среднего балла.
     *
     * @return {@code true}, если оценки за этот вид контроля входят в средний балл
     */
    public boolean contributesToAverage() {
        return switch (this) {
            case EXAM, DIFFERENTIATED_CREDIT, PRACTICE_DEFENSE, THESIS_DEFENSE -> true;
            default -> false;
        };
    }
}
