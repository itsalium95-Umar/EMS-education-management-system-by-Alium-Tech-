import React, { useRef, useState } from 'react';
import {
  AlertTriangle,
  Bell,
  BookMarked,
  Camera,
  Download,
  RotateCcw,
  Smartphone,
  Upload,
} from 'lucide-react';
import {
  AppSettings,
  EMSDatabase,
  EducationSystem,
  ThemeSkin,
} from '../types';
import { exportBackupJson, parseBackupJson } from '../db/storage';
import { usePWAInstall } from '../hooks/usePWAInstall';
import { compressImageFile, downloadBlob } from '../utils/share';

interface SettingsViewProps {
  db: EMSDatabase;
  onUpdateSettings: (updater: (prev: AppSettings) => AppSettings) => void;
  onRestoreBackup: (restored: EMSDatabase) => void;
  onResetAll: () => void;
  onOpenSubjectsManager: () => void;
}

const SKINS: Array<{
  id: ThemeSkin;
  label: string;
  base: string;
  tones: [string, string, string];
}> = [
  { id: 'amoled', label: 'Pure AMOLED Black', base: '#000000', tones: ['#38bdf8', '#818cf8', '#0ea5e9'] },
  { id: 'navy', label: 'Deep Navy Academic', base: '#061024', tones: ['#60a5fa', '#38bdf8', '#a78bfa'] },
  { id: 'daylight', label: 'Arctic Daylight', base: '#edf4fc', tones: ['#0284c7', '#4f46e5', '#0d9488'] },
  { id: 'emerald', label: 'Emerald Slate', base: '#031411', tones: ['#34d399', '#2dd4bf', '#a3e635'] },
  { id: 'twilight', label: 'Twilight Amethyst', base: '#0b0718', tones: ['#c084fc', '#f472b6', '#38bdf8'] },
  { id: 'amber', label: 'Solar Amber Slate', base: '#120d08', tones: ['#fbbf24', '#fb7185', '#34d399'] },
];

export const SettingsView: React.FC<SettingsViewProps> = ({
  db,
  onUpdateSettings,
  onRestoreBackup,
  onResetAll,
  onOpenSubjectsManager,
}) => {
  const { settings } = db;
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const [backupMessage, setBackupMessage] = useState<{ type: 'ok' | 'err'; text: string } | null>(
    null
  );
  const [confirmResetOpen, setConfirmResetOpen] = useState(false);
  const [resetPhrase, setResetPhrase] = useState('');
  const { isInstallable, isInstalled, isIOS, install } = usePWAInstall();
  const [showIOSGuide, setShowIOSGuide] = useState(false);

  const handleLogoUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const dataUrl = await compressImageFile(file, 256);
      onUpdateSettings((prev) => ({
        ...prev,
        branding: { ...prev.branding, logoDataUrl: dataUrl },
      }));
    } catch {
      setBackupMessage({ type: 'err', text: 'Failed to load logo image.' });
    }
  };

  const handleCreateBackup = () => {
    const { filename, content } = exportBackupJson(db);
    const blob = new Blob([content], { type: 'application/json' });
    downloadBlob(blob, filename);
    setBackupMessage({
      type: 'ok',
      text: `Backup exported as ${filename} (${db.students.length} students, ${db.staff.length} staff).`,
    });
  };

  const handleRestoreFile = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    try {
      const text = await file.text();
      const restored = parseBackupJson(text);
      onRestoreBackup(restored);
      setBackupMessage({
        type: 'ok',
        text: `Restored ${restored.students.length} students, ${restored.staff.length} staff, and ${restored.subjects.length} subjects.`,
      });
    } catch (err) {
      setBackupMessage({
        type: 'err',
        text: (err as Error)?.message || 'Invalid backup file.',
      });
    }
  };

  return (
    <div className="space-y-4">
      {/* 1. Liquid Glass Skins (3-Tone Palettes) */}
      <section className="glass-card rounded-[22px] p-4 sm:p-5">
        <div className="mb-3.5 flex items-center justify-between gap-2">
          <h2 className="text-[15px] font-bold text-[var(--text)]">Liquid Glass Themes</h2>
          <span className="shrink-0 text-[11px] font-medium text-[var(--muted)]">6 Skins · 3-Tone Shades</span>
        </div>
        <div className="grid grid-cols-2 gap-2.5 sm:grid-cols-3">
          {SKINS.map((skin) => {
            const active = settings.theme === skin.id;
            return (
              <button
                key={skin.id}
                type="button"
                onClick={() =>
                  onUpdateSettings((prev) => ({
                    ...prev,
                    theme: skin.id,
                  }))
                }
                className="glass-strong pressable flex min-h-[70px] flex-col justify-between gap-2.5 rounded-[16px] p-3.5 text-left text-xs font-semibold text-[var(--text)]"
                style={
                  active
                    ? {
                        borderColor: 'var(--tone-1)',
                        boxShadow: '0 0 0 1px var(--tone-1), 0 8px 18px color-mix(in srgb, var(--tone-1) 24%, transparent)',
                      }
                    : undefined
                }
              >
                <div className="flex w-full items-center justify-between gap-2">
                  <span
                    className="h-3.5 w-3.5 shrink-0 rounded-full border border-white/30"
                    style={{ background: skin.base }}
                  />
                  <div className="flex items-center -space-x-1">
                    {skin.tones.map((tone) => (
                      <span
                        key={tone}
                        className="h-3.5 w-3.5 rounded-full border border-black/30"
                        style={{ background: tone }}
                      />
                    ))}
                  </div>
                </div>
                <span className="font-semibold leading-snug">{skin.label}</span>
              </button>
            );
          })}
        </div>
      </section>

      {/* 2. Institute Branding */}
      <section className="glass-card space-y-3.5 rounded-[22px] p-4 sm:p-5">
        <h2 className="text-[15px] font-bold text-[var(--text)]">Institute Branding</h2>
        <div className="flex items-center gap-3.5">
          {settings.branding.logoDataUrl ? (
            <img
              src={settings.branding.logoDataUrl}
              alt="Institute Logo"
              referrerPolicy="no-referrer"
              className="h-14 w-14 shrink-0 rounded-[14px] border border-[var(--border)] object-cover"
            />
          ) : (settings.branding.name || 'EMS').trim().toUpperCase() === 'EMS' ? (
            <img
              src="/pwa-192x192.png"
              alt="EMS Logo"
              className="h-14 w-14 shrink-0 rounded-[14px] border border-[var(--border)] object-cover"
            />
          ) : (
            <div
              className="grid h-14 w-14 shrink-0 place-items-center rounded-[14px] text-lg font-extrabold"
              style={{ background: 'var(--accent)', color: 'var(--accent-ink)' }}
            >
              {(settings.branding.name || 'E').charAt(0).toUpperCase()}
            </div>
          )}
          <div className="flex flex-wrap gap-2">
            <label className="glass-strong pressable flex min-h-[42px] cursor-pointer items-center gap-1.5 rounded-[12px] px-3.5 text-xs font-semibold text-[var(--text)]">
              <Camera className="h-4 w-4 text-[var(--accent)]" />
              <span>{settings.branding.logoDataUrl ? 'Change Logo' : 'Upload Logo'}</span>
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
                onClick={() =>
                  onUpdateSettings((prev) => ({
                    ...prev,
                    branding: { ...prev.branding, logoDataUrl: '' },
                  }))
                }
                className="glass-strong pressable min-h-[42px] rounded-[12px] px-3.5 text-xs font-semibold text-[var(--bad)]"
              >
                Remove
              </button>
            )}
          </div>
        </div>

        <div>
          <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Institute Name</label>
          <input
            type="text"
            value={settings.branding.name}
            onChange={(e) =>
              onUpdateSettings((prev) => ({
                ...prev,
                branding: { ...prev.branding, name: e.target.value },
              }))
            }
            placeholder="Institute Name"
            className="glass-input"
          />
        </div>
        <div>
          <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Tagline</label>
          <input
            type="text"
            value={settings.branding.tagline}
            onChange={(e) =>
              onUpdateSettings((prev) => ({
                ...prev,
                branding: { ...prev.branding, tagline: e.target.value },
              }))
            }
            placeholder="Tagline (e.g. Excellence in Education)"
            className="glass-input"
          />
        </div>
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
          <div>
            <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Phone</label>
            <input
              type="tel"
              value={settings.branding.phone}
              onChange={(e) =>
                onUpdateSettings((prev) => ({
                  ...prev,
                  branding: { ...prev.branding, phone: e.target.value },
                }))
              }
              placeholder="Institute Phone"
              className="glass-input"
            />
          </div>
          <div>
            <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Address</label>
            <input
              type="text"
              value={settings.branding.address}
              onChange={(e) =>
                onUpdateSettings((prev) => ({
                  ...prev,
                  branding: { ...prev.branding, address: e.target.value },
                }))
              }
              placeholder="Institute Address"
              className="glass-input"
            />
          </div>
        </div>
      </section>

      {/* 3. Class Level System & Subjects Shortcut */}
      <section className="glass-card space-y-3.5 rounded-[22px] p-4 sm:p-5">
        <h2 className="text-[15px] font-bold text-[var(--text)]">Class Level System</h2>
        <div className="grid grid-cols-2 gap-2.5">
          {(['PACTA', 'CAMBRIDGE'] as EducationSystem[]).map((sys) => (
            <button
              key={sys}
              type="button"
              onClick={() =>
                onUpdateSettings((prev) => ({ ...prev, defaultSystem: sys }))
              }
              className={`pressable min-h-[44px] rounded-[14px] border px-2 text-xs font-bold ${
                settings.defaultSystem === sys
                  ? 'glass-cta border-transparent'
                  : 'glass-strong border-[var(--border)] text-[var(--text)]'
              }`}
            >
              {sys === 'PACTA' ? 'PACTA (KG–12)' : 'Cambridge O/A'}
            </button>
          ))}
        </div>

        <button
          type="button"
          onClick={onOpenSubjectsManager}
          className="glass-strong pressable flex min-h-[46px] w-full items-center justify-center gap-2 rounded-[14px] px-4 text-xs font-bold text-[var(--tone-1)]"
        >
          <BookMarked className="h-4 w-4 shrink-0" />
          <span>Open Subjects Manager ({db.subjects.length} Subjects)</span>
        </button>
      </section>

      {/* 4. Offline Notification Toggles */}
      <section className="glass-card space-y-3 rounded-[22px] p-4 sm:p-5">
        <div className="flex items-center gap-2">
          <Bell className="h-4 w-4 text-[var(--accent)]" />
          <h2 className="text-[15px] font-bold text-[var(--text)]">Offline Alerts & Reminders</h2>
        </div>

        {(
          [
            { key: 'feeDueEnabled', label: 'Fee Due & Defaulters Reminders' },
            { key: 'paperAlertEnabled', label: 'Paper / Test Schedule Alerts' },
            { key: 'dailyAttendanceEnabled', label: 'Daily Attendance Reminder' },
            { key: 'staffPayrollEnabled', label: 'Staff Payroll Pending Alert' },
          ] as const
        ).map((item) => {
          const enabled = settings.notifications[item.key];
          return (
            <button
              key={item.key}
              type="button"
              onClick={() =>
                onUpdateSettings((prev) => ({
                  ...prev,
                  notifications: {
                    ...prev.notifications,
                    [item.key]: !prev.notifications[item.key],
                  },
                }))
              }
              className="glass-strong pressable flex min-h-[48px] w-full items-center justify-between gap-3 rounded-[14px] px-4 py-2.5 text-left text-xs font-semibold text-[var(--text)]"
            >
              <span className="leading-snug">{item.label}</span>
              <span
                className="shrink-0 rounded-full px-2.5 py-1 text-[11px] font-bold"
                style={
                  enabled
                    ? { background: 'var(--tone-1)', color: 'var(--accent-ink)' }
                    : { background: 'var(--glass)', color: 'var(--muted)' }
                }
              >
                {enabled ? 'ON' : 'OFF'}
              </span>
            </button>
          );
        })}
      </section>

      {/* 5. Offline Backup & Restore */}
      <section className="glass-card space-y-3.5 rounded-[22px] p-4 sm:p-5">
        <h2 className="text-[15px] font-bold text-[var(--text)]">Offline Backup & Restore</h2>
        <p className="text-xs leading-relaxed text-[var(--muted)]">
          Export your complete offline database (students, staff, fees, attendance, report cards, subjects & branding) as a portable JSON file.
        </p>

        <div className="grid grid-cols-2 gap-2.5">
          <button
            type="button"
            onClick={handleCreateBackup}
            className="glass-cta pressable flex min-h-[46px] items-center justify-center gap-1.5 rounded-[14px] px-3 text-xs font-bold"
          >
            <Download className="h-4 w-4 shrink-0" />
            <span>Create Backup</span>
          </button>

          <button
            type="button"
            onClick={() => fileInputRef.current?.click()}
            className="glass-strong pressable flex min-h-[46px] items-center justify-center gap-1.5 rounded-[14px] px-3 text-xs font-bold text-[var(--text)]"
          >
            <Upload className="h-4 w-4 shrink-0 text-[var(--accent)]" />
            <span>Restore Backup</span>
          </button>
          <input
            ref={fileInputRef}
            type="file"
            accept=".json,application/json"
            onChange={handleRestoreFile}
            className="hidden"
          />
        </div>

        {backupMessage && (
          <p
            className="text-xs font-semibold"
            style={{ color: backupMessage.type === 'ok' ? 'var(--good)' : 'var(--bad)' }}
          >
            {backupMessage.text}
          </p>
        )}
      </section>

      {/* 6. Installable PWA & Reset Data */}
      <section className="glass-card space-y-3.5 rounded-[22px] p-4 sm:p-5">
        {!isInstalled && isInstallable && (
          <button
            type="button"
            onClick={install}
            className="glass-cta pressable flex min-h-[46px] w-full items-center justify-center gap-2 rounded-[14px] px-4 text-xs font-bold"
          >
            <Smartphone className="h-4 w-4 shrink-0" />
            <span>Install EMS on Device (Offline App)</span>
          </button>
        )}

        {!isInstalled && isIOS && (
          <button
            type="button"
            onClick={() => setShowIOSGuide((v) => !v)}
            className="glass-strong pressable flex min-h-[46px] w-full items-center justify-center gap-2 rounded-[14px] px-4 text-xs font-bold text-[var(--text)]"
          >
            <Smartphone className="h-4 w-4 shrink-0 text-[var(--accent)]" />
            <span>How to Install on iPhone / iPad</span>
          </button>
        )}

        {showIOSGuide && (
          <p className="glass-strong rounded-[14px] p-3.5 text-xs leading-relaxed text-[var(--muted)]">
            Tap Safari&apos;s <strong>Share</strong> icon and choose <strong>Add to Home Screen</strong> for full offline use.
          </p>
        )}

        <div className="flex items-center justify-between gap-2 text-xs text-[var(--muted)]">
          <span>EMS — 100% Offline Engine</span>
          <button
            type="button"
            onClick={() => {
              setResetPhrase('');
              setConfirmResetOpen(true);
            }}
            className="pressable flex min-h-[40px] items-center gap-1.5 rounded-[10px] px-2 font-bold text-[var(--bad)]"
          >
            <RotateCcw className="h-3.5 w-3.5" />
            <span>Reset All Data</span>
          </button>
        </div>
      </section>

      {/* Safe Reset Confirmation Dialog */}
      {confirmResetOpen && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4"
          role="dialog"
          aria-modal="true"
          aria-label="Reset All Data"
        >
          <div className="glass-strong w-full max-w-sm space-y-3.5 rounded-[24px] p-5">
            <div className="flex items-center gap-2 text-[var(--bad)]">
              <AlertTriangle className="h-5 w-5 shrink-0" />
              <h3 className="text-[15px] font-bold">Erase All Local EMS Data?</h3>
            </div>
            <p className="text-xs leading-relaxed text-[var(--muted)]">
              This permanently removes all students, staff, fee receipts, attendance, subjects, and report cards on this device. Type <strong>RESET</strong> to confirm.
            </p>
            <input
              type="text"
              value={resetPhrase}
              onChange={(e) => setResetPhrase(e.target.value)}
              placeholder="Type RESET"
              className="glass-input"
            />
            <div className="grid grid-cols-2 gap-3 pt-1">
              <button
                type="button"
                onClick={() => setConfirmResetOpen(false)}
                className="glass-card pressable min-h-[46px] rounded-[14px] text-xs font-bold text-[var(--text)]"
              >
                Cancel
              </button>
              <button
                type="button"
                disabled={resetPhrase.trim().toUpperCase() !== 'RESET'}
                onClick={() => {
                  setConfirmResetOpen(false);
                  onResetAll();
                }}
                className="pressable min-h-[46px] rounded-[14px] bg-[var(--bad)] text-xs font-bold text-white disabled:opacity-40"
              >
                Confirm Erase
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
