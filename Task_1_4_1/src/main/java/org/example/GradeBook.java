package org.example;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NonNull;
import lombok.Setter;
import org.example.model.EducationForm;
import org.example.model.Grade;
import org.example.model.GradeEntry;

/** Электронная зачётная книжка студента. */
public class GradeBook {
    /** Форма обучения студента. */
    @Getter
    @Setter
    @NonNull
    private EducationForm educationForm;

    /** Номер текущего семестра. */
    @Getter
    private int currentSemester;

    private final List<GradeEntry> entries = new ArrayList<>();

    /**
     * Создаёт зачётную книжку для указанной формы обучения и семестра.
     *
     * @param educationForm форма обучения
     * @param currentSemester текущий семестр от 1 до 8 включительно
     */
    public GradeBook(@NonNull EducationForm educationForm, int currentSemester) {
        validateSemester(currentSemester);
        this.educationForm = educationForm;
        this.currentSemester = currentSemester;
    }

    /**
     * Добавляет оценку за текущий или предыдущий семестр.
     *
     * @param entry запись об оценке
     */
    public void addGrade(@NonNull GradeEntry entry) {
        if (entry.semester() > currentSemester) {
            throw new IllegalArgumentException("Нельзя добавить оценку за семестр позже текущего.");
        }
        entries.add(entry);
    }

    /**
     * Возвращает неизменяемую копию списка оценок.
     *
     * @return записи об оценках в порядке добавления
     */
    public List<GradeEntry> getEntries() {
        return List.copyOf(entries);
    }

    /**
     * Вычисляет средний балл по учитываемым числовым оценкам за все семестры.
     *
     * @return средний балл без округления или {@code 0.0}, если подходящих оценок нет
     */
    public double getAverageGrade() {
        long sum = 0;
        int count = 0;
        for (GradeEntry entry : entries) {
            Grade grade = entry.grade();
            if (entry.assessmentType().contributesToAverage() && grade.isNumeric()) {
                sum += grade.getValue();
                count++;
            }
        }
        return count == 0 ? 0.0 : (double) sum / count;
    }

    /**
     * Устанавливает текущий семестр с учётом уже добавленных оценок.
     *
     * @param semester новый текущий семестр от 1 до 8 включительно
     */
    public void setCurrentSemester(int semester) {
        validateSemester(semester);
        for (GradeEntry entry : entries) {
            if (entry.semester() > semester) {
                throw new IllegalArgumentException(
                        "Текущий семестр не может быть раньше семестра уже добавленной оценки.");
            }
        }
        currentSemester = semester;
    }

    private static void validateSemester(int semester) {
        if (semester < 1 || semester > 8) {
            throw new IllegalArgumentException("Номер семестра должен быть от 1 до 8 включительно.");
        }
    }
}
