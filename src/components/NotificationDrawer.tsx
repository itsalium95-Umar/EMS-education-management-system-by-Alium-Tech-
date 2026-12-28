import React from 'react';
import { BellRing, CalendarClock, CheckCircle2, CreditCard, Users, X } from 'lucide-react';
import { NavTab, AcademicsSubTab } from '../types';

export interface OfflineAlertItem {
  id: string;
  category: 'fee' | 'paper' | 'attendance' | 'payroll';
  title: string;
  detail: string;
  targetTab: NavTab;
  targetSubTab?: AcademicsSubTab;
}

interface NotificationDrawerProps {
  open: boolean;
  alerts: OfflineAlertItem[];
  onClose: () => void;
  onNavigate: (tab: NavTab, subTab?: AcademicsSubTab) => void;
  onEnableDeviceAlerts: () => void;
  permissionStatus: string;
}

export const NotificationDrawer: React.FC<NotificationDrawerProps> = ({
  open,
  alerts,
  onClose,
  onNavigate,
  onEnableDeviceAlerts,
  permissionStatus,
}) => {
  if (!open) return null;

  const iconFor = (cat: OfflineAlertItem['category']) => {
    switch (cat) {
      case 'fee':
        return <CreditCard className="h-4 w-4 text-[var(--warn)]" />;
      case 'paper':
        return <CalendarClock className="h-4 w-4 text-[var(--accent)]" />;
      case 'attendance':
        return <CheckCircle2 className="h-4 w-4 text-[var(--good)]" />;
      case 'payroll':
        return <Users className="h-4 w-4 text-[var(--warn)]" />;
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-black/70 p-0 sm:items-center sm:p-4"
      role="dialog"
      aria-modal="true"
      aria-label="Notification Center"
    >
      <div className="glass-strong flex max-h-[84vh] w-full max-w-lg flex-col overflow-hidden rounded-t-[24px] sm:rounded-[24px]">
        <div className="flex items-center justify-between border-b border-[var(--border)] px-4 py-3.5">
          <div className="flex items-center gap-2.5">
            <BellRing className="h-5 w-5 text-[var(--accent)]" />
            <div>
              <h2 className="text-sm font-bold text-[var(--text)]">Notification Center</h2>
              <p className="text-xs text-[var(--muted)]">
                Offline reminders from your local EMS records
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close Notification Center"
            className="glass-card pressable grid h-10 w-10 place-items-center rounded-[12px] text-[var(--text)]"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="flex-1 space-y-3 overflow-y-auto overscroll-contain p-4 pb-[max(18px,env(safe-area-inset-bottom))]">
          {permissionStatus !== 'granted' && (
            <div className="glass-card flex items-center justify-between gap-3 rounded-[20px] p-3.5">
              <div className="min-w-0">
                <p className="text-xs font-semibold text-[var(--text)]">
                  Device Notification Permission
                </p>
                <p className="mt-0.5 text-[11px] leading-snug text-[var(--muted)]">
                  Allow offline browser alerts for fees, attendance & tests.
                </p>
              </div>
              <button
                type="button"
                onClick={onEnableDeviceAlerts}
                className="glass-cta pressable min-h-[40px] shrink-0 rounded-[12px] px-3.5 text-xs font-bold whitespace-nowrap"
              >
                Enable
              </button>
            </div>
          )}

          {alerts.length === 0 ? (
            <div className="glass-card rounded-[22px] px-4 py-8 text-center">
              <p className="text-sm font-semibold text-[var(--text)]">All Caught Up</p>
              <p className="mt-1 text-xs text-[var(--muted)]">
                No pending fee, attendance, exam, or payroll alerts right now.
              </p>
            </div>
          ) : (
            alerts.map((alert) => (
              <button
                key={alert.id}
                type="button"
                onClick={() => {
                  onNavigate(alert.targetTab, alert.targetSubTab);
                  onClose();
                }}
                className="glass-card pressable flex w-full items-start gap-3 rounded-[20px] p-4 text-left"
              >
                <div className="glass-strong grid h-10 w-10 shrink-0 place-items-center rounded-[12px]">
                  {iconFor(alert.category)}
                </div>
                <div className="min-w-0 flex-1">
                  <p className="text-sm font-semibold text-[var(--text)]">{alert.title}</p>
                  <p className="mt-0.5 text-xs leading-snug text-[var(--muted)]">{alert.detail}</p>
                </div>
              </button>
            ))
          )}
        </div>
      </div>
    </div>
  );
};
