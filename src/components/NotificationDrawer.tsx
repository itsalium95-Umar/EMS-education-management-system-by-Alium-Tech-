import React from 'react';
import { BellOff, X } from 'lucide-react';
import { AcademicsSubTab, NavTab } from '../types';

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

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4"
      role="dialog"
      aria-modal="true"
      aria-label="Notifications"
    >
      <div className="glass-strong flex max-h-[82vh] w-full max-w-md flex-col overflow-hidden rounded-[20px]">
        <div className="flex items-center justify-between gap-3 px-4 py-3">
          <div className="min-w-0 flex-1 text-start">
            <h2 className="truncate text-[18px] font-bold leading-snug text-[var(--text)]">
              Notifications
            </h2>
            <p className="mt-0.5 truncate text-xs text-[var(--muted)]">
              {alerts.length === 0 ? 'All caught up' : `${alerts.length} reminder(s)`}
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close"
            className="pressable grid h-9 w-9 shrink-0 place-items-center rounded-[10px] text-[var(--muted)] hover:text-[var(--text)]"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="ems-divider" />

        <div className="flex-1 overflow-y-auto overscroll-contain p-4">
          {permissionStatus === 'default' && (
            <div className="ems-subtle mb-3 flex items-center justify-between gap-3 rounded-[14px] p-3 text-start">
              <div className="min-w-0">
                <p className="text-xs font-semibold text-[var(--text)]">
                  Browser Alerts
                </p>
                <p className="mt-0.5 text-[11px] leading-snug text-[var(--muted)]">
                  Allow local device notifications for reminders.
                </p>
              </div>
              <button
                type="button"
                onClick={onEnableDeviceAlerts}
                className="glass-cta pressable min-h-[36px] shrink-0 rounded-[10px] px-3 text-xs font-semibold whitespace-nowrap"
              >
                Enable
              </button>
            </div>
          )}

          {alerts.length === 0 ? (
            <div className="flex items-center gap-3 py-2 text-start">
              <BellOff className="h-6 w-6 shrink-0 text-[var(--muted)]" />
              <p className="text-sm text-[var(--muted)]">No pending alerts right now.</p>
            </div>
          ) : (
            <div className="divide-y divide-[var(--border-subtle)]">
              {alerts.map((alert) => (
                <button
                  key={alert.id}
                  type="button"
                  onClick={() => {
                    onNavigate(alert.targetTab, alert.targetSubTab);
                    onClose();
                  }}
                  className="pressable flex w-full flex-col items-start gap-1 rounded-[10px] px-2 py-2.5 text-start hover:bg-[var(--surface-subtle)]"
                >
                  <p className="text-sm font-semibold leading-snug text-[var(--text)]">
                    {alert.title}
                  </p>
                  <p className="text-xs leading-snug text-[var(--muted)]">{alert.detail}</p>
                </button>
              ))}
            </div>
          )}
        </div>

        <div className="ems-divider" />

        <div className="flex justify-end px-4 py-2.5">
          <button
            type="button"
            onClick={onClose}
            className="pressable min-h-[40px] rounded-[12px] px-4 text-xs font-semibold text-[var(--accent)] hover:bg-[var(--surface-subtle)]"
          >
            Close
          </button>
        </div>
      </div>
    </div>
  );
};
