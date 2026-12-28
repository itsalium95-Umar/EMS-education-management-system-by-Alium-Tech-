import React from 'react';
import {
  CalendarCheck,
  CalendarDays,
  FileSpreadsheet,
  GraduationCap,
  Plus,
  UserPlus,
  Wallet,
} from 'lucide-react';
import {
  AcademicsSubTab,
  EMSDatabase,
  NavTab,
  getCurrentMonthISO,
  getTodayISO,
} from '../types';

interface HomeViewProps {
  db: EMSDatabase;
  onNavigate: (tab: NavTab, subTab?: AcademicsSubTab) => void;
  onQuickAddStudent: () => void;
  onQuickCollectFee: () => void;
  onQuickAddStaff: () => void;
}

export const HomeView: React.FC<HomeViewProps> = ({
  db,
  onNavigate,
  onQuickAddStudent,
  onQuickCollectFee,
  onQuickAddStaff,
}) => {
  const today = getTodayISO();
  const currentMonth = getCurrentMonthISO();

  const totalStudents = db.students.length;
  const totalStaff = db.staff.length;

  const todayAttendance = db.attendance.filter((a) => a.date === today);
  const presentToday = todayAttendance.filter((a) => a.status === 'P' || a.status === 'L').length;
  const attendancePct =
    totalStudents > 0 && todayAttendance.length > 0
      ? Math.round((presentToday / totalStudents) * 100)
      : 0;

  const monthlyCollected = db.fees
    .filter((f) => f.month === currentMonth)
    .reduce((sum, f) => sum + f.amount, 0);

  const monthlyExpected = db.students.reduce((sum, s) => sum + (s.monthlyFee || 0), 0);
  const paidStudentIds = new Set(
    db.fees.filter((f) => f.month === currentMonth).map((f) => f.studentId)
  );
  const defaultersCount = db.students.filter(
    (s) => s.monthlyFee > 0 && !paidStudentIds.has(s.id)
  ).length;

  const upcomingPapers = db.schedule
    .filter((item) => item.date >= today)
    .sort((a, b) => a.date.localeCompare(b.date))
    .slice(0, 3);

  const quickActions: Array<{
    label: string;
    Icon: React.FC<{ className?: string }>;
    onClick: () => void;
  }> = [
    { label: 'Add Student', Icon: Plus, onClick: onQuickAddStudent },
    {
      label: 'Attendance',
      Icon: CalendarCheck,
      onClick: () => onNavigate('academics', 'attendance'),
    },
    { label: 'Collect Fee', Icon: Wallet, onClick: onQuickCollectFee },
    {
      label: 'Report Card',
      Icon: FileSpreadsheet,
      onClick: () => onNavigate('academics', 'reportCard'),
    },
    { label: 'Add Staff', Icon: UserPlus, onClick: onQuickAddStaff },
    {
      label: 'Date Sheet',
      Icon: CalendarDays,
      onClick: () => onNavigate('academics', 'schedule'),
    },
  ];

  return (
    <div className="space-y-4">
      {/* Live KPI Grid */}
      <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
        <button
          type="button"
          onClick={() => onNavigate('students')}
          className="glass-card pressable rounded-[20px] p-4 text-left"
        >
          <div className="text-xs font-medium text-[var(--muted)]">Students</div>
          <div className="tabular-nums mt-1 text-xl font-extrabold text-[var(--text)] sm:text-2xl">
            {totalStudents}
          </div>
        </button>

        <button
          type="button"
          onClick={() => onNavigate('academics', 'attendance')}
          className="glass-card pressable rounded-[20px] p-4 text-left"
        >
          <div className="text-xs font-medium text-[var(--muted)]">Attendance Today</div>
          <div className="tabular-nums mt-1 text-xl font-extrabold text-[var(--text)] sm:text-2xl">
            {attendancePct}%
          </div>
        </button>

        <button
          type="button"
          onClick={onQuickCollectFee}
          className="glass-card pressable rounded-[20px] p-4 text-left"
        >
          <div className="text-xs font-medium text-[var(--muted)]">Fees Collected</div>
          <div className="tabular-nums mt-1 truncate text-xl font-extrabold text-[var(--text)] sm:text-2xl">
            Rs {monthlyCollected.toLocaleString()}
          </div>
        </button>

        <button
          type="button"
          onClick={() => onNavigate('staff')}
          className="glass-card pressable rounded-[20px] p-4 text-left"
        >
          <div className="text-xs font-medium text-[var(--muted)]">Staff</div>
          <div className="tabular-nums mt-1 text-xl font-extrabold text-[var(--text)] sm:text-2xl">
            {totalStaff}
          </div>
        </button>
      </div>

      {/* Spacious 2-Column Quick Actions */}
      <section>
        <h2 className="mb-3 text-[15px] font-bold text-[var(--text)]">Quick Actions</h2>
        <div className="grid grid-cols-2 gap-3 sm:grid-cols-3">
          {quickActions.map(({ label, Icon, onClick }) => (
            <button
              key={label}
              type="button"
              onClick={onClick}
              className="glass-card pressable flex min-h-[96px] flex-col items-start justify-center gap-2.5 rounded-[20px] p-4 text-left"
            >
              <span
                className="grid h-10 w-10 place-items-center rounded-[12px]"
                style={{ background: 'var(--accent)', color: 'var(--accent-ink)' }}
              >
                <Icon className="h-5 w-5" />
              </span>
              <span className="text-sm font-semibold leading-tight text-[var(--text)]">
                {label}
              </span>
            </button>
          ))}
        </div>
      </section>

      {/* Live Monthly Fee Summary (Only shown when students exist) */}
      {totalStudents > 0 ? (
        <section className="glass-card rounded-[20px] p-4">
          <div className="flex items-center justify-between gap-2">
            <h2 className="text-[15px] font-bold text-[var(--text)]">Monthly Fee Overview</h2>
            <button
              type="button"
              onClick={onQuickCollectFee}
              className="text-xs font-semibold text-[var(--accent)]"
            >
              Open Ledger
            </button>
          </div>
          <div className="mt-3 grid grid-cols-3 gap-2 text-xs">
            <div>
              <span className="text-[var(--muted)]">Expected</span>
              <div className="tabular-nums mt-0.5 font-bold text-[var(--text)]">
                Rs {monthlyExpected.toLocaleString()}
              </div>
            </div>
            <div>
              <span className="text-[var(--muted)]">Collected</span>
              <div className="tabular-nums mt-0.5 font-bold text-[var(--good)]">
                Rs {monthlyCollected.toLocaleString()}
              </div>
            </div>
            <div>
              <span className="text-[var(--muted)]">Pending</span>
              <div className="tabular-nums mt-0.5 font-bold text-[var(--warn)]">
                {defaultersCount} {defaultersCount === 1 ? 'Student' : 'Students'}
              </div>
            </div>
          </div>
        </section>
      ) : (
        <section className="glass-card rounded-[20px] p-5 text-center">
          <div
            className="mx-auto mb-3 grid h-11 w-11 place-items-center rounded-[14px]"
            style={{ background: 'var(--accent)', color: 'var(--accent-ink)' }}
          >
            <GraduationCap className="h-5 w-5" />
          </div>
          <h2 className="text-[15px] font-bold text-[var(--text)]">Ready for Your Institute</h2>
          <p className="mt-1 text-xs text-[var(--muted)]">
            100% offline workspace with zero sample data. Start by adding your first student or customizing your institute branding in Settings.
          </p>
        </section>
      )}

      {/* Upcoming Papers / Tests */}
      {upcomingPapers.length > 0 && (
        <section className="glass-card rounded-[20px] p-4">
          <div className="mb-2.5 flex items-center justify-between">
            <h2 className="text-[15px] font-bold text-[var(--text)]">Upcoming Papers</h2>
            <button
              type="button"
              onClick={() => onNavigate('academics', 'schedule')}
              className="text-xs font-semibold text-[var(--accent)]"
            >
              View Schedule
            </button>
          </div>
          <div className="divide-y divide-[var(--border)]">
            {upcomingPapers.map((item) => (
              <div key={item.id} className="flex items-center justify-between gap-2 py-2.5 text-xs">
                <div className="min-w-0">
                  <p className="truncate font-semibold text-[var(--text)]">{item.subjectName}</p>
                  <p className="truncate text-[var(--muted)]">
                    {item.classLevel} · {item.group} · {item.title}
                  </p>
                </div>
                <div className="shrink-0 text-right font-mono-data text-[var(--accent)]">
                  <div>{item.date}</div>
                  <div className="text-[11px] text-[var(--muted)]">{item.time}</div>
                </div>
              </div>
            ))}
          </div>
        </section>
      )}
    </div>
  );
};
