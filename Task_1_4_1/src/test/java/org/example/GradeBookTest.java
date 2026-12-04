package org.example;

import static org.example.model.AssessmentType.ASSIGNMENT;
import static org.example.model.AssessmentType.COLLOQUIUM;
import static org.example.model.AssessmentType.CREDIT;
import static org.example.model.AssessmentType.DIFFERENTIATED_CREDIT;
import static org.example.model.AssessmentType.EXAM;
import static org.example.model.AssessmentType.PRACTICE_DEFENSE;
import static org.example.model.AssessmentType.TEST;
import static org.example.model.AssessmentType.THESIS_DEFENSE;
import static org.example.model.EducationForm.BUDGET;
import static org.example.model.EducationForm.PAID;
import static org.example.model.Grade.EXCELLENT;
import static org.example.model.Grade.GOOD;
import static org.example.model.Grade.NOT_PASSED;
import static org.example.model.Grade.PASSED;
import static org.example.model.Grade.SATISFACTORY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.example.model.CurriculumEntry;
import org.example.model.EducationForm;
import org.example.model.Grade;
import org.example.model.GradeEntry;
import org.junit.jupiter.api.Test;

class GradeBookTest {
    @Test
    void validatesGradeAndCurriculumEntries() {
        for (int semester : new int[]{0, 9}) {
            assertThrows(IllegalArgumentException.class,
                    () -> new CurriculumEntry("Алгебра", semester, EXAM));
            assertThrows(IllegalArgumentException.class,
                    () -> new GradeEntry("Алгебра", semester, EXAM, GOOD));
        }
        for (String subject : List.of("", " \t\n")) {
            assertThrows(IllegalArgumentException.class,
                    () -> new CurriculumEntry(subject, 1, EXAM));
            assertThrows(IllegalArgumentException.class,
                    () -> new GradeEntry(subject, 1, EXAM, GOOD));
        }
        assertThrows(IllegalArgumentException.class,
                () -> new GradeEntry("Алгебра", 1, CREDIT, GOOD));
        assertThrows(IllegalArgumentException.class,
                () -> new GradeEntry("Алгебра", 1, EXAM, PASSED));
    }

    @Test
    void validatesGradeAdditionAndSemesterChanges() {
        CurriculumEntry currentExam = new CurriculumEntry("Алгебра", 2, EXAM);
        CurriculumEntry nextExam = new CurriculumEntry("Алгебра", 3, EXAM);
        GradeBook book = gradeBook(BUDGET, 2, currentExam, nextExam);

        assertThrows(IllegalArgumentException.class, () -> addGrade(book, nextExam, GOOD));
        for (GradeEntry unplannedEntry : List.of(
                new GradeEntry("Геометрия", 2, EXAM, GOOD),
                new GradeEntry("Алгебра", 1, EXAM, GOOD),
                new GradeEntry("Алгебра", 2, DIFFERENTIATED_CREDIT, GOOD))) {
            assertThrows(IllegalArgumentException.class, () -> book.addGrade(unplannedEntry),
                    unplannedEntry.toString());
        }
        assertTrue(book.getEntries().isEmpty());

        for (int semester : new int[]{0, 9}) {
            assertThrows(IllegalArgumentException.class,
                    () -> gradeBook(BUDGET, semester, currentExam));
            assertThrows(IllegalArgumentException.class, () -> book.setCurrentSemester(semester));
        }
        assertEquals(2, book.getCurrentSemester());

        book.setCurrentSemester(3);
        addGrade(book, nextExam, EXCELLENT);
        assertThrows(IllegalArgumentException.class, () -> book.setCurrentSemester(2));
        assertEquals(3, book.getCurrentSemester());
        book.setCurrentSemester(8);
        assertEquals(8, book.getCurrentSemester());
        book.setCurrentSemester(3);
        assertEquals(3, book.getCurrentSemester());
    }

    @Test
    void returnsImmutableCurriculumAndGradeSnapshots() {
        CurriculumEntry exam = new CurriculumEntry("Алгебра", 1, EXAM);
        CurriculumEntry credit = new CurriculumEntry("Практикум", 1, CREDIT);
        List<CurriculumEntry> plan = new ArrayList<>(List.of(exam, credit));
        final GradeBook book = new GradeBook(BUDGET, 1, plan);

        plan.clear();
        plan.add(null);
        assertThrows(NullPointerException.class, () -> new GradeBook(BUDGET, 1, plan));
        assertEquals(List.of(exam, credit), book.getCurriculum());
        assertThrows(UnsupportedOperationException.class, () -> book.getCurriculum().clear());
        assertEquals(List.of(), book.getGradeHistory(exam));
        assertThrows(NullPointerException.class, () -> book.getGradeHistory(null));

        GradeEntry examResult = new GradeEntry("Алгебра", 1, EXAM, GOOD);
        GradeEntry updatedExamResult = new GradeEntry("Алгебра", 1, EXAM, EXCELLENT);
        GradeEntry creditResult = new GradeEntry("Практикум", 1, CREDIT, PASSED);
        book.addGrade(examResult);
        List<GradeEntry> snapshot = book.getEntries();
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add(creditResult));
        book.addGrade(updatedExamResult);
        List<Grade> historySnapshot = book.getGradeHistory(exam);
        assertThrows(UnsupportedOperationException.class, () -> historySnapshot.add(GOOD));
        book.addGrade(updatedExamResult);
        assertEquals(List.of(GOOD, EXCELLENT), historySnapshot);
        assertEquals(List.of(GOOD, EXCELLENT, EXCELLENT), book.getGradeHistory(exam));
        assertEquals(List.of(updatedExamResult), book.getEntries());
        book.addGrade(creditResult);
        assertEquals(List.of(examResult), snapshot);
        List<GradeEntry> currentEntries = book.getEntries();
        assertEquals(2, currentEntries.size());
        assertTrue(currentEntries.containsAll(List.of(updatedExamResult, creditResult)));
    }

    @Test
    void averagesOnlyFinalNumericGradesAcrossSemesters() {
        CurriculumEntry credit = new CurriculumEntry("Физкультура", 1, CREDIT);
        CurriculumEntry assignment = new CurriculumEntry("Алгебра", 1, ASSIGNMENT);
        CurriculumEntry test = new CurriculumEntry("Физика", 2, TEST);
        CurriculumEntry colloquium = new CurriculumEntry("Логика", 2, COLLOQUIUM);
        CurriculumEntry firstExam = new CurriculumEntry("Алгебра", 1, EXAM);
        CurriculumEntry secondExam = new CurriculumEntry("Алгебра", 2, EXAM);
        CurriculumEntry differentiatedCredit =
                new CurriculumEntry("Физика", 2, DIFFERENTIATED_CREDIT);
        CurriculumEntry practice = new CurriculumEntry("Практика", 4, PRACTICE_DEFENSE);
        CurriculumEntry thesis = new CurriculumEntry("ВКР", 8, THESIS_DEFENSE);
        GradeBook book = gradeBook(BUDGET, 8, credit, assignment, test, colloquium,
                firstExam, secondExam, differentiatedCredit, practice, thesis);

        addGrade(book, credit, PASSED);
        addGrade(book, assignment, SATISFACTORY);
        addGrade(book, test, SATISFACTORY);
        addGrade(book, colloquium, SATISFACTORY);
        assertEquals(0.0, book.getAverageGrade());

        addGrade(book, firstExam, EXCELLENT);
        addGrade(book, secondExam, GOOD);
        addGrade(book, differentiatedCredit, GOOD);
        assertEquals(13 / 3.0, book.getAverageGrade());
        addGrade(book, practice, EXCELLENT);
        addGrade(book, thesis, GOOD);
        assertEquals(22 / 5.0, book.getAverageGrade());
        addGrade(book, firstExam, GOOD);
        assertEquals(21 / 5.0, book.getAverageGrade());
    }

    @Test
    void checksExamsFromBothCompletedSessionsForBudgetTransfer() {
        CurriculumEntry olderExam = new CurriculumEntry("Логика", 1, EXAM);
        CurriculumEntry earlierExam = new CurriculumEntry("Алгебра", 2, EXAM);
        CurriculumEntry laterExam = new CurriculumEntry("Физика", 3, EXAM);
        CurriculumEntry anotherExam = new CurriculumEntry("Геометрия", 3, EXAM);
        CurriculumEntry credit = new CurriculumEntry("Практикум", 3, DIFFERENTIATED_CREDIT);
        CurriculumEntry currentExam = new CurriculumEntry("Алгоритмы", 4, EXAM);
        GradeBook book = gradeBook(PAID, 2, olderExam, earlierExam, laterExam, anotherExam,
                credit, currentExam);

        addGrade(book, olderExam, SATISFACTORY);
        assertFalse(book.canTransferToBudget(), "До третьего семестра нет двух завершённых сессий");
        book.setCurrentSemester(4);
        addGrade(book, olderExam, GOOD);
        addGrade(book, laterExam, EXCELLENT);
        addGrade(book, credit, GOOD);
        addGrade(book, credit, SATISFACTORY);
        addGrade(book, currentExam, SATISFACTORY);
        addGrade(book, currentExam, EXCELLENT);
        assertFalse(book.canTransferToBudget(),
                "Во втором семестре пока нет экзаменационной оценки");

        addGrade(book, earlierExam, GOOD);
        assertFalse(book.canTransferToBudget(),
                "Один из обязательных экзаменов третьего семестра ещё не сдан");
        addGrade(book, anotherExam, GOOD);
        assertTrue(book.canTransferToBudget(),
                "Все экзамены второго и третьего семестров сданы на 4 или 5");
        book.setEducationForm(BUDGET);
        assertFalse(book.canTransferToBudget(), "Студент уже учится на бюджете");
        book.setEducationForm(PAID);
        addGrade(book, anotherExam, GOOD);
        assertFalse(book.canTransferToBudget(),
                "Повторно выставленная четвёрка считается пересдачей");

        GradeBook retakeBook = gradeBook(PAID, 4, earlierExam, laterExam);
        addGrade(retakeBook, earlierExam, GOOD);
        addGrade(retakeBook, laterExam, SATISFACTORY);
        assertFalse(retakeBook.canTransferToBudget(), "Тройка за экзамен с первой попытки");
        addGrade(retakeBook, laterExam, EXCELLENT);
        assertFalse(retakeBook.canTransferToBudget(),
                "Даже пятёрка после пересдачи не даёт права на перевод");

        GradeBook onlyEarlierSession = gradeBook(PAID, 4, earlierExam);
        addGrade(onlyEarlierSession, earlierExam, GOOD);
        assertFalse(onlyEarlierSession.canTransferToBudget(),
                "В последней завершённой сессии нет экзамена");
    }

    @Test
    void forecastsHonorsUsingLastPlannedAssessmentForEachSubject() {
        CurriculumEntry earlierExam = new CurriculumEntry("Алгебра", 1, EXAM);
        CurriculumEntry sameSemesterCredit =
                new CurriculumEntry("Алгебра", 3, DIFFERENTIATED_CREDIT);
        CurriculumEntry finalExam = new CurriculumEntry("Алгебра", 3, EXAM);
        CurriculumEntry regularCredit = new CurriculumEntry("Алгебра", 3, CREDIT);
        CurriculumEntry physics = new CurriculumEntry("Физика", 2, EXAM);
        CurriculumEntry practice = new CurriculumEntry("Практика", 3, PRACTICE_DEFENSE);
        CurriculumEntry algorithms = new CurriculumEntry("Алгоритмы", 4, EXAM);
        CurriculumEntry thesis = new CurriculumEntry("ВКР", 8, THESIS_DEFENSE);
        GradeBook book = gradeBook(BUDGET, 3, finalExam, sameSemesterCredit, earlierExam,
                finalExam, regularCredit, physics, practice, algorithms, thesis);

        assertEquals(List.of(sameSemesterCredit, earlierExam, finalExam, regularCredit,
                physics, practice, algorithms, thesis), book.getCurriculum());
        addGrade(book, earlierExam, SATISFACTORY);
        addGrade(book, sameSemesterCredit, SATISFACTORY);
        addGrade(book, regularCredit, PASSED);
        assertTrue(book.canGetHonorsDiploma(), "Тройки за неитоговые аттестации не учитываются");

        addGrade(book, physics, GOOD);
        assertTrue(book.canGetHonorsDiploma(),
                "Три прогнозируемые пятёрки из четырёх дают ровно 75%");
        addGrade(book, practice, GOOD);
        assertFalse(book.canGetHonorsDiploma(),
                "Две четвёрки снижают максимально возможную долю пятёрок до 50%");

        addGrade(book, physics, EXCELLENT);
        addGrade(book, practice, EXCELLENT);
        assertTrue(book.canGetHonorsDiploma(),
                "Прогноз учитывает улучшенные после пересдач оценки");
        addGrade(book, finalExam, SATISFACTORY);
        assertFalse(book.canGetHonorsDiploma(),
                "Итоговая тройка мешает получить диплом даже при 75% пятёрок");

        assertFalse(gradeBook(BUDGET, 1, earlierExam).canGetHonorsDiploma(),
                "В плане нет защиты ВКР");
        assertFalse(gradeBook(BUDGET, 1, thesis).canGetHonorsDiploma(),
                "В плане нет итоговых оценок помимо ВКР");
    }

    @Test
    void checksActualHonorsAfterThesisDefense() {
        CurriculumEntry exam = new CurriculumEntry("Алгебра", 1, EXAM);
        CurriculumEntry credit = new CurriculumEntry("Логика", 2, DIFFERENTIATED_CREDIT);
        CurriculumEntry practice = new CurriculumEntry("Практика", 4, PRACTICE_DEFENSE);
        CurriculumEntry thesis = new CurriculumEntry("ВКР", 8, THESIS_DEFENSE);
        GradeBook book = gradeBook(BUDGET, 8, exam, credit, practice, thesis);

        addGrade(book, exam, EXCELLENT);
        addGrade(book, credit, EXCELLENT);
        addGrade(book, thesis, EXCELLENT);
        assertFalse(book.canGetHonorsDiploma(),
                "После защиты учитываются только фактические оценки");

        addGrade(book, practice, EXCELLENT);
        assertTrue(book.canGetHonorsDiploma());
        addGrade(book, thesis, GOOD);
        assertFalse(book.canGetHonorsDiploma(), "Четвёрка за ВКР недопустима");

        addGrade(book, thesis, EXCELLENT);
        assertTrue(book.canGetHonorsDiploma(), "Учитывается последняя оценка за ВКР");
        addGrade(book, practice, GOOD);
        assertFalse(book.canGetHonorsDiploma(),
                "Двух пятёрок из трёх недостаточно, оценка за ВКР проверяется отдельно");
        addGrade(book, practice, EXCELLENT);
        assertTrue(book.canGetHonorsDiploma(),
                "Актуальные оценки после пересдач соответствуют требованиям");
    }

    @Test
    void checksAllRequiredResultsOfLastSessionForIncreasedScholarship() {
        CurriculumEntry olderExam = new CurriculumEntry("Алгебра", 1, EXAM);
        CurriculumEntry exam = new CurriculumEntry("Алгебра", 2, EXAM);
        CurriculumEntry differentiatedCredit =
                new CurriculumEntry("Физика", 2, DIFFERENTIATED_CREDIT);
        CurriculumEntry practice = new CurriculumEntry("Практика", 2, PRACTICE_DEFENSE);
        CurriculumEntry credit = new CurriculumEntry("Физкультура", 2, CREDIT);
        CurriculumEntry test = new CurriculumEntry("Алгебра", 2, TEST);
        CurriculumEntry currentExam = new CurriculumEntry("Алгебра", 3, EXAM);
        GradeBook book = gradeBook(BUDGET, 1, olderExam, exam, differentiatedCredit, practice,
                credit, test, currentExam);

        addGrade(book, olderExam, SATISFACTORY);
        assertFalse(book.canGetIncreasedScholarship(), "Первый семестр ещё не завершён");
        book.setCurrentSemester(3);
        addGrade(book, olderExam, EXCELLENT);
        addGrade(book, currentExam, SATISFACTORY);
        addGrade(book, currentExam, EXCELLENT);
        addGrade(book, test, SATISFACTORY);
        addGrade(book, test, GOOD);
        addGrade(book, exam, EXCELLENT);
        addGrade(book, differentiatedCredit, EXCELLENT);
        addGrade(book, credit, PASSED);
        assertFalse(book.canGetIncreasedScholarship(), "Нет результата защиты практики");

        addGrade(book, practice, EXCELLENT);
        assertTrue(book.canGetIncreasedScholarship(),
                "Все обязательные аттестации второго семестра закрыты");
        book.setEducationForm(PAID);
        assertFalse(book.canGetIncreasedScholarship(), "Студент учится на платной основе");

        GradeBook retakeBook = gradeBook(BUDGET, 3, exam);
        addGrade(retakeBook, exam, GOOD);
        assertFalse(retakeBook.canGetIncreasedScholarship(),
                "За экзамен с первой попытки получена четвёрка");
        addGrade(retakeBook, exam, EXCELLENT);
        assertFalse(retakeBook.canGetIncreasedScholarship(),
                "Пятёрка после пересдачи не даёт права на стипендию");

        GradeBook creditBook = gradeBook(BUDGET, 3, credit);
        addGrade(creditBook, credit, NOT_PASSED);
        assertFalse(creditBook.canGetIncreasedScholarship(), "Обычный зачёт не сдан");
        addGrade(creditBook, credit, PASSED);
        assertFalse(creditBook.canGetIncreasedScholarship(),
                "Обычный зачёт сдан со второй попытки");

        GradeBook withoutFinalAssessments = gradeBook(BUDGET, 3, test);
        addGrade(withoutFinalAssessments, test, EXCELLENT);
        assertFalse(withoutFinalAssessments.canGetIncreasedScholarship(),
                "В сессии нет итоговых аттестаций");
    }

    private static GradeBook gradeBook(
            EducationForm form, int semester, CurriculumEntry... curriculum) {
        return new GradeBook(form, semester, List.of(curriculum));
    }

    private static void addGrade(GradeBook book, CurriculumEntry assessment, Grade grade) {
        book.addGrade(new GradeEntry(
                assessment.subject(), assessment.semester(), assessment.assessmentType(), grade));
    }
}
