package org.example.model;

/** Оценка или результат зачёта. */
public enum Grade {
    EXCELLENT(5),
    GOOD(4),
    SATISFACTORY(3),
    UNSATISFACTORY(2),
    PASSED(null),
    NOT_PASSED(null);

    private final Integer value;

    Grade(Integer value) {
        this.value = value;
    }

    /**
     * Возвращает числовое значение оценки.
     *
     * @return числовое значение или {@code null}, если оно отсутствует
     */
    public Integer getValue() {
        return value;
    }

    /**
     * Проверяет, есть ли у оценки числовое значение.
     *
     * @return {@code true}, если числовое значение есть
     */
    public boolean isNumeric() {
        return value != null;
    }
}
