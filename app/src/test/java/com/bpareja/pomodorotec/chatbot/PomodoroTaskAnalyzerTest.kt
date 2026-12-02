package com.bpareja.pomodorotec.chatbot

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PomodoroTaskAnalyzerTest {

    @Test
    fun simpleTask_estimatesLowSessionsAndCorrectBreaks() {
        val analysis = PomodoroTaskAnalyzer.analyzeTask("Revisar correos rápido")
        assertEquals(1, analysis.estimatedSessions)
        assertEquals(25, analysis.focusMinutes)
        assertEquals(TaskComplexity.BAJA, analysis.complexity)
        assertTrue(analysis.milestones.isNotEmpty())
    }

    @Test
    fun complexAndroidTask_estimatesHighSessionsAndSubtasks() {
        val analysis = PomodoroTaskAnalyzer.analyzeTask(
            "Desarrollar app Android completa con login, base de datos y pruebas"
        )
        assertTrue("Expected >= 4 sessions, got ${analysis.estimatedSessions}", analysis.estimatedSessions >= 4)
        assertEquals("Desarrollo y Programación", analysis.categoryName)
        assertTrue(analysis.complexity == TaskComplexity.ALTA || analysis.complexity == TaskComplexity.MUY_ALTA)
        assertTrue(analysis.milestones.size >= 2)
    }

    @Test
    fun explicitDuration_convertsHoursToExactPomodoros() {
        val analysis = PomodoroTaskAnalyzer.analyzeTask("Estudiar redes por 2 horas")
        // 120 min / 25 = 4.8 -> ceil = 5 sesiones
        assertEquals(5, analysis.estimatedSessions)
        assertEquals(125, analysis.focusMinutes)
        // Entre 5 sesiones: descansos después de 1,2,3 (5m c/u) y después de 4 (15m largo) = 30 min
        assertEquals(3, analysis.shortBreakCount)
        assertEquals(1, analysis.longBreakCount)
        assertEquals(30, analysis.breakMinutes)
        assertEquals(155, analysis.totalMinutes)
    }

    @Test
    fun quantityCue_scalesExercisesProperly() {
        val analysis = PomodoroTaskAnalyzer.analyzeTask("Resolver 10 ejercicios de cálculo")
        // 10 * 0.35 = 3.5 -> ceil = 4 sesiones
        assertEquals(4, analysis.estimatedSessions)
        assertEquals("Ejercicios y Práctica", analysis.categoryName)
    }

    @Test
    fun followUpAdjustment_reducesOrIncreasesSessions() {
        val initial = PomodoroTaskAnalyzer.analyzeTask("Estudiar 4 capítulos para examen")
        val reduced = PomodoroTaskAnalyzer.analyzeTask("Hazlo más corto", previousAnalysis = initial)
        assertEquals((initial.estimatedSessions - 1).coerceAtLeast(1), reduced.estimatedSessions)

        val increased = PomodoroTaskAnalyzer.analyzeTask("Agregar 2 sesiones más", previousAnalysis = initial)
        assertEquals((initial.estimatedSessions + 2).coerceAtMost(12), increased.estimatedSessions)
    }

    @Test
    fun greetingDetection_identifiesGreetingsWithoutAnalyzingAsTask() {
        assertTrue(PomodoroTaskAnalyzer.isGreetingOrHelp("Hola"))
        assertTrue(PomodoroTaskAnalyzer.isGreetingOrHelp("Ayuda"))
        assertFalse(PomodoroTaskAnalyzer.isGreetingOrHelp("Estudiar 3 temas de física"))
    }
}
