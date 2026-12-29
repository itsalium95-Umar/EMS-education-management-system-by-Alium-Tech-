import { EMSDatabase, ThemeSkin, normalizeEducationSystem } from '../types';
import { buildDemoStudents, isDemoStudentId } from './demoData';

const DB_NAME = 'ems_offline_db';
const DB_VERSION = 1;
const STORE_NAME = 'ems_store';
const STATE_KEY = 'ems_full_state_v1';
const LOCAL_FALLBACK_KEY = 'ems_offline_fallback_v1';
const THEME_CACHE_KEY = 'ems_theme';
const DEMO_SEEDED_KEY = 'ems_demo_students_seeded_v1';

export function createEmptyDatabase(theme: ThemeSkin = 'amoled'): EMSDatabase {
  return {
    version: 1,
    settings: {
      theme,
      defaultSystem: 'PACTA',
      branding: {
        name: 'EMS',
        tagline: 'Education Management System',
        phone: '',
        address: '',
        logoDataUrl: '',
      },
      notifications: {
        feeDueEnabled: true,
        paperAlertEnabled: true,
        dailyAttendanceEnabled: true,
        staffPayrollEnabled: true,
        feeDueDay: 10,
        attendanceReminderTime: '09:00',
      },
    },
    students: [],
    fees: [],
    staff: [],
    payroll: [],
    subjects: [],
    schedule: [],
    attendance: [],
    reportCards: [],
  };
}

function openDB(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    if (typeof indexedDB === 'undefined') {
      reject(new Error('IndexedDB unavailable'));
      return;
    }
    const req = indexedDB.open(DB_NAME, DB_VERSION);
    req.onupgradeneeded = () => {
      const db = req.result;
      if (!db.objectStoreNames.contains(STORE_NAME)) {
        db.createObjectStore(STORE_NAME);
      }
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error || new Error('Failed to open IndexedDB'));
  });
}

const VALID_THEMES: ReadonlySet<ThemeSkin> = new Set<ThemeSkin>([
  'amoled',
  'navy',
  'daylight',
  'emerald',
  'twilight',
  'amber',
]);

function normalizeTheme(candidate: unknown): ThemeSkin {
  return typeof candidate === 'string' && VALID_THEMES.has(candidate as ThemeSkin)
    ? (candidate as ThemeSkin)
    : 'amoled';
}

function sanitizeDatabase(raw: Partial<EMSDatabase> | null | undefined): EMSDatabase {
  const savedTheme = normalizeTheme(localStorage.getItem(THEME_CACHE_KEY));
  const base = createEmptyDatabase(savedTheme);
  if (!raw || typeof raw !== 'object') return base;

  return {
    version: 1,
    settings: {
      theme: raw.settings?.theme ? normalizeTheme(raw.settings.theme) : base.settings.theme,
      defaultSystem: normalizeEducationSystem(raw.settings?.defaultSystem),
      branding: {
        name: raw.settings?.branding?.name ?? base.settings.branding.name,
        tagline: raw.settings?.branding?.tagline ?? base.settings.branding.tagline,
        phone: raw.settings?.branding?.phone ?? '',
        address: raw.settings?.branding?.address ?? '',
        logoDataUrl: raw.settings?.branding?.logoDataUrl ?? '',
      },
      notifications: {
        feeDueEnabled: raw.settings?.notifications?.feeDueEnabled ?? true,
        paperAlertEnabled: raw.settings?.notifications?.paperAlertEnabled ?? true,
        dailyAttendanceEnabled: raw.settings?.notifications?.dailyAttendanceEnabled ?? true,
        staffPayrollEnabled: raw.settings?.notifications?.staffPayrollEnabled ?? true,
        feeDueDay: raw.settings?.notifications?.feeDueDay ?? 10,
        attendanceReminderTime: raw.settings?.notifications?.attendanceReminderTime ?? '09:00',
      },
    },
    students: Array.isArray(raw.students) ? raw.students : [],
    fees: Array.isArray(raw.fees) ? raw.fees : [],
    staff: Array.isArray(raw.staff) ? raw.staff : [],
    payroll: Array.isArray(raw.payroll) ? raw.payroll : [],
    subjects: Array.isArray(raw.subjects) ? raw.subjects : [],
    schedule: Array.isArray(raw.schedule) ? raw.schedule : [],
    attendance: Array.isArray(raw.attendance) ? raw.attendance : [],
    reportCards: Array.isArray(raw.reportCards) ? raw.reportCards : [],
  };
}

export async function loadDatabase(): Promise<EMSDatabase> {
  let loaded: EMSDatabase | null = null;
  try {
    const db = await openDB();
    const result = await new Promise<EMSDatabase | null>((resolve, reject) => {
      const tx = db.transaction(STORE_NAME, 'readonly');
      const store = tx.objectStore(STORE_NAME);
      const req = store.get(STATE_KEY);
      req.onsuccess = () => resolve(req.result ? sanitizeDatabase(req.result) : null);
      req.onerror = () => reject(req.error);
    });
    db.close();
    if (result) loaded = result;
  } catch {
    // Fallback to localStorage below
  }

  if (!loaded) {
    try {
      const ls = localStorage.getItem(LOCAL_FALLBACK_KEY);
      if (ls) {
        loaded = sanitizeDatabase(JSON.parse(ls));
      }
    } catch {
      // Ignore parse error
    }
  }

  const base = loaded ?? createEmptyDatabase();
  const alreadySeeded = localStorage.getItem(DEMO_SEEDED_KEY) === '1';
  if (!alreadySeeded && base.students.length === 0) {
    const seededDb: EMSDatabase = {
      ...base,
      students: buildDemoStudents(),
    };
    localStorage.setItem(DEMO_SEEDED_KEY, '1');
    await saveDatabase(seededDb);
    return seededDb;
  }

  return base;
}

export async function saveDatabase(data: EMSDatabase): Promise<void> {
  localStorage.setItem(THEME_CACHE_KEY, data.settings.theme);
  try {
    localStorage.setItem(LOCAL_FALLBACK_KEY, JSON.stringify(data));
  } catch {
    // Ignore quota overflow in localStorage when large photos exist; IndexedDB handles larger payloads
  }

  try {
    const db = await openDB();
    await new Promise<void>((resolve, reject) => {
      const tx = db.transaction(STORE_NAME, 'readwrite');
      const store = tx.objectStore(STORE_NAME);
      const req = store.put(data, STATE_KEY);
      req.onsuccess = () => resolve();
      req.onerror = () => reject(req.error);
    });
    db.close();
  } catch {
    // Fallback already attempted in localStorage
  }
}

export function exportBackupJson(data: EMSDatabase): { filename: string; content: string } {
  const payload = {
    app: 'EMS-Education-Management-System',
    exportedAt: new Date().toISOString(),
    database: data,
  };
  const dateTag = new Date().toISOString().slice(0, 10);
  const safeInst = (data.settings.branding.name || 'EMS').replace(/[^a-zA-Z0-9_-]/g, '_');
  return {
    filename: `${safeInst}_Backup_${dateTag}.json`,
    content: JSON.stringify(payload, null, 2),
  };
}

export function parseBackupJson(jsonText: string): EMSDatabase {
  const parsed = JSON.parse(jsonText);
  const candidate = parsed?.database ? parsed.database : parsed;
  if (!candidate || typeof candidate !== 'object' || !Array.isArray(candidate.students)) {
    throw new Error('Invalid EMS backup file format.');
  }
  return sanitizeDatabase(candidate);
}

export async function resetAllDatabase(keepTheme: ThemeSkin): Promise<EMSDatabase> {
  localStorage.setItem(DEMO_SEEDED_KEY, '1');
  const fresh = createEmptyDatabase(keepTheme);
  await saveDatabase(fresh);
  return fresh;
}

export function addDemoStudentsToDb(prev: EMSDatabase): EMSDatabase {
  const existingIds = new Set(prev.students.map((s) => s.id));
  const demos = buildDemoStudents().filter((d) => !existingIds.has(d.id));
  localStorage.setItem(DEMO_SEEDED_KEY, '1');
  if (demos.length === 0) return prev;
  return {
    ...prev,
    students: [...prev.students, ...demos],
  };
}

export function removeDemoStudentsFromDb(prev: EMSDatabase): EMSDatabase {
  localStorage.setItem(DEMO_SEEDED_KEY, '1');
  return {
    ...prev,
    students: prev.students.filter((s) => !isDemoStudentId(s.id)),
    fees: prev.fees.filter((f) => !isDemoStudentId(f.studentId)),
    attendance: prev.attendance.filter((a) => !isDemoStudentId(a.studentId)),
    reportCards: prev.reportCards.filter((r) => !isDemoStudentId(r.studentId)),
  };
}
