import React from 'react';
import { Bell } from 'lucide-react';
import { InstituteBranding } from '../types';
import { DynamicIsland, DynamicIslandTask, EmsAvatar, triggerHaptic } from './EmsUi';

interface TopHeaderProps {
  branding: InstituteBranding;
  alertCount: number;
  islandTask: DynamicIslandTask | null;
  activePeriodText?: string | null;
  onClickActivePeriod?: () => void;
  onOpenNotifications: () => void;
}

export const TopHeader: React.FC<TopHeaderProps> = ({
  branding,
  alertCount,
  islandTask,
  activePeriodText,
  onClickActivePeriod,
  onOpenNotifications,
}) => {
  const isDefaultBrand =
    !branding.name.trim() || branding.name.trim().toUpperCase() === 'EMS';

  return (
    <header className="hero-bleed relative z-20 w-full px-4 pb-3 pt-[max(8px,env(safe-area-inset-top))] sm:px-6">
      <div className="mx-auto max-w-4xl space-y-2">
        <DynamicIsland
          task={islandTask}
          activePeriodText={activePeriodText}
          onClickActivePeriod={onClickActivePeriod}
        />

        <div className="glass-strong flex items-center justify-between gap-2 rounded-[20px] px-3 py-2">
          <div className="flex min-w-0 flex-1 items-center gap-3">
            <EmsAvatar
              name={branding.name || 'EMS'}
              imageUrl={branding.logoDataUrl}
              size="sm"
              isLogo
              useDefaultBrandLogo={isDefaultBrand}
            />
            <div className="min-w-0 flex-1 text-start">
              <h1 className="type-title truncate text-[var(--text)]">
                {branding.name || 'EMS'}
              </h1>
              <p className="type-label truncate text-[var(--muted)]">
                {branding.tagline || 'Education Management System'}
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={() => {
              triggerHaptic('light');
              onOpenNotifications();
            }}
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
        </div>
      </div>
    </header>
  );
};
