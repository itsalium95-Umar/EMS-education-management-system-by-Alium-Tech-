import React, { useEffect, useMemo, useState } from 'react';
import { BottomDock } from './components/BottomDock';
import { HomeView } from './components/HomeView';
import { NotificationDrawer, OfflineAlertItem } from './components/NotificationDrawer';
import { PdfPreviewModal } from './components/PdfPreviewModal';
import { SettingsView } from './components/SettingsView';
import { StaffView } from './components/StaffView';
import { StudentsView } from './components/StudentsView';
import { TopHeader } from './components/TopHeader';
import { AcademicsView } from './components/AcademicsView';
import {
  createEmptyDatabase,
  loadDatabase,
  resetAllDatabase,
  saveDatabase,
} from './db/storage';
import { useOnlineStatus } from './hooks/usePWAInstall';
import {
  AcademicsSubTab,
  AppSettings,
  AttendanceRecord,
  EMSDatabase,
  ExamScheduleItem,
  FeePayment,
  NavTab,
  ReportCard,
  StaffMember,
  StaffPayrollRecord,
  Student,
  SubjectItem,
  ThemeSkin,
  getCurrentMonthISO,
  getTodayISO,
} from './types';
import { GeneratedPdf } from './utils/pdfGenerator';

const THEME_BAR_COLORS: Record<ThemeSkin, string> = {
  amoled: '#000000',
  navy: '#061024',
  daylight: '#edf4fc',
  emerald: '#031411',
  twilight: '#0b0718',
  amber: '#120d08',
};

export default function App() {
  const [db, setDb] = useState<EMSDatabase>(() => createEmptyDatabase());
  const [hydrated, setHydrated] = useState(false);

  const [activeTab, setActiveTab] = useState<NavTab>('home');
  const [studentsMode, setStudentsMode] = useState<'directory' | 'fees'>('directory');
  const [academicsSubTab, setAcademicsSubTab] = useState<AcademicsSubTab>('schedule');

  const [addStudentTrigger, setAddStudentTrigger] = useState(0);
  const [collectFeeTrigger, setCollectFeeTrigger] = useState(0);
  const [addStaffTrigger, setAddStaffTrigger] = useState(0);

  const [notifOpen, setNotifOpen] = useState(false);
  const [activePdf, setActivePdf] = useState<GeneratedPdf | null>(null);
  const [notifPermission, setNotifPermission] = useState<string>(() =>
    typeof Notification !== 'undefined' ? Notification.permission : 'unsupported'
  );

  const isOnline = useOnlineStatus();

  useEffect(() => {
    let alive = true;
    loadDatabase().then((loaded) => {
      if (!alive) return;
      setDb(loaded);
      setHydrated(true);
    });
    return () => {
      alive = false;
    };
  }, []);

  useEffect(() => {
    const theme = db.settings.theme;
    document.documentElement.setAttribute('data-theme', theme);
    const metaTheme = document.querySelector('meta[name="theme-color"]');
    if (metaTheme) {
      metaTheme.setAttribute('content', THEME_BAR_COLORS[theme]);
    }
  }, [db.settings.theme]);

  useEffect(() => {
    if (!hydrated) return;
    saveDatabase(db);
  }, [db, hydrated]);

  // Compute genuine offline alerts strictly from real stored data (zero dummy alerts)
  const alerts: OfflineAlertItem[] = useMemo(() => {
    const list: OfflineAlertItem[] = [];
    const today = getTodayISO();
    const tomorrowDate = new Date();
    tomorrowDate.setDate(tomorrowDate.getDate() + 1);
    const tomorrow = `${tomorrowDate.getFullYear()}-${String(tomorrowDate.getMonth() + 1).padStart(
      2,
      '0'
    )}-${String(tomorrowDate.getDate()).padStart(2, '0')}`;
    const currentMonth = getCurrentMonthISO();
    const { notifications } = db.settings;

    if (notifications.feeDueEnabled && db.students.length > 0) {
      const paidIds = new Set(
        db.fees.filter((f) => f.month === currentMonth).map((f) => f.studentId)
      );
      const dueStudents = db.students.filter(
        (s) => s.monthlyFee > 0 && !paidIds.has(s.id)
      );
      if (dueStudents.length > 0) {
        list.push({
          id: 'alert-fee-due',
          category: 'fee',
          title: `${dueStudents.length} Monthly Fee${dueStudents.length > 1 ? 's' : ''} Pending`,
          detail: `Unpaid dues for ${currentMonth}. Tap to open Fee Ledger.`,
          targetTab: 'students',
        });
      }
    }

    if (notifications.paperAlertEnabled) {
      const upcoming = db.schedule.filter(
        (item) => item.date === today || item.date === tomorrow
      );
      for (const item of upcoming) {
        list.push({
          id: `alert-paper-${item.id}`,
          category: 'paper',
          title: `${item.date === today ? 'Today' : 'Tomorrow'}: ${item.subjectName}`,
          detail: `${item.title} · ${item.classLevel} (${item.group}) at ${item.time}`,
          targetTab: 'academics',
          targetSubTab: 'schedule',
        });
      }
    }

    if (notifications.dailyAttendanceEnabled && db.students.length > 0) {
      const markedToday = new Set(
        db.attendance.filter((a) => a.date === today).map((a) => a.studentId)
      );
      const unmarked = db.students.filter((s) => !markedToday.has(s.id)).length;
      if (unmarked > 0) {
        list.push({
          id: 'alert-att-today',
          category: 'attendance',
          title: `Daily Attendance Reminder`,
          detail: `${unmarked} student${unmarked > 1 ? 's' : ''} unmarked for ${today}.`,
          targetTab: 'academics',
          targetSubTab: 'attendance',
        });
      }
    }

    if (notifications.staffPayrollEnabled && db.staff.length > 0) {
      const paidStaff = new Set(
        db.payroll
          .filter((p) => p.month === currentMonth && p.status === 'Paid')
          .map((p) => p.staffId)
      );
      const pendingStaff = db.staff.filter((s) => !paidStaff.has(s.id)).length;
      if (pendingStaff > 0) {
        list.push({
          id: 'alert-payroll',
          category: 'payroll',
          title: `Staff Payroll Pending (${pendingStaff})`,
          detail: `Monthly salaries pending for ${currentMonth}.`,
          targetTab: 'staff',
        });
      }
    }

    return list;
  }, [db]);

  const handleEnableDeviceAlerts = async () => {
    if (typeof Notification === 'undefined') return;
    const perm = await Notification.requestPermission();
    setNotifPermission(perm);
    if (perm === 'granted') {
      new Notification(`${db.settings.branding.name || 'EMS'} Alerts Active`, {
        body:
          alerts.length > 0
            ? `${alerts.length} offline reminder(s) currently active.`
            : 'Offline reminders enabled for fees, papers, attendance & payroll.',
      });
    }
  };

  const navigate = (tab: NavTab, subTab?: AcademicsSubTab) => {
    setActiveTab(tab);
    if (tab === 'students') setStudentsMode('directory');
    if (tab === 'academics' && subTab) setAcademicsSubTab(subTab);
  };

  const updateSettings = (updater: (prev: AppSettings) => AppSettings) => {
    setDb((prev) => ({ ...prev, settings: updater(prev.settings) }));
  };

  return (
    <div className="mx-auto min-h-screen w-full max-w-4xl px-4 pb-32 pt-3.5 sm:px-6 sm:pt-4">
      <TopHeader
        branding={db.settings.branding}
        alertCount={alerts.length}
        onOpenNotifications={() => setNotifOpen(true)}
      />

      {!isOnline && (
        <div className="glass-card mb-3.5 rounded-[16px] px-4 py-2.5 text-center text-xs font-semibold leading-snug text-[var(--accent)]">
          Offline Mode Active — All records saved locally on this device.
        </div>
      )}

      <main>
        {activeTab === 'home' && (
          <HomeView
            db={db}
            onNavigate={navigate}
            onQuickAddStudent={() => {
              setStudentsMode('directory');
              setActiveTab('students');
              setAddStudentTrigger((n) => n + 1);
            }}
            onQuickCollectFee={() => {
              setStudentsMode('fees');
              setActiveTab('students');
              setCollectFeeTrigger((n) => n + 1);
            }}
            onQuickAddStaff={() => {
              setActiveTab('staff');
              setAddStaffTrigger((n) => n + 1);
            }}
          />
        )}

        {activeTab === 'students' && (
          <StudentsView
            db={db}
            initialMode={studentsMode}
            openAddTrigger={addStudentTrigger}
            openCollectTrigger={collectFeeTrigger}
            onAddStudent={(student: Student) =>
              setDb((prev) => ({ ...prev, students: [student, ...prev.students] }))
            }
            onUpdateStudent={(student: Student) =>
              setDb((prev) => ({
                ...prev,
                students: prev.students.map((s) => (s.id === student.id ? student : s)),
              }))
            }
            onDeleteStudent={(studentId: string) =>
              setDb((prev) => ({
                ...prev,
                students: prev.students.filter((s) => s.id !== studentId),
                fees: prev.fees.filter((f) => f.studentId !== studentId),
                attendance: prev.attendance.filter((a) => a.studentId !== studentId),
                reportCards: prev.reportCards.filter((r) => r.studentId !== studentId),
              }))
            }
            onAddFee={(fee: FeePayment) =>
              setDb((prev) => ({ ...prev, fees: [fee, ...prev.fees] }))
            }
            onDeleteFee={(feeId: string) =>
              setDb((prev) => ({
                ...prev,
                fees: prev.fees.filter((f) => f.id !== feeId),
              }))
            }
            onPreviewPdf={(pdf) => setActivePdf(pdf)}
          />
        )}

        {activeTab === 'staff' && (
          <StaffView
            db={db}
            openAddTrigger={addStaffTrigger}
            onAddStaff={(member: StaffMember) =>
              setDb((prev) => ({ ...prev, staff: [member, ...prev.staff] }))
            }
            onUpdateStaff={(member: StaffMember) =>
              setDb((prev) => ({
                ...prev,
                staff: prev.staff.map((s) => (s.id === member.id ? member : s)),
              }))
            }
            onDeleteStaff={(staffId: string) =>
              setDb((prev) => ({
                ...prev,
                staff: prev.staff.filter((s) => s.id !== staffId),
                payroll: prev.payroll.filter((p) => p.staffId !== staffId),
              }))
            }
            onUpsertPayroll={(record: StaffPayrollRecord) =>
              setDb((prev) => {
                const exists = prev.payroll.some((p) => p.id === record.id);
                return {
                  ...prev,
                  payroll: exists
                    ? prev.payroll.map((p) => (p.id === record.id ? record : p))
                    : [record, ...prev.payroll],
                };
              })
            }
          />
        )}

        {activeTab === 'academics' && (
          <AcademicsView
            db={db}
            activeSubTab={academicsSubTab}
            onChangeSubTab={setAcademicsSubTab}
            onAddSubject={(sub: SubjectItem) =>
              setDb((prev) => ({ ...prev, subjects: [...prev.subjects, sub] }))
            }
            onUpdateSubject={(sub: SubjectItem) =>
              setDb((prev) => ({
                ...prev,
                subjects: prev.subjects.map((s) => (s.id === sub.id ? sub : s)),
              }))
            }
            onDeleteSubject={(id: string) =>
              setDb((prev) => ({
                ...prev,
                subjects: prev.subjects.filter((s) => s.id !== id),
              }))
            }
            onAddSchedule={(item: ExamScheduleItem) =>
              setDb((prev) => ({ ...prev, schedule: [...prev.schedule, item] }))
            }
            onUpdateSchedule={(item: ExamScheduleItem) =>
              setDb((prev) => ({
                ...prev,
                schedule: prev.schedule.map((s) => (s.id === item.id ? item : s)),
              }))
            }
            onDeleteSchedule={(id: string) =>
              setDb((prev) => ({
                ...prev,
                schedule: prev.schedule.filter((s) => s.id !== id),
              }))
            }
            onSetAttendance={(record: AttendanceRecord) =>
              setDb((prev) => {
                const exists = prev.attendance.some((a) => a.id === record.id);
                return {
                  ...prev,
                  attendance: exists
                    ? prev.attendance.map((a) => (a.id === record.id ? record : a))
                    : [...prev.attendance, record],
                };
              })
            }
            onSaveReportCard={(rc: ReportCard) =>
              setDb((prev) => {
                const idx = prev.reportCards.findIndex(
                  (r) =>
                    r.studentId === rc.studentId &&
                    r.examTitle === rc.examTitle &&
                    r.termDate === rc.termDate
                );
                if (idx >= 0) {
                  const next = [...prev.reportCards];
                  next[idx] = { ...rc, id: prev.reportCards[idx].id };
                  return { ...prev, reportCards: next };
                }
                return { ...prev, reportCards: [rc, ...prev.reportCards] };
              })
            }
            onDeleteReportCard={(id: string) =>
              setDb((prev) => ({
                ...prev,
                reportCards: prev.reportCards.filter((r) => r.id !== id),
              }))
            }
            onPreviewPdf={(pdf) => setActivePdf(pdf)}
          />
        )}

        {activeTab === 'settings' && (
          <SettingsView
            db={db}
            onUpdateSettings={updateSettings}
            onRestoreBackup={(restored) => setDb(restored)}
            onResetAll={async () => {
              const fresh = await resetAllDatabase(db.settings.theme);
              setDb(fresh);
            }}
            onOpenSubjectsManager={() => {
              setAcademicsSubTab('subjects');
              setActiveTab('academics');
            }}
          />
        )}
      </main>

      <BottomDock activeTab={activeTab} onSelectTab={(tab) => navigate(tab)} />

      <NotificationDrawer
        open={notifOpen}
        alerts={alerts}
        onClose={() => setNotifOpen(false)}
        onNavigate={navigate}
        onEnableDeviceAlerts={handleEnableDeviceAlerts}
        permissionStatus={notifPermission}
      />

      <PdfPreviewModal pdf={activePdf} onClose={() => setActivePdf(null)} />
    </div>
  );
}
