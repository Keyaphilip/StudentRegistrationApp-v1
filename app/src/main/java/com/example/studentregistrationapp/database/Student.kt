
package com.example.studentregistrationapp.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "students")
data class Student(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val name: String,
    val regNumber: String,
    val email: String,
    val gender: String,
    val programme: String,
    val specialization: String,
    val studyMode: String,
    val notificationsEnabled: Boolean
)
