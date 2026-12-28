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
      className="glass-dock fixed bottom-[max(12px,env(safe-area-inset-bottom))] left-1/2 z-40 grid w-[calc(100%-20px)] max-w-[520px] -translate-x-1/2 grid-cols-5 gap-1 rounded-[26px] p-1.5"
    >
      {TABS.map(({ id, label, Icon }) => {
        const isActive = activeTab === id;
        return (
          <button
            key={id}
            type="button"
            onClick={() => onSelectTab(id)}
            className={`pressable flex min-h-[54px] flex-col items-center justify-center gap-1 rounded-[20px] px-1 py-1.5 text-[10.5px] font-semibold leading-none tracking-tight whitespace-nowrap shrink-0 transition-all sm:text-[11px] ${
              isActive ? 'glass-cta' : 'text-[var(--muted)] hover:text-[var(--text)]'
            }`}
          >
            <Icon className="h-[19px] w-[19px] shrink-0" />
            <span>{label}</span>
          </button>
        );
      })}
    </nav>
  );
};
