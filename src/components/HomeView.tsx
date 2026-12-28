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
    <div className="space-y-5">
      {/* Live KPI Grid */}
      <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
        <button
          type="button"
          onClick={() => onNavigate('students')}
          className="glass-card pressable flex min-h-[90px] flex-col justify-between gap-2 rounded-[22px] p-4 text-left"
        >
          <div className="text-[12px] font-medium leading-snug text-[var(--muted)]">Students</div>
          <div className="tabular-nums text-[20px] font-extrabold leading-tight text-[var(--tone-1)] sm:text-2xl">
            {totalStudents}
          </div>
        </button>

        <button
          type="button"
          onClick={() => onNavigate('academics', 'attendance')}
          className="glass-card pressable flex min-h-[90px] flex-col justify-between gap-2 rounded-[22px] p-4 text-left"
        >
          <div className="text-[12px] font-medium leading-snug text-[var(--muted)]">Attendance Today</div>
          <div className="tabular-nums text-[20px] font-extrabold leading-tight text-[var(--tone-2)] sm:text-2xl">
            {attendancePct}%
          </div>
        </button>

        <button
          type="button"
          onClick={onQuickCollectFee}
          className="glass-card pressable flex min-h-[90px] flex-col justify-between gap-2 rounded-[22px] p-4 text-left"
        >
          <div className="text-[12px] font-medium leading-snug text-[var(--muted)]">Fees Collected</div>
          <div className="tabular-nums break-words text-[18px] font-extrabold leading-tight text-[var(--tone-3)] sm:text-2xl">
            Rs {monthlyCollected.toLocaleString()}
          </div>
        </button>

        <button
          type="button"
          onClick={() => onNavigate('staff')}
          className="glass-card pressable flex min-h-[90px] flex-col justify-between gap-2 rounded-[22px] p-4 text-left"
        >
          <div className="text-[12px] font-medium leading-snug text-[var(--muted)]">Staff</div>
          <div className="tabular-nums text-[20px] font-extrabold leading-tight text-[var(--text)] sm:text-2xl">
            {totalStaff}
          </div>
        </button>
      </div>

      {/* Spacious Quick Actions */}
      <section>
        <h2 className="mb-3 px-0.5 text-[15px] font-bold leading-snug text-[var(--text)]">
          Quick Actions
        </h2>
        <div className="grid grid-cols-2 gap-3 sm:grid-cols-3">
          {quickActions.map(({ label, Icon, onClick }, idx) => {
            const toneClass = idx % 3 === 0 ? 'tone-well-1' : idx % 3 === 1 ? 'tone-well-2' : 'tone-well-3';
            return (
              <button
                key={label}
                type="button"
                onClick={onClick}
                className="glass-card pressable flex min-h-[102px] flex-col items-start justify-between gap-3 rounded-[22px] p-4 text-left"
              >
                <span className={`${toneClass} grid h-10 w-10 shrink-0 place-items-center rounded-[13px]`}>
                  <Icon className="h-5 w-5" />
                </span>
                <span className="text-[13.5px] font-semibold leading-snug text-[var(--text)] sm:text-sm">
                  {label}
                </span>
              </button>
            );
          })}
        </div>
      </section>

      {/* Live Monthly Fee Summary */}
      {totalStudents > 0 ? (
        <section className="glass-card rounded-[22px] p-4 sm:p-5">
          <div className="flex items-center justify-between gap-3">
            <h2 className="text-[15px] font-bold leading-snug text-[var(--text)]">
              Monthly Fee Overview
            </h2>
            <button
              type="button"
              onClick={onQuickCollectFee}
              className="min-h-[36px] shrink-0 rounded-[10px] px-2 text-xs font-bold text-[var(--tone-1)] whitespace-nowrap"
            >
              Open Ledger
            </button>
          </div>
          <div className="mt-3 grid grid-cols-3 gap-3 border-t border-[var(--border)] pt-3.5 text-xs">
            <div className="min-w-0">
              <span className="block text-[11px] font-medium text-[var(--muted)]">Expected</span>
              <div className="tabular-nums mt-1 break-words text-[13px] font-extrabold leading-snug text-[var(--text)] sm:text-sm">
                Rs {monthlyExpected.toLocaleString()}
              </div>
            </div>
            <div className="min-w-0">
              <span className="block text-[11px] font-medium text-[var(--muted)]">Collected</span>
              <div className="tabular-nums mt-1 break-words text-[13px] font-extrabold leading-snug text-[var(--good)] sm:text-sm">
                Rs {monthlyCollected.toLocaleString()}
              </div>
            </div>
            <div className="min-w-0">
              <span className="block text-[11px] font-medium text-[var(--muted)]">Pending</span>
              <div className="tabular-nums mt-1 break-words text-[13px] font-extrabold leading-snug text-[var(--warn)] sm:text-sm">
                {defaultersCount} {defaultersCount === 1 ? 'Student' : 'Students'}
              </div>
            </div>
          </div>
        </section>
      ) : (
        <section className="glass-card rounded-[22px] p-5 text-center sm:p-6">
          <div className="tone-well-1 mx-auto mb-3 grid h-11 w-11 place-items-center rounded-[14px]">
            <GraduationCap className="h-5 w-5" />
          </div>
          <h2 className="text-[15px] font-bold leading-snug text-[var(--text)]">
            Ready for Your Institute
          </h2>
          <p className="mx-auto mt-1.5 max-w-md text-[12.5px] leading-relaxed text-[var(--muted)]">
            100% offline workspace with zero sample data. Start by adding your first student or customizing your institute branding in Settings.
          </p>
        </section>
      )}

      {/* Upcoming Papers / Tests */}
      {upcomingPapers.length > 0 && (
        <section className="glass-card rounded-[22px] p-4 sm:p-5">
          <div className="mb-3 flex items-center justify-between gap-3">
            <h2 className="text-[15px] font-bold leading-snug text-[var(--text)]">Upcoming Papers</h2>
            <button
              type="button"
              onClick={() => onNavigate('academics', 'schedule')}
              className="min-h-[36px] shrink-0 rounded-[10px] px-2 text-xs font-bold text-[var(--accent)] whitespace-nowrap"
            >
              View Schedule
            </button>
          </div>
          <div className="divide-y divide-[var(--border)]">
            {upcomingPapers.map((item) => (
              <div key={item.id} className="flex items-center justify-between gap-3 py-3 text-xs first:pt-1 last:pb-1">
                <div className="min-w-0 flex-1">
                  <p className="truncate text-[13px] font-bold leading-snug text-[var(--text)]">
                    {item.subjectName}
                  </p>
                  <p className="mt-0.5 truncate text-[11.5px] leading-snug text-[var(--muted)]">
                    {item.classLevel} · {item.group} · {item.title}
                  </p>
                </div>
                <div className="shrink-0 text-right font-mono-data text-[12px] text-[var(--accent)]">
                  <div className="font-semibold">{item.date}</div>
                  <div className="mt-0.5 text-[11px] text-[var(--muted)]">{item.time}</div>
                </div>
              </div>
            ))}
          </div>
        </section>
      )}
    </div>
  );
};
