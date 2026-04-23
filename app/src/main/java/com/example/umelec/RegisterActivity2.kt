package com.example.umelec

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.Timestamp

class RegisterActivity2 : AppCompatActivity() {

    companion object {
        const val MIN_NAME_LENGTH = 2
        const val MAX_NAME_LENGTH = 50
        val VALID_NAME_PATTERN = Regex("^[a-zA-Z\\s'-]+$")
        val VALID_ID_PATTERN = Regex("^[A-Z][0-9]{8}$")
    }

    private val COLOR_PRIMARY_BLUE = Color.parseColor("#00537A")
    private val COLOR_ERROR_RED = Color.parseColor("#D33131")
    private val COLOR_HINT_GRAY = Color.parseColor("#5C5C77")

    private val genderLevels = listOf("Female", "Male")
    private val yearLevels = listOf("1st Year", "2nd Year", "3rd Year", "4th Year")
    private val collegePrograms = linkedMapOf(
        "College of Continuing, Advanced and Professional Studies (CCAPS)" to listOf(
            "Undergraduate Programs",
            "Certificate Programs",
            "Diploma Program",
            "Master's Programs",
            "Doctorate Programs"
        ),
        "Institute of Arts and Design (IAD)" to listOf(
            "B Multimedia Arts",
            "AS Customer Service Communication"
        ),
        "College of Business and Financial Science (CBFS)" to listOf(
            "BSBA Building and Property Management",
            "BSBA Supply Management",
            "BS Entrepreneurial Management",
            "BSBA Marketing Management",
            "BS Office Administration",
            "BSBA Human Resource Management",
            "BS Financial Management",
            "AS Building and Property Management",
            "AS Supply Management",
            "AS Entrepreneurship",
            "AS Sales Management",
            "AS Office Management Technology"
        ),
        "Institute of Accountancy (IOA)" to listOf(
            "BS Accountancy (BSA)",
            "BS Management Accounting (BSMA)"
        ),
        "College of Computing and Information Science (CCIS)" to listOf(
            "Bachelor of Science in Computer Science (Application Development Elective Track)",
            "Bachelor of Science in Information Technology (Information and Network Security Elective Track)",
            "Diploma in Application Development",
            "Diploma in Computer Network Administration"
        ),
        "College of Construction Sciences and Engineering (CCSE)" to listOf(
            "BS Civil Engineering"
        ),
        "College of Human Kinetics (CHK)" to listOf(
            "BS Exercise and Sports Science major in Fitness and Sports Management"
        ),
        "College of Governance and Public Policy (CGPP)" to listOf(
            "BA Political Science major in Paralegal Studies",
            "BA Political Science major in Policy Management",
            "BA Political Science major in Local Government Administration"
        ),
        "Institute of Nursing (ION)" to listOf(
            "MA Nursing",
            "BS Nursing"
        ),
        "Institute of Pharmacy (IOP)" to listOf(
            "BS Pharmacy",
            "AS Applied Science in Pharmacy Technology"
        ),
        "Institute of Imaging Health Science (IIHS)" to listOf(
            "MS Radiologic Technology",
            "BS Radiologic Technology"
        ),
        "College of Innovative Teacher Education (CITE)" to listOf(
            "B Elementary Education",
            "B Secondary Education major in English",
            "B Secondary Education major in Mathematics",
            "B Secondary Education major in Social Studies"
        ),
        "Institute of Psychology (IOPsy)" to listOf(
            "BS Psychology"
        ),
        "College of Tourism and Hospitality Management (CTHM)" to listOf(
            "BS Hospitality Management",
            "BS Tourism Management",
            "AS Hospitality Management"
        ),
        "Institute for Disaster and Emergency Management (IDEM)" to listOf(
            "BS Disaster Risk Management"
        ),
        "Institute for Social Work (ISW)" to listOf(
            "BS Social Work"
        ),
        "College of Engineering Technology (CET)" to listOf(
            "B Engineering Technology major in Electrical Technology",
            "B Engineering Technology major in Electronics Technology",
            "B Automotive Technology",
            "Diploma in Electrical Technology",
            "Diploma in Industrial Facilities Technology",
            "Diploma in Industrial Facilities Technology major in Service Mechanics",
            "AS Electronics Technology"
        ),
        "School of Law (SOL)" to listOf(
            "Juris Doctor (JD) with Thesis"
        ),
        "College of Innovative Teacher Education – Higher School ng UMak (HSU)" to listOf(
            "TVL Track",
            "Arts and Design Track",
            "Sports Track"
        )
    )
    private val colleges = collegePrograms.keys.toList()

    private lateinit var layoutStudentID: TextInputLayout
    private lateinit var inputStudentID: TextInputEditText
    private lateinit var layoutFirstname: TextInputLayout
    private lateinit var inputFirstname: TextInputEditText
    private lateinit var layoutLastname: TextInputLayout
    private lateinit var inputLastname: TextInputEditText
    private lateinit var layoutGender: TextInputLayout
    private lateinit var inputGender: AutoCompleteTextView
    private lateinit var layoutYear: TextInputLayout
    private lateinit var inputYear: AutoCompleteTextView
    private lateinit var layoutCollege: TextInputLayout
    private lateinit var inputCollege: AutoCompleteTextView
    private lateinit var layoutProgram: TextInputLayout
    private lateinit var inputProgram: AutoCompleteTextView
    private lateinit var btnUploadCor: LinearLayout
    private lateinit var ivCorUpload: ImageView
    private lateinit var tvCorUploadText: TextView
    private lateinit var ivCorRemove: ImageView

    private var selectedCorUri: Uri? = null
    private var selectedCorFileName: String? = null
    private lateinit var currentProgramAdapter: ArrayAdapter<String>

    private val corPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) {
            updateConfirmButtonState()
            return@registerForActivityResult
        }

        try {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: SecurityException) {
        }

        selectedCorUri = uri
        selectedCorFileName = getFileNameFromUri(uri)
        ivCorUpload.setImageResource(R.drawable.ic_upload)
        tvCorUploadText.text = selectedCorFileName ?: "COR selected"
        ivCorRemove.visibility = View.VISIBLE
        updateCorRequirementState()
        updateConfirmButtonState()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register2)

        setupBackButton()
        initializeViews()
        setupDropdowns()
        setupValidationAndInteractions()
    }

    private fun setupBackButton() {
        val btnBack = findViewById<ImageButton>(R.id.btnBack)
        btnBack.setOnClickListener {
            val currentUser = FirebaseAuthHelper.getCurrentUser()
            if (currentUser != null) {
                FirebaseAuthHelper.isRegistrationComplete(
                    userId = currentUser.uid,
                    onComplete = { isComplete ->
                        if (!isComplete) {
                            FirebaseAuthHelper.deleteCurrentUser(
                                onSuccess = {
                                    FirebaseAuthHelper.clearTemporaryCredentials(this)
                                    finish()
                                    @Suppress("DEPRECATION")
                                    overridePendingTransition(0, 0)
                                },
                                onFailure = {
                                    FirebaseAuthHelper.clearTemporaryCredentials(this)
                                    finish()
                                    @Suppress("DEPRECATION")
                                    overridePendingTransition(0, 0)
                                }
                            )
                        } else {
                            finish()
                            @Suppress("DEPRECATION")
                            overridePendingTransition(0, 0)
                        }
                    },
                    onError = {
                        FirebaseAuthHelper.deleteCurrentUser(
                            onSuccess = {
                                FirebaseAuthHelper.clearTemporaryCredentials(this)
                                finish()
                                @Suppress("DEPRECATION")
                                overridePendingTransition(0, 0)
                            },
                            onFailure = {
                                FirebaseAuthHelper.clearTemporaryCredentials(this)
                                finish()
                                @Suppress("DEPRECATION")
                                overridePendingTransition(0, 0)
                            }
                        )
                    }
                )
            } else {
                finish()
                @Suppress("DEPRECATION")
                overridePendingTransition(0, 0)
            }
        }
    }

    private fun initializeViews() {
        layoutStudentID = findViewById(R.id.textInputLayoutStudentID)
        inputStudentID = findViewById(R.id.inputStudentID)
        layoutFirstname = findViewById(R.id.textInputLayoutFirstname)
        inputFirstname = findViewById(R.id.inputFirstname)
        layoutLastname = findViewById(R.id.textInputLayoutLastname)
        inputLastname = findViewById(R.id.inputLastname)
        layoutGender = findViewById(R.id.textInputLayoutGender)
        inputGender = findViewById(R.id.inputGender)
        layoutYear = findViewById(R.id.textInputLayoutYear)
        inputYear = findViewById(R.id.inputYear)
        layoutCollege = findViewById(R.id.textInputLayoutCollege)
        inputCollege = findViewById(R.id.inputCollege)
        layoutProgram = findViewById(R.id.textInputLayoutProgram)
        inputProgram = findViewById(R.id.inputProgram)
        btnUploadCor = findViewById(R.id.btnUploadCor)
        ivCorUpload = findViewById(R.id.ivCorUpload)
        tvCorUploadText = findViewById(R.id.tvCorUploadText)
        ivCorRemove = findViewById(R.id.ivCorRemove)
    }

    private fun setupDropdowns() {
        inputGender.setAdapter(ArrayAdapter(this, R.layout.dropdown_menu_item_custom, genderLevels))
        inputYear.setAdapter(ArrayAdapter(this, R.layout.dropdown_menu_item_custom, yearLevels))
        inputCollege.setAdapter(ArrayAdapter(this, R.layout.dropdown_menu_item_custom, colleges))

        currentProgramAdapter = ArrayAdapter(this, R.layout.dropdown_menu_item_custom, mutableListOf())
        inputProgram.setAdapter(currentProgramAdapter)
        setProgramEnabled(false)
    }

    private fun setupValidationAndInteractions() {
        val studentIDRequirementsContainer = findViewById<View>(R.id.StudentIDRequirements)
        val firstnameRequirementsContainer = findViewById<View>(R.id.FirstnameRequirements)
        val lastnameRequirementsContainer = findViewById<View>(R.id.LastnameRequirements)
        val genderRequirementsContainer = findViewById<View>(R.id.GenderRequirements)
        val yearRequirementsContainer = findViewById<View>(R.id.YearRequirements)
        val collegeRequirementsContainer = findViewById<View>(R.id.CollegeRequirements)
        val programRequirementsContainer = findViewById<View>(R.id.ProgramRequirements)
        val corRequirementsContainer = findViewById<View>(R.id.CorRequirements)

        val reqStudentID = findViewById<TextView>(R.id.reqStudentID)
        val reqFirstname = findViewById<TextView>(R.id.reqFirstname)
        val reqLastname = findViewById<TextView>(R.id.reqLastname)
        val reqGender = findViewById<TextView>(R.id.reqGender)
        val reqYear = findViewById<TextView>(R.id.reqYear)
        val reqCollege = findViewById<TextView>(R.id.reqCollege)
        val reqProgram = findViewById<TextView>(R.id.reqProgram)
        val reqCor = findViewById<TextView>(R.id.reqCor)
        val btnConfirm = findViewById<Button>(R.id.btnConfirm)

        studentIDRequirementsContainer.visibility = View.GONE
        firstnameRequirementsContainer.visibility = View.GONE
        lastnameRequirementsContainer.visibility = View.GONE
        genderRequirementsContainer.visibility = View.GONE
        yearRequirementsContainer.visibility = View.GONE
        collegeRequirementsContainer.visibility = View.GONE
        programRequirementsContainer.visibility = View.GONE
        corRequirementsContainer.visibility = View.GONE
        ivCorRemove.visibility = View.GONE
        btnConfirm.isEnabled = false

        inputStudentID.setOnFocusChangeListener { _, hasFocus ->
            val studentID = inputStudentID.text.toString().trim()
            clearValidationState(layoutStudentID)
            if (hasFocus) {
                studentIDRequirementsContainer.visibility = View.VISIBLE
                reqStudentID.setTextColor(COLOR_HINT_GRAY)
                reqStudentID.text = "• Use the format K12345678"
                layoutStudentID.boxStrokeColor = COLOR_PRIMARY_BLUE
            } else if (studentID.isEmpty()) {
                studentIDRequirementsContainer.visibility = View.VISIBLE
                reqStudentID.setTextColor(COLOR_ERROR_RED)
                reqStudentID.text = "• Field is required"
            } else if (VALID_ID_PATTERN.matches(studentID)) {
                studentIDRequirementsContainer.visibility = View.GONE
            } else {
                studentIDRequirementsContainer.visibility = View.VISIBLE
                reqStudentID.setTextColor(COLOR_ERROR_RED)
                reqStudentID.text = "• Invalid Student ID (Format: K12345678)"
            }
            updateConfirmButtonState()
        }

        inputStudentID.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                clearValidationState(layoutStudentID)
            }

            override fun afterTextChanged(s: Editable?) {
                val originalText = s?.toString().orEmpty()
                val upperText = originalText.uppercase()
                if (originalText != upperText) {
                    inputStudentID.removeTextChangedListener(this)
                    inputStudentID.setText(upperText)
                    inputStudentID.setSelection(inputStudentID.text?.length ?: 0)
                    inputStudentID.addTextChangedListener(this)
                    return
                }

                val text = upperText.trim()
                if (text.isEmpty()) {
                    reqStudentID.setTextColor(COLOR_HINT_GRAY)
                    reqStudentID.text = "• Use the format K12345678"
                    studentIDRequirementsContainer.visibility = View.VISIBLE
                } else if (VALID_ID_PATTERN.matches(text)) {
                    reqStudentID.setTextColor(COLOR_HINT_GRAY)
                    reqStudentID.text = "• Use the format K12345678"
                    studentIDRequirementsContainer.visibility = View.GONE
                } else {
                    reqStudentID.setTextColor(COLOR_ERROR_RED)
                    reqStudentID.text = "• Invalid Student ID (Format: K12345678)"
                    studentIDRequirementsContainer.visibility = View.VISIBLE
                }
                updateConfirmButtonState()
            }
        })

        setupNameField(
            layout = layoutFirstname,
            input = inputFirstname,
            requirementsContainer = firstnameRequirementsContainer,
            requirementText = reqFirstname,
            fieldName = "Firstname"
        )
        setupNameField(
            layout = layoutLastname,
            input = inputLastname,
            requirementsContainer = lastnameRequirementsContainer,
            requirementText = reqLastname,
            fieldName = "Lastname"
        )

        setupDropdownValidation(
            layout = layoutGender,
            input = inputGender,
            requirementsContainer = genderRequirementsContainer,
            requirementText = reqGender,
            emptyHint = "• Select your gender from the list",
            invalidHint = "• Invalid selection. Please choose from the options."
        ) { isGenderValid(it) }

        setupDropdownValidation(
            layout = layoutYear,
            input = inputYear,
            requirementsContainer = yearRequirementsContainer,
            requirementText = reqYear,
            emptyHint = "• Select a year level from the options",
            invalidHint = "• Invalid selection. Please choose from the options."
        ) { isYearValid(it) }

        setupDropdownValidation(
            layout = layoutCollege,
            input = inputCollege,
            requirementsContainer = collegeRequirementsContainer,
            requirementText = reqCollege,
            emptyHint = "• Select a college from the list",
            invalidHint = "• Invalid selection. Please choose from the options."
        ) { isCollegeValid(it) }

        inputCollege.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit

            override fun afterTextChanged(s: Editable?) {
                val selectedCollege = s.toString().trim()
                val programs = collegePrograms[selectedCollege].orEmpty()

                if (programs.isEmpty()) {
                    inputProgram.setText("", false)
                    currentProgramAdapter.clear()
                    currentProgramAdapter.notifyDataSetChanged()
                    setProgramEnabled(false)
                } else {
                    currentProgramAdapter.clear()
                    currentProgramAdapter.addAll(programs)
                    currentProgramAdapter.notifyDataSetChanged()
                    setProgramEnabled(true)

                    if (!programs.contains(inputProgram.text.toString().trim())) {
                        inputProgram.setText("", false)
                    }
                }

                updateProgramRequirementState()
                updateConfirmButtonState()
            }
        })

        setupDropdownValidation(
            layout = layoutProgram,
            input = inputProgram,
            requirementsContainer = programRequirementsContainer,
            requirementText = reqProgram,
            emptyHint = "• Select a program after choosing a college",
            invalidHint = "• Invalid program for the selected college."
        ) { isProgramValid(it) }

        inputProgram.setOnClickListener {
            if (!layoutProgram.isEnabled) {
                Toast.makeText(this, "Please choose a college first.", Toast.LENGTH_SHORT).show()
            }
        }

        inputProgram.setOnFocusChangeListener { _, hasFocus ->
            val selection = inputProgram.text.toString().trim()
            clearValidationState(layoutProgram)

            if (!layoutProgram.isEnabled) {
                programRequirementsContainer.visibility = View.VISIBLE
                reqProgram.setTextColor(COLOR_HINT_GRAY)
                reqProgram.text = "• Select a college first to see program choices"
                return@setOnFocusChangeListener
            }

            if (hasFocus) {
                programRequirementsContainer.visibility = View.VISIBLE
                reqProgram.setTextColor(COLOR_HINT_GRAY)
                reqProgram.text = "• Select a program after choosing a college"
                layoutProgram.boxStrokeColor = COLOR_PRIMARY_BLUE
            } else if (selection.isEmpty()) {
                programRequirementsContainer.visibility = View.VISIBLE
                reqProgram.setTextColor(COLOR_ERROR_RED)
                reqProgram.text = "• Field is required"
            } else if (isProgramValid(selection)) {
                programRequirementsContainer.visibility = View.GONE
            } else {
                programRequirementsContainer.visibility = View.VISIBLE
                reqProgram.setTextColor(COLOR_ERROR_RED)
                reqProgram.text = "• Invalid program for the selected college."
            }
            updateConfirmButtonState()
        }

        inputProgram.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                clearValidationState(layoutProgram)
            }

            override fun afterTextChanged(s: Editable?) {
                updateProgramRequirementState()
                updateConfirmButtonState()
            }
        })

        btnUploadCor.setOnClickListener {
            corPicker.launch(arrayOf("application/pdf", "image/*"))
        }

        ivCorRemove.setOnClickListener {
            selectedCorUri = null
            selectedCorFileName = null
            tvCorUploadText.text = "Upload"
            ivCorRemove.visibility = View.GONE
            updateCorRequirementState()
            updateConfirmButtonState()
        }

        btnConfirm.setOnClickListener {
            hideKeyboardAndClearFocus()

            val currentUser = FirebaseAuthHelper.getCurrentUser()
            if (currentUser == null) {
                val intent = Intent(this, Login::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
                @Suppress("DEPRECATION")
                overridePendingTransition(0, 0)
                return@setOnClickListener
            }

            val corUri = selectedCorUri
            val corFileName = selectedCorFileName ?: "cor_document"
            if (!areAllFieldsValid() || corUri == null) {
                updateConfirmButtonState()
                updateCorRequirementState()
                Toast.makeText(this, "Please complete all required fields.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnConfirm.isEnabled = false

            FirebaseStorageHelper.uploadVoterCor(
                corUri = corUri,
                userId = currentUser.uid,
                fileName = corFileName,
                mimeType = contentResolver.getType(corUri),
                onSuccess = { corDownloadUrl ->
                    val userData = hashMapOf<String, Any>(
                        "studentId" to inputStudentID.text.toString().trim(),
                        "firstname" to inputFirstname.text.toString().trim(),
                        "lastname" to inputLastname.text.toString().trim(),
                        "gender" to inputGender.text.toString().trim(),
                        "year" to inputYear.text.toString().trim(),
                        "college" to inputCollege.text.toString().trim(),
                        "program" to inputProgram.text.toString().trim(),
                        "corFileUrl" to corDownloadUrl,
                        "corFileName" to corFileName,
                        "email" to (currentUser.email ?: ""),
                        "role" to "VOTER",
                        "createdAt" to Timestamp.now()
                    )

                    FirebaseAuthHelper.saveUserDataToFirestore(
                        userId = currentUser.uid,
                        userData = userData,
                        onSuccess = {
                            val intent = Intent(this, RegisterActivity3::class.java)
                            startActivity(intent)
                        },
                        onFailure = { errorMessage ->
                            btnConfirm.isEnabled = true
                            val displayMessage = when {
                                errorMessage.contains("PERMISSION_DENIED", ignoreCase = true) ->
                                    "Permission denied. Please check your internet connection and try again."
                                errorMessage.contains("network", ignoreCase = true) ->
                                    "Network error. Please check your internet connection and try again."
                                errorMessage.contains("already exists", ignoreCase = true) ->
                                    "User data already exists. Please continue to the next step."
                                else ->
                                    "Failed to save user data: $errorMessage"
                            }
                            showRegistrationErrorDialog(displayMessage)
                        }
                    )
                },
                onFailure = { errorMessage ->
                    btnConfirm.isEnabled = true
                    showRegistrationErrorDialog("Failed to upload COR: $errorMessage")
                }
            )
        }
    }

    private fun setupNameField(
        layout: TextInputLayout,
        input: TextInputEditText,
        requirementsContainer: View,
        requirementText: TextView,
        fieldName: String
    ) {
        requirementsContainer.visibility = View.GONE

        input.setOnFocusChangeListener { _, hasFocus ->
            val value = input.text.toString().trim()
            clearValidationState(layout)

            if (hasFocus) {
                requirementsContainer.visibility = View.VISIBLE
                requirementText.setTextColor(COLOR_HINT_GRAY)
                requirementText.text = "• Field is required"
                layout.boxStrokeColor = COLOR_PRIMARY_BLUE
            } else if (value.isEmpty()) {
                requirementsContainer.visibility = View.VISIBLE
                requirementText.setTextColor(COLOR_ERROR_RED)
                requirementText.text = "• Field is required"
            } else if (isNameValid(value)) {
                requirementsContainer.visibility = View.GONE
            } else {
                requirementsContainer.visibility = View.VISIBLE
                requirementText.setTextColor(COLOR_ERROR_RED)
                requirementText.text = "• $fieldName can only contain letters, spaces, apostrophes, or hyphens."
            }
            updateConfirmButtonState()
        }

        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                clearValidationState(layout)
            }

            override fun afterTextChanged(s: Editable?) {
                val originalText = s?.toString().orEmpty()
                val capitalizedText = originalText.lowercase()
                    .split(' ')
                    .joinToString(" ") { word ->
                        word.replaceFirstChar { char ->
                            if (char.isLetter()) char.uppercase() else char.toString()
                        }
                    }

                if (originalText != capitalizedText) {
                    input.removeTextChangedListener(this)
                    input.setText(capitalizedText)
                    input.setSelection(input.text?.length ?: 0)
                    input.addTextChangedListener(this)
                    return
                }

                val text = capitalizedText.trim()
                if (text.isEmpty()) {
                    requirementText.setTextColor(COLOR_HINT_GRAY)
                    requirementText.text = "• Field is required"
                    requirementsContainer.visibility = View.VISIBLE
                } else if (isNameValid(text)) {
                    requirementText.setTextColor(COLOR_HINT_GRAY)
                    requirementText.text = "• Field is required"
                    requirementsContainer.visibility = View.GONE
                } else {
                    requirementText.setTextColor(COLOR_ERROR_RED)
                    requirementText.text = "• $fieldName can only contain letters, spaces, apostrophes, or hyphens."
                    requirementsContainer.visibility = View.VISIBLE
                }
                updateConfirmButtonState()
            }
        })
    }

    private fun setupDropdownValidation(
        layout: TextInputLayout,
        input: AutoCompleteTextView,
        requirementsContainer: View,
        requirementText: TextView,
        emptyHint: String,
        invalidHint: String,
        validator: (String) -> Boolean
    ) {
        requirementsContainer.visibility = View.GONE

        input.setOnFocusChangeListener { _, hasFocus ->
            val selection = input.text.toString().trim()
            clearValidationState(layout)

            if (hasFocus) {
                requirementsContainer.visibility = View.VISIBLE
                requirementText.setTextColor(COLOR_HINT_GRAY)
                requirementText.text = emptyHint
                layout.boxStrokeColor = COLOR_PRIMARY_BLUE
            } else if (selection.isEmpty()) {
                requirementsContainer.visibility = View.VISIBLE
                requirementText.setTextColor(COLOR_ERROR_RED)
                requirementText.text = "• Field is required"
            } else if (validator(selection)) {
                requirementsContainer.visibility = View.GONE
            } else {
                requirementsContainer.visibility = View.VISIBLE
                requirementText.setTextColor(COLOR_ERROR_RED)
                requirementText.text = invalidHint
            }
            updateConfirmButtonState()
        }

        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                clearValidationState(layout)
            }

            override fun afterTextChanged(s: Editable?) {
                val text = s.toString().trim()
                if (text.isEmpty()) {
                    requirementText.setTextColor(COLOR_HINT_GRAY)
                    requirementText.text = emptyHint
                    requirementsContainer.visibility = View.VISIBLE
                } else if (validator(text)) {
                    requirementText.setTextColor(COLOR_HINT_GRAY)
                    requirementText.text = emptyHint
                    requirementsContainer.visibility = View.GONE
                } else {
                    requirementText.setTextColor(COLOR_ERROR_RED)
                    requirementText.text = invalidHint
                    requirementsContainer.visibility = View.VISIBLE
                }
                updateConfirmButtonState()
            }
        })
    }

    private fun updateProgramRequirementState() {
        val requirementsContainer = findViewById<View>(R.id.ProgramRequirements)
        val requirementText = findViewById<TextView>(R.id.reqProgram)
        val selectedProgram = inputProgram.text.toString().trim()

        if (!layoutProgram.isEnabled) {
            requirementsContainer.visibility = View.VISIBLE
            requirementText.setTextColor(COLOR_HINT_GRAY)
            requirementText.text = "• Select a college first to see program choices"
            return
        }

        if (selectedProgram.isEmpty()) {
            requirementsContainer.visibility = View.VISIBLE
            requirementText.setTextColor(COLOR_HINT_GRAY)
            requirementText.text = "• Select a program after choosing a college"
        } else if (isProgramValid(selectedProgram)) {
            requirementsContainer.visibility = View.GONE
        } else {
            requirementsContainer.visibility = View.VISIBLE
            requirementText.setTextColor(COLOR_ERROR_RED)
            requirementText.text = "• Invalid program for the selected college."
        }
    }

    private fun updateCorRequirementState() {
        val requirementsContainer = findViewById<View>(R.id.CorRequirements)
        val requirementText = findViewById<TextView>(R.id.reqCor)

        if (selectedCorUri == null) {
            requirementsContainer.visibility = View.VISIBLE
            requirementText.setTextColor(COLOR_HINT_GRAY)
            requirementText.text = "• Upload your COR as a PDF or image"
        } else {
            requirementsContainer.visibility = View.GONE
        }
    }

    private fun updateConfirmButtonState() {
        val btnConfirm = findViewById<Button>(R.id.btnConfirm)
        btnConfirm.isEnabled = areAllFieldsValid()
    }

    private fun areAllFieldsValid(): Boolean {
        val studentID = inputStudentID.text.toString().trim()
        val firstname = inputFirstname.text.toString().trim()
        val lastname = inputLastname.text.toString().trim()
        val gender = inputGender.text.toString().trim()
        val year = inputYear.text.toString().trim()
        val college = inputCollege.text.toString().trim()
        val program = inputProgram.text.toString().trim()

        return VALID_ID_PATTERN.matches(studentID) &&
            isNameValid(firstname) &&
            isNameValid(lastname) &&
            isGenderValid(gender) &&
            isYearValid(year) &&
            isCollegeValid(college) &&
            isProgramValid(program) &&
            selectedCorUri != null
    }

    private fun isNameValid(name: String): Boolean {
        return name.isNotEmpty() &&
            name.length >= MIN_NAME_LENGTH &&
            name.length <= MAX_NAME_LENGTH &&
            VALID_NAME_PATTERN.matches(name)
    }

    private fun isGenderValid(selection: String): Boolean = genderLevels.contains(selection)

    private fun isYearValid(selection: String): Boolean = yearLevels.contains(selection)

    private fun isCollegeValid(selection: String): Boolean = colleges.contains(selection)

    private fun isProgramValid(selection: String): Boolean {
        val collegeSelection = inputCollege.text.toString().trim()
        return collegePrograms[collegeSelection]?.contains(selection) == true
    }

    private fun setProgramEnabled(enabled: Boolean) {
        layoutProgram.isEnabled = enabled
        inputProgram.isEnabled = enabled
        inputProgram.isClickable = enabled
        inputProgram.isFocusable = enabled
        inputProgram.isFocusableInTouchMode = enabled
        if (!enabled) {
            layoutProgram.boxStrokeColor = COLOR_HINT_GRAY
        } else {
            layoutProgram.boxStrokeColor = COLOR_PRIMARY_BLUE
        }
    }

    private fun getFileNameFromUri(uri: Uri): String {
        var name = "cor_document"
        val cursor: Cursor? = contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            val nameIndex = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (it.moveToFirst() && nameIndex >= 0) {
                name = it.getString(nameIndex)
            }
        }
        return name
    }

    private fun clearValidationState(layout: TextInputLayout) {
        layout.error = null
        layout.isActivated = false
    }

    private fun hideKeyboardAndClearFocus() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(currentFocus?.windowToken, 0)
        currentFocus?.clearFocus()
    }

    private fun showRegistrationErrorDialog(errorMessage: String) {
        val layoutInflater = LayoutInflater.from(this)
        val dialogView = layoutInflater.inflate(R.layout.custom_toast_error, null)

        val builder = AlertDialog.Builder(this)
        builder.setView(dialogView)
        val dialog = builder.create()

        hideKeyboardAndClearFocus()

        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.window?.setGravity(Gravity.CENTER)
        dialog.setCanceledOnTouchOutside(false)

        dialogView.findViewById<TextView>(R.id.toast_title).text = "Registration Error"
        dialogView.findViewById<TextView>(R.id.toast_value).text = errorMessage
        dialogView.findViewById<ImageButton>(R.id.btn_close).setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
        if (ev?.action == MotionEvent.ACTION_DOWN) {
            val v = currentFocus
            if (v is TextInputEditText || v is AutoCompleteTextView) {
                val outRect = Rect()
                v.getGlobalVisibleRect(outRect)

                if (!outRect.contains(ev.rawX.toInt(), ev.rawY.toInt())) {
                    hideKeyboardAndClearFocus()
                    clearValidationState(layoutStudentID)
                    clearValidationState(layoutFirstname)
                    clearValidationState(layoutLastname)
                    clearValidationState(layoutGender)
                    clearValidationState(layoutYear)
                    clearValidationState(layoutCollege)
                    clearValidationState(layoutProgram)
                }
            }
        }
        return super.dispatchTouchEvent(ev)
    }
}
