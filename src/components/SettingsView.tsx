import React, { useEffect, useRef, useState } from 'react';
import { ChevronRight, FileSpreadsheet, Smartphone, Trash2, Upload } from 'lucide-react';
import {
  AppSettings,
  BOARD_SYSTEMS,
  EMSDatabase,
  EducationSystem,
  ThemeSkin,
  getSystemLabel,
} from '../types';
import { exportBackupJson, parseBackupJson } from '../db/storage';
import { isDemoStudentId } from '../db/demoData';
import { usePWAInstall } from '../hooks/usePWAInstall';
import { compressImageFile, downloadBlob } from '../utils/share';
import {
  ConfirmDialog,
  EmsAvatar,
  SectionHeader,
  SegmentedControl,
  SquashSwitch,
  triggerHaptic,
} from './EmsUi';

interface SettingsViewProps {
  db: EMSDatabase;
  onUpdateSettings: (updater: (prev: AppSettings) => AppSettings) => void;
  onRestoreBackup: (restored: EMSDatabase) => void;
  onResetAll: () => void;
  onRemoveDemoStudents: () => void;
  onOpenSubjectsManager: () => void;
  onOpenMasterSheet: () => void;
  onShowMessage: (msg: string) => void;
  onNotifyIsland?: (runningLabel: string, completedLabel: string) => void;
}

const SKINS: Array<{
  id: ThemeSkin;
  label: string;
  base: string;
  tones: [string, string, string];
}> = [
  { id: 'amoled', label: 'Pure AMOLED Black', base: '#000000', tones: ['#38bdf8', '#818cf8', '#0ea5e9'] },
  { id: 'navy', label: 'Deep Navy Academic', base: '#061022', tones: ['#60a5fa', '#38bdf8', '#a78bfa'] },
  { id: 'daylight', label: 'Arctic Daylight', base: '#f1f5f9', tones: ['#0284c7', '#4f46e5', '#0d9488'] },
  { id: 'emerald', label: 'Emerald Slate', base: '#03120f', tones: ['#34d399', '#2dd4bf', '#a3e635'] },
];

export const SettingsView: React.FC<SettingsViewProps> = ({
  db,
  onUpdateSettings,
  onRestoreBackup,
  onResetAll,
  onRemoveDemoStudents,
  onOpenSubjectsManager,
  onOpenMasterSheet,
  onShowMessage,
  onNotifyIsland,
}) => {
  const { settings } = db;
  const demoCount = db.students.filter((s) => isDemoStudentId(s.id)).length;
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const [confirmResetOpen, setConfirmResetOpen] = useState(false);
  const [confirmRestoreOpen, setConfirmRestoreOpen] = useState(false);
  const { isInstallable, isInstalled, isIOS, install } = usePWAInstall();
  const [showIOSGuide, setShowIOSGuide] = useState(false);

  const [instName, setInstName] = useState(settings.branding.name);
  const [instTag, setInstTag] = useState(settings.branding.tagline);
  const [instPhone, setInstPhone] = useState(settings.branding.phone);
  const [instAddr, setInstAddr] = useState(settings.branding.address);

  useEffect(() => {
    setInstName(settings.branding.name);
    setInstTag(settings.branding.tagline);
    setInstPhone(settings.branding.phone);
    setInstAddr(settings.branding.address);
  }, [
    settings.branding.name,
    settings.branding.tagline,
    settings.branding.phone,
    settings.branding.address,
  ]);

  const activeSkinLabel =
    SKINS.find((s) => s.id === settings.theme)?.label || 'Pure AMOLED Black';

  const handleLogoUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const dataUrl = await compressImageFile(file, 256);
      onUpdateSettings((prev) => ({
        ...prev,
        branding: { ...prev.branding, logoDataUrl: dataUrl },
      }));
      triggerHaptic('confirm');
      onShowMessage('Institute logo updated.');
    } catch {
      onShowMessage('Could not load selected image.');
    }
  };

  const handleSaveProfile = (e: React.FormEvent) => {
    e.preventDefault();
    onUpdateSettings((prev) => ({
      ...prev,
      branding: {
        ...prev.branding,
        name: instName.trim() || 'EMS',
        tagline: instTag.trim() || 'Education Management System',
        phone: instPhone.trim(),
        address: instAddr.trim(),
      },
    }));
    triggerHaptic('confirm');
    onShowMessage('Institute profile saved.');
  };

  const handleCreateBackup = () => {
    onNotifyIsland?.('Exporting backup…', 'Backup exported');
    const { filename, content } = exportBackupJson(db);
    const blob = new Blob([content], { type: 'application/json' });
    downloadBlob(blob, filename);
    triggerHaptic('confirm');
    onShowMessage(`Backup exported: ${filename}`);
  };

  const handleRestoreFile = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    try {
      onNotifyIsland?.('Restoring backup…', 'Backup restored');
      const text = await file.text();
      const restored = parseBackupJson(text);
      onRestoreBackup(restored);
      triggerHaptic('confirm');
      onShowMessage(
        `Restored ${restored.students.length} students & ${restored.staff.length} staff.`
      );
    } catch (err) {
      onShowMessage((err as Error)?.message || 'Invalid backup file.');
    }
  };

  return (
    <div className="space-y-4">
      {/* 1. Appearance (4 Liquid Glass Skins with AMOLED Black primary) */}
      <section className="space-y-2">
        <SectionHeader title="Appearance" trailing={activeSkinLabel} />
        <div className="glass-card grid grid-cols-2 gap-4 rounded-[20px] p-4">
          {SKINS.map((skin) => {
            const active = settings.theme === skin.id;
            return (
              <button
                key={skin.id}
                type="button"
                role="radio"
                aria-checked={active}
                onClick={() => {
                  triggerHaptic('light');
                  onUpdateSettings((prev) => ({
                    ...prev,
                    theme: skin.id,
                  }));
                }}
                className="pressable flex min-h-[88px] flex-col justify-between gap-2 rounded-[16px] p-4 text-start text-[var(--text)]"
                style={{
                  backgroundColor: active ? 'var(--accent-container)' : 'var(--surface-subtle)',
                  border: active
                    ? '1.5px solid var(--accent)'
                    : '1px solid var(--border-subtle)',
                }}
              >
                <div className="flex w-full items-center justify-between gap-2">
                  <span
                    className="h-4 w-4 shrink-0 rounded-full border border-[var(--border)]"
                    style={{ background: skin.base }}
                  />
                  <div className="flex items-center gap-1">
                    {skin.tones.map((tone) => (
                      <span
                        key={tone}
                        className="h-2.5 w-2.5 rounded-full"
                        style={{ background: tone }}
                      />
                    ))}
                  </div>
                </div>
                <span className="type-label line-clamp-2 text-[var(--text)]">{skin.label}</span>
              </button>
            );
          })}
        </div>
      </section>

      {/* 2. Institute Profile */}
      <section className="space-y-2">
        <SectionHeader title="Institute Profile" />
        <form
          onSubmit={handleSaveProfile}
          className="glass-card space-y-4 rounded-[20px] p-4 text-start"
        >
          <div className="flex items-center gap-4">
            <EmsAvatar
              name={settings.branding.name || 'EMS'}
              imageUrl={settings.branding.logoDataUrl}
              size="lg"
              isLogo
              useDefaultBrandLogo={!settings.branding.logoDataUrl}
            />
            <div className="min-w-0 flex-1 space-y-1">
              <p className="type-body font-semibold text-[var(--text)]">Institute Logo</p>
              <p className="type-label text-[var(--muted)]">
                Shown on top bar, PDF receipts, and report cards.
              </p>
            </div>
            <div className="flex shrink-0 flex-col items-end gap-2 sm:flex-row sm:items-center">
              <label className="pressable type-label inline-flex min-h-[40px] cursor-pointer items-center gap-2 rounded-[12px] border border-[var(--border)] px-3 text-[var(--accent)] hover:bg-[var(--surface-subtle)]">
                <Upload className="h-4 w-4 shrink-0" />
                <span>{settings.branding.logoDataUrl ? 'Change' : 'Upload'}</span>
                <input
                  type="file"
                  accept="image/*"
                  onChange={handleLogoUpload}
                  className="hidden"
                />
              </label>
              {settings.branding.logoDataUrl && (
                <button
                  type="button"
                  onClick={() => {
                    onUpdateSettings((prev) => ({
                      ...prev,
                      branding: { ...prev.branding, logoDataUrl: '' },
                    }));
                    onShowMessage('Custom logo removed.');
                  }}
                  className="pressable type-label min-h-[40px] rounded-[12px] px-2.5 text-[var(--bad)]"
                >
                  Remove
                </button>
              )}
            </div>
          </div>

          <div className="ems-divider" />

          <div>
            <label className="type-label mb-2 block text-[var(--muted)]">
              Institute Name
            </label>
            <input
              type="text"
              value={instName}
              onChange={(e) => setInstName(e.target.value)}
              placeholder="EMS"
              className="glass-input"
            />
          </div>
          <div>
            <label className="type-label mb-2 block text-[var(--muted)]">
              Tagline
            </label>
            <input
              type="text"
              value={instTag}
              onChange={(e) => setInstTag(e.target.value)}
              placeholder="Education Management System"
              className="glass-input"
            />
          </div>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label className="type-label mb-2 block text-[var(--muted)]">
                Contact Phone
              </label>
              <input
                type="tel"
                value={instPhone}
                onChange={(e) => setInstPhone(e.target.value)}
                placeholder="Institute phone"
                className="glass-input"
              />
            </div>
            <div>
              <label className="type-label mb-2 block text-[var(--muted)]">
                Address
              </label>
              <input
                type="text"
                value={instAddr}
                onChange={(e) => setInstAddr(e.target.value)}
                placeholder="Institute address"
                className="glass-input"
              />
            </div>
          </div>

          <button
            type="submit"
            className="glass-cta pressable type-body min-h-[48px] w-full rounded-[16px] font-semibold"
          >
            Save Profile
          </button>
        </form>
      </section>

      {/* 3. Academic System */}
      <section className="space-y-2">
        <SectionHeader title="Academic System" trailing={getSystemLabel(settings.defaultSystem)} />
        <div className="glass-card space-y-4 rounded-[20px] p-4">
          <SegmentedControl
            options={BOARD_SYSTEMS.map((b) => ({ id: b.id, label: b.compactLabel }))}
            selectedId={settings.defaultSystem}
            onSelect={(id) => {
              const sys = id as EducationSystem;
              onUpdateSettings((prev) => ({ ...prev, defaultSystem: sys }));
              onShowMessage(`Default system set to ${getSystemLabel(sys)}.`);
            }}
          />

          <div className="ems-divider" />

          <button
            type="button"
            onClick={() => {
              triggerHaptic('light');
              onOpenSubjectsManager();
            }}
            className="pressable flex min-h-[48px] w-full items-center justify-between gap-4 rounded-[12px] px-2 py-2 text-start hover:bg-[var(--surface-subtle)]"
          >
            <div className="min-w-0 space-y-1">
              <p className="type-body font-semibold text-[var(--text)]">Subjects Manager</p>
              <p className="type-label text-[var(--muted)]">
                {db.subjects.length} configured subject(s)
              </p>
            </div>
            <ChevronRight className="h-5 w-5 shrink-0 text-[var(--muted)]" />
          </button>
        </div>
      </section>

      {/* 4. Notifications with Water-Drop Squash & Stretch Switches */}
      <section className="space-y-2">
        <SectionHeader title="Notifications" />
        <div className="glass-card divide-y divide-[var(--border-subtle)] rounded-[20px] px-4 py-2">
          {(
            [
              { key: 'feeDueEnabled', label: 'Fee due reminders' },
              { key: 'paperAlertEnabled', label: 'Exam & test alerts' },
              { key: 'dailyAttendanceEnabled', label: 'Daily attendance reminder' },
              { key: 'staffPayrollEnabled', label: 'Staff payroll alerts' },
            ] as const
          ).map((item) => {
            const enabled = settings.notifications[item.key];
            return (
              <div
                key={item.key}
                className="flex min-h-[52px] items-center justify-between gap-4 py-2 text-start"
              >
                <span className="type-body text-[var(--text)]">{item.label}</span>
                <SquashSwitch
                  checked={enabled}
                  ariaLabel={item.label}
                  onToggle={() =>
                    onUpdateSettings((prev) => ({
                      ...prev,
                      notifications: {
                        ...prev.notifications,
                        [item.key]: !prev.notifications[item.key],
                      },
                    }))
                  }
                />
              </div>
            );
          })}
        </div>
      </section>

      {/* 5. Reports */}
      <section className="space-y-2">
        <SectionHeader title="Reports" />
        <div className="glass-card rounded-[20px] p-2">
          <button
            type="button"
            onClick={() => {
              triggerHaptic('light');
              onOpenMasterSheet();
            }}
            className="pressable flex min-h-[56px] w-full items-center justify-between gap-4 rounded-[16px] p-2 text-start hover:bg-[var(--surface-subtle)]"
          >
            <div className="flex min-w-0 items-center gap-3">
              <div
                className="grid h-10 w-10 shrink-0 place-items-center rounded-[12px]"
                style={{ backgroundColor: 'var(--accent-container)', color: 'var(--accent)' }}
              >
                <FileSpreadsheet className="h-5 w-5" />
              </div>
              <div className="min-w-0 space-y-1">
                <p className="type-body font-semibold text-[var(--text)]">
                  Master Institute Sheet (Excel View)
                </p>
                <p className="type-label text-[var(--muted)]">
                  All sheets in spreadsheet grid · Landscape PDF export
                </p>
              </div>
            </div>
            <ChevronRight className="h-5 w-5 shrink-0 text-[var(--muted)]" />
          </button>
        </div>
      </section>

      {/* 6. Backup & Data (Zero Demo Data + Hold-to-Confirm Protection) */}
      <section className="space-y-2">
        <SectionHeader title="Backup & Data" />
        <div className="glass-card space-y-4 rounded-[20px] p-4">
          <div className="grid grid-cols-2 gap-4">
            <button
              type="button"
              onClick={handleCreateBackup}
              className="glass-cta pressable type-label min-h-[48px] rounded-[16px] px-3 whitespace-nowrap"
            >
              Export Backup
            </button>
            <button
              type="button"
              onClick={() => {
                triggerHaptic('light');
                setConfirmRestoreOpen(true);
              }}
              className="pressable type-label min-h-[48px] rounded-[16px] border border-[var(--border)] px-3 text-[var(--accent)] whitespace-nowrap hover:bg-[var(--surface-subtle)]"
            >
              Restore Backup
            </button>
            <input
              ref={fileInputRef}
              type="file"
              accept=".json,application/json"
              onChange={handleRestoreFile}
              className="hidden"
            />
          </div>

          {!isInstalled && isInstallable && (
            <button
              type="button"
              onClick={install}
              className="ems-subtle pressable type-body flex min-h-[48px] w-full items-center justify-center gap-2 rounded-[16px] px-4 font-semibold text-[var(--text)]"
            >
              <Smartphone className="h-4 w-4 shrink-0 text-[var(--accent)]" />
              <span>Install EMS on Device</span>
            </button>
          )}

          {!isInstalled && isIOS && (
            <button
              type="button"
              onClick={() => setShowIOSGuide((v) => !v)}
              className="ems-subtle pressable type-body flex min-h-[48px] w-full items-center justify-center gap-2 rounded-[16px] px-4 font-semibold text-[var(--text)]"
            >
              <Smartphone className="h-4 w-4 shrink-0 text-[var(--accent)]" />
              <span>Install on iPhone / iPad</span>
            </button>
          )}

          {showIOSGuide && (
            <p className="ems-subtle type-label rounded-[12px] p-4 text-start leading-relaxed text-[var(--muted)]">
              Tap Safari&apos;s <strong>Share</strong> icon and choose{' '}
              <strong>Add to Home Screen</strong> for offline access.
            </p>
          )}

          {demoCount > 0 && (
            <button
              type="button"
              onClick={onRemoveDemoStudents}
              className="pressable type-label min-h-[44px] w-full rounded-[16px] border border-[var(--border)] px-3 text-[var(--bad)] whitespace-nowrap hover:bg-[var(--surface-subtle)]"
            >
              Remove Legacy Sample Students ({demoCount})
            </button>
          )}

          <div className="ems-divider" />

          <button
            type="button"
            onClick={() => {
              triggerHaptic('medium');
              setConfirmResetOpen(true);
            }}
            className="pressable type-body inline-flex min-h-[44px] items-center gap-2 rounded-[12px] px-2 font-semibold text-[var(--bad)] hover:bg-[var(--surface-subtle)]"
          >
            <Trash2 className="h-4 w-4 shrink-0" />
            <span>Reset All Data</span>
          </button>
        </div>
      </section>

      <ConfirmDialog
        open={confirmRestoreOpen}
        title="Restore Backup?"
        message="Importing a backup replaces all current students, staff, fees, attendance, and exam records on this device."
        confirmLabel="Restore Backup"
        destructive={false}
        requireHold
        onDismiss={() => setConfirmRestoreOpen(false)}
        onConfirm={() => {
          setConfirmRestoreOpen(false);
          fileInputRef.current?.click();
        }}
      />

      <ConfirmDialog
        open={confirmResetOpen}
        title="Reset All Data?"
        message="This permanently deletes all students, staff, fees, attendance, and exam records on this device."
        confirmLabel="Reset Data"
        requireHold
        onDismiss={() => setConfirmResetOpen(false)}
        onConfirm={() => {
          setConfirmResetOpen(false);
          onNotifyIsland?.('Clearing device data…', 'All records cleared');
          onResetAll();
          onShowMessage('All local EMS data cleared.');
        }}
      />
    </div>
  );
};
