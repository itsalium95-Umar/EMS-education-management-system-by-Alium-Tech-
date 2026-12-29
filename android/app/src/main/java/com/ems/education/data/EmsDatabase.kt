package com.ems.education.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ems.education.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface EmsDao {
    // Students
    @Query("SELECT * FROM students ORDER BY createdAt DESC")
    fun observeStudents(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students")
    suspend fun getAllStudents(): List<StudentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudent(student: StudentEntity)

    @Query("DELETE FROM students WHERE id = :id")
    suspend fun deleteStudentById(id: String)

    // Fees
    @Query("SELECT * FROM fee_payments ORDER BY createdAt DESC")
    fun observeFees(): Flow<List<FeePaymentEntity>>

    @Query("SELECT * FROM fee_payments")
    suspend fun getAllFees(): List<FeePaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFee(fee: FeePaymentEntity)

    @Query("DELETE FROM fee_payments WHERE id = :id")
    suspend fun deleteFeeById(id: String)

    @Query("DELETE FROM fee_payments WHERE studentId = :studentId")
    suspend fun deleteFeesForStudent(studentId: String)

    // Staff
    @Query("SELECT * FROM staff ORDER BY createdAt DESC")
    fun observeStaff(): Flow<List<StaffEntity>>

    @Query("SELECT * FROM staff")
    suspend fun getAllStaff(): List<StaffEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStaff(staff: StaffEntity)

    @Query("DELETE FROM staff WHERE id = :id")
    suspend fun deleteStaffById(id: String)

    // Payroll
    @Query("SELECT * FROM payroll")
    fun observePayroll(): Flow<List<PayrollEntity>>

    @Query("SELECT * FROM payroll")
    suspend fun getAllPayroll(): List<PayrollEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayroll(payroll: PayrollEntity)

    @Query("DELETE FROM payroll WHERE staffId = :staffId")
    suspend fun deletePayrollForStaff(staffId: String)

    // Subjects
    @Query("SELECT * FROM subjects ORDER BY name ASC")
    fun observeSubjects(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects")
    suspend fun getAllSubjects(): List<SubjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubject(subject: SubjectEntity)

    @Query("DELETE FROM subjects WHERE id = :id")
    suspend fun deleteSubjectById(id: String)

    // Exam Schedule
    @Query("SELECT * FROM exam_schedule ORDER BY date ASC")
    fun observeSchedule(): Flow<List<ExamScheduleEntity>>

    @Query("SELECT * FROM exam_schedule")
    suspend fun getAllSchedule(): List<ExamScheduleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchedule(item: ExamScheduleEntity)

    @Query("DELETE FROM exam_schedule WHERE id = :id")
    suspend fun deleteScheduleById(id: String)

    // Attendance
    @Query("SELECT * FROM attendance")
    fun observeAttendance(): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance")
    suspend fun getAllAttendance(): List<AttendanceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendance(record: AttendanceEntity)

    @Query("DELETE FROM attendance WHERE date = :date AND studentId IN (:studentIds)")
    suspend fun deleteAttendanceForDateAndStudents(date: String, studentIds: List<String>)

    @Query("DELETE FROM attendance WHERE studentId = :studentId")
    suspend fun deleteAttendanceForStudent(studentId: String)

    // Report Cards
    @Query("SELECT * FROM report_cards ORDER BY createdAt DESC")
    fun observeReportCards(): Flow<List<ReportCardEntity>>

    @Query("SELECT * FROM report_cards")
    suspend fun getAllReportCards(): List<ReportCardEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReportCard(card: ReportCardEntity)

    @Query("DELETE FROM report_cards WHERE id = :id")
    suspend fun deleteReportCardById(id: String)

    @Query("DELETE FROM report_cards WHERE studentId = :studentId")
    suspend fun deleteReportCardsForStudent(studentId: String)

    // Atomic Backup / Reset helpers
    @Query("DELETE FROM students") suspend fun clearStudents()
    @Query("DELETE FROM fee_payments") suspend fun clearFees()
    @Query("DELETE FROM staff") suspend fun clearStaff()
    @Query("DELETE FROM payroll") suspend fun clearPayroll()
    @Query("DELETE FROM subjects") suspend fun clearSubjects()
    @Query("DELETE FROM exam_schedule") suspend fun clearSchedule()
    @Query("DELETE FROM attendance") suspend fun clearAttendance()
    @Query("DELETE FROM report_cards") suspend fun clearReportCards()

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAllStudents(items: List<StudentEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAllFees(items: List<FeePaymentEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAllStaff(items: List<StaffEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAllPayroll(items: List<PayrollEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAllSubjects(items: List<SubjectEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAllSchedule(items: List<ExamScheduleEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAllAttendance(items: List<AttendanceEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAllReportCards(items: List<ReportCardEntity>)

    @Transaction
    suspend fun clearAllTablesData() {
        clearReportCards()
        clearAttendance()
        clearSchedule()
        clearSubjects()
        clearPayroll()
        clearStaff()
        clearFees()
        clearStudents()
    }

    @Query("DELETE FROM students WHERE id LIKE 'demo_stu_%'") suspend fun deleteDemoStudents()
    @Query("DELETE FROM fee_payments WHERE studentId LIKE 'demo_stu_%'") suspend fun deleteDemoFees()
    @Query("DELETE FROM attendance WHERE studentId LIKE 'demo_stu_%'") suspend fun deleteDemoAttendance()
    @Query("DELETE FROM report_cards WHERE studentId LIKE 'demo_stu_%'") suspend fun deleteDemoReportCards()

    @Transaction
    suspend fun removeDemoStudentsData() {
        deleteDemoReportCards()
        deleteDemoAttendance()
        deleteDemoFees()
        deleteDemoStudents()
    }
}

@Database(
    entities = [
        StudentEntity::class,
        FeePaymentEntity::class,
        StaffEntity::class,
        PayrollEntity::class,
        SubjectEntity::class,
        ExamScheduleEntity::class,
        AttendanceEntity::class,
        ReportCardEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class EmsDatabase : RoomDatabase() {
    abstract fun emsDao(): EmsDao

    companion object {
        @Volatile
        private var INSTANCE: EmsDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exam_schedule ADD COLUMN examType TEXT NOT NULL DEFAULT 'Monthly Test'")
                db.execSQL("ALTER TABLE exam_schedule ADD COLUMN duration TEXT NOT NULL DEFAULT '2 Hours'")
                db.execSQL("ALTER TABLE exam_schedule ADD COLUMN totalMarks INTEGER NOT NULL DEFAULT 100")
                db.execSQL("ALTER TABLE exam_schedule ADD COLUMN passingMarks INTEGER NOT NULL DEFAULT 40")
                db.execSQL("ALTER TABLE exam_schedule ADD COLUMN syllabus TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE exam_schedule ADD COLUMN status TEXT NOT NULL DEFAULT 'Scheduled'")
            }
        }

        fun getInstance(context: Context): EmsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    EmsDatabase::class.java,
                    "ems_offline_room.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration()
                    .fallbackToDestructiveMigrationOnDowngrade()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
