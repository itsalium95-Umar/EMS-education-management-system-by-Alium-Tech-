package com.ems.education

import com.ems.education.model.AcademicLevels
import com.ems.education.model.EducationSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AcademicLevelsTest {
    @Test
    fun pactaAndCambridgeClassesPresent() {
        val pacta = AcademicLevels.classesFor(EducationSystem.PACTA)
        val cambridge = AcademicLevels.classesFor(EducationSystem.CAMBRIDGE)
        assertTrue(pacta.contains("KG / Prep"))
        assertTrue(pacta.contains("12th (2nd Year)"))
        assertTrue(cambridge.contains("O-Level Year 1"))
        assertTrue(cambridge.contains("A2-Level"))
    }

    @Test
    fun gradeCalculationMatchesScale() {
        assertEquals("A+", AcademicLevels.calculateGrade(92.0).first)
        assertEquals("B", AcademicLevels.calculateGrade(74.0).first)
        assertEquals("F", AcademicLevels.calculateGrade(30.0).first)
    }
}
