import React from 'react';
import { BookOpen, GraduationCap, Home, Settings, Users } from 'lucide-react';
import { NavTab } from '../types';

interface BottomDockProps {
  activeTab: NavTab;
  onSelectTab: (tab: NavTab) => void;
}

const TABS: Array<{ id: NavTab; label: string; Icon: React.FC<{ className?: string }> }> = [
  { id: 'home', label: 'Home', Icon: Home },
  { id: 'students', label: 'Students', Icon: GraduationCap },
  { id: 'staff', label: 'Staff', Icon: Users },
  { id: 'academics', label: 'Academics', Icon: BookOpen },
  { id: 'settings', label: 'Settings', Icon: Settings },
];

export const BottomDock: React.FC<BottomDockProps> = ({ activeTab, onSelectTab }) => {
  return (
    <nav
      aria-label="Primary Navigation"
      className="glass-dock fixed bottom-[max(8px,env(safe-area-inset-bottom))] left-1/2 z-40 grid w-[calc(100%-24px)] max-w-[520px] -translate-x-1/2 grid-cols-5 gap-1 rounded-[20px] p-1"
    >
      {TABS.map(({ id, label, Icon }) => {
        const isActive = activeTab === id;
        return (
          <button
            key={id}
            type="button"
            onClick={() => onSelectTab(id)}
            className={`pressable flex min-h-[56px] flex-col items-center justify-center gap-1 rounded-[16px] px-1 py-2 text-[11px] leading-none whitespace-nowrap shrink-0 transition-colors ${
              isActive
                ? 'glass-cta font-bold'
                : 'font-medium text-[var(--muted)] hover:text-[var(--text)]'
            }`}
          >
            <Icon className="h-5 w-5 shrink-0" />
            <span className="truncate">{label}</span>
          </button>
        );
      })}
    </nav>
  );
};
