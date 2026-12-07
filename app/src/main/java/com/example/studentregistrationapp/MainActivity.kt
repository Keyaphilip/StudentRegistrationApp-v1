
package com.example.studentregistrationapp

import android.os.Bundle
import android.util.Patterns
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.studentregistrationapp.database.Student
import com.example.studentregistrationapp.database.StudentDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : AppCompatActivity() {

    private lateinit var studentDatabase: StudentDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Initialize Room database
        studentDatabase = StudentDatabase.getDatabase(this)

        // Connect XML views
        val etStudentName = findViewById<EditText>(R.id.etStudentName)
        val etRegNumber = findViewById<EditText>(R.id.etRegNumber)
        val etEmail = findViewById<EditText>(R.id.etEmail)

        val rgGender = findViewById<RadioGroup>(R.id.rgGender)

        val spinnerProgramme =
            findViewById<Spinner>(R.id.spinnerProgramme)

        val spinnerSpecialization =
            findViewById<Spinner>(R.id.spinnerSpecialization)

        val rgStudyMode = findViewById<RadioGroup>(R.id.rgStudyMode)

        val switchNotifications =
            findViewById<Switch>(R.id.switchNotifications)

        val btnSubmit = findViewById<Button>(R.id.btnSubmit)

        // Populate programme Spinner
        val programmes = arrayOf(
            "Select Programme",
            "Bachelor of Computer Science",
            "Bachelor of Information Technology",
            "Bachelor of Software Engineering",
            "Bachelor of Business Administration"
        )

        val adapter = ArrayAdapter(
            this,
            R.layout.spinner_item,
            programmes
        ).apply {
            setDropDownViewResource(R.layout.spinner_dropdown_item)
        }

        spinnerProgramme.adapter = adapter

        // Specializations associated with each programme
        val specializationMap = mapOf(
            "Bachelor of Computer Science" to arrayOf(
                "Software Engineering",
                "Artificial Intelligence",
                "Computer Networks"
            ),

            "Bachelor of Information Technology" to arrayOf(
                "IT Support",
                "Information Systems",
                "Networking"
            ),

            "Bachelor of Software Engineering" to arrayOf(
                "Web Development",
                "Mobile App Development",
                "Software Testing"
            ),

            "Bachelor of Business Administration" to arrayOf(
                "Marketing",
                "Finance",
                "Human Resource Management"
            )
        )

        // Initial specialization options
        spinnerSpecialization.adapter = ArrayAdapter(
            this,
            R.layout.spinner_item,
            arrayOf("Select Specialization")
        ).apply {
            setDropDownViewResource(R.layout.spinner_dropdown_item)
        }

        // Listen for programme selection
        spinnerProgramme.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: android.view.View?,
                    position: Int,
                    id: Long
                ) {
                    val selectedProgramme = programmes[position]

                    val specializations =
                        specializationMap[selectedProgramme]
                            ?: emptyArray()

                    val options =
                        arrayOf("Select Specialization") + specializations

                    val newAdapter = ArrayAdapter(
                        this@MainActivity,
                        R.layout.spinner_item,
                        options
                    ).apply {
                        setDropDownViewResource(R.layout.spinner_dropdown_item)
                    }

                    spinnerSpecialization.adapter = newAdapter
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {
                    // Nothing selected
                }
            }

        // Submit button
        btnSubmit.setOnClickListener {

            // Collect form values
            val name = etStudentName.text.toString().trim()
            val regNumber = etRegNumber.text.toString().trim()
            val email = etEmail.text.toString().trim()

            val selectedGenderId = rgGender.checkedRadioButtonId
            val selectedStudyModeId = rgStudyMode.checkedRadioButtonId

            // Validate student name
            if (name.isEmpty()) {
                etStudentName.error = "Student name is required"
                etStudentName.requestFocus()
                return@setOnClickListener
            }

            // Validate registration number
            if (regNumber.isEmpty()) {
                etRegNumber.error = "Registration number is required"
                etRegNumber.requestFocus()
                return@setOnClickListener
            }

            // Validate email
            if (email.isEmpty() ||
                !Patterns.EMAIL_ADDRESS.matcher(email).matches()
            ) {
                etEmail.error = "Enter a valid email address"
                etEmail.requestFocus()
                return@setOnClickListener
            }

            // Validate gender
            if (selectedGenderId == -1) {
                Toast.makeText(
                    this,
                    "Please select a gender",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            // Validate programme
            if (spinnerProgramme.selectedItemPosition == 0) {
                Toast.makeText(
                    this,
                    "Please select a study programme",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            // Validate specialization
            if (spinnerSpecialization.selectedItemPosition == 0) {
                Toast.makeText(
                    this,
                    "Please select a specialization",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            // Validate study mode
            if (selectedStudyModeId == -1) {
                Toast.makeText(
                    this,
                    "Please select a study mode",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            // Get selected values
            val genderRb =
                findViewById<RadioButton>(selectedGenderId)

            val gender = genderRb.text.toString()

            val selectedProgramme =
                spinnerProgramme.selectedItem.toString()

            val selectedSpecialization =
                spinnerSpecialization.selectedItem.toString()

            val studyModeRb =
                findViewById<RadioButton>(selectedStudyModeId)

            val studyMode = studyModeRb.text.toString()

            val notificationsEnabled =
                switchNotifications.isChecked

            // Create Student object
            val student = Student(
                name = name,
                regNumber = regNumber,
                email = email,
                gender = gender,
                programme = selectedProgramme,
                specialization = selectedSpecialization,
                studyMode = studyMode,
                notificationsEnabled = notificationsEnabled
            )

            // Save student using Room
            lifecycleScope.launch {

                btnSubmit.isEnabled = false

                try {
                    val serverSuccess = withContext(Dispatchers.IO) {
                        studentDatabase.studentDao()
                            .insertStudent(student)

                        sendStudentToServer(student)
                    }
                    val message = if (serverSuccess) {
                        "Registration saved locally and sent to server!"
                    } else {
                        "Saved locally, but server connection failed."
                    }

                    Toast.makeText(
                        this@MainActivity,
                        message,
                        Toast.LENGTH_LONG
                    ).show()

                    // Clear form after successful registration
                    etStudentName.text.clear()
                    etRegNumber.text.clear()
                    etEmail.text.clear()

                    rgGender.clearCheck()
                    rgStudyMode.clearCheck()

                    spinnerProgramme.setSelection(0)
                    switchNotifications.isChecked = false

                } catch (e: Exception) {

                    Toast.makeText(
                        this@MainActivity,
                        "Database error: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()

                } finally {
                    btnSubmit.isEnabled = true
                }
            }
        }
    }
    private fun sendStudentToServer(student: Student): Boolean {
        val url = URL("http://10.194.20.231:3000/api/students")
        val connection = url.openConnection() as HttpURLConnection

        return try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            connection.doOutput = true
            connection.setRequestProperty(
                "Content-Type",
                "application/json"
            )

            val json = JSONObject().apply {
                put("studentName", student.name)
                put("regNumber", student.regNumber)
                put("email", student.email)
                put("gender", student.gender)
                put("programme", student.programme)
                put("specialization", student.specialization)
                put("studyMode", student.studyMode)
            }

            connection.outputStream.use { output ->
                output.write(json.toString().toByteArray(Charsets.UTF_8))
            }

            connection.responseCode in 200..299

        } catch (e: Exception) {
            false
        } finally {
            connection.disconnect()
        }
    }
}
