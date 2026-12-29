package com.ems.education.data

import com.ems.education.model.AcademicLevels
import com.ems.education.model.StudentEntity

object DemoDataSeeder {
    const val DEMO_ID_PREFIX = "demo_stu_"

    private data class SeedSpec(
        val name: String,
        val rollNo: String,
        val system: String,
        val classLevel: String,
        val groupName: String,
        val monthlyFee: Long,
        val guardianName: String,
        val guardianPhone: String,
        val address: String
    )

    private val SPECS = listOf(
        // KG / Prep (2)
        SeedSpec("Hamza Bilal", "KG-01", "PACTA", "KG / Prep", "General", 2500, "Bilal Mahmood", "0300-4110201", "Model Town, Lahore"),
        SeedSpec("Zainab Fatima", "KG-02", "PACTA", "KG / Prep", "General", 2500, "Tariq Javed", "0321-4110202", "Johar Town, Lahore"),
        // 1st (2)
        SeedSpec("Ayan Qureshi", "1-01", "PACTA", "1st", "General", 2800, "Salman Qureshi", "0301-5120301", "Samanabad, Lahore"),
        SeedSpec("Hoorain Ali", "1-02", "PACTA", "1st", "General", 2800, "Asif Ali", "0333-5120302", "Gulberg III, Lahore"),
        // 2nd (2)
        SeedSpec("Rayyan Shah", "2-01", "PACTA", "2nd", "General", 3000, "Kamran Shah", "0302-6130401", "Iqbal Town, Lahore"),
        SeedSpec("Ayesha Siddiqui", "2-02", "PACTA", "2nd", "General", 3000, "Imran Siddiqui", "0345-6130402", "Wapda Town, Lahore"),
        // 3rd (2)
        SeedSpec("Umer Farooq", "3-01", "PACTA", "3rd", "General", 3200, "Farooq Ahmad", "0300-7140501", "Bahria Town, Rawalpindi"),
        SeedSpec("Maryam Nawaz", "3-02", "FEDERAL", "3rd", "General", 3200, "Nawaz Akram", "0322-7140502", "Chaklala Scheme III, Rwp"),
        // 4th (2)
        SeedSpec("Saadullah Khan", "4-01", "FEDERAL", "4th", "General", 3400, "Hidayat Khan", "0331-8150601", "Sector G-9, Islamabad"),
        SeedSpec("Eman Raza", "4-02", "PACTA", "4th", "General", 3400, "Raza Hussain", "0304-8150602", "Peoples Colony, Faisalabad"),
        // 5th (2)
        SeedSpec("Talha Zubair", "5-01", "PACTA", "5th", "General", 3600, "Zubair Hassan", "0300-9160701", "Cantt, Multan"),
        SeedSpec("Anumta Tariq", "5-02", "PACTA", "5th", "General", 3600, "Tariq Mehmood", "0321-9160702", "Satellite Town, Gujranwala"),
        // 6th (3)
        SeedSpec("Abdullah Nadeem", "6-01", "PACTA", "6th", "General", 4000, "Nadeem Akhtar", "0301-2170801", "Shadman, Lahore"),
        SeedSpec("Khadija Usman", "6-02", "PACTA", "6th", "General", 4000, "Usman Ghani", "0334-2170802", "DHA Phase 4, Lahore"),
        SeedSpec("Daniyal Arif", "6-03", "FEDERAL", "6th", "General", 4000, "Arif Rasheed", "0345-2170803", "Sector F-10, Islamabad"),
        // 7th (3)
        SeedSpec("Hassan Raza", "7-01", "PACTA", "7th", "General", 4200, "Mujahid Raza", "0300-3180901", "Garden Town, Lahore"),
        SeedSpec("Noor-ul-Ain", "7-02", "PACTA", "7th", "General", 4200, "Waqas Ahmad", "0323-3180902", "Faisal Town, Lahore"),
        SeedSpec("Shehryar Malik", "7-03", "FEDERAL", "7th", "General", 4200, "Sajid Malik", "0332-3180903", "Saddar, Rawalpindi"),
        // 8th (3)
        SeedSpec("Moiz Khalid", "8-01", "PACTA", "8th", "General", 4500, "Khalid Pervez", "0302-4191001", "Cavalry Ground, Lahore"),
        SeedSpec("Amna Iftikhar", "8-02", "PACTA", "8th", "General", 4500, "Iftikhar Alam", "0321-4191002", "Muslim Town, Lahore"),
        SeedSpec("Zohaib Aslam", "8-03", "FEDERAL", "8th", "General", 4500, "Aslam Javed", "0333-4191003", "Sector I-8, Islamabad"),
        // 9th (7)
        SeedSpec("Ahmed Ali Khan", "9-01", "PACTA", "9th", "Matric Science (Biology)", 5500, "Mansoor Ali Khan", "0300-4455101", "Johar Town, Lahore"),
        SeedSpec("Fatima Zahra", "9-02", "PACTA", "9th", "Matric Science (Biology)", 5500, "Shafiq-ur-Rehman", "0321-4455102", "Model Town, Lahore"),
        SeedSpec("Bilal Hussain", "9-03", "PACTA", "9th", "Matric Science (Computer)", 5500, "Altaf Hussain", "0301-4455103", "Samanabad, Lahore"),
        SeedSpec("Hira Iqbal", "9-04", "PACTA", "9th", "Matric Science (Computer)", 5500, "Javaid Iqbal", "0333-4455104", "Gulshan Ravi, Lahore"),
        SeedSpec("Usama Yousaf", "9-05", "FEDERAL", "9th", "Matric Science (Biology)", 5500, "Yousaf Saleem", "0345-4455105", "Sector G-11, Islamabad"),
        SeedSpec("Sanaullah Butt", "9-06", "FEDERAL", "9th", "Matric Science (Computer)", 5500, "Nasir Butt", "0332-4455106", "Satellite Town, Rawalpindi"),
        SeedSpec("Mahnoor Anwar", "9-07", "PACTA", "9th", "Matric Arts / Humanities", 4800, "Anwar-ul-Haq", "0304-4455107", "Ichhra, Lahore"),
        // 10th (6)
        SeedSpec("Usman Haider", "10-01", "PACTA", "10th", "Matric Science (Biology)", 6000, "Haider Abbas", "0300-5566201", "Township, Lahore"),
        SeedSpec("Areeba Tanveer", "10-02", "PACTA", "10th", "Matric Science (Biology)", 6000, "Tanveer Ahmed", "0322-5566202", "Wapda Town, Lahore"),
        SeedSpec("Fahad Mustafa", "10-03", "PACTA", "10th", "Matric Science (Computer)", 6000, "Mustafa Kamal", "0302-5566203", "Valancia Town, Lahore"),
        SeedSpec("Laiba Zafar", "10-04", "FEDERAL", "10th", "Matric Science (Computer)", 6000, "Zafarullah Khan", "0331-5566204", "Sector F-11, Islamabad"),
        SeedSpec("Taimoor Bajwa", "10-05", "FEDERAL", "10th", "Matric Science (Biology)", 6000, "Arshad Bajwa", "0345-5566205", "Bahria Phase 7, Rwp"),
        SeedSpec("Sadia Afzal", "10-06", "PACTA", "10th", "Matric Arts / Humanities", 5000, "Afzal Chishti", "0305-5566206", "Baghbanpura, Lahore"),
        // 11th (1st Year) (6)
        SeedSpec("Zain-ul-Abidin", "11-01", "PACTA", "11th (1st Year)", "FSc Pre-Medical", 7500, "Abid Hussain", "0300-6677301", "Gulberg II, Lahore"),
        SeedSpec("Nimra Sajjad", "11-02", "PACTA", "11th (1st Year)", "FSc Pre-Medical", 7500, "Sajjad Haider", "0321-6677302", "DHA Phase 3, Lahore"),
        SeedSpec("Hamid Raza", "11-03", "PACTA", "11th (1st Year)", "FSc Pre-Engineering", 7500, "Ghulam Rasool", "0301-6677303", "Madina Town, Faisalabad"),
        SeedSpec("Ahsan Javed", "11-04", "PACTA", "11th (1st Year)", "ICS (Physics)", 7000, "Javed Iqbal", "0333-6677304", "Iqbal Town, Lahore"),
        SeedSpec("Kiran Shahzadi", "11-05", "FEDERAL", "11th (1st Year)", "ICS (Statistics)", 7000, "Bashir Ahmad", "0345-6677305", "Sector G-10, Islamabad"),
        SeedSpec("Salman Sheikh", "11-06", "PACTA", "11th (1st Year)", "I.Com", 6500, "Nadeem Sheikh", "0324-6677306", "Bosan Road, Multan"),
        // 12th (2nd Year) (5)
        SeedSpec("Momina Waheed", "12-01", "PACTA", "12th (2nd Year)", "FSc Pre-Medical", 8000, "Abdul Waheed", "0300-7788401", "Model Town, Lahore"),
        SeedSpec("Haris Mahmood", "12-02", "PACTA", "12th (2nd Year)", "FSc Pre-Engineering", 8000, "Mahmood-ul-Hasan", "0321-7788402", "Cantt, Lahore"),
        SeedSpec("Huzaifa Tariq", "12-03", "FEDERAL", "12th (2nd Year)", "ICS (Physics)", 7500, "Tariq Aziz", "0332-7788403", "Sector E-11, Islamabad"),
        SeedSpec("Waleed Akram", "12-04", "PACTA", "12th (2nd Year)", "I.Com", 6800, "Muhammad Akram", "0303-7788404", "Jinnah Colony, Faisalabad"),
        SeedSpec("Zoya Shakeel", "12-05", "PACTA", "12th (2nd Year)", "FA (Arts)", 6200, "Shakeel Ahmed", "0334-7788405", "Sialkot Road, Gujranwala"),
        // Cambridge O / A-Level (5)
        SeedSpec("Rayan Mansoor", "OL1-01", "CAMBRIDGE", "O-Level Year 1", "Sciences (Bio/Chem/Phy)", 9500, "Mansoor Qureshi", "0300-8899501", "DHA Phase 5, Lahore"),
        SeedSpec("Alishba Rehman", "OL2-01", "CAMBRIDGE", "O-Level Year 2", "Computer Science", 10000, "Rehmanullah", "0321-8899502", "Clifton Block 5, Karachi"),
        SeedSpec("Danyal Faraz", "OL3-01", "CAMBRIDGE", "O-Level Year 3", "Commerce / Business", 10500, "Faraz Siddiqui", "0333-8899503", "Sector F-7, Islamabad"),
        SeedSpec("Inaya Sohail", "AS-01", "CAMBRIDGE", "AS-Level", "Sciences (Bio/Chem/Phy)", 12000, "Sohail Mirza", "0345-8899504", "Gulberg III, Lahore"),
        SeedSpec("Mikail Asad", "A2-01", "CAMBRIDGE", "A2-Level", "Computer Science", 12500, "Asad Raza", "0301-8899505", "DHA Phase 6, Karachi")
    )

    fun isDemoStudentId(id: String): Boolean = id.startsWith(DEMO_ID_PREFIX)

    fun buildDemoStudents(): List<StudentEntity> {
        val baseTime = System.currentTimeMillis() - 86_400_000L
        val today = AcademicLevels.todayIso()
        return SPECS.mapIndexed { idx, spec ->
            val num = (idx + 1).toString().padStart(2, '0')
            StudentEntity(
                id = "$DEMO_ID_PREFIX$num",
                name = spec.name,
                rollNo = spec.rollNo,
                system = spec.system,
                classLevel = spec.classLevel,
                groupName = spec.groupName,
                monthlyFee = spec.monthlyFee,
                address = spec.address,
                guardianName = spec.guardianName,
                guardianPhone = spec.guardianPhone,
                photoPath = "",
                admissionDate = today,
                createdAt = baseTime + idx * 1000L
            )
        }
    }
}
