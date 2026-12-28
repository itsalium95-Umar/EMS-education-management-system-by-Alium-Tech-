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

const SKINS: Array<{ id: ThemeSkin; label: string; swatch: string }> = [
  { id: 'amoled', label: 'Pure AMOLED Black', swatch: '#000000' },
  { id: 'navy', label: 'Deep Navy Academic', swatch: '#071226' },
  { id: 'daylight', label: 'Arctic Daylight', swatch: '#eef4fb' },
  { id: 'emerald', label: 'Emerald Slate', swatch: '#041714' },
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
      {/* 1. Liquid Glass Skins */}
      <section className="glass-card rounded-[20px] p-4">
        <h2 className="mb-3 text-[15px] font-bold text-[var(--text)]">Liquid Glass Skins</h2>
        <div className="grid grid-cols-2 gap-2.5">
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
                className="glass-strong pressable flex min-h-[48px] items-center gap-2.5 rounded-[14px] px-3 py-2 text-left text-xs font-semibold text-[var(--text)]"
                style={
                  active
                    ? {
                        borderColor: 'var(--accent)',
                        boxShadow: '0 0 0 1px var(--accent)',
                      }
                    : undefined
                }
              >
                <span
                  className="h-4 w-4 shrink-0 rounded-full border border-white/30"
                  style={{ background: skin.swatch }}
                />
                <span className="truncate">{skin.label}</span>
              </button>
            );
          })}
        </div>
      </section>

      {/* 2. Institute Branding */}
      <section className="glass-card space-y-3 rounded-[20px] p-4">
        <h2 className="text-[15px] font-bold text-[var(--text)]">Institute Branding</h2>
        <div className="flex items-center gap-3">
          {settings.branding.logoDataUrl ? (
            <img
              src={settings.branding.logoDataUrl}
              alt="Institute Logo"
              referrerPolicy="no-referrer"
              className="h-14 w-14 rounded-[14px] border border-[var(--border)] object-cover"
            />
          ) : (settings.branding.name || 'EMS').trim().toUpperCase() === 'EMS' ? (
            <img
              src="/pwa-192x192.png"
              alt="EMS Logo"
              className="h-14 w-14 rounded-[14px] border border-[var(--border)] object-cover"
            />
          ) : (
            <div
              className="grid h-14 w-14 place-items-center rounded-[14px] text-lg font-extrabold"
              style={{ background: 'var(--accent)', color: 'var(--accent-ink)' }}
            >
              {(settings.branding.name || 'E').charAt(0).toUpperCase()}
            </div>
          )}
          <div className="flex flex-wrap gap-2">
            <label className="glass-strong pressable flex min-h-[40px] cursor-pointer items-center gap-1.5 rounded-[12px] px-3 text-xs font-semibold text-[var(--text)]">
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
                className="glass-strong min-h-[40px] rounded-[12px] px-3 text-xs font-semibold text-[var(--bad)]"
              >
                Remove
              </button>
            )}
          </div>
        </div>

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
          className="glass-input !mb-0"
        />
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
          className="glass-input !mb-0"
        />
        <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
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
            className="glass-input !mb-0"
          />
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
            className="glass-input !mb-0"
          />
        </div>
      </section>

      {/* 3. Class Level System & Subjects Shortcut */}
      <section className="glass-card space-y-3 rounded-[20px] p-4">
        <h2 className="text-[15px] font-bold text-[var(--text)]">Class Level System</h2>
        <div className="grid grid-cols-2 gap-2">
          {(['PACTA', 'CAMBRIDGE'] as EducationSystem[]).map((sys) => (
            <button
              key={sys}
              type="button"
              onClick={() =>
                onUpdateSettings((prev) => ({ ...prev, defaultSystem: sys }))
              }
              className="pressable min-h-[42px] rounded-[14px] border border-[var(--border)] text-xs font-bold"
              style={
                settings.defaultSystem === sys
                  ? { background: 'var(--accent)', color: 'var(--accent-ink)', borderColor: 'transparent' }
                  : { background: 'var(--glass-strong)', color: 'var(--text)' }
              }
            >
              {sys === 'PACTA' ? 'PACTA (KG–12)' : 'Cambridge O/A-Level'}
            </button>
          ))}
        </div>

        <button
          type="button"
          onClick={onOpenSubjectsManager}
          className="glass-strong pressable flex min-h-[44px] w-full items-center justify-center gap-2 rounded-[14px] text-xs font-bold text-[var(--accent)]"
        >
          <BookMarked className="h-4 w-4" />
          <span>Open Subjects Manager ({db.subjects.length} Subjects)</span>
        </button>
      </section>

      {/* 4. Offline Notification Toggles */}
      <section className="glass-card space-y-2.5 rounded-[20px] p-4">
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
              className="glass-strong flex min-h-[44px] w-full items-center justify-between rounded-[14px] px-3.5 text-left text-xs font-semibold text-[var(--text)]"
            >
              <span>{item.label}</span>
              <span
                className="rounded-full px-2.5 py-1 text-[11px] font-bold"
                style={
                  enabled
                    ? { background: 'var(--accent)', color: 'var(--accent-ink)' }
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
      <section className="glass-card space-y-3 rounded-[20px] p-4">
        <h2 className="text-[15px] font-bold text-[var(--text)]">Offline Backup & Restore</h2>
        <p className="text-xs text-[var(--muted)]">
          Export your complete offline database (students, staff, fees, attendance, report cards, subjects & branding) as a portable JSON file.
        </p>

        <div className="grid grid-cols-2 gap-2.5">
          <button
            type="button"
            onClick={handleCreateBackup}
            className="pressable flex min-h-[44px] items-center justify-center gap-1.5 rounded-[14px] text-xs font-bold"
            style={{ background: 'var(--accent)', color: 'var(--accent-ink)' }}
          >
            <Download className="h-4 w-4" />
            <span>Create Backup</span>
          </button>

          <button
            type="button"
            onClick={() => fileInputRef.current?.click()}
            className="glass-strong pressable flex min-h-[44px] items-center justify-center gap-1.5 rounded-[14px] text-xs font-bold text-[var(--text)]"
          >
            <Upload className="h-4 w-4 text-[var(--accent)]" />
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
      <section className="glass-card space-y-3 rounded-[20px] p-4">
        {!isInstalled && isInstallable && (
          <button
            type="button"
            onClick={install}
            className="pressable flex min-h-[44px] w-full items-center justify-center gap-2 rounded-[14px] text-xs font-bold"
            style={{ background: 'var(--accent)', color: 'var(--accent-ink)' }}
          >
            <Smartphone className="h-4 w-4" />
            <span>Install EMS on Device (Offline App)</span>
          </button>
        )}

        {!isInstalled && isIOS && (
          <button
            type="button"
            onClick={() => setShowIOSGuide((v) => !v)}
            className="glass-strong pressable flex min-h-[44px] w-full items-center justify-center gap-2 rounded-[14px] text-xs font-bold text-[var(--text)]"
          >
            <Smartphone className="h-4 w-4 text-[var(--accent)]" />
            <span>How to Install on iPhone / iPad</span>
          </button>
        )}

        {showIOSGuide && (
          <p className="glass-strong rounded-[14px] p-3 text-xs text-[var(--muted)]">
            Tap Safari&apos;s <strong>Share</strong> icon and choose <strong>Add to Home Screen</strong> for full offline use.
          </p>
        )}

        <div className="flex items-center justify-between text-xs text-[var(--muted)]">
          <span>EMS — 100% Offline Engine</span>
          <button
            type="button"
            onClick={() => {
              setResetPhrase('');
              setConfirmResetOpen(true);
            }}
            className="flex items-center gap-1 font-bold text-[var(--bad)]"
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
          <div className="glass-strong w-full max-w-sm space-y-3 rounded-[22px] p-5">
            <div className="flex items-center gap-2 text-[var(--bad)]">
              <AlertTriangle className="h-5 w-5" />
              <h3 className="text-sm font-bold">Erase All Local EMS Data?</h3>
            </div>
            <p className="text-xs text-[var(--muted)]">
              This permanently removes all students, staff, fee receipts, attendance, subjects, and report cards on this device. Type <strong>RESET</strong> to confirm.
            </p>
            <input
              type="text"
              value={resetPhrase}
              onChange={(e) => setResetPhrase(e.target.value)}
              placeholder="Type RESET"
              className="glass-input !mb-0"
            />
            <div className="grid grid-cols-2 gap-2">
              <button
                type="button"
                onClick={() => setConfirmResetOpen(false)}
                className="glass-card min-h-[42px] rounded-[12px] text-xs font-bold text-[var(--text)]"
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
                className="min-h-[42px] rounded-[12px] bg-[var(--bad)] text-xs font-bold text-white disabled:opacity-40"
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
