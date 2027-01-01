import React, { useEffect, useRef, useState } from 'react';
import {
  AlertCircle,
  CalendarClock,
  Check,
  CheckCircle2,
  ChevronDown,
  Loader2,
  Search,
  Sparkles,
  Touchpad,
  X,
} from 'lucide-react';

export function triggerHaptic(kind: 'light' | 'medium' | 'confirm' = 'light') {
  if (typeof navigator === 'undefined' || typeof navigator.vibrate !== 'function') return;
  try {
    if (kind === 'confirm') navigator.vibrate([12, 24, 16]);
    else if (kind === 'medium') navigator.vibrate(14);
    else navigator.vibrate(8);
  } catch {
    // Ignore vibration errors in restricted contexts
  }
}

export interface DynamicIslandTask {
  id: string;
  title: string;
  status: 'running' | 'done' | 'error';
}

interface DynamicIslandProps {
  task: DynamicIslandTask | null;
  activePeriodText?: string | null;
  onClickActivePeriod?: () => void;
}

export const DynamicIsland: React.FC<DynamicIslandProps> = ({
  task,
  activePeriodText,
  onClickActivePeriod,
}) => {
  const expanded = Boolean(task || activePeriodText);
  const clickable = !task && Boolean(activePeriodText && onClickActivePeriod);

  return (
    <div className="flex w-full justify-center">
      <button
        type="button"
        disabled={!clickable}
        onClick={() => {
          if (clickable && onClickActivePeriod) {
            triggerHaptic('light');
            onClickActivePeriod();
          }
        }}
        className={`dynamic-island-pill inline-flex min-h-[32px] items-center gap-2 rounded-full border px-3 py-1 text-left ${
          expanded ? 'max-w-[92%]' : 'max-w-[196px]'
        } ${clickable ? 'pressable cursor-pointer' : 'cursor-default'}`}
        style={{
          backgroundColor:
            task?.status === 'error'
              ? 'color-mix(in srgb, var(--bad) 16%, var(--glass-strong))'
              : task?.status === 'done'
                ? 'color-mix(in srgb, var(--good) 15%, var(--glass-strong))'
                : 'var(--glass-strong)',
          borderColor:
            task?.status === 'error'
              ? 'var(--bad)'
              : task?.status === 'done'
                ? 'var(--good)'
                : expanded
                  ? 'var(--accent)'
                  : 'var(--border)',
          boxShadow: 'inset 0 1px 0 var(--specular), 0 6px 18px rgba(0,0,0,0.28)',
        }}
      >
        {task ? (
          <>
            {task.status === 'running' ? (
              <Loader2 className="h-3.5 w-3.5 shrink-0 animate-spin text-[var(--accent)]" />
            ) : task.status === 'done' ? (
              <CheckCircle2 className="h-3.5 w-3.5 shrink-0 text-[var(--good)]" />
            ) : (
              <AlertCircle className="h-3.5 w-3.5 shrink-0 text-[var(--bad)]" />
            )}
            <span className="type-label truncate text-[var(--text)]">{task.title}</span>
          </>
        ) : activePeriodText ? (
          <>
            <CalendarClock className="h-3.5 w-3.5 shrink-0 text-[var(--accent)]" />
            <span className="type-label truncate text-[var(--text)]">{activePeriodText}</span>
          </>
        ) : (
          <>
            <Sparkles className="h-3.5 w-3.5 shrink-0 text-[var(--accent)]" />
            <span className="type-label truncate text-[var(--muted)]">Offline Ready</span>
          </>
        )}
      </button>
    </div>
  );
};

interface RubberBandContainerProps {
  children: React.ReactNode;
  className?: string;
}

/**
 * Momentum overscroll & spring rubber-band bounce for touch & wheel edges.
 */
export const RubberBandContainer: React.FC<RubberBandContainerProps> = ({
  children,
  className = '',
}) => {
  const [offsetY, setOffsetY] = useState(0);
  const [dragging, setDragging] = useState(false);
  const touchStartY = useRef<number | null>(null);
  const wheelTimerRef = useRef<number | null>(null);

  useEffect(() => {
    return () => {
      if (wheelTimerRef.current !== null) {
        window.clearTimeout(wheelTimerRef.current);
      }
    };
  }, []);

  const handleTouchStart = (e: React.TouchEvent<HTMLDivElement>) => {
    if ((e.target as HTMLElement)?.closest('[role="dialog"]')) return;
    touchStartY.current = e.touches[0]?.clientY ?? null;
    setDragging(true);
  };

  const handleTouchMove = (e: React.TouchEvent<HTMLDivElement>) => {
    if (touchStartY.current === null) return;
    if ((e.target as HTMLElement)?.closest('[role="dialog"]')) return;
    const currentY = e.touches[0]?.clientY ?? touchStartY.current;
    const delta = currentY - touchStartY.current;
    const atTop = window.scrollY <= 1;
    const atBottom =
      window.scrollY + window.innerHeight >= document.documentElement.scrollHeight - 2;

    if (atTop && delta > 0) {
      const damped = Math.min(44, delta * 0.28);
      setOffsetY(damped);
    } else if (atBottom && delta < 0) {
      const damped = Math.max(-44, delta * 0.28);
      setOffsetY(damped);
    } else if (offsetY !== 0) {
      setOffsetY(0);
    }
  };

  const handleTouchEnd = () => {
    touchStartY.current = null;
    setDragging(false);
    if (offsetY !== 0) setOffsetY(0);
  };

  const handleWheel = (e: React.WheelEvent<HTMLDivElement>) => {
    if ((e.target as HTMLElement)?.closest('[role="dialog"]')) return;
    const atTop = window.scrollY <= 1;
    const atBottom =
      window.scrollY + window.innerHeight >= document.documentElement.scrollHeight - 2;
    if ((atTop && e.deltaY < -8) || (atBottom && e.deltaY > 8)) {
      const kick = Math.max(-22, Math.min(22, -e.deltaY * 0.16));
      setDragging(false);
      setOffsetY(kick);
      if (wheelTimerRef.current !== null) window.clearTimeout(wheelTimerRef.current);
      wheelTimerRef.current = window.setTimeout(() => {
        setOffsetY(0);
        wheelTimerRef.current = null;
      }, 150);
    }
  };

  return (
    <div
      onTouchStart={handleTouchStart}
      onTouchMove={handleTouchMove}
      onTouchEnd={handleTouchEnd}
      onTouchCancel={handleTouchEnd}
      onWheel={handleWheel}
      className={className}
      style={{
        transform: `translate3d(0, ${offsetY}px, 0)`,
        transition: dragging
          ? 'none'
          : 'transform 380ms cubic-bezier(0.22, 1.4, 0.36, 1)',
      }}
    >
      {children}
    </div>
  );
};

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
  <div className={`flex items-center justify-between gap-2 ${className}`}>
    <h2 className="type-title min-w-0 flex-1 line-clamp-2 text-start text-[var(--text)]">{title}</h2>
    {trailing ? (
      onTrailingClick ? (
        <button
          type="button"
          onClick={() => {
            triggerHaptic('light');
            onTrailingClick();
          }}
          className="pressable type-label min-h-[36px] max-w-[48%] shrink-0 truncate rounded-[12px] px-2.5 font-semibold text-[var(--accent)] whitespace-nowrap hover:bg-[var(--surface-subtle)]"
        >
          {trailing}
        </button>
      ) : (
        <span className="type-label max-w-[48%] shrink-0 truncate text-[var(--muted)] whitespace-nowrap">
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
}) => {
  const activeIdx = Math.max(
    0,
    options.findIndex((o) => o.id === selectedId)
  );
  const useScrollable = scrollable || options.length >= 4;

  if (useScrollable) {
    return (
      <div
        className={`glass-card flex items-center gap-1 overflow-x-auto rounded-[16px] p-1 ${className}`}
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
              onClick={() => {
                if (!selected) triggerHaptic('light');
                onSelect(opt.id);
              }}
              className={`pressable type-label flex min-h-[40px] min-w-[84px] flex-1 shrink-0 items-center justify-center rounded-[12px] px-3 whitespace-nowrap transition-colors ${
                selected
                  ? 'crystal-glass-pill text-[var(--text)] font-bold'
                  : 'text-[var(--muted)] hover:text-[var(--text)]'
              }`}
            >
              <span>{opt.label}</span>
            </button>
          );
        })}
      </div>
    );
  }

  return (
    <div className={`glass-card relative rounded-[16px] p-1 ${className}`} role="tablist">
      <div className="relative grid" style={{ gridTemplateColumns: `repeat(${options.length}, minmax(0, 1fr))` }}>
        <div
          aria-hidden="true"
          className="crystal-glass-pill pointer-events-none absolute inset-y-0 left-0 rounded-[12px]"
          style={{
            width: `${100 / Math.max(1, options.length)}%`,
            transform: `translateX(${activeIdx * 100}%)`,
          }}
        />
        {options.map((opt) => {
          const selected = opt.id === selectedId;
          return (
            <button
              key={opt.id}
              type="button"
              role="tab"
              aria-selected={selected}
              onClick={() => {
                if (!selected) triggerHaptic('light');
                onSelect(opt.id);
              }}
              className={`pressable type-label relative z-10 flex min-h-[40px] items-center justify-center rounded-[12px] px-1.5 whitespace-nowrap ${
                selected ? 'font-bold text-[var(--text)]' : 'font-semibold text-[var(--muted)] hover:text-[var(--text)]'
              }`}
            >
              <span className="truncate">{opt.label}</span>
            </button>
          );
        })}
      </div>
    </div>
  );
};

interface ExpandingSearchHeaderProps {
  title: string;
  countLabel?: string;
  query: string;
  onQueryChange: (val: string) => void;
  placeholder: string;
  isPageTitle?: boolean;
}

/**
 * Fluid expanding search pill header: compact search icon expands smoothly into full search bar on tap.
 */
export const ExpandingSearchHeader: React.FC<ExpandingSearchHeaderProps> = ({
  title,
  countLabel,
  query,
  onQueryChange,
  placeholder,
  isPageTitle = false,
}) => {
  const [expanded, setExpanded] = useState(Boolean(query));
  const inputRef = useRef<HTMLInputElement | null>(null);

  useEffect(() => {
    if (query) setExpanded(true);
  }, [query]);

  useEffect(() => {
    if (expanded) {
      const t = window.setTimeout(() => inputRef.current?.focus(), 60);
      return () => window.clearTimeout(t);
    }
  }, [expanded]);

  return (
    <div className="min-h-[48px]">
      {!expanded ? (
        <div className="flex min-h-[48px] items-center justify-between gap-3">
          <div className="min-w-0 flex-1 space-y-0.5 text-start">
            <h2 className={`${isPageTitle ? 'type-page' : 'type-title'} line-clamp-2 text-[var(--text)]`}>
              {title}
            </h2>
            {countLabel ? (
              <p className="type-secondary truncate text-[var(--muted)]">{countLabel}</p>
            ) : null}
          </div>
          <button
            type="button"
            aria-label={`Search ${title}`}
            onClick={() => {
              triggerHaptic('light');
              setExpanded(true);
            }}
            className="glass-card pressable inline-flex h-[40px] shrink-0 items-center gap-1.5 rounded-full px-3.5 text-[var(--text)]"
          >
            <Search className="h-4 w-4 shrink-0 text-[var(--accent)]" />
            <span className="type-label">Search</span>
          </button>
        </div>
      ) : (
        <div className="origin-menu-surface-right relative flex items-center gap-2">
          <div className="relative flex-1">
            <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[var(--accent)]" />
            <input
              ref={inputRef}
              type="text"
              value={query}
              onChange={(e) => onQueryChange(e.target.value)}
              placeholder={placeholder}
              className="glass-input type-secondary pl-10 pr-10 text-[var(--text)]"
            />
            <button
              type="button"
              aria-label="Close search"
              onClick={() => {
                triggerHaptic('light');
                if (query) {
                  onQueryChange('');
                } else {
                  setExpanded(false);
                }
              }}
              className="pressable absolute right-2 top-1/2 grid h-8 w-8 -translate-y-1/2 place-items-center rounded-[10px] text-[var(--muted)] hover:text-[var(--text)]"
            >
              <X className="h-4 w-4" />
            </button>
          </div>
          {query && (
            <button
              type="button"
              onClick={() => {
                triggerHaptic('light');
                onQueryChange('');
                setExpanded(false);
              }}
              className="pressable type-label shrink-0 rounded-[12px] px-2.5 py-2 text-[var(--muted)] hover:text-[var(--text)]"
            >
              Done
            </button>
          )}
        </div>
      )}
    </div>
  );
};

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

interface OriginSelectOption {
  value: string;
  label: string;
}

interface OriginSelectProps {
  label?: string;
  value: string;
  options: OriginSelectOption[];
  onChange: (val: string) => void;
  disabled?: boolean;
  alignRight?: boolean;
  className?: string;
}

/**
 * Origin-aware animated glass dropdown replacing static native selects in filters.
 */
export const OriginSelect: React.FC<OriginSelectProps> = ({
  label,
  value,
  options,
  onChange,
  disabled = false,
  alignRight = false,
  className = '',
}) => {
  const [open, setOpen] = useState(false);
  const containerRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    if (!open) return;
    const onDown = (e: MouseEvent) => {
      if (containerRef.current && !containerRef.current.contains(e.target as Node)) {
        setOpen(false);
      }
    };
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setOpen(false);
    };
    document.addEventListener('mousedown', onDown);
    window.addEventListener('keydown', onKey);
    return () => {
      document.removeEventListener('mousedown', onDown);
      window.removeEventListener('keydown', onKey);
    };
  }, [open]);

  const currentLabel = options.find((o) => o.value === value)?.label ?? value;

  return (
    <div ref={containerRef} className={`relative ${className}`}>
      {label ? (
        <span className="type-label mb-1 block text-[var(--muted)]">{label}</span>
      ) : null}
      <button
        type="button"
        disabled={disabled}
        aria-haspopup="listbox"
        aria-expanded={open}
        onClick={() => {
          triggerHaptic('light');
          setOpen((v) => !v);
        }}
        className="glass-input pressable flex items-center justify-between gap-2 text-left disabled:opacity-55"
      >
        <span className="type-body truncate text-[var(--text)]">{currentLabel}</span>
        <ChevronDown
          className={`h-4 w-4 shrink-0 text-[var(--muted)] transition-transform duration-200 ${
            open ? 'rotate-180 text-[var(--accent)]' : ''
          }`}
        />
      </button>

      {open && (
        <div
          role="listbox"
          className={`glass-strong ${
            alignRight ? 'origin-menu-surface-right right-0' : 'origin-menu-surface left-0'
          } absolute top-full z-40 mt-2 max-h-60 min-w-full w-max max-w-[280px] overflow-y-auto rounded-[16px] p-1.5`}
        >
          {options.map((opt) => {
            const selected = opt.value === value;
            return (
              <button
                key={opt.value}
                type="button"
                role="option"
                aria-selected={selected}
                onClick={() => {
                  triggerHaptic('light');
                  onChange(opt.value);
                  setOpen(false);
                }}
                className="pressable flex w-full items-center justify-between gap-2 rounded-[12px] px-3 py-2 text-left transition-colors"
                style={
                  selected
                    ? {
                        backgroundColor: 'var(--accent-container)',
                        color: 'var(--accent)',
                      }
                    : {
                        color: 'var(--text)',
                      }
                }
              >
                <span className="type-body truncate">{opt.label}</span>
                {selected && <Check className="h-4 w-4 shrink-0 text-[var(--accent)]" />}
              </button>
            );
          })}
        </div>
      )}
    </div>
  );
};

interface SquashSwitchProps {
  checked: boolean;
  onToggle: () => void;
  ariaLabel: string;
}

/**
 * Water-drop squash-and-stretch switch with tactile feedback.
 */
export const SquashSwitch: React.FC<SquashSwitchProps> = ({
  checked,
  onToggle,
  ariaLabel,
}) => {
  const [stretching, setStretching] = useState(false);

  const handleClick = () => {
    triggerHaptic('medium');
    setStretching(true);
    window.setTimeout(() => setStretching(false), 240);
    onToggle();
  };

  return (
    <button
      type="button"
      role="switch"
      aria-checked={checked}
      aria-label={ariaLabel}
      onClick={handleClick}
      className="pressable relative inline-flex h-8 w-14 shrink-0 items-center rounded-full border p-1 transition-colors"
      style={
        checked
          ? {
              backgroundColor: 'var(--accent-container)',
              borderColor: 'var(--accent)',
            }
          : {
              backgroundColor: 'var(--surface-subtle)',
              borderColor: 'var(--border)',
            }
      }
    >
      <span
        className="squash-switch-thumb inline-block h-5 rounded-full shadow-sm"
        style={{
          width: stretching ? '26px' : '20px',
          transform: checked ? `translateX(${stretching ? 20 : 26}px)` : 'translateX(0px)',
          backgroundColor: checked ? 'var(--accent)' : 'var(--muted)',
        }}
      />
    </button>
  );
};

interface HoldToConfirmButtonProps {
  label: string;
  holdingLabel?: string;
  onConfirm: () => void;
  destructive?: boolean;
  fullWidth?: boolean;
  disabled?: boolean;
  durationMs?: number;
}

/**
 * Tactile press-and-hold confirmation button preventing accidental destructive actions.
 */
export const HoldToConfirmButton: React.FC<HoldToConfirmButtonProps> = ({
  label,
  holdingLabel = 'Keep holding…',
  onConfirm,
  destructive = true,
  fullWidth = false,
  disabled = false,
  durationMs = 850,
}) => {
  const [progress, setProgress] = useState(0);
  const [holding, setHolding] = useState(false);
  const rafRef = useRef<number | null>(null);
  const startRef = useRef<number>(0);
  const completedRef = useRef(false);

  const cancelHold = () => {
    if (rafRef.current !== null) {
      cancelAnimationFrame(rafRef.current);
      rafRef.current = null;
    }
    setHolding(false);
    setProgress(0);
  };

  useEffect(() => cancelHold, []);

  const beginHold = () => {
    if (disabled) return;
    completedRef.current = false;
    setHolding(true);
    startRef.current = performance.now();
    triggerHaptic('light');

    const step = (now: number) => {
      const elapsed = now - startRef.current;
      const pct = Math.min(1, elapsed / durationMs);
      setProgress(pct);
      if (pct >= 1) {
        if (!completedRef.current) {
          completedRef.current = true;
          cancelHold();
          triggerHaptic('confirm');
          onConfirm();
        }
        return;
      }
      rafRef.current = requestAnimationFrame(step);
    };

    rafRef.current = requestAnimationFrame(step);
  };

  const baseColor = destructive ? 'var(--bad)' : 'var(--accent)';

  return (
    <button
      type="button"
      disabled={disabled}
      onPointerDown={beginHold}
      onPointerUp={cancelHold}
      onPointerLeave={cancelHold}
      onPointerCancel={cancelHold}
      onKeyDown={(e) => {
        if ((e.key === 'Enter' || e.key === ' ') && !e.repeat && !holding) {
          e.preventDefault();
          beginHold();
        }
      }}
      onKeyUp={(e) => {
        if (e.key === 'Enter' || e.key === ' ') cancelHold();
      }}
      aria-label={`${label} — press and hold`}
      className={`relative inline-flex min-h-[46px] select-none items-center justify-center gap-2 overflow-hidden rounded-[14px] border px-4 type-label transition-transform ${
        fullWidth ? 'w-full' : ''
      } ${holding ? 'scale-[0.98]' : ''} disabled:opacity-45`}
      style={{
        borderColor: baseColor,
        backgroundColor: `color-mix(in srgb, ${baseColor} 14%, transparent)`,
        color: progress > 0.52 ? 'var(--accent-ink)' : baseColor,
      }}
    >
      <span
        aria-hidden="true"
        className="pointer-events-none absolute inset-y-0 left-0 transition-none"
        style={{
          width: `${progress * 100}%`,
          backgroundColor: baseColor,
        }}
      />
      <Touchpad className="relative z-10 h-4 w-4 shrink-0" />
      <span className="relative z-10 whitespace-nowrap font-bold">
        {holding ? holdingLabel : `Hold: ${label}`}
      </span>
    </button>
  );
};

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
  const textClass = size === 'lg' ? 'type-title' : 'type-body';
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
  secondaryAction?: boolean;
  onAction?: () => void;
}

export const EmptyState: React.FC<EmptyStateProps> = ({
  Icon,
  title,
  subtitle,
  actionLabel,
  secondaryAction = true,
  onAction,
}) => (
  <div className="glass-card flex flex-col items-start gap-3 rounded-[20px] p-4 text-start">
    <div
      className="grid h-10 w-10 shrink-0 place-items-center rounded-[12px]"
      style={{ background: 'var(--accent-container)', color: 'var(--accent)' }}
    >
      <Icon className="h-5 w-5" />
    </div>
    <div className="space-y-1">
      <h3 className="type-card text-[var(--text)]">{title}</h3>
      <p className="type-secondary text-[var(--muted)]">{subtitle}</p>
    </div>
    {actionLabel && onAction ? (
      <button
        type="button"
        onClick={() => {
          triggerHaptic('light');
          onAction();
        }}
        className={
          secondaryAction
            ? 'pressable type-label min-h-[40px] rounded-[12px] border border-[var(--accent)]/60 px-4 text-[var(--accent)] whitespace-nowrap hover:bg-[var(--surface-subtle)]'
            : 'glass-cta pressable type-label min-h-[40px] rounded-[12px] px-4 whitespace-nowrap'
        }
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
      className="type-label tabular-nums inline-flex shrink-0 items-center rounded-[8px] px-2 py-1 leading-none whitespace-nowrap"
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
  requireHold?: boolean;
  onDismiss: () => void;
  onConfirm: () => void;
}

export const ConfirmDialog: React.FC<ConfirmDialogProps> = ({
  open,
  title,
  message,
  confirmLabel,
  destructive = true,
  requireHold = false,
  onDismiss,
  onConfirm,
}) => {
  if (!open) return null;
  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4"
      style={{ backgroundColor: 'var(--scrim)' }}
      role="dialog"
      aria-modal="true"
      aria-label={title}
    >
      <div className="glass-strong origin-menu-surface w-full max-w-sm space-y-4 rounded-[20px] p-4 text-start">
        <div className="space-y-1">
          <h3 className="type-title text-[var(--text)]">{title}</h3>
          <p className="type-body text-[var(--muted)]">{message}</p>
        </div>
        <div className="flex flex-wrap items-center justify-end gap-2 pt-2">
          <button
            type="button"
            onClick={onDismiss}
            className="pressable type-label min-h-[42px] rounded-[12px] border border-[var(--border)] px-4 text-[var(--text)] hover:bg-[var(--surface-subtle)]"
          >
            Cancel
          </button>
          {requireHold ? (
            <HoldToConfirmButton
              label={confirmLabel}
              destructive={destructive}
              onConfirm={onConfirm}
            />
          ) : (
            <button
              type="button"
              onClick={() => {
                triggerHaptic(destructive ? 'medium' : 'light');
                onConfirm();
              }}
              className="pressable type-label min-h-[42px] rounded-[12px] px-4"
              style={
                destructive
                  ? { backgroundColor: 'var(--bad)', color: 'var(--accent-ink)' }
                  : { backgroundColor: 'var(--accent)', color: 'var(--accent-ink)' }
              }
            >
              {confirmLabel}
            </button>
          )}
        </div>
      </div>
    </div>
  );
};
