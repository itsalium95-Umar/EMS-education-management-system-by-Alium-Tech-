export type ThemeSkin = 'amoled' | 'navy' | 'daylight' | 'emerald' | 'twilight' | 'amber';

// Note: 'PACTA' represents Punjab Board (PECTA / BISE) and is preserved for backward compatibility
export type EducationSystem = 'PACTA' | 'FEDERAL' | 'CAMBRIDGE';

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
  | 'Chapter Test'
  | 'Monthly Test'
  | 'Mid-Term'
  | 'Send-Up'
  | 'Pre-Board'
  | 'Final Term';

export const EXAM_TYPES: ExamType[] = [
  'Weekly Test',
  'Chapter Test',
  'Monthly Test',
  'Mid-Term',
  'Send-Up',
  'Pre-Board',
  'Final Term',
];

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
  passingMarks?: number;
  isAbsent?: boolean;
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

export const BOARD_SYSTEMS: Array<{
  id: EducationSystem;
  compactLabel: string;
  shortLabel: string;
  label: string;
}> = [
  { id: 'PACTA', compactLabel: 'Punjab', shortLabel: 'Punjab (PECTA)', label: 'Punjab Board (PECTA)' },
  { id: 'FEDERAL', compactLabel: 'Federal', shortLabel: 'Federal (FBISE)', label: 'Federal Board (FBISE)' },
  { id: 'CAMBRIDGE', compactLabel: 'Cambridge', shortLabel: 'Cambridge', label: 'Cambridge O / A-Level' },
];

export function normalizeEducationSystem(raw: unknown): EducationSystem {
  if (raw === 'FEDERAL') return 'FEDERAL';
  if (raw === 'CAMBRIDGE') return 'CAMBRIDGE';
  return 'PACTA';
}

export function getSystemLabel(system: EducationSystem, compact = false): string {
  const found = BOARD_SYSTEMS.find((b) => b.id === system) || BOARD_SYSTEMS[0];
  return compact ? found.shortLabel : found.label;
}

export const PAKISTAN_CLASSES = [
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

// Preserved alias for backward compatibility
export const PACTA_CLASSES = PAKISTAN_CLASSES;

export const CAMBRIDGE_CLASSES = [
  'O-Level Year 1',
  'O-Level Year 2',
  'O-Level Year 3',
  'AS-Level',
  'A2-Level',
];

export function getClassesForSystem(system: EducationSystem): string[] {
  return system === 'CAMBRIDGE' ? CAMBRIDGE_CLASSES : PAKISTAN_CLASSES;
}

export function getGroupsForClass(system: EducationSystem, classLevel: string): string[] {
  if (system === 'CAMBRIDGE') {
    return ['Sciences (Bio/Chem/Phy)', 'Computer Science', 'Commerce / Business', 'Humanities'];
  }
  if (classLevel === '9th' || classLevel === '10th') {
    return [
      'Matric Science (Biology)',
      'Matric Science (Computer)',
      'Matric Arts / Humanities',
    ];
  }
  if (classLevel === '11th (1st Year)' || classLevel === '12th (2nd Year)') {
    return [
      'FSc Pre-Medical',
      'FSc Pre-Engineering',
      'ICS (Physics)',
      'ICS (Statistics)',
      'I.Com',
      'FA (Arts)',
    ];
  }
  return ['General'];
}

/** Maps older group names cleanly so existing records stay editable and match filters */
export function normalizeGroupForClass(
  system: EducationSystem,
  classLevel: string,
  groupName: string
): string {
  const valid = getGroupsForClass(system, classLevel);
  if (valid.includes(groupName)) return groupName;
  const g = (groupName || '').trim().toLowerCase();
  if (system === 'CAMBRIDGE') {
    if (g.includes('science')) return valid[0];
    if (g.includes('comp')) return valid[1];
    if (g.includes('comm') || g.includes('bus')) return valid[2];
    if (g.includes('hum') || g.includes('art')) return valid[3];
    return valid[0];
  }
  if (classLevel === '9th' || classLevel === '10th') {
    if (g === 'science' || g.includes('bio')) return 'Matric Science (Biology)';
    if (g.includes('comp') || g.includes('cs')) return 'Matric Science (Computer)';
    if (g.includes('art') || g.includes('hum')) return 'Matric Arts / Humanities';
    return valid[0];
  }
  if (classLevel === '11th (1st Year)' || classLevel === '12th (2nd Year)') {
    if (g.includes('med')) return 'FSc Pre-Medical';
    if (g.includes('eng') || g.includes('non')) return 'FSc Pre-Engineering';
    if (g === 'ics' || g.includes('ics')) return g.includes('stat') ? 'ICS (Statistics)' : 'ICS (Physics)';
    if (g.includes('com')) return 'I.Com';
    if (g.includes('fa') || g.includes('art')) return 'FA (Arts)';
    return valid[0];
  }
  return valid[0];
}

export interface DefaultSubjectTemplate {
  name: string;
  maxMarks: number;
}

/**
 * Standard Pakistani Punjab (PECTA/BISE), Federal (FBISE), and Cambridge subject templates
 * including 9th–10th Matric (Biology / Computer / Arts) and 11th–12th Intermediate
 * (FSc Pre-Medical, FSc Pre-Engineering, ICS Physics/Stats, I.Com, FA).
 */
export function getDefaultSubjectsForClass(
  system: EducationSystem,
  classLevel: string,
  rawGroup: string
): DefaultSubjectTemplate[] {
  const group = normalizeGroupForClass(system, classLevel, rawGroup);

  if (system === 'CAMBRIDGE') {
    const common: DefaultSubjectTemplate[] = [
      { name: 'English Language', maxMarks: 100 },
      { name: 'Mathematics', maxMarks: 100 },
      { name: 'Urdu', maxMarks: 100 },
      { name: 'Islamiat', maxMarks: 100 },
      { name: 'Pakistan Studies', maxMarks: 100 },
    ];
    if (group.includes('Computer')) {
      return [
        ...common,
        { name: 'Computer Science', maxMarks: 100 },
        { name: 'Physics', maxMarks: 100 },
      ];
    }
    if (group.includes('Commerce')) {
      return [
        ...common,
        { name: 'Accounting', maxMarks: 100 },
        { name: 'Business Studies', maxMarks: 100 },
        { name: 'Economics', maxMarks: 100 },
      ];
    }
    if (group.includes('Humanities')) {
      return [
        ...common,
        { name: 'Sociology', maxMarks: 100 },
        { name: 'Economics', maxMarks: 100 },
      ];
    }
    return [
      ...common,
      { name: 'Biology', maxMarks: 100 },
      { name: 'Physics', maxMarks: 100 },
      { name: 'Chemistry', maxMarks: 100 },
    ];
  }

  // Matric 9th & 10th (Punjab PECTA / BISE & Federal FBISE)
  if (classLevel === '9th' || classLevel === '10th') {
    const isPunjab = system === 'PACTA';
    const base: DefaultSubjectTemplate[] = [
      { name: 'English', maxMarks: 75 },
      { name: 'Urdu', maxMarks: 75 },
      { name: 'Islamiat (Compulsory)', maxMarks: isPunjab ? 100 : 50 },
      { name: 'Pakistan Studies', maxMarks: 50 },
    ];
    if (isPunjab) {
      base.push({ name: 'Tarjuma-tul-Quran', maxMarks: 50 });
    }
    if (group === 'Matric Science (Biology)') {
      return [
        ...base,
        { name: 'Mathematics', maxMarks: 75 },
        { name: 'Physics', maxMarks: 60 },
        { name: 'Chemistry', maxMarks: 60 },
        { name: 'Biology', maxMarks: 60 },
      ];
    }
    if (group === 'Matric Science (Computer)') {
      return [
        ...base,
        { name: 'Mathematics', maxMarks: 75 },
        { name: 'Physics', maxMarks: 60 },
        { name: 'Chemistry', maxMarks: 60 },
        { name: 'Computer Science', maxMarks: 50 },
      ];
    }
    return [
      ...base,
      { name: 'General Mathematics', maxMarks: 75 },
      { name: 'General Science', maxMarks: 75 },
      { name: 'Education', maxMarks: 75 },
      { name: 'Civics / Home Economics', maxMarks: 75 },
    ];
  }

  // Intermediate 11th (1st Year) & 12th (2nd Year)
  if (classLevel === '11th (1st Year)' || classLevel === '12th (2nd Year)') {
    const isFirstYear = classLevel === '11th (1st Year)';
    const compulsory: DefaultSubjectTemplate[] = [
      { name: 'English', maxMarks: 100 },
      { name: 'Urdu', maxMarks: 100 },
      isFirstYear
        ? { name: 'Islamiat (Compulsory)', maxMarks: 50 }
        : { name: 'Pakistan Studies', maxMarks: 50 },
    ];
    if (system === 'PACTA') {
      compulsory.push({ name: 'Tarjuma-tul-Quran', maxMarks: 50 });
    }

    if (group === 'FSc Pre-Medical') {
      return [
        ...compulsory,
        { name: 'Biology', maxMarks: 85 },
        { name: 'Physics', maxMarks: 85 },
        { name: 'Chemistry', maxMarks: 85 },
      ];
    }
    if (group === 'FSc Pre-Engineering') {
      return [
        ...compulsory,
        { name: 'Mathematics', maxMarks: 100 },
        { name: 'Physics', maxMarks: 85 },
        { name: 'Chemistry', maxMarks: 85 },
      ];
    }
    if (group === 'ICS (Physics)') {
      return [
        ...compulsory,
        { name: 'Computer Science', maxMarks: 75 },
        { name: 'Mathematics', maxMarks: 100 },
        { name: 'Physics', maxMarks: 85 },
      ];
    }
    if (group === 'ICS (Statistics)') {
      return [
        ...compulsory,
        { name: 'Computer Science', maxMarks: 75 },
        { name: 'Mathematics', maxMarks: 100 },
        { name: 'Statistics', maxMarks: 85 },
      ];
    }
    if (group === 'I.Com') {
      return [
        ...compulsory,
        { name: 'Principles of Accounting', maxMarks: 100 },
        { name: 'Principles of Economics', maxMarks: 75 },
        {
          name: isFirstYear ? 'Principles of Commerce' : 'Commercial Geography',
          maxMarks: 75,
        },
        {
          name: isFirstYear ? 'Business Mathematics' : 'Banking & Statistics',
          maxMarks: 50,
        },
      ];
    }
    // FA (Arts)
    return [
      ...compulsory,
      { name: 'Civics', maxMarks: 100 },
      { name: 'Education', maxMarks: 100 },
      { name: 'Islamic Studies (Elective)', maxMarks: 100 },
    ];
  }

  // Middle 6th–8th
  if (classLevel === '6th' || classLevel === '7th' || classLevel === '8th') {
    return [
      { name: 'English', maxMarks: 100 },
      { name: 'Urdu', maxMarks: 100 },
      { name: 'Mathematics', maxMarks: 100 },
      { name: 'General Science', maxMarks: 100 },
      { name: 'Computer Science', maxMarks: 50 },
      { name: 'Islamiat', maxMarks: 50 },
      { name: 'History & Geography', maxMarks: 75 },
    ];
  }

  // Primary KG / Prep – 5th
  return [
    { name: 'English', maxMarks: 100 },
    { name: 'Urdu', maxMarks: 100 },
    { name: 'Mathematics', maxMarks: 100 },
    { name: 'General Knowledge / Science', maxMarks: 100 },
    { name: 'Islamiat', maxMarks: 50 },
  ];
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

export function formatOrdinal(rank: number): string {
  const mod100 = rank % 100;
  if (mod100 >= 11 && mod100 <= 13) return `${rank}th`;
  switch (rank % 10) {
    case 1:
      return `${rank}st`;
    case 2:
      return `${rank}nd`;
    case 3:
      return `${rank}rd`;
    default:
      return `${rank}th`;
  }
}

export function generateId(prefix = 'id'): string {
  if (typeof crypto !== 'undefined' && crypto.randomUUID) {
    return `${prefix}_${crypto.randomUUID().slice(0, 12)}`;
  }
  return `${prefix}_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`;
}
