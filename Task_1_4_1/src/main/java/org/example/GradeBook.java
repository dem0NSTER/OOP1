package org.example;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.Getter;
import lombok.NonNull;
import lombok.Setter;
import org.example.model.AssessmentType;
import org.example.model.CurriculumEntry;
import org.example.model.EducationForm;
import org.example.model.Grade;
import org.example.model.GradeEntry;

/** Электронная зачётная книжка студента. */
public class GradeBook {

    @Getter
    @Setter
    @NonNull
    private EducationForm educationForm;

    @Getter
    private int currentSemester;

    private final Map<CurriculumEntry, List<Grade>> grades = new HashMap<>();
    private final Set<CurriculumEntry> curriculum;

    /**
     * Создаёт зачётную книжку для указанной формы обучения, семестра и учебного плана.
     *
     * @param educationForm форма обучения
     * @param currentSemester текущий семестр от 1 до 8 включительно
     * @param curriculum записи учебного плана
     */
    public GradeBook(
            @NonNull EducationForm educationForm,
            int currentSemester,
            @NonNull List<CurriculumEntry> curriculum
    ) {
        validateSemester(currentSemester);
        this.educationForm = educationForm;
        this.currentSemester = currentSemester;
        Set<CurriculumEntry> orderedCurriculum = new LinkedHashSet<>();

        for (CurriculumEntry assessment : curriculum) {
            Objects.requireNonNull(assessment, "Запись учебного плана не может быть null.");

            orderedCurriculum.remove(assessment);
            orderedCurriculum.add(assessment);
        }

        this.curriculum = Collections.unmodifiableSet(orderedCurriculum);
    }

    /**
     * Возвращает неизменяемый список аттестаций в порядке учебного плана.
     *
     * @return записи плана с сохранением последней позиции каждой повторяющейся записи
     */
    public List<CurriculumEntry> getCurriculum() {
        return List.copyOf(curriculum);
    }

    /**
     * Добавляет предусмотренную учебным планом оценку за текущий или предыдущий семестр.
     * Каждая повторная оценка добавляется в историю попыток и становится актуальной.
     *
     * @param entry запись об оценке
     * @throws IllegalArgumentException если семестр ещё не наступил
     *         или аттестация отсутствует в учебном плане
     */
    public void addGrade(@NonNull GradeEntry entry) {
        if (entry.semester() > currentSemester) {
            throw new IllegalArgumentException("Нельзя добавить оценку за будущий семестр.");
        }

        CurriculumEntry assessment = new CurriculumEntry(
                entry.subject(),
                entry.semester(),
                entry.assessmentType()
        );

        if (!curriculum.contains(assessment)) {
            throw new IllegalArgumentException("Аттестация отсутствует в учебном плане.");
        }

        grades.computeIfAbsent(assessment, key -> new ArrayList<>()).add(entry.grade());
    }

    /**
     * Возвращает неизменяемый снимок истории оценок за аттестацию.
     *
     * @param assessment аттестация, для которой запрашивается история
     * @return оценки в порядке добавления или пустой список при отсутствии оценок
     */
    public List<Grade> getGradeHistory(@NonNull CurriculumEntry assessment) {
        List<Grade> history = grades.get(assessment);
        return history == null ? List.of() : List.copyOf(history);
    }

    /**
     * Возвращает неизменяемый снимок актуальных оценок.
     *
     * @return одна запись на аттестацию, порядок записей не гарантируется
     */
    public List<GradeEntry> getEntries() {
        List<GradeEntry> entries = new ArrayList<>(grades.size());

        for (CurriculumEntry assessment : grades.keySet()) {
            entries.add(new GradeEntry(
                    assessment.subject(), assessment.semester(), assessment.assessmentType(),
                    getActualGrade(assessment)));
        }

        return List.copyOf(entries);
    }

    /**
     * Вычисляет средний балл по актуальным числовым оценкам за все семестры.
     *
     * @return средний балл без округления или {@code 0.0}, если подходящих оценок нет
     */
    public double getAverageGrade() {
        int sum = 0;
        int count = 0;

        for (CurriculumEntry assessment : grades.keySet()) {
            Grade grade = getActualGrade(assessment);

            if (assessment.assessmentType().contributesToAverage() && grade.isNumeric()) {
                sum += grade.getValue();
                count++;
            }

        }

        return count == 0 ? 0.0 : (double) sum / count;
    }

    /**
     * Проверяет право на перевод с платного обучения на бюджет начиная с третьего семестра.
     * Текущий семестр считается незавершённым, поэтому проверяются две предыдущие сессии.
     * Каждый экзамен из учебного плана должен быть сдан с первой попытки.
     *
     * @return {@code true}, если в каждой сессии есть хотя бы один экзамен и все экзамены
     *         сданы на {@link Grade#GOOD} или {@link Grade#EXCELLENT}
     */
    public boolean canTransferToBudget() {
        if (educationForm != EducationForm.PAID || currentSemester < 3) {
            return false;
        }

        int earlierSemester = currentSemester - 2;
        int laterSemester = currentSemester - 1;
        boolean hasExamInEarlierSemester = false;
        boolean hasExamInLaterSemester = false;

        for (CurriculumEntry assessment : curriculum) {
            int semester = assessment.semester();

            if (assessment.assessmentType() != AssessmentType.EXAM
                    || semester < earlierSemester || semester > laterSemester) {
                continue;
            }

            Grade grade = getActualGrade(assessment);
            if (hasRetakes(assessment) || (grade != Grade.GOOD && grade != Grade.EXCELLENT)) {
                return false;
            }

            if (semester == earlierSemester) {
                hasExamInEarlierSemester = true;
            } else {
                hasExamInLaterSemester = true;
            }
        }

        return hasExamInEarlierSemester && hasExamInLaterSemester;
    }

    /**
     * Проверяет возможность получения диплома с отличием по последним итоговым аттестациям.
     * Для каждой аттестации учитывается оценка за последнюю попытку.
     * До получения оценки за ВКР отсутствующие оценки считаются отличными.
     * Оценка за ВКР проверяется отдельно от доли отличных оценок.
     *
     * @return {@code true}, если ВКР оценена на отлично, все итоговые оценки не ниже хорошо
     *         и не менее 75% из них отличные с учётом прогноза до защиты
     */
    public boolean canGetHonorsDiploma() {
        Map<String, CurriculumEntry> finalAssessments = new HashMap<>();
        CurriculumEntry thesisDefense = null;

        for (CurriculumEntry plannedEntry : curriculum) {
            if (plannedEntry.assessmentType() == AssessmentType.THESIS_DEFENSE) {
                thesisDefense = plannedEntry;

            } else if (plannedEntry.assessmentType().contributesToHonorsDiploma()) {
                CurriculumEntry previous = finalAssessments.get(plannedEntry.subject());

                if (previous == null || plannedEntry.semester() >= previous.semester()) {
                    finalAssessments.put(plannedEntry.subject(), plannedEntry);
                }
            }
        }

        int totalCount = finalAssessments.size();
        if (thesisDefense == null || totalCount == 0) {
            return false;
        }

        Grade thesisGrade = getActualGrade(thesisDefense);
        boolean forecasting = thesisGrade == null;

        if (!forecasting && thesisGrade != Grade.EXCELLENT) {
            return false;
        }

        int excellentCount = 0;
        for (CurriculumEntry assessment : finalAssessments.values()) {
            Grade grade = getActualGrade(assessment);
            if (grade == null && forecasting) {
                grade = Grade.EXCELLENT;
            }

            if (grade == Grade.EXCELLENT) {
                excellentCount++;
            } else if (grade != Grade.GOOD) {
                return false;
            }

        }
        return excellentCount * 4 >= totalCount * 3;
    }

    /**
     * Проверяет право на повышенную стипендию по последней завершённой сессии.
     * Экзамены, дифференцированные зачёты и защиты практики должны быть сданы на отлично.
     * Все обязательные аттестации должны быть сданы с первой попытки.
     *
     * @return {@code true}, если студент учится на бюджете, в предыдущем семестре есть итоговые
     *         аттестации и все они сданы на требуемую оценку
     */
    public boolean canGetIncreasedScholarship() {
        if (educationForm != EducationForm.BUDGET || currentSemester < 2) {
            return false;
        }

        int previousSemester = currentSemester - 1;
        boolean hasRequiredAssessment = false;

        for (CurriculumEntry assessment : curriculum) {
            if (assessment.semester() != previousSemester) {
                continue;
            }

            Grade requiredGrade = switch (assessment.assessmentType()) {
                case EXAM, DIFFERENTIATED_CREDIT, PRACTICE_DEFENSE -> Grade.EXCELLENT;
                case CREDIT -> Grade.PASSED;
                default -> null;
            };

            if (requiredGrade == null) {
                continue;
            }

            if (hasRetakes(assessment) || getActualGrade(assessment) != requiredGrade) {
                return false;
            }

            hasRequiredAssessment = true;
        }

        return hasRequiredAssessment;
    }

    /**
     * Устанавливает текущий семестр с учётом уже добавленных оценок.
     *
     * @param semester новый текущий семестр от 1 до 8 включительно
     */
    public void setCurrentSemester(int semester) {
        validateSemester(semester);
        for (CurriculumEntry assessment : grades.keySet()) {
            if (assessment.semester() > semester) {
                throw new IllegalArgumentException(
                        "Текущий семестр не может быть раньше семестра уже добавленной оценки.");
            }
        }
        currentSemester = semester;
    }

    private Grade getActualGrade(CurriculumEntry assessment) {
        List<Grade> history = grades.get(assessment);
        return history == null ? null : history.getLast();
    }

    private boolean hasRetakes(CurriculumEntry assessment) {
        List<Grade> history = grades.get(assessment);
        return history != null && history.size() > 1;
    }

    private static void validateSemester(int semester) {
        if (semester < 1 || semester > 8) {
            throw new IllegalArgumentException(
                    "Номер семестра должен быть от 1 до 8 включительно.");
        }
    }
}
