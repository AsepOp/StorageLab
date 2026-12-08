package com.example.storagelab

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface StudentDao {

    @Insert
    suspend fun insert(student: Student)

    @Update
    suspend fun update(student: Student)

    @Delete
    suspend fun delete(student: Student)

    @Query("SELECT * FROM students ORDER BY id")
    fun all(): Flow<List<Student>>

    @Query("""
        SELECT * FROM students
        WHERE name LIKE '%' || :term || '%'
        ORDER BY name
    """)
    fun search(term: String): Flow<List<Student>>

    @Query("SELECT COUNT(*) FROM students")
    suspend fun countNow(): Int

    @Query("SELECT * FROM students WHERE id = :id")
    suspend fun findById(id: Int): Student?
}