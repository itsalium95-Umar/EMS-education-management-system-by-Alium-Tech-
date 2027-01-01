import React from 'react';
import {
  AlertCircle,
  BadgeCheck,
  CalendarDays,
  CheckSquare,
  FileText,
  GraduationCap,
  TrendingUp,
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
import { EmptyState, SectionHeader, triggerHaptic } from './EmsUi';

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

  const expectedFees = db.students.reduce((sum, s) => sum + (s.monthlyFee || 0), 0);
  const monthlyCollected = db.fees
    .filter((f) => f.month === currentMonth)
    .reduce((sum, f) => sum + f.amount, 0);
  const pendingFees = Math.max(0, expectedFees - monthlyCollected);

  const paidStudentIds = new Set(
    db.fees.filter((f) => f.month === currentMonth).map((f) => f.studentId)
  );
  const pendingFeeStudents = db.students.filter(
    (s) => s.monthlyFee > 0 && !paidStudentIds.has(s.id)
  ).length;

  const showPendingFeeSpotlight = totalStudents > 0 && todayAttendance.length > 0 && pendingFees > 0;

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
      label: 'Report Cards',
      Icon: FileText,
      onClick: () => onNavigate('academics', 'reportCard'),
    },
    { label: 'Add Staff', Icon: BadgeCheck, onClick: onQuickAddStaff },
    {
      label: 'Date Sheets',
      Icon: CalendarDays,
      onClick: () => onNavigate('academics', 'schedule'),
    },
  ];

  return (
    <div className="space-y-4">
      {/* 1. VISUAL HIERARCHY: Top Critical Spotlight Card */}
      <button
        type="button"
        onClick={() => {
          triggerHaptic('light');
          if (showPendingFeeSpotlight) {
            onQuickCollectFee();
          } else {
            onNavigate('academics', 'attendance');
          }
        }}
        className="glass-spotlight pressable block w-full rounded-[20px] p-4 text-start"
      >
        <div className="flex items-start justify-between gap-4">
          <div className="min-w-0 flex-1 space-y-2">
            <div className="flex items-center gap-2">
              {showPendingFeeSpotlight ? (
                <AlertCircle className="h-4 w-4 shrink-0 text-[var(--warn)]" />
              ) : (
                <TrendingUp className="h-4 w-4 shrink-0 text-[var(--accent)]" />
              )}
              <span className="type-label uppercase tracking-wide text-[var(--accent)]">
                {showPendingFeeSpotlight ? 'Pending Monthly Fees' : "Today's Attendance"}
              </span>
            </div>

            <div className="type-display tabular-nums text-[var(--text)]">
              {showPendingFeeSpotlight
                ? `Rs ${pendingFees.toLocaleString()}`
                : totalStudents > 0
                  ? `${attendancePct}%`
                  : 'Ready'}
            </div>

            <p className="type-body text-[var(--muted)]">
              {showPendingFeeSpotlight
                ? `${pendingFeeStudents} student(s) have unpaid dues this month · Tap to collect`
                : totalStudents > 0
                  ? todayAttendance.length > 0
                    ? `${presentToday} of ${totalStudents} present today · Pending fees Rs ${pendingFees.toLocaleString()}`
                    : `${totalStudents} enrolled students · Tap to mark today's attendance`
                  : 'Enroll your first student to activate live attendance & fee analytics'}
            </p>
          </div>

          <span
            className="type-label shrink-0 rounded-[12px] border px-3 py-2 text-[var(--accent)]"
            style={{
              backgroundColor: 'var(--accent-container)',
              borderColor: 'var(--border)',
            }}
          >
            {showPendingFeeSpotlight ? 'Ledger' : 'Mark'}
          </span>
        </div>
      </button>

      {/* 2. LAYERED SECONDARY GLASS STATS STRIP */}
      <div className="glass-card grid grid-cols-3 divide-x divide-[var(--border-subtle)] overflow-hidden rounded-[20px]">
        <button
          type="button"
          onClick={() => {
            triggerHaptic('light');
            onNavigate('students');
          }}
          className="pressable flex min-h-[88px] flex-col items-start justify-between p-4 text-start hover:bg-[var(--surface-subtle)]"
        >
          <span className="type-label text-[var(--muted)]">Students</span>
          <span className="type-title tabular-nums text-[var(--accent)]">{totalStudents}</span>
        </button>

        <button
          type="button"
          onClick={() => {
            triggerHaptic('light');
            onQuickCollectFee();
          }}
          className="pressable flex min-h-[88px] flex-col items-start justify-between p-4 text-start hover:bg-[var(--surface-subtle)]"
        >
          <span className="type-label text-[var(--muted)]">Collected</span>
          <span className="type-title tabular-nums truncate w-full text-[var(--good)]">
            Rs {monthlyCollected.toLocaleString()}
          </span>
        </button>

        <button
          type="button"
          onClick={() => {
            triggerHaptic('light');
            onNavigate('staff');
          }}
          className="pressable flex min-h-[88px] flex-col items-start justify-between p-4 text-start hover:bg-[var(--surface-subtle)]"
        >
          <span className="type-label text-[var(--muted)]">Staff</span>
          <span className="type-title tabular-nums text-[var(--text)]">{totalStaff}</span>
        </button>
      </div>

      {/* 3. SPACIOUS TWO-COLUMN ACTION GRID */}
      <SectionHeader title="Quick Actions" />

      <div className="grid grid-cols-2 gap-4">
        {quickActions.map(({ label, Icon, onClick }) => (
          <button
            key={label}
            type="button"
            onClick={() => {
              triggerHaptic('light');
              onClick();
            }}
            className="glass-card pressable flex min-h-[104px] flex-col items-center justify-center gap-2 rounded-[20px] p-4 text-center hover:bg-[var(--surface-subtle)]"
          >
            <span
              className="grid h-11 w-11 shrink-0 place-items-center rounded-[14px] border border-[var(--border-subtle)]"
              style={{
                background: 'var(--accent-container)',
                color: 'var(--accent)',
              }}
            >
              <Icon className="h-5 w-5" />
            </span>
            <span className="type-body line-clamp-2 w-full font-semibold text-[var(--text)]">
              {label}
            </span>
          </button>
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
                className="flex items-center justify-between gap-4 py-4 text-start"
              >
                <div className="min-w-0 flex-1">
                  <p className="type-body truncate font-semibold text-[var(--text)]">
                    {item.subjectName}
                  </p>
                  <p className="type-label mt-1 truncate text-[var(--muted)]">
                    {item.classLevel} · {item.group} · {item.title}
                  </p>
                </div>
                <div className="shrink-0 text-end font-mono-data">
                  <div className="type-label text-[var(--accent)]">{item.date}</div>
                  <div className="type-label mt-1 text-[var(--muted)]">{item.time}</div>
                </div>
              </div>
            ))}
          </div>
        </section>
      )}
    </div>
  );
};
