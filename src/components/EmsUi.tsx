import React from 'react';
import { Search, X } from 'lucide-react';

interface SectionHeaderProps {
  title: string;
  trailing?: string;
  onTrailingClick?: () => void;
  className?: string;
}

export const SectionHeader: React.FC<SectionHeaderProps> = ({
  title,
  trailing,
  onTrailingClick,
  className = '',
}) => (
  <div className={`flex items-center justify-between gap-3 ${className}`}>
    <h2 className="min-w-0 flex-1 truncate text-start text-[16px] font-semibold leading-snug text-[var(--text)]">
      {title}
    </h2>
    {trailing ? (
      onTrailingClick ? (
        <button
          type="button"
          onClick={onTrailingClick}
          className="pressable min-h-[36px] shrink-0 rounded-[10px] px-2 text-xs font-semibold text-[var(--accent)] whitespace-nowrap"
        >
          {trailing}
        </button>
      ) : (
        <span className="shrink-0 text-xs font-medium text-[var(--muted)] whitespace-nowrap">
          {trailing}
        </span>
      )
    ) : null}
  </div>
);

interface SegmentedControlProps {
  options: Array<{ id: string; label: string }>;
  selectedId: string;
  onSelect: (id: string) => void;
  scrollable?: boolean;
  className?: string;
}

export const SegmentedControl: React.FC<SegmentedControlProps> = ({
  options,
  selectedId,
  onSelect,
  scrollable = false,
  className = '',
}) => (
  <div
    className={`glass-card rounded-[16px] p-1 ${
      scrollable ? 'flex items-center gap-1 overflow-x-auto' : 'grid gap-1'
    } ${className}`}
    style={scrollable ? undefined : { gridTemplateColumns: `repeat(${options.length}, minmax(0, 1fr))` }}
    role="tablist"
  >
    {options.map((opt) => {
      const selected = opt.id === selectedId;
      return (
        <button
          key={opt.id}
          type="button"
          role="tab"
          aria-selected={selected}
          onClick={() => onSelect(opt.id)}
          className={`pressable flex min-h-[40px] items-center justify-center rounded-[12px] text-xs font-semibold leading-none whitespace-nowrap transition-colors ${
            scrollable ? 'min-w-[82px] flex-1 shrink-0 px-3' : 'px-2 truncate'
          } ${
            selected
              ? 'glass-cta font-bold'
              : 'text-[var(--muted)] hover:text-[var(--text)]'
          }`}
        >
          <span className={scrollable ? '' : 'truncate'}>{opt.label}</span>
        </button>
      );
    })}
  </div>
);

interface SearchFieldProps {
  value: string;
  onChange: (value: string) => void;
  placeholder: string;
  className?: string;
}

export const SearchField: React.FC<SearchFieldProps> = ({
  value,
  onChange,
  placeholder,
  className = '',
}) => (
  <div className={`relative ${className}`}>
    <Search className="pointer-events-none absolute left-3.5 top-1/2 h-5 w-5 -translate-y-1/2 text-[var(--muted)]" />
    <input
      type="text"
      value={value}
      onChange={(e) => onChange(e.target.value)}
      placeholder={placeholder}
      className="glass-input pl-11 pr-10"
    />
    {value ? (
      <button
        type="button"
        onClick={() => onChange('')}
        aria-label="Clear search"
        className="pressable absolute right-2 top-1/2 grid h-8 w-8 -translate-y-1/2 place-items-center rounded-[10px] text-[var(--muted)] hover:text-[var(--text)]"
      >
        <X className="h-4 w-4" />
      </button>
    ) : null}
  </div>
);

interface EmsAvatarProps {
  name: string;
  imageUrl?: string;
  size?: 'sm' | 'md' | 'lg';
  isLogo?: boolean;
  useDefaultBrandLogo?: boolean;
  className?: string;
}

export const EmsAvatar: React.FC<EmsAvatarProps> = ({
  name,
  imageUrl,
  size = 'sm',
  isLogo = false,
  useDefaultBrandLogo = false,
  className = '',
}) => {
  const dimClass =
    size === 'lg' ? 'h-16 w-16' : size === 'md' ? 'h-12 w-12' : 'h-10 w-10';
  const radiusClass = isLogo ? 'rounded-[12px]' : 'rounded-full';
  const textClass = size === 'lg' ? 'text-lg' : 'text-sm';
  const initial = (name || 'E').trim().charAt(0).toUpperCase() || 'E';

  if (imageUrl) {
    return (
      <img
        src={imageUrl}
        alt={name || 'Avatar'}
        referrerPolicy="no-referrer"
        className={`${dimClass} ${radiusClass} shrink-0 border border-[var(--border-subtle)] object-cover ${className}`}
      />
    );
  }

  if (useDefaultBrandLogo) {
    return (
      <img
        src="/pwa-192x192.png"
        alt={name || 'EMS'}
        className={`${dimClass} ${radiusClass} shrink-0 object-cover ${className}`}
      />
    );
  }

  return (
    <div
      className={`${dimClass} ${radiusClass} ${textClass} grid shrink-0 place-items-center border border-[var(--border)] font-bold ${className}`}
      style={{ background: 'var(--accent-container)', color: 'var(--accent)' }}
    >
      {initial}
    </div>
  );
};

interface EmptyStateProps {
  Icon: React.FC<{ className?: string }>;
  title: string;
  subtitle: string;
  actionLabel?: string;
  onAction?: () => void;
}

export const EmptyState: React.FC<EmptyStateProps> = ({
  Icon,
  title,
  subtitle,
  actionLabel,
  onAction,
}) => (
  <div className="glass-card flex flex-col items-start gap-3 rounded-[20px] p-5 text-start">
    <div
      className="grid h-10 w-10 shrink-0 place-items-center rounded-[12px]"
      style={{ background: 'var(--accent-container)', color: 'var(--accent)' }}
    >
      <Icon className="h-5 w-5" />
    </div>
    <div className="space-y-1">
      <h3 className="text-[16px] font-semibold leading-snug text-[var(--text)]">{title}</h3>
      <p className="text-xs leading-relaxed text-[var(--muted)]">{subtitle}</p>
    </div>
    {actionLabel && onAction ? (
      <button
        type="button"
        onClick={onAction}
        className="glass-cta pressable min-h-[40px] rounded-[12px] px-4 text-xs font-semibold whitespace-nowrap"
      >
        {actionLabel}
      </button>
    ) : null}
  </div>
);

interface StatusLabelProps {
  text: string;
  tone: 'good' | 'warn' | 'bad' | 'accent';
}

export const StatusLabel: React.FC<StatusLabelProps> = ({ text, tone }) => {
  const colorVar = `var(--${tone})`;
  return (
    <span
      className="tabular-nums inline-flex shrink-0 items-center rounded-[8px] px-2 py-1 text-[11px] font-semibold leading-none whitespace-nowrap"
      style={{
        color: colorVar,
        backgroundColor: `color-mix(in srgb, ${colorVar} 14%, transparent)`,
      }}
    >
      {text}
    </span>
  );
};

interface ConfirmDialogProps {
  open: boolean;
  title: string;
  message: string;
  confirmLabel: string;
  destructive?: boolean;
  onDismiss: () => void;
  onConfirm: () => void;
}

export const ConfirmDialog: React.FC<ConfirmDialogProps> = ({
  open,
  title,
  message,
  confirmLabel,
  destructive = true,
  onDismiss,
  onConfirm,
}) => {
  if (!open) return null;
  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4"
      role="dialog"
      aria-modal="true"
      aria-label={title}
    >
      <div className="glass-strong w-full max-w-sm space-y-3 rounded-[20px] p-5 text-start">
        <h3 className="text-[18px] font-bold leading-snug text-[var(--text)]">{title}</h3>
        <p className="text-sm leading-relaxed text-[var(--muted)]">{message}</p>
        <div className="flex items-center justify-end gap-2 pt-2">
          <button
            type="button"
            onClick={onDismiss}
            className="pressable min-h-[40px] rounded-[12px] px-4 text-xs font-semibold text-[var(--text)] hover:bg-[var(--surface-subtle)]"
          >
            Cancel
          </button>
          <button
            type="button"
            onClick={onConfirm}
            className="pressable min-h-[40px] rounded-[12px] px-4 text-xs font-semibold"
            style={
              destructive
                ? { backgroundColor: 'var(--bad)', color: 'var(--accent-ink)' }
                : { backgroundColor: 'var(--accent)', color: 'var(--accent-ink)' }
            }
          >
            {confirmLabel}
          </button>
        </div>
      </div>
    </div>
  );
};
