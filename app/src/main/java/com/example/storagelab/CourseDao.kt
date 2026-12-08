package com.example.storagelab

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CourseDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun add(course: Course)

    @Query("DELETE FROM courses WHERE code = :code")
    suspend fun delete(code: String)

    @Query("""
        SELECT * FROM courses
        WHERE :credit = 0 OR credit = :credit
        ORDER BY code
    """)
    fun filterByCredit(credit: Int): Flow<List<Course>>
}