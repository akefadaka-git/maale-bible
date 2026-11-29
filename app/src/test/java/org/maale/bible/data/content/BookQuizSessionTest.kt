package org.maale.bible.data.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class BookQuizSessionTest {
    private fun question(id: String, correctOption: String) = BookQuizQuestion(
        id = id,
        type = "multiple_choice",
        difficulty = "easy",
        prompt = "Question $id",
        options = listOf("A", "B", "C"),
        correctOptionId = correctOption,
        correctAnswer = null,
        explanation = "Explanation",
        references = listOf("GEN 1:1")
    )

    @Test fun selectionCanChangeUntilSubmitted() {
        val state = BookQuizSessionState().select("q1", "A").select("q1", "B")
        assertEquals("B", state.selectedAnswers["q1"])
        val submitted = state.submit("q1")
        assertSame(submitted, submitted.select("q1", "A"))
    }

    @Test fun submissionRequiresAnAnswerAndLocksIt() {
        val empty = BookQuizSessionState()
        assertSame(empty, empty.submit("q1"))
        val submitted = empty.select("q1", "A").submit("q1")
        assertTrue(submitted.isSubmitted("q1"))
        assertSame(submitted, submitted.submit("q1"))
        assertSame(submitted, submitted.select("q1", "B"))
    }

    @Test fun advanceRequiresSubmissionAndCompletesAtQuestionCount() {
        val selected = BookQuizSessionState().select("q1", "A")
        assertEquals(0, selected.advance("q1", 1).currentIndex)
        val completed = selected.submit("q1").advance("q1", 1)
        assertTrue(completed.isComplete(1))
        assertEquals(1, completed.currentIndex)
    }

    @Test fun scoreCountsOnlySubmittedCorrectAnswers() {
        val questions = listOf(question("q1", "A"), question("q2", "C"))
        val state = BookQuizSessionState()
            .select("q1", "A").submit("q1")
            .select("q2", "B")
        assertEquals(1, state.answeredCount())
        assertEquals(1, state.correctCount(questions))
    }

    @Test fun restartClearsAnswersAndProgress() {
        val state = BookQuizSessionState().select("q1", "A").submit("q1").advance("q1", 2)
        val restarted = state.restart()
        assertEquals(0, restarted.currentIndex)
        assertTrue(restarted.selectedAnswers.isEmpty())
        assertTrue(restarted.submittedAnswers.isEmpty())
        assertFalse(restarted.isComplete(2))
    }

    @Test fun trueFalseAnswersAreComparedAsBooleans() {
        val question = BookQuizQuestion(
            id = "tf", type = "true_false", difficulty = "easy", prompt = "Statement",
            options = emptyList(), correctOptionId = null, correctAnswer = true,
            explanation = "Explanation", references = emptyList()
        )
        assertTrue(question.isCorrect("true"))
        assertFalse(question.isCorrect("false"))
    }
}
