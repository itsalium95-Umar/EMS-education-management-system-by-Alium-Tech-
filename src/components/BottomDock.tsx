import React from 'react';
import { BookOpen, GraduationCap, Home, Settings, Users } from 'lucide-react';
import { NavTab } from '../types';
import { triggerHaptic } from './EmsUi';

interface BottomDockProps {
  activeTab: NavTab;
  onSelectTab: (tab: NavTab) => void;
}

const TABS: Array<{ id: NavTab; label: string; Icon: React.FC<{ className?: string }> }> = [
  { id: 'home', label: 'Home', Icon: Home },
  { id: 'students', label: 'Students', Icon: GraduationCap },
  { id: 'staff', label: 'Staff', Icon: Users },
  { id: 'academics', label: 'Classes', Icon: BookOpen },
  { id: 'settings', label: 'Settings', Icon: Settings },
];

export const BottomDock: React.FC<BottomDockProps> = ({ activeTab, onSelectTab }) => {
  const activeIdx = Math.max(
    0,
    TABS.findIndex((t) => t.id === activeTab)
  );

  return (
    <>
      {/* AMOLED-safe progressive edge fade at very bottom rim while content stays visible beneath crystal dock */}
      <div aria-hidden="true" className="progressive-bottom-fade" />

      <nav
        aria-label="Primary Navigation"
        className="glass-dock fixed bottom-[max(8px,env(safe-area-inset-bottom))] left-1/2 z-40 w-[calc(100%-40px)] max-w-[540px] -translate-x-1/2 rounded-[20px] p-2"
      >
        <div className="relative grid grid-cols-5">
          {/* Crystal-Clear Translucent Gliding Liquid Glass Pill */}
          <div
            aria-hidden="true"
            className="crystal-glass-pill pointer-events-none absolute inset-y-0 left-0 w-1/5 rounded-[16px]"
            style={{ transform: `translateX(${activeIdx * 100}%)` }}
          />

          {TABS.map(({ id, label, Icon }) => {
            const isActive = activeTab === id;
            return (
              <button
                key={id}
                type="button"
                aria-current={isActive ? 'page' : undefined}
                onClick={() => {
                  if (!isActive) triggerHaptic('light');
                  onSelectTab(id);
                }}
                className="pressable relative z-10 flex h-[56px] flex-col items-center justify-center gap-1 rounded-[16px] px-1 whitespace-nowrap"
              >
                <Icon
                  className={`h-5 w-5 shrink-0 transition-transform duration-200 ${
                    isActive ? 'scale-105 text-[var(--accent)]' : 'scale-95 text-[var(--muted)]'
                  }`}
                />
                <span
                  className={`type-label leading-none ${
                    isActive ? 'font-bold text-[var(--text)]' : 'font-medium text-[var(--muted)]'
                  }`}
                >
                  {label}
                </span>
              </button>
            );
          })}
        </div>
      </nav>
    </>
  );
};
