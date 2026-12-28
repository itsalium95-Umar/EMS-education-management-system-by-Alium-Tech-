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
      className="glass-dock fixed bottom-3 left-1/2 z-40 grid w-[calc(100%-24px)] max-w-[464px] -translate-x-1/2 grid-cols-5 gap-1 rounded-[24px] p-2"
    >
      {TABS.map(({ id, label, Icon }) => {
        const isActive = activeTab === id;
        return (
          <button
            key={id}
            type="button"
            onClick={() => onSelectTab(id)}
            className="pressable flex min-h-[48px] flex-col items-center justify-center gap-1 rounded-[16px] px-1 py-1.5 text-[11px] font-semibold whitespace-nowrap shrink-0 transition-colors"
            style={
              isActive
                ? { background: 'var(--accent)', color: 'var(--accent-ink)' }
                : { background: 'transparent', color: 'var(--muted)' }
            }
          >
            <Icon className="h-[18px] w-[18px]" />
            <span className="max-w-full truncate">{label}</span>
          </button>
        );
      })}
    </nav>
  );
};
