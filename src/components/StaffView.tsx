import React, { useEffect, useMemo, useState } from 'react';
import {
  Edit3,
  MessageCircle,
  Phone,
  Plus,
  Users,
  X,
} from 'lucide-react';
import {
  EMSDatabase,
  PaymentMethod,
  StaffMember,
  StaffPayrollRecord,
  generateId,
  getCurrentMonthISO,
  getTodayISO,
} from '../types';
import { dialPhone, openWhatsAppText } from '../utils/share';
import {
  ConfirmDialog,
  EmsAvatar,
  EmptyState,
  SearchField,
  StatusLabel,
} from './EmsUi';

interface StaffViewProps {
  db: EMSDatabase;
  openAddTrigger: number;
  onAddStaff: (staff: StaffMember) => void;
  onUpdateStaff: (staff: StaffMember) => void;
  onDeleteStaff: (staffId: string) => void;
  onUpsertPayroll: (record: StaffPayrollRecord) => void;
  onShowMessage: (msg: string) => void;
}

export const StaffView: React.FC<StaffViewProps> = ({
  db,
  openAddTrigger,
  onAddStaff,
  onUpdateStaff,
  onDeleteStaff,
  onUpsertPayroll,
  onShowMessage,
}) => {
  const [search, setSearch] = useState('');
  const [payrollMonth, setPayrollMonth] = useState(getCurrentMonthISO());
  const [statusFilter, setStatusFilter] = useState<'all' | 'Paid' | 'Pending'>('all');

  const [formOpen, setFormOpen] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [name, setName] = useState('');
  const [designation, setDesignation] = useState('');
  const [subject, setSubject] = useState('');
  const [phone, setPhone] = useState('');
  const [address, setAddress] = useState('');
  const [monthlySalary, setMonthlySalary] = useState('');
  const [joiningDate, setJoiningDate] = useState(getTodayISO());
  const [attemptedSubmit, setAttemptedSubmit] = useState(false);

  const [deleteCandidate, setDeleteCandidate] = useState<StaffMember | null>(null);

  useEffect(() => {
    if (openAddTrigger > 0) {
      openCreateForm();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [openAddTrigger]);

  const payrollMap = useMemo(() => {
    const map = new Map<string, StaffPayrollRecord>();
    for (const r of db.payroll) {
      if (r.month === payrollMonth) {
        map.set(r.staffId, r);
      }
    }
    return map;
  }, [db.payroll, payrollMonth]);

  const filteredStaff = useMemo(() => {
    const q = search.trim().toLowerCase();
    return db.staff.filter((st) => {
      const pay = payrollMap.get(st.id);
      const status = pay?.status || 'Pending';
      if (statusFilter !== 'all' && status !== statusFilter) return false;
      if (!q) return true;
      return (
        st.name.toLowerCase().includes(q) ||
        st.designation.toLowerCase().includes(q) ||
        st.subject.toLowerCase().includes(q) ||
        st.phone.toLowerCase().includes(q)
      );
    });
  }, [db.staff, payrollMap, search, statusFilter]);

  const totals = useMemo(() => {
    const totalSalary = db.staff.reduce((s, st) => s + (st.monthlySalary || 0), 0);
    let paid = 0;
    let paidCount = 0;
    for (const st of db.staff) {
      const p = payrollMap.get(st.id);
      if (p?.status === 'Paid') {
        paid += p.amount;
        paidCount += 1;
      }
    }
    return {
      totalSalary,
      paid,
      pending: Math.max(0, totalSalary - paid),
      paidCount,
      pendingCount: db.staff.length - paidCount,
    };
  }, [db.staff, payrollMap]);

  function openCreateForm() {
    setEditingId(null);
    setName('');
    setDesignation('');
    setSubject('');
    setPhone('');
    setAddress('');
    setMonthlySalary('');
    setJoiningDate(getTodayISO());
    setAttemptedSubmit(false);
    setFormOpen(true);
  }

  function openEditForm(st: StaffMember) {
    setEditingId(st.id);
    setName(st.name);
    setDesignation(st.designation);
    setSubject(st.subject);
    setPhone(st.phone);
    setAddress(st.address);
    setMonthlySalary(st.monthlySalary > 0 ? String(st.monthlySalary) : '');
    setJoiningDate(st.joiningDate || getTodayISO());
    setAttemptedSubmit(false);
    setFormOpen(true);
  }

  const handleSaveStaff = (e: React.FormEvent) => {
    e.preventDefault();
    setAttemptedSubmit(true);
    if (!name.trim() || !designation.trim()) return;

    const member: StaffMember = {
      id: editingId || generateId('stf'),
      name: name.trim(),
      designation: designation.trim(),
      subject: subject.trim(),
      phone: phone.trim(),
      address: address.trim(),
      monthlySalary: Math.max(0, Number(monthlySalary) || 0),
      joiningDate,
      createdAt: editingId
        ? db.staff.find((x) => x.id === editingId)?.createdAt || Date.now()
        : Date.now(),
    };
    if (editingId) {
      onUpdateStaff(member);
      onShowMessage('Staff member updated.');
    } else {
      onAddStaff(member);
      onShowMessage('Staff member added.');
    }
    setFormOpen(false);
  };

  const togglePayrollStatus = (st: StaffMember, method: PaymentMethod = 'Cash') => {
    const existing = payrollMap.get(st.id);
    const nextStatus = existing?.status === 'Paid' ? 'Pending' : 'Paid';
    onUpsertPayroll({
      id: existing?.id || `${payrollMonth}_${st.id}`,
      staffId: st.id,
      month: payrollMonth,
      amount: st.monthlySalary,
      status: nextStatus,
      paidDate: nextStatus === 'Paid' ? getTodayISO() : '',
      method,
    });
    onShowMessage(`${st.name}: Salary marked ${nextStatus}`);
  };

  return (
    <div className="space-y-3">
      <SearchField
        value={search}
        onChange={setSearch}
        placeholder="Search staff by name, role, or subject"
      />

      {db.staff.length > 0 && (
        <div className="space-y-2.5">
          <div className="glass-card grid grid-cols-3 divide-x divide-[var(--border-subtle)] overflow-hidden rounded-[16px] py-3">
            <div className="px-3 text-start">
              <div className="text-[11px] font-medium text-[var(--muted)]">Total Payroll</div>
              <div className="tabular-nums mt-0.5 truncate text-sm font-bold text-[var(--text)]">
                Rs {totals.totalSalary.toLocaleString()}
              </div>
            </div>
            <div className="px-3 text-start">
              <div className="text-[11px] font-medium text-[var(--muted)]">
                Paid ({totals.paidCount})
              </div>
              <div className="tabular-nums mt-0.5 truncate text-sm font-bold text-[var(--good)]">
                Rs {totals.paid.toLocaleString()}
              </div>
            </div>
            <div className="px-3 text-start">
              <div className="text-[11px] font-medium text-[var(--muted)]">
                Pending ({totals.pendingCount})
              </div>
              <div className="tabular-nums mt-0.5 truncate text-sm font-bold text-[var(--warn)]">
                Rs {totals.pending.toLocaleString()}
              </div>
            </div>
          </div>

          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="flex items-center gap-1.5">
              {(['all', 'Paid', 'Pending'] as const).map((st) => {
                const active = statusFilter === st;
                return (
                  <button
                    key={st}
                    type="button"
                    onClick={() => setStatusFilter(st)}
                    className="pressable min-h-[34px] rounded-[10px] px-3 text-xs font-semibold capitalize whitespace-nowrap"
                    style={
                      active
                        ? {
                            backgroundColor: 'var(--accent-container)',
                            border: '1px solid var(--accent)',
                            color: 'var(--accent)',
                          }
                        : {
                            backgroundColor: 'var(--surface-subtle)',
                            border: '1px solid var(--border-subtle)',
                            color: 'var(--muted)',
                          }
                    }
                  >
                    {st === 'all' ? 'All' : st}
                  </button>
                );
              })}
            </div>
            <input
              type="month"
              aria-label="Payroll Month"
              value={payrollMonth}
              onChange={(e) => setPayrollMonth(e.target.value)}
              className="glass-input min-h-[36px] w-auto py-1.5 font-mono-data text-xs"
            />
          </div>
        </div>
      )}

      {/* Staff List */}
      {filteredStaff.length === 0 ? (
        <EmptyState
          Icon={Users}
          title={db.staff.length === 0 ? 'No staff members yet' : 'No matching staff'}
          subtitle={
            db.staff.length === 0
              ? 'Add teachers and administrative staff to manage monthly payroll.'
              : 'Try a different name, role, or subject.'
          }
          actionLabel={db.staff.length === 0 ? 'Add Staff' : undefined}
          onAction={db.staff.length === 0 ? openCreateForm : undefined}
        />
      ) : (
        <div className="space-y-3 pb-24">
          {filteredStaff.map((st) => {
            const pay = payrollMap.get(st.id);
            const isPaid = pay?.status === 'Paid';
            return (
              <div
                key={st.id}
                className="glass-card space-y-3 rounded-[20px] p-4 text-start"
              >
                <div className="flex items-center gap-3">
                  <EmsAvatar name={st.name} size="md" />
                  <div className="min-w-0 flex-1 space-y-0.5">
                    <h3 className="truncate text-[16px] font-semibold leading-snug text-[var(--text)]">
                      {st.name}
                    </h3>
                    <p className="truncate text-xs leading-snug text-[var(--muted)]">
                      {[st.designation, st.subject].filter(Boolean).join(' · ')}
                    </p>
                    <p className="tabular-nums text-xs font-medium text-[var(--accent)]">
                      Salary: Rs {st.monthlySalary.toLocaleString()}
                    </p>
                  </div>

                  <button
                    type="button"
                    onClick={() => togglePayrollStatus(st)}
                    className="pressable shrink-0 rounded-[10px] p-1"
                    aria-label={`Toggle payroll for ${st.name}`}
                  >
                    <StatusLabel
                      text={isPaid ? 'Paid' : 'Mark Paid'}
                      tone={isPaid ? 'good' : 'warn'}
                    />
                  </button>
                </div>

                <div className="ems-divider" />

                <div className="flex flex-wrap items-center gap-1">
                  {st.phone && (
                    <>
                      <button
                        type="button"
                        onClick={() => dialPhone(st.phone)}
                        className="pressable inline-flex min-h-[40px] items-center gap-1 rounded-[10px] px-2.5 text-xs font-medium text-[var(--accent)] hover:bg-[var(--surface-subtle)]"
                      >
                        <Phone className="h-4 w-4 shrink-0" />
                        <span>Call</span>
                      </button>
                      <button
                        type="button"
                        onClick={() =>
                          openWhatsAppText(
                            st.phone,
                            `Assalam-o-Alaikum ${st.name}, message from ${db.settings.branding.name || 'EMS'}.`
                          )
                        }
                        className="pressable inline-flex min-h-[40px] items-center gap-1 rounded-[10px] px-2.5 text-xs font-medium text-[var(--accent)] hover:bg-[var(--surface-subtle)]"
                      >
                        <MessageCircle className="h-4 w-4 shrink-0" />
                        <span>WhatsApp</span>
                      </button>
                    </>
                  )}
                  <div className="ml-auto flex items-center gap-1">
                    <button
                      type="button"
                      onClick={() => openEditForm(st)}
                      className="pressable inline-flex min-h-[40px] items-center gap-1 rounded-[10px] px-2.5 text-xs font-medium text-[var(--accent)] hover:bg-[var(--surface-subtle)]"
                    >
                      <Edit3 className="h-4 w-4 shrink-0" />
                      <span>Edit</span>
                    </button>
                    <button
                      type="button"
                      onClick={() => setDeleteCandidate(st)}
                      className="pressable inline-flex min-h-[40px] items-center rounded-[10px] px-2.5 text-xs font-medium text-[var(--bad)] hover:bg-[var(--surface-subtle)]"
                    >
                      Delete
                    </button>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Floating + FAB */}
      <button
        type="button"
        onClick={openCreateForm}
        aria-label="Add Staff"
        className="glass-cta pressable fixed bottom-[92px] right-4 z-30 flex h-14 w-14 items-center justify-center rounded-[16px] shadow-lg sm:right-[max(24px,calc(50%-424px))]"
      >
        <Plus className="h-6 w-6" />
      </button>

      {/* STAFF FORM DIALOG */}
      {formOpen && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4"
          role="dialog"
          aria-modal="true"
          aria-label={editingId ? 'Edit Staff Member' : 'Add Staff Member'}
        >
          <form
            onSubmit={handleSaveStaff}
            noValidate
            className="glass-strong flex max-h-[90vh] w-full max-w-lg flex-col overflow-hidden rounded-[20px]"
          >
            <div className="flex items-center justify-between gap-3 px-4 py-3">
              <h2 className="truncate text-[18px] font-bold text-[var(--text)]">
                {editingId ? 'Edit Staff Member' : 'Add Staff Member'}
              </h2>
              <button
                type="button"
                onClick={() => setFormOpen(false)}
                aria-label="Close"
                className="pressable grid h-9 w-9 shrink-0 place-items-center rounded-[10px] text-[var(--muted)] hover:text-[var(--text)]"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="ems-divider" />

            <div className="flex-1 space-y-4 overflow-y-auto overscroll-contain p-5 text-start">
              <div>
                <label className="mb-1.5 block text-xs font-semibold text-[var(--muted)]">
                  Full Name *
                </label>
                <input
                  type="text"
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="e.g. Tariq Mahmood"
                  className="glass-input"
                  style={
                    attemptedSubmit && !name.trim()
                      ? { borderColor: 'var(--bad)' }
                      : undefined
                  }
                />
                {attemptedSubmit && !name.trim() && (
                  <p className="mt-1 text-xs text-[var(--bad)]">
                    Enter staff member&apos;s name
                  </p>
                )}
              </div>

              <div>
                <label className="mb-1.5 block text-xs font-semibold text-[var(--muted)]">
                  Designation *
                </label>
                <input
                  type="text"
                  value={designation}
                  onChange={(e) => setDesignation(e.target.value)}
                  placeholder="e.g. Senior Lecturer, Coordinator"
                  className="glass-input"
                  style={
                    attemptedSubmit && !designation.trim()
                      ? { borderColor: 'var(--bad)' }
                      : undefined
                  }
                />
                {attemptedSubmit && !designation.trim() && (
                  <p className="mt-1 text-xs text-[var(--bad)]">
                    Enter role or designation
                  </p>
                )}
              </div>

              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div>
                  <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                    Subject / Department
                  </label>
                  <input
                    type="text"
                    value={subject}
                    onChange={(e) => setSubject(e.target.value)}
                    placeholder="e.g. Physics"
                    className="glass-input"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                    Phone Number
                  </label>
                  <input
                    type="tel"
                    value={phone}
                    onChange={(e) => setPhone(e.target.value)}
                    placeholder="03XX-XXXXXXX"
                    className="glass-input"
                  />
                </div>
              </div>

              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div>
                  <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                    Monthly Salary (Rs)
                  </label>
                  <input
                    type="number"
                    min="0"
                    value={monthlySalary}
                    onChange={(e) => setMonthlySalary(e.target.value)}
                    placeholder="e.g. 45000"
                    className="glass-input"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                    Joining Date
                  </label>
                  <input
                    type="date"
                    value={joiningDate}
                    onChange={(e) => setJoiningDate(e.target.value)}
                    className="glass-input"
                  />
                </div>
              </div>

              <div>
                <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                  Address
                </label>
                <input
                  type="text"
                  value={address}
                  onChange={(e) => setAddress(e.target.value)}
                  placeholder="Optional"
                  className="glass-input"
                />
              </div>
            </div>

            <div className="ems-divider" />

            <div className="flex items-center justify-end gap-2 bg-[var(--glass-strong-lo)] px-5 py-3">
              <button
                type="button"
                onClick={() => setFormOpen(false)}
                className="pressable min-h-[46px] rounded-[12px] px-4 text-sm font-semibold text-[var(--accent)] hover:bg-[var(--surface-subtle)]"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="glass-cta pressable min-h-[46px] rounded-[12px] px-5 text-sm font-semibold"
              >
                {editingId ? 'Save Changes' : 'Add Staff'}
              </button>
            </div>
          </form>
        </div>
      )}

      <ConfirmDialog
        open={Boolean(deleteCandidate)}
        title="Remove Staff Member?"
        message={
          deleteCandidate
            ? `Delete ${deleteCandidate.name} and their payroll records from this device?`
            : ''
        }
        confirmLabel="Delete"
        onDismiss={() => setDeleteCandidate(null)}
        onConfirm={() => {
          if (deleteCandidate) {
            onDeleteStaff(deleteCandidate.id);
            onShowMessage(`${deleteCandidate.name} removed.`);
          }
          setDeleteCandidate(null);
        }}
      />
    </div>
  );
};
