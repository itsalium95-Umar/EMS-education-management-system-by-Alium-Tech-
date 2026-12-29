import React from 'react';
import {
  BadgeCheck,
  CalendarDays,
  CheckSquare,
  FileText,
  GraduationCap,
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
import { EmptyState, SectionHeader } from './EmsUi';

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

  const upcomingPapers = db.schedule
    .filter((item) => item.date >= today)
    .sort((a, b) => a.date.localeCompare(b.date))
    .slice(0, 3);

  const quickActions: Array<{
    label: string;
    Icon: React.FC<{ className?: string }>;
    onClick: () => void;
  }> = [
    { label: 'Add Student', Icon: UserPlus, onClick: onQuickAddStudent },
    {
      label: 'Attendance',
      Icon: CheckSquare,
      onClick: () => onNavigate('academics', 'attendance'),
    },
    { label: 'Collect Fee', Icon: Wallet, onClick: onQuickCollectFee },
    {
      label: 'Report Card',
      Icon: FileText,
      onClick: () => onNavigate('academics', 'reportCard'),
    },
    { label: 'Add Staff', Icon: BadgeCheck, onClick: onQuickAddStaff },
    {
      label: 'Date Sheet',
      Icon: CalendarDays,
      onClick: () => onNavigate('academics', 'schedule'),
    },
  ];

  return (
    <div className="space-y-4">
      <SectionHeader title="Overview" />

      {/* Unified 2x2 Summary Surface matching Android HomeScreen.kt */}
      <div className="glass-card overflow-hidden rounded-[20px]">
        <div className="grid grid-cols-2 divide-x divide-[var(--border-subtle)]">
          <button
            type="button"
            onClick={() => onNavigate('students')}
            className="pressable flex min-h-[92px] flex-col items-start justify-between p-4 text-start hover:bg-[var(--surface-subtle)]"
          >
            <span className="line-clamp-2 text-xs leading-snug text-[var(--muted)]">Students</span>
            <span className="tabular-nums mt-2 text-[18px] font-bold leading-tight text-[var(--accent)]">
              {totalStudents}
            </span>
          </button>

          <button
            type="button"
            onClick={() => onNavigate('academics', 'attendance')}
            className="pressable flex min-h-[92px] flex-col items-start justify-between p-4 text-start hover:bg-[var(--surface-subtle)]"
          >
            <span className="line-clamp-2 text-xs leading-snug text-[var(--muted)]">
              Attendance Today
            </span>
            <span className="tabular-nums mt-2 text-[18px] font-bold leading-tight text-[var(--text)]">
              {attendancePct}%
            </span>
          </button>
        </div>

        <div className="ems-divider" />

        <div className="grid grid-cols-2 divide-x divide-[var(--border-subtle)]">
          <button
            type="button"
            onClick={onQuickCollectFee}
            className="pressable flex min-h-[92px] flex-col items-start justify-between p-4 text-start hover:bg-[var(--surface-subtle)]"
          >
            <span className="line-clamp-2 text-xs leading-snug text-[var(--muted)]">
              Fees This Month
            </span>
            <span className="tabular-nums mt-2 text-[18px] font-bold leading-tight text-[var(--good)]">
              Rs {monthlyCollected.toLocaleString()}
            </span>
          </button>

          <button
            type="button"
            onClick={() => onNavigate('staff')}
            className="pressable flex min-h-[92px] flex-col items-start justify-between p-4 text-start hover:bg-[var(--surface-subtle)]"
          >
            <span className="line-clamp-2 text-xs leading-snug text-[var(--muted)]">Staff</span>
            <span className="tabular-nums mt-2 text-[18px] font-bold leading-tight text-[var(--text)]">
              {totalStaff}
            </span>
          </button>
        </div>
      </div>

      <SectionHeader title="Quick Actions" />

      {/* Clean 2-Column Centered Action Grid matching Android HomeScreen.kt */}
      <div className="glass-card overflow-hidden rounded-[20px]">
        {[0, 2, 4].map((startIdx, rowIdx) => (
          <React.Fragment key={startIdx}>
            {rowIdx > 0 && <div className="ems-divider" />}
            <div className="grid grid-cols-2 divide-x divide-[var(--border-subtle)]">
              {quickActions.slice(startIdx, startIdx + 2).map(({ label, Icon, onClick }) => (
                <button
                  key={label}
                  type="button"
                  onClick={onClick}
                  className="pressable flex min-h-[92px] flex-col items-center justify-center gap-2 px-3 py-4 text-center hover:bg-[var(--surface-subtle)]"
                >
                  <span
                    className="grid h-10 w-10 shrink-0 place-items-center rounded-[12px]"
                    style={{
                      background: 'var(--accent-container)',
                      color: 'var(--accent)',
                    }}
                  >
                    <Icon className="h-5 w-5" />
                  </span>
                  <span className="line-clamp-2 w-full text-[13px] font-semibold leading-snug text-[var(--text)]">
                    {label}
                  </span>
                </button>
              ))}
            </div>
          </React.Fragment>
        ))}
      </div>

      {totalStudents === 0 && (
        <EmptyState
          Icon={GraduationCap}
          title="No students enrolled yet"
          subtitle="Add your first student to start tracking attendance, fee receipts, and exam results."
          actionLabel="Enroll Student"
          onAction={onQuickAddStudent}
        />
      )}

      {upcomingPapers.length > 0 && (
        <section className="space-y-2">
          <SectionHeader
            title="Upcoming Papers"
            trailing="View Schedule"
            onTrailingClick={() => onNavigate('academics', 'schedule')}
          />
          <div className="glass-card divide-y divide-[var(--border-subtle)] rounded-[20px] px-4">
            {upcomingPapers.map((item) => (
              <div
                key={item.id}
                className="flex items-center justify-between gap-3 py-3 text-start text-xs"
              >
                <div className="min-w-0 flex-1">
                  <p className="truncate text-sm font-semibold text-[var(--text)]">
                    {item.subjectName}
                  </p>
                  <p className="mt-0.5 truncate text-xs text-[var(--muted)]">
                    {item.classLevel} · {item.group} · {item.title}
                  </p>
                </div>
                <div className="shrink-0 text-end font-mono-data text-xs text-[var(--accent)]">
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
