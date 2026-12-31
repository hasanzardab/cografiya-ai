package az.cografiya.ai.data

import kotlinx.serialization.Serializable

/** Hesabla sinxronlaşan hissə (supabase/progress.sql). */
@Serializable
data class Progress(
    val results: List<TestResult> = emptyList(),
    val mistakes: List<MistakeEntry> = emptyList(),
    val activeDays: List<String> = emptyList(),
    val readProgress: Map<String, Float> = emptyMap(),
)

fun UserState.progress() = Progress(results, mistakes, activeDays, readProgress)

fun UserState.with(p: Progress) =
    copy(results = p.results, mistakes = p.mistakes, activeDays = p.activeDays, readProgress = p.readProgress)

/** İki cihazın məlumatını birləşdirir: heç biri o birini silmir. */
fun mergeProgress(a: Progress, b: Progress) = Progress(
    results = (a.results + b.results).distinctBy { it.id }.sortedByDescending { it.timestamp }.take(60),
    mistakes = (a.mistakes + b.mistakes).groupBy { it.questionId }.values.map { same ->
        // Ən son səhv edilən yazı üstündür; eyni səhvdirsə, «mənimsənilib» qeydi qalır.
        val latest = same.maxOf { it.lastWrong }
        val newest = same.filter { it.lastWrong == latest }
        newest.first().copy(count = newest.maxOf { it.count }, mastered = newest.any { it.mastered })
    },
    activeDays = (a.activeDays + b.activeDays).distinct().sorted(),
    readProgress = (a.readProgress.keys + b.readProgress.keys).associateWith {
        maxOf(a.readProgress[it] ?: 0f, b.readProgress[it] ?: 0f)
    },
)
