package org.maale.bible.data.content

/**
 * In-memory state for a one-question-at-a-time book quiz.
 * Submitted answers are immutable until the learner restarts the attempt.
 */
internal data class BookQuizSessionState(
    val currentIndex: Int = 0,
    val selectedAnswers: Map<String, String> = emptyMap(),
    val submittedAnswers: Set<String> = emptySet()
) {
    fun select(questionId: String, answer: String): BookQuizSessionState {
        if (questionId in submittedAnswers) return this
        return if (answer.isBlank()) copy(selectedAnswers = selectedAnswers - questionId)
        else copy(selectedAnswers = selectedAnswers + (questionId to answer))
    }

    fun submit(questionId: String): BookQuizSessionState {
        if (questionId in submittedAnswers || selectedAnswers[questionId].isNullOrBlank()) return this
        return copy(submittedAnswers = submittedAnswers + questionId)
    }

    fun advance(questionId: String, questionCount: Int): BookQuizSessionState {
        if (questionId !in submittedAnswers || currentIndex >= questionCount) return this
        return copy(currentIndex = (currentIndex + 1).coerceAtMost(questionCount))
    }

    fun restart(): BookQuizSessionState = BookQuizSessionState()

    fun isSubmitted(questionId: String): Boolean = questionId in submittedAnswers

    fun answeredCount(): Int = submittedAnswers.size

    fun isComplete(questionCount: Int): Boolean = questionCount > 0 && currentIndex >= questionCount

    fun correctCount(questions: List<BookQuizQuestion>): Int = questions.count { question ->
        question.id in submittedAnswers && question.isCorrect(selectedAnswers[question.id])
    }
}

internal fun BookQuizQuestion.isCorrect(answer: String?): Boolean {
    if (answer == null) return false
    return if (type == "true_false") correctAnswer?.toString() == answer
    else correctOptionId == answer
}
