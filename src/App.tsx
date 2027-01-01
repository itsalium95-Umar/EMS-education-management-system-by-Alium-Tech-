import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Info } from 'lucide-react';
import { BottomDock } from './components/BottomDock';
import { DynamicIslandTask, RubberBandContainer } from './components/EmsUi';
import { HomeView } from './components/HomeView';
import { MasterSheetView } from './components/MasterSheetView';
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
  removeDemoStudentsFromDb,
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
  navy: '#061022',
  daylight: '#f1f5f9',
  emerald: '#03120f',
  twilight: '#0c0818',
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
  const [masterSheetOpen, setMasterSheetOpen] = useState(false);
  const [activePdf, setActivePdf] = useState<GeneratedPdf | null>(null);
  const [notifPermission, setNotifPermission] = useState<string>(() =>
    typeof Notification !== 'undefined' ? Notification.permission : 'unsupported'
  );
  const [statusBanner, setStatusBanner] = useState<string | null>(null);
  const [islandTask, setIslandTask] = useState<DynamicIslandTask | null>(null);
  const bannerTimerRef = useRef<number | null>(null);
  const islandTimersRef = useRef<number[]>([]);

  const isOnline = useOnlineStatus();

  const clearIslandTimers = useCallback(() => {
    for (const id of islandTimersRef.current) {
      window.clearTimeout(id);
    }
    islandTimersRef.current = [];
  }, []);

  const notifyIslandEvent = useCallback(
    (runningLabel: string, completedLabel: string) => {
      clearIslandTimers();
      const taskId = `island_${Date.now()}`;
      setIslandTask({ id: taskId, title: runningLabel, status: 'running' });

      const t1 = window.setTimeout(() => {
        setIslandTask({ id: taskId, title: completedLabel, status: 'done' });
      }, 420);
      const t2 = window.setTimeout(() => {
        setIslandTask((cur) => (cur?.id === taskId ? null : cur));
      }, 2400);
      islandTimersRef.current = [t1, t2];
    },
    [clearIslandTimers]
  );

  const showBanner = useCallback((message: string) => {
    setStatusBanner(message);
    if (bannerTimerRef.current !== null) {
      window.clearTimeout(bannerTimerRef.current);
    }
    bannerTimerRef.current = window.setTimeout(() => {
      setStatusBanner(null);
      bannerTimerRef.current = null;
    }, 3600);
  }, []);

  const clearBanner = useCallback(() => {
    if (bannerTimerRef.current !== null) {
      window.clearTimeout(bannerTimerRef.current);
      bannerTimerRef.current = null;
    }
    setStatusBanner(null);
  }, []);

  useEffect(() => {
    return () => {
      if (bannerTimerRef.current !== null) {
        window.clearTimeout(bannerTimerRef.current);
      }
      clearIslandTimers();
    };
  }, [clearIslandTimers]);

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

  const activePeriodText = useMemo(() => {
    const today = getTodayISO();
    const match = db.schedule.find(
      (item) => item.date === today && (item.status || 'Scheduled') === 'Scheduled'
    );
    return match ? `Today: ${match.subjectName} · ${match.time}` : null;
  }, [db.schedule]);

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
    <div className="relative min-h-screen w-full overflow-x-clip">
      {/* Ambient Directional Light Backdrop (pure radial washes, zero blur) */}
      <div aria-hidden="true" className="ambient-backdrop" />

      {/* Full-Bleed Hero Header with Dynamic Island */}
      <TopHeader
        branding={db.settings.branding}
        alertCount={alerts.length}
        islandTask={islandTask}
        activePeriodText={activePeriodText}
        onClickActivePeriod={() => {
          setAcademicsSubTab('schedule');
          setActiveTab('academics');
        }}
        onOpenNotifications={() => setNotifOpen(true)}
      />

      {/* Scrollable Content Shell flowing beneath the crystal-clear translucent BottomDock */}
      <div className="relative z-10 mx-auto w-full max-w-4xl px-4 pb-28 sm:px-6">
        {statusBanner && (
          <div
            role="status"
            className="glass-strong origin-menu-surface mb-4 flex items-center gap-2 rounded-[16px] px-4 py-2.5 text-start"
          >
            <Info className="h-4 w-4 shrink-0 text-[var(--accent)]" />
            <span className="type-label min-w-0 flex-1 text-[var(--text)]">{statusBanner}</span>
            <button
              type="button"
              onClick={clearBanner}
              className="pressable type-label min-h-[32px] shrink-0 rounded-[8px] px-2 text-[var(--accent)]"
            >
              OK
            </button>
          </div>
        )}

        {!isOnline && (
          <div className="glass-strong mb-4 flex items-center gap-2 rounded-[16px] px-4 py-2.5 text-start type-label text-[var(--muted)]">
            <Info className="h-4 w-4 shrink-0 text-[var(--accent)]" />
            <span>Offline mode active — records saved locally on this device.</span>
          </div>
        )}

        <RubberBandContainer>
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
                onRemoveDemoStudents={() => {
                  setDb((prev) => removeDemoStudentsFromDb(prev));
                  showBanner('Legacy sample students removed.');
                }}
                onPreviewPdf={(pdf) => setActivePdf(pdf)}
                onShowMessage={showBanner}
                onNotifyIsland={notifyIslandEvent}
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
                onShowMessage={showBanner}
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
                onAddSubjectsBatch={(items: SubjectItem[]) =>
                  setDb((prev) => ({ ...prev, subjects: [...prev.subjects, ...items] }))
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
                onSetAttendanceBatch={(records: AttendanceRecord[]) =>
                  setDb((prev) => {
                    const map = new Map(prev.attendance.map((a) => [a.id, a]));
                    for (const rec of records) map.set(rec.id, rec);
                    return { ...prev, attendance: Array.from(map.values()) };
                  })
                }
                onClearAttendanceForDate={(date: string, studentIds: string[]) =>
                  setDb((prev) => {
                    const idSet = new Set(studentIds);
                    return {
                      ...prev,
                      attendance: prev.attendance.filter(
                        (a) => !(a.date === date && idSet.has(a.studentId))
                      ),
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
                onShowMessage={showBanner}
                onNotifyIsland={notifyIslandEvent}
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
                onRemoveDemoStudents={() => {
                  setDb((prev) => removeDemoStudentsFromDb(prev));
                  showBanner('Legacy sample students removed.');
                }}
                onOpenSubjectsManager={() => {
                  setAcademicsSubTab('subjects');
                  setActiveTab('academics');
                }}
                onOpenMasterSheet={() => setMasterSheetOpen(true)}
                onShowMessage={showBanner}
                onNotifyIsland={notifyIslandEvent}
              />
            )}
          </main>
        </RubberBandContainer>
      </div>

      <BottomDock activeTab={activeTab} onSelectTab={(tab) => navigate(tab)} />

      <NotificationDrawer
        open={notifOpen}
        alerts={alerts}
        onClose={() => setNotifOpen(false)}
        onNavigate={navigate}
        onEnableDeviceAlerts={handleEnableDeviceAlerts}
        permissionStatus={notifPermission}
      />

      {masterSheetOpen && (
        <MasterSheetView
          db={db}
          onClose={() => setMasterSheetOpen(false)}
          onPreviewPdf={(pdf) => setActivePdf(pdf)}
          onNotifyIsland={notifyIslandEvent}
        />
      )}

      <PdfPreviewModal pdf={activePdf} onClose={() => setActivePdf(null)} />
    </div>
  );
}
