import React from 'react';
import { Bell } from 'lucide-react';
import { InstituteBranding } from '../types';

interface TopHeaderProps {
  branding: InstituteBranding;
  alertCount: number;
  onOpenNotifications: () => void;
}

export const TopHeader: React.FC<TopHeaderProps> = ({
  branding,
  alertCount,
  onOpenNotifications,
}) => {
  const initial = (branding.name || 'E').trim().charAt(0).toUpperCase() || 'E';

  return (
    <header className="glass-dock mb-4 flex items-center justify-between gap-3 rounded-[24px] px-4 py-3">
      <div className="flex min-w-0 flex-1 items-center gap-3">
        {branding.logoDataUrl ? (
          <img
            src={branding.logoDataUrl}
            alt={branding.name || 'Institute Logo'}
            referrerPolicy="no-referrer"
            className="h-11 w-11 shrink-0 rounded-[14px] border border-[var(--border)] object-cover"
          />
        ) : !branding.name || branding.name.trim().toUpperCase() === 'EMS' ? (
          <img
            src="/pwa-192x192.png"
            alt="EMS Logo"
            className="h-11 w-11 shrink-0 rounded-[14px] border border-[var(--border)] object-cover"
          />
        ) : (
          <div className="tone-well-1 grid h-11 w-11 shrink-0 place-items-center rounded-[14px] text-base font-extrabold">
            {initial}
          </div>
        )}
        <div className="min-w-0 flex-1">
          <h1 className="truncate text-[16px] font-bold leading-snug text-[var(--text)]">
            {branding.name || 'EMS'}
          </h1>
          <p className="mt-0.5 truncate text-[12px] leading-snug text-[var(--muted)]">
            {branding.tagline || 'Education Management System'}
          </p>
        </div>
      </div>

      <button
        type="button"
        onClick={onOpenNotifications}
        aria-label="Open Notification Center"
        className="glass-strong pressable relative grid h-11 w-11 shrink-0 place-items-center rounded-[14px] text-[var(--text)]"
      >
        <Bell className="h-5 w-5" />
        {alertCount > 0 && (
          <span className="glass-cta tabular-nums absolute -right-1 -top-1 grid min-h-[19px] min-w-[19px] place-items-center rounded-full px-1 text-[10px] font-bold leading-none">
            {alertCount > 99 ? '99+' : alertCount}
          </span>
        )}
      </button>
    </header>
  );
};
