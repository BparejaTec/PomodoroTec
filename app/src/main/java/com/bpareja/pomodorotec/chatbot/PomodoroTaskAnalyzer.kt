package com.bpareja.pomodorotec.chatbot

import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max

enum class TaskComplexity(
    val label: String,
    val emoji: String,
    val colorHex: Long
) {
    BAJA("Baja", "🟢", 0xFF2E7D32),
    MEDIA("Media", "🟡", 0xFFF57C00),
    ALTA("Alta", "🟠", 0xFFD84315),
    MUY_ALTA("Muy Alta", "🔴", 0xFFB71C1C)
}

data class SessionMilestone(
    val sessionRange: String,
    val description: String
)

data class TaskPomodoroAnalysis(
    val taskTitle: String,
    val categoryName: String,
    val categoryEmoji: String,
    val complexity: TaskComplexity,
    val estimatedSessions: Int,
    val focusMinutes: Int,
    val shortBreakCount: Int,
    val longBreakCount: Int,
    val breakMinutes: Int,
    val totalMinutes: Int,
    val milestones: List<SessionMilestone>,
    val tip: String,
    val reasoning: String
)

data class ChatMessage(
    val id: Long,
    val isFromUser: Boolean,
    val text: String,
    val timestamp: String,
    val analysis: TaskPomodoroAnalysis? = null,
    val notificationSent: Boolean = false
)

data class ActiveTaskPlan(
    val analysis: TaskPomodoroAnalysis,
    val completedSessions: Int = 0
) {
    val remainingSessions: Int
        get() = max(0, analysis.estimatedSessions - completedSessions)

    val isCompleted: Boolean
        get() = completedSessions >= analysis.estimatedSessions
}

object PomodoroTaskAnalyzer {

    const val FOCUS_MINUTES_PER_SESSION = 25
    const val SHORT_BREAK_MINUTES = 5
    const val LONG_BREAK_MINUTES = 15
    private const val MIN_SESSIONS = 1
    private const val MAX_SESSIONS = 12

    private data class CategorySpec(
        val name: String,
        val emoji: String,
        val baseSessions: Double,
        val keywords: List<String>,
        val tip: String
    )

    private val categories = listOf(
        CategorySpec(
            name = "Desarrollo y Programación",
            emoji = "💻",
            baseSessions = 3.0,
            keywords = listOf(
                "programar", "app", "android", "kotlin", "java", "python", "javascript",
                "web", "api", "backend", "frontend", "base de datos", "bd", "sql",
                "codigo", "bug", "error", "react", "flutter", "login", "crud",
                "algoritmo", "chatbot", "software", "sistema", "modulo", "pantalla",
                "proyecto", "servidor", "endpoint", "git", "widget", "compose"
            ),
            tip = "Divide el código en funcionalidades pequeñas y prueba al cierre de cada bloque de 25 min."
        ),
        CategorySpec(
            name = "Estudio y Exámenes",
            emoji = "📚",
            baseSessions = 2.5,
            keywords = listOf(
                "estudiar", "repasar", "examen", "parcial", "final", "quiz",
                "practica calificada", "apuntes", "teoria", "curso", "materia",
                "memorizar", "temario", "evaluacion", "prueba", "leccion"
            ),
            tip = "Usa los últimos 5 min de cada sesión para autoevaluarte sin mirar los apuntes (recuerdo activo)."
        ),
        CategorySpec(
            name = "Redacción e Informes",
            emoji = "📝",
            baseSessions = 2.5,
            keywords = listOf(
                "redactar", "escribir", "informe", "ensayo", "tesis", "monografia",
                "documento", "reporte", "documentacion", "laboratorio", "resumen",
                "articulo", "memoria", "carta", "propuesta", "trabajo escrito"
            ),
            tip = "Dedica el primer Pomodoro solo al esquema y borrador rápido; corrige estilo al final."
        ),
        CategorySpec(
            name = "Diseño y Presentaciones",
            emoji = "🎨",
            baseSessions = 2.0,
            keywords = listOf(
                "disenar", "diseno", "diapositiva", "diapositivas", "presentacion",
                "ppt", "powerpoint", "canva", "figma", "interfaz", "ui", "ux",
                "logo", "infografia", "poster", "mockup", "prototipo", "video", "editar"
            ),
            tip = "Define primero la estructura visual y paleta de colores antes de pulir detalles finos."
        ),
        CategorySpec(
            name = "Ejercicios y Práctica",
            emoji = "🧮",
            baseSessions = 2.5,
            keywords = listOf(
                "resolver", "ejercicio", "ejercicios", "problema", "problemas",
                "calculo", "matematica", "fisica", "quimica", "estadistica",
                "guia", "taller", "hoja", "practica", "ecuacion", "integral"
            ),
            tip = "Si te trabas más de 5 minutos en un ejercicio, anótalo, avanza y vuelve en la siguiente sesión."
        ),
        CategorySpec(
            name = "Lectura e Investigación",
            emoji = "🔎",
            baseSessions = 2.0,
            keywords = listOf(
                "leer", "lectura", "investigar", "investigacion", "buscar", "paper",
                "libro", "capitulo", "capitulos", "bibliografia", "analisis",
                "revision", "fuentes", "documentar"
            ),
            tip = "Subraya ideas clave y escribe 3 conclusiones breves al terminar cada sesión."
        ),
        CategorySpec(
            name = "Organización y Gestión",
            emoji = "🗂️",
            baseSessions = 1.5,
            keywords = listOf(
                "organizar", "planificar", "ordenar", "limpiar", "correo", "correos",
                "email", "agenda", "reunion", "lista", "tareas", "pendientes", "revisar"
            ),
            tip = "Agrupa micro-tareas similares en un mismo Pomodoro para evitar cambiar de contexto."
        )
    )

    private val highComplexityWords = mapOf(
        "tesis" to 3.5,
        "completo" to 1.5,
        "completa" to 1.5,
        "desde cero" to 2.0,
        "arquitectura" to 1.5,
        "integrar" to 1.0,
        "integracion" to 1.0,
        "avanzado" to 1.5,
        "avanzada" to 1.5,
        "dificil" to 1.5,
        "complejo" to 1.5,
        "compleja" to 1.5,
        "extenso" to 1.5,
        "extensa" to 1.5,
        "detallado" to 1.0,
        "detallada" to 1.0,
        "profesional" to 1.0,
        "final" to 1.0,
        "multiples" to 1.5,
        "varios" to 1.0,
        "varias" to 1.0,
        "todo" to 1.0,
        "toda" to 1.0,
        "pruebas" to 0.8,
        "testing" to 0.8,
        "notificaciones" to 0.8,
        "autenticacion" to 1.0,
        "login" to 0.8,
        "desplegar" to 0.8,
        "deploy" to 0.8,
        "base de datos" to 1.0,
        "bd" to 0.8
    )

    private val lowComplexityWords = mapOf(
        "rapido" to -1.0,
        "rapida" to -1.0,
        "breve" to -1.0,
        "corto" to -1.0,
        "corta" to -1.0,
        "pequeno" to -1.0,
        "pequena" to -1.0,
        "simple" to -0.8,
        "sencillo" to -0.8,
        "sencilla" to -0.8,
        "basico" to -0.6,
        "basica" to -0.6,
        "solo" to -0.5,
        "corregir" to -0.6,
        "ajustar" to -0.6,
        "pequenos" to -0.8
    )

    private val greetingKeywords = setOf(
        "hola", "holi", "buenas", "buenos dias", "buenas tardes", "buenas noches",
        "hey", "hi", "hello", "ayuda", "help", "que haces", "como funcionas", "menu"
    )

    fun currentTimeLabel(): String {
        val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
        return formatter.format(Date())
    }

    fun isGreetingOrHelp(rawInput: String): Boolean {
        val normalized = normalize(rawInput)
        if (normalized.isBlank()) return true
        if (normalized in greetingKeywords) return true
        val words = normalized.split(" ").filter { it.isNotBlank() }
        return words.size <= 3 && greetingKeywords.any { normalized == it || normalized.startsWith("$it ") && words.size <= 2 }
    }

    fun analyzeTask(
        rawInput: String,
        previousAnalysis: TaskPomodoroAnalysis? = null
    ): TaskPomodoroAnalysis {
        val cleanedTitle = rawInput.trim().replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
        }
        val normalized = normalize(rawInput)

        // Detectar ajustes conversacionales sobre la última tarea analizada
        if (previousAnalysis != null && isFollowUpAdjustment(normalized)) {
            val delta = detectAdjustmentDelta(normalized)
            val updatedSessions = (previousAnalysis.estimatedSessions + delta)
                .coerceIn(MIN_SESSIONS, MAX_SESSIONS)
            return buildAnalysis(
                taskTitle = previousAnalysis.taskTitle,
                categoryName = previousAnalysis.categoryName,
                categoryEmoji = previousAnalysis.categoryEmoji,
                sessions = updatedSessions,
                tip = previousAnalysis.tip,
                reasoning = if (delta < 0) {
                    "Plan ajustado a un ritmo más compacto (-${-delta} sesión/es) según tu indicación."
                } else {
                    "Plan ampliado (+$delta sesión/es) para cubrir mayor profundidad y revisión."
                },
                customSubtasks = emptyList()
            )
        }

        val matchedCategory = detectCategory(normalized)
        val reasons = mutableListOf<String>()

        // 1. Verificar si el usuario indicó tiempo explícito (ej: "2 horas", "90 minutos")
        val explicitMinutes = extractExplicitMinutes(normalized)

        // 2. Verificar cantidades explícitas (ej: "10 ejercicios", "4 capítulos", "12 diapositivas")
        val quantitySessions = extractQuantityBasedSessions(normalized)

        var estimatedScore: Double = when {
            explicitMinutes != null -> {
                val fromTime = ceil(explicitMinutes / FOCUS_MINUTES_PER_SESSION.toDouble())
                reasons.add("Tiempo indicado (~$explicitMinutes min)")
                fromTime
            }
            quantitySessions != null -> {
                reasons.add(quantitySessions.second)
                quantitySessions.first
            }
            else -> {
                reasons.add("Categoría detectada: ${matchedCategory.name}")
                matchedCategory.baseSessions
            }
        }

        // 3. Modificadores de complejidad semántica (solo si no hubo tiempo explícito exacto)
        var complexityDelta = 0.0
        if (explicitMinutes == null) {
            highComplexityWords.forEach { (word, weight) ->
                if (containsWholeTerm(normalized, word)) {
                    complexityDelta += weight
                }
            }
            lowComplexityWords.forEach { (word, weight) ->
                if (containsWholeTerm(normalized, word)) {
                    complexityDelta += weight
                }
            }
            estimatedScore += complexityDelta
            if (complexityDelta >= 1.0) {
                reasons.add("Alta exigencia por alcance técnico o detalle")
            } else if (complexityDelta <= -0.8) {
                reasons.add("Alcance acotado o tarea puntual")
            }
        }

        // 4. Detección de múltiples subtareas unidas por conectores ("y", ",", "además", "luego")
        val extractedSubtasks = extractSubtasks(cleanedTitle)
        if (explicitMinutes == null && extractedSubtasks.size >= 2) {
            val extraForSubtasks = (extractedSubtasks.size - 1) * 0.7
            estimatedScore += extraForSubtasks
            reasons.add("${extractedSubtasks.size} sub-componentes identificados")
        }

        // 5. Factor por longitud descriptiva (tareas muy detalladas suelen involucrar más pasos)
        val wordCount = normalized.split(" ").count { it.length >= 3 }
        if (explicitMinutes == null && wordCount >= 14) {
            estimatedScore += 0.8
        }

        val finalSessions = ceil(estimatedScore)
            .toInt()
            .coerceIn(MIN_SESSIONS, MAX_SESSIONS)

        return buildAnalysis(
            taskTitle = cleanedTitle,
            categoryName = matchedCategory.name,
            categoryEmoji = matchedCategory.emoji,
            sessions = finalSessions,
            tip = matchedCategory.tip,
            reasoning = reasons.joinToString(" • "),
            customSubtasks = extractedSubtasks
        )
    }

    private fun buildAnalysis(
        taskTitle: String,
        categoryName: String,
        categoryEmoji: String,
        sessions: Int,
        tip: String,
        reasoning: String,
        customSubtasks: List<String>
    ): TaskPomodoroAnalysis {
        val focusMinutes = sessions * FOCUS_MINUTES_PER_SESSION
        var shortBreaks = 0
        var longBreaks = 0

        if (sessions == 1) {
            shortBreaks = 1
        } else {
            // Descanso después de cada sesión completada excepto la última (o descanso largo cada 4)
            for (index in 1 until sessions) {
                if (index % 4 == 0) {
                    longBreaks++
                } else {
                    shortBreaks++
                }
            }
        }

        val breakMinutes = (shortBreaks * SHORT_BREAK_MINUTES) + (longBreaks * LONG_BREAK_MINUTES)
        val totalMinutes = focusMinutes + breakMinutes

        val complexity = when {
            sessions <= 1 -> TaskComplexity.BAJA
            sessions in 2..3 -> TaskComplexity.MEDIA
            sessions in 4..6 -> TaskComplexity.ALTA
            else -> TaskComplexity.MUY_ALTA
        }

        val milestones = generateMilestones(sessions, categoryName, customSubtasks)

        return TaskPomodoroAnalysis(
            taskTitle = taskTitle,
            categoryName = categoryName,
            categoryEmoji = categoryEmoji,
            complexity = complexity,
            estimatedSessions = sessions,
            focusMinutes = focusMinutes,
            shortBreakCount = shortBreaks,
            longBreakCount = longBreaks,
            breakMinutes = breakMinutes,
            totalMinutes = totalMinutes,
            milestones = milestones,
            tip = tip,
            reasoning = reasoning
        )
    }

    private fun generateMilestones(
        sessions: Int,
        categoryName: String,
        customSubtasks: List<String>
    ): List<SessionMilestone> {
        if (sessions == 1) {
            return listOf(
                SessionMilestone("Sesión 1", "Ejecución enfocada, verificación rápida y cierre de la tarea.")
            )
        }

        if (customSubtasks.size >= 2 && sessions >= customSubtasks.size) {
            val milestones = mutableListOf<SessionMilestone>()
            val basePerPart = sessions / customSubtasks.size
            var remainder = sessions % customSubtasks.size
            var currentSession = 1

            customSubtasks.forEachIndexed { idx, part ->
                val count = basePerPart + if (remainder > 0) {
                    remainder--
                    1
                } else 0
                val endSession = currentSession + count - 1
                val rangeLabel = if (currentSession == endSession) {
                    "Sesión $currentSession"
                } else {
                    "Sesiones $currentSession-$endSession"
                }
                val suffix = if (idx == customSubtasks.lastIndex) " y validación final" else ""
                milestones.add(SessionMilestone(rangeLabel, "${part.trim()}$suffix"))
                currentSession = endSession + 1
            }
            return milestones
        }

        return when {
            sessions == 2 -> listOf(
                SessionMilestone("Sesión 1", "Preparación, análisis inicial y avance principal."),
                SessionMilestone("Sesión 2", "Finalización, revisión de detalles y entrega.")
            )
            sessions == 3 -> listOf(
                SessionMilestone("Sesión 1", "Planificación, estructura base y arranque."),
                SessionMilestone("Sesión 2", "Desarrollo del núcleo principal ($categoryName)."),
                SessionMilestone("Sesión 3", "Pruebas, correcciones y pulido final.")
            )
            sessions in 4..6 -> {
                val coreEnd = sessions - 1
                listOf(
                    SessionMilestone("Sesión 1", "Diseño del plan, requisitos y estructura inicial."),
                    SessionMilestone("Sesiones 2-$coreEnd", "Ejecución intensiva por bloques con pausas Pomodoro."),
                    SessionMilestone("Sesión $sessions", "Verificación completa, pruebas y cierre final.")
                )
            }
            else -> {
                val midEnd = sessions / 2
                val secondEnd = sessions - 2
                listOf(
                    SessionMilestone("Sesiones 1-2", "Arquitectura, investigación y definición de entregables."),
                    SessionMilestone("Sesiones 3-$midEnd", "Construcción de la primera mitad del alcance."),
                    SessionMilestone("Sesiones ${midEnd + 1}-$secondEnd", "Desarrollo avanzado e integración (incluye pausa larga de 15 min)."),
                    SessionMilestone("Sesiones ${sessions - 1}-$sessions", "Pruebas exhaustivas, ajustes y cierre completo.")
                )
            }
        }
    }

    private fun detectCategory(normalized: String): CategorySpec {
        var bestCategory: CategorySpec? = null
        var bestScore = 0

        for (category in categories) {
            var score = 0
            for (keyword in category.keywords) {
                if (containsWholeTerm(normalized, keyword)) {
                    score += if (keyword.contains(" ")) 3 else 2
                }
            }
            if (score > bestScore) {
                bestScore = score
                bestCategory = category
            }
        }

        return bestCategory ?: CategorySpec(
            name = "Productividad General",
            emoji = "🎯",
            baseSessions = 2.0,
            keywords = emptyList(),
            tip = "Elimina notificaciones del celular durante los 25 min y aprovecha los 5 min de pausa para estirarte."
        )
    }

    private fun extractExplicitMinutes(normalized: String): Int? {
        val hoursRegex = Regex("""(\d+(?:[.,]\d+)?)\s*(horas|hora|hrs|hr|h)\b""")
        val minsRegex = Regex("""(\d+)\s*(minutos|minuto|mins|min)\b""")

        var total = 0.0
        var matched = false

        hoursRegex.find(normalized)?.let { match ->
            val h = match.groupValues[1].replace(",", ".").toDoubleOrNull()
            if (h != null && h > 0) {
                total += h * 60.0
                matched = true
            }
        }

        minsRegex.find(normalized)?.let { match ->
            val m = match.groupValues[1].toDoubleOrNull()
            if (m != null && m > 0) {
                total += m
                matched = true
            }
        }

        return if (matched && total > 0) total.toInt() else null
    }

    private fun extractQuantityBasedSessions(normalized: String): Pair<Double, String>? {
        val patterns = listOf(
            Triple(Regex("""(\d+)\s*(ejercicios|ejercicio|problemas|problema)\b"""), 0.35, "ejercicios/problemas"),
            Triple(Regex("""(\d+)\s*(capitulos|capitulo|temas|tema|unidades|unidad|modulos|modulo)\b"""), 1.0, "capítulos/temas"),
            Triple(Regex("""(\d+)\s*(paginas|pagina|hojas|hoja)\b"""), 0.45, "páginas"),
            Triple(Regex("""(\d+)\s*(diapositivas|diapositiva|slides|slide)\b"""), 0.25, "diapositivas"),
            Triple(Regex("""(\d+)\s*(pantallas|pantalla|vistas|vista|endpoints|endpoint)\b"""), 1.1, "pantallas/componentes"),
            Triple(Regex("""(\d+)\s*(preguntas|pregunta)\b"""), 0.2, "preguntas"),
            Triple(Regex("""(\d+)\s*(articulos|articulo|papers|paper|videos|video|clases|clase)\b"""), 0.85, "recursos")
        )

        for ((regex, weightPerUnit, label) in patterns) {
            val match = regex.find(normalized)
            if (match != null) {
                val count = match.groupValues[1].toIntOrNull()
                if (count != null && count > 0) {
                    val sessions = max(1.0, count * weightPerUnit)
                    return Pair(sessions, "Volumen estimado: $count $label")
                }
            }
        }
        return null
    }

    private fun extractSubtasks(rawTitle: String): List<String> {
        val parts = rawTitle
            .split(Regex("""\s*(?:,|;|\by\b|\bluego\b|\badem[aá]s\b|\btambi[eé]n\b)\s*""", RegexOption.IGNORE_CASE))
            .map { it.trim() }
            .filter { it.length >= 4 }
        return if (parts.size in 2..4) parts else emptyList()
    }

    private fun isFollowUpAdjustment(normalized: String): Boolean {
        val adjustmentTerms = listOf(
            "mas corto", "mas rapido", "menos sesiones", "menos tiempo", "reducir",
            "quitar", "restar", "simplificar", "mas largo", "mas tiempo", "mas sesiones",
            "agregar", "anadir", "sumar", "aumentar", "mas complejo", "mas dificil"
        )
        return adjustmentTerms.any { normalized.contains(it) } && normalized.split(" ").size <= 9
    }

    private fun detectAdjustmentDelta(normalized: String): Int {
        val decreaseTerms = listOf("menos", "corto", "rapido", "reducir", "quitar", "restar", "simplificar")
        val numberMatch = Regex("""\b(\d+)\b""").find(normalized)?.groupValues?.get(1)?.toIntOrNull() ?: 1
        val step = numberMatch.coerceIn(1, 4)
        return if (decreaseTerms.any { normalized.contains(it) }) -step else step
    }

    private fun containsWholeTerm(text: String, term: String): Boolean {
        val regex = Regex("""(?<!\w)${Regex.escape(term)}(?!\w)""")
        return regex.containsMatchIn(text)
    }

    private fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text.lowercase(Locale.getDefault()), Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("""\p{InCombiningDiacriticalMarks}+"""), "")
            .replace(Regex("""[^\w\s.,]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }
}
