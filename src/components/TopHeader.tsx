import React from 'react';
import { Bell } from 'lucide-react';
import { InstituteBranding } from '../types';
import { EmsAvatar } from './EmsUi';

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
  const isDefaultBrand =
    !branding.name.trim() || branding.name.trim().toUpperCase() === 'EMS';

  return (
    <header className="glass-strong mb-3 flex items-center justify-between gap-3 rounded-[20px] px-3 py-3">
      <div className="flex min-w-0 flex-1 items-center gap-3">
        <EmsAvatar
          name={branding.name || 'EMS'}
          imageUrl={branding.logoDataUrl}
          size="sm"
          isLogo
          useDefaultBrandLogo={isDefaultBrand}
        />
        <div className="min-w-0 flex-1 text-start">
          <h1 className="truncate text-[16px] font-semibold leading-snug text-[var(--text)]">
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
        aria-label="Notifications"
        className="ems-subtle pressable relative grid h-10 w-10 shrink-0 place-items-center rounded-[12px] text-[var(--text)]"
      >
        <Bell className="h-5 w-5" />
        {alertCount > 0 && (
          <span
            aria-label={`${alertCount} reminders`}
            className="absolute right-2 top-2 h-2 w-2 rounded-full"
            style={{ backgroundColor: 'var(--accent)' }}
          />
        )}
      </button>
    </header>
  );
};
