export type ThemeSkin = 'amoled' | 'navy' | 'daylight' | 'emerald' | 'twilight' | 'amber';

export type EducationSystem = 'PACTA' | 'CAMBRIDGE';

export type NavTab = 'home' | 'students' | 'staff' | 'academics' | 'settings';

export type AcademicsSubTab = 'schedule' | 'attendance' | 'reportCard' | 'subjects';

export type AttendanceStatus = 'P' | 'A' | 'L';

export type PaymentMethod = 'Cash' | 'Easypaisa' | 'JazzCash' | 'Bank';

export interface InstituteBranding {
  name: string;
  tagline: string;
  phone: string;
  address: string;
  logoDataUrl: string;
}

export interface NotificationSettings {
  feeDueEnabled: boolean;
  paperAlertEnabled: boolean;
  dailyAttendanceEnabled: boolean;
  staffPayrollEnabled: boolean;
  feeDueDay: number; // Day of month 1-28
  attendanceReminderTime: string; // HH:mm
}

export interface Student {
  id: string;
  name: string;
  rollNo: string;
  system: EducationSystem;
  classLevel: string;
  group: string;
  monthlyFee: number;
  address: string;
  guardianName: string;
  guardianPhone: string;
  photoDataUrl: string;
  admissionDate: string;
  createdAt: number;
}

export interface FeePayment {
  id: string;
  receiptNo: string;
  studentId: string;
  month: string; // YYYY-MM
  amount: number;
  method: PaymentMethod;
  paidDate: string; // YYYY-MM-DD
  notes: string;
  createdAt: number;
}

export interface StaffMember {
  id: string;
  name: string;
  designation: string;
  subject: string;
  phone: string;
  address: string;
  monthlySalary: number;
  joiningDate: string;
  createdAt: number;
}

export interface StaffPayrollRecord {
  id: string;
  staffId: string;
  month: string; // YYYY-MM
  amount: number;
  status: 'Paid' | 'Pending';
  paidDate: string;
  method: PaymentMethod;
}

export interface SubjectItem {
  id: string;
  name: string;
  system: EducationSystem;
  classLevel: string;
  group: string;
  maxMarks: number;
}

export type ExamType =
  | 'Weekly Test'
  | 'Monthly Test'
  | 'Mid-Term'
  | 'Final Term'
  | 'Pre-Board';

export type PaperStatus = 'Scheduled' | 'Completed' | 'Postponed';

export interface ExamScheduleItem {
  id: string;
  title: string;
  examType?: ExamType;
  system: EducationSystem;
  classLevel: string;
  group: string;
  subjectId: string;
  subjectName: string;
  date: string; // YYYY-MM-DD
  time: string; // e.g., 09:00 AM
  duration?: string; // e.g., 2 Hours
  room: string;
  totalMarks?: number;
  passingMarks?: number;
  syllabus?: string;
  status?: PaperStatus;
}

export interface AttendanceRecord {
  id: string; // `${date}_${studentId}`
  date: string; // YYYY-MM-DD
  studentId: string;
  status: AttendanceStatus;
}

export interface ReportCardSubjectScore {
  subjectId: string;
  subjectName: string;
  maxMarks: number;
  obtainedMarks: number;
}

export interface ReportCard {
  id: string;
  studentId: string;
  examTitle: string;
  termDate: string;
  subjects: ReportCardSubjectScore[];
  totalMax: number;
  totalObtained: number;
  percentage: number;
  grade: string;
  remarks: string;
  createdAt: number;
}

export interface AppSettings {
  theme: ThemeSkin;
  defaultSystem: EducationSystem;
  branding: InstituteBranding;
  notifications: NotificationSettings;
}

export interface EMSDatabase {
  version: number;
  settings: AppSettings;
  students: Student[];
  fees: FeePayment[];
  staff: StaffMember[];
  payroll: StaffPayrollRecord[];
  subjects: SubjectItem[];
  schedule: ExamScheduleItem[];
  attendance: AttendanceRecord[];
  reportCards: ReportCard[];
}

export const PACTA_CLASSES = [
  'KG / Prep',
  '1st',
  '2nd',
  '3rd',
  '4th',
  '5th',
  '6th',
  '7th',
  '8th',
  '9th',
  '10th',
  '11th (1st Year)',
  '12th (2nd Year)',
];

export const CAMBRIDGE_CLASSES = [
  'O-Level Year 1',
  'O-Level Year 2',
  'O-Level Year 3',
  'AS-Level',
  'A2-Level',
];

export function getClassesForSystem(system: EducationSystem): string[] {
  return system === 'PACTA' ? PACTA_CLASSES : CAMBRIDGE_CLASSES;
}

export function getGroupsForClass(system: EducationSystem, classLevel: string): string[] {
  if (system === 'CAMBRIDGE') {
    return ['Sciences', 'Computer Science', 'Commerce / Business', 'Humanities'];
  }
  if (classLevel === '9th' || classLevel === '10th') {
    return ['Science', 'Arts'];
  }
  if (classLevel === '11th (1st Year)' || classLevel === '12th (2nd Year)') {
    return ['FSc Pre-Medical', 'FSc Pre-Engineering', 'ICS', 'FA / Arts', 'ICom'];
  }
  return ['General'];
}

export function calculateGrade(percentage: number): { grade: string; remarks: string } {
  if (percentage >= 90) return { grade: 'A+', remarks: 'Outstanding Performance' };
  if (percentage >= 80) return { grade: 'A', remarks: 'Excellent Effort' };
  if (percentage >= 70) return { grade: 'B', remarks: 'Very Good Progress' };
  if (percentage >= 60) return { grade: 'C', remarks: 'Satisfactory Work' };
  if (percentage >= 50) return { grade: 'D', remarks: 'Needs Improvement' };
  if (percentage >= 40) return { grade: 'E', remarks: 'Marginal Pass — Extra Focus Needed' };
  return { grade: 'F', remarks: 'Needs Intensive Support & Retake' };
}

export function getTodayISO(): string {
  const now = new Date();
  const y = now.getFullYear();
  const m = String(now.getMonth() + 1).padStart(2, '0');
  const d = String(now.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

export function getCurrentMonthISO(): string {
  return getTodayISO().slice(0, 7);
}

export function formatMonthLabel(ym: string): string {
  const [y, m] = ym.split('-').map(Number);
  if (!y || !m) return ym;
  return new Date(y, m - 1, 1).toLocaleDateString('en-US', { month: 'short', year: 'numeric' });
}

export function generateId(prefix = 'id'): string {
  if (typeof crypto !== 'undefined' && crypto.randomUUID) {
    return `${prefix}_${crypto.randomUUID().slice(0, 12)}`;
  }
  return `${prefix}_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`;
}
