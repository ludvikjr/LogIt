package com.logit.app.block

import com.logit.app.core.network.ApiResult
import com.logit.app.testing.FakeBlockApi
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Library search and filter (FR-011 – FR-013, FR-011a; research R2). */
class ExerciseLibraryTest {
    private val sumo = Exercise("e6", "Sumo deadlift", ExerciseType.COMPOUND, "Barbell", "Glutes, adductors", listOf(MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS))
    private val all = listOf(squat, rdl, pullUp, deadBug, sumo)

    @Test
    fun searchIgnoresCaseAndDiacritics() {
        assertEquals(listOf(rdl, deadBug, sumo), ExerciseLibrary.search(all, "DEAD"))
        assertEquals(listOf(rdl), ExerciseLibrary.search(all, "románian"))
        assertEquals(all, ExerciseLibrary.search(all, "  "))
        assertEquals(emptyList(), ExerciseLibrary.search(all, "zercher"))
    }

    @Test
    fun filterMatchesAnySelectedTypeAndAnySelectedGroup() {
        assertEquals(listOf(squat, rdl, sumo), ExerciseLibrary.filter(all, setOf(ExerciseType.COMPOUND), emptySet()))
        assertEquals(listOf(squat, rdl, sumo), ExerciseLibrary.filter(all, setOf(ExerciseType.COMPOUND), setOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES)))
        assertEquals(listOf(rdl, sumo), ExerciseLibrary.filter(all, setOf(ExerciseType.COMPOUND), setOf(MuscleGroup.HAMSTRINGS)))
        assertEquals(listOf(pullUp, deadBug), ExerciseLibrary.filter(all, setOf(ExerciseType.CALISTHENICS), emptySet()))
        assertEquals(all, ExerciseLibrary.filter(all, emptySet(), emptySet()))
        assertEquals(mapOf(ExerciseType.COMPOUND to 3, ExerciseType.CALISTHENICS to 2), ExerciseLibrary.countByType(all))
    }

    @Test
    fun loadsOnceAndRetriesAfterAFailure() = runTest {
        val api = FakeBlockApi()
        api.exercisesResult = ApiResult.NetworkError
        val library = ExerciseLibrary(api)
        assertNull(library.load())
        api.exercisesResult = ApiResult.Success(all)
        assertEquals(all.sortedBy { it.name.lowercase() }, library.load())
        library.load()
        assertEquals(listOf("exercises", "exercises"), api.calls)
    }
}
