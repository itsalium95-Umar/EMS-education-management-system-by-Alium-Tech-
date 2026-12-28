import React, { useEffect, useMemo, useState } from 'react';
import {
  CheckCircle2,
  Clock,
  Edit3,
  MessageCircle,
  Phone,
  Plus,
  Search,
  Trash2,
  X,
} from 'lucide-react';
import {
  EMSDatabase,
  PaymentMethod,
  StaffMember,
  StaffPayrollRecord,
  formatMonthLabel,
  generateId,
  getCurrentMonthISO,
  getTodayISO,
} from '../types';
import { dialPhone, openWhatsAppText } from '../utils/share';

interface StaffViewProps {
  db: EMSDatabase;
  openAddTrigger: number;
  onAddStaff: (staff: StaffMember) => void;
  onUpdateStaff: (staff: StaffMember) => void;
  onDeleteStaff: (staffId: string) => void;
  onUpsertPayroll: (record: StaffPayrollRecord) => void;
}

export const StaffView: React.FC<StaffViewProps> = ({
  db,
  openAddTrigger,
  onAddStaff,
  onUpdateStaff,
  onDeleteStaff,
  onUpsertPayroll,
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
  const [formError, setFormError] = useState('');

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
    setFormError('');
    setFormOpen(true);
  }

  function openEditForm(st: StaffMember) {
    setEditingId(st.id);
    setName(st.name);
    setDesignation(st.designation);
    setSubject(st.subject);
    setPhone(st.phone);
    setAddress(st.address);
    setMonthlySalary(String(st.monthlySalary || ''));
    setJoiningDate(st.joiningDate || getTodayISO());
    setFormError('');
    setFormOpen(true);
  }

  const handleSaveStaff = (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) {
      setFormError('Staff member name is required.');
      return;
    }
    if (!designation.trim()) {
      setFormError('Designation / Role is required.');
      return;
    }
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
    } else {
      onAddStaff(member);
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
  };

  return (
    <div className="space-y-4">
      {/* Payroll Overview Card */}
      <div className="glass-card space-y-3.5 rounded-[22px] p-4">
        <div className="flex flex-wrap items-center justify-between gap-2.5">
          <div>
            <h2 className="text-[15px] font-bold leading-snug text-[var(--text)]">
              Staff &amp; Payroll ({formatMonthLabel(payrollMonth)})
            </h2>
            <p className="mt-0.5 text-xs text-[var(--muted)]">
              Manage teachers, salaries &amp; monthly disbursement
            </p>
          </div>
          <input
            type="month"
            aria-label="Payroll Month"
            value={payrollMonth}
            onChange={(e) => setPayrollMonth(e.target.value)}
            className="glass-input w-auto font-mono-data text-xs"
          />
        </div>

        <div className="grid grid-cols-3 gap-2.5">
          <div className="glass-strong rounded-[16px] p-3.5">
            <div className="text-[11px] font-medium text-[var(--muted)]">Total Payroll</div>
            <div className="tabular-nums mt-1 break-words text-[13px] font-extrabold text-[var(--text)] sm:text-sm">
              Rs {totals.totalSalary.toLocaleString()}
            </div>
          </div>
          <div className="glass-strong rounded-[16px] p-3.5">
            <div className="text-[11px] font-medium text-[var(--muted)]">Paid ({totals.paidCount})</div>
            <div className="tabular-nums mt-1 break-words text-[13px] font-extrabold text-[var(--good)] sm:text-sm">
              Rs {totals.paid.toLocaleString()}
            </div>
          </div>
          <div className="glass-strong rounded-[16px] p-3.5">
            <div className="text-[11px] font-medium text-[var(--muted)]">Pending ({totals.pendingCount})</div>
            <div className="tabular-nums mt-1 break-words text-[13px] font-extrabold text-[var(--warn)] sm:text-sm">
              Rs {totals.pending.toLocaleString()}
            </div>
          </div>
        </div>

        <div className="relative">
          <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[var(--muted)]" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search staff by name, role, or subject..."
            className="glass-input pl-10"
          />
        </div>

        <div className="grid grid-cols-3 gap-2">
          {(['all', 'Paid', 'Pending'] as const).map((st) => (
            <button
              key={st}
              type="button"
              onClick={() => setStatusFilter(st)}
              className={`pressable min-h-[42px] rounded-[12px] text-xs font-bold capitalize whitespace-nowrap ${
                statusFilter === st
                  ? 'glass-cta'
                  : 'glass-strong border border-[var(--border)] text-[var(--text)]'
              }`}
            >
              {st}
            </button>
          ))}
        </div>
      </div>

      {/* Staff List */}
      {filteredStaff.length === 0 ? (
        <div className="glass-card rounded-[22px] px-4 py-10 text-center">
          <p className="text-sm font-semibold text-[var(--text)]">
            {db.staff.length === 0 ? 'No Staff Members Added Yet' : 'No Matching Staff Records'}
          </p>
          <p className="mt-1.5 text-xs leading-relaxed text-[var(--muted)]">
            {db.staff.length === 0
              ? 'Tap the + button below to add teachers or administrative staff.'
              : 'Adjust your search query or payroll filter.'}
          </p>
        </div>
      ) : (
        <div className="space-y-3">
          {filteredStaff.map((st) => {
            const pay = payrollMap.get(st.id);
            const isPaid = pay?.status === 'Paid';
            return (
              <div key={st.id} className="glass-card rounded-[22px] p-4">
                <div className="flex items-start justify-between gap-3">
                  <div className="min-w-0 flex-1">
                    <h3 className="truncate text-[15px] font-bold leading-snug text-[var(--text)]">{st.name}</h3>
                    <p className="mt-0.5 truncate text-xs leading-snug text-[var(--muted)]">
                      {st.designation}
                      {st.subject ? ` · ${st.subject}` : ''}
                    </p>
                    <p className="tabular-nums mt-1.5 text-xs text-[var(--muted)]">
                      Salary: <strong className="text-[var(--text)]">Rs {st.monthlySalary.toLocaleString()}</strong>
                      {st.joiningDate ? ` · Joined ${st.joiningDate}` : ''}
                    </p>
                  </div>

                  <button
                    type="button"
                    onClick={() => togglePayrollStatus(st)}
                    className="pressable flex min-h-[40px] shrink-0 items-center gap-1.5 rounded-[12px] border px-3.5 text-xs font-bold whitespace-nowrap"
                    style={
                      isPaid
                        ? {
                            borderColor: 'var(--good)',
                            color: 'var(--good)',
                            background: 'var(--glass-strong)',
                          }
                        : {
                            borderColor: 'var(--warn)',
                            color: 'var(--warn)',
                            background: 'var(--glass-strong)',
                          }
                    }
                  >
                    {isPaid ? (
                      <>
                        <CheckCircle2 className="h-3.5 w-3.5" />
                        <span>Paid</span>
                      </>
                    ) : (
                      <>
                        <Clock className="h-3.5 w-3.5" />
                        <span>Mark Paid</span>
                      </>
                    )}
                  </button>
                </div>

                <div className="mt-3 flex flex-wrap items-center gap-2 border-t border-[var(--border)] pt-3">
                  {st.phone && (
                    <>
                      <button
                        type="button"
                        onClick={() => dialPhone(st.phone)}
                        className="glass-strong pressable flex min-h-[40px] items-center gap-1.5 rounded-[12px] px-3.5 text-xs font-semibold text-[var(--text)] whitespace-nowrap"
                      >
                        <Phone className="h-3.5 w-3.5 text-[var(--accent)]" />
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
                        className="glass-strong pressable flex min-h-[40px] items-center gap-1.5 rounded-[12px] px-3.5 text-xs font-semibold text-[var(--text)] whitespace-nowrap"
                      >
                        <MessageCircle className="h-3.5 w-3.5 text-[var(--good)]" />
                        <span>WhatsApp</span>
                      </button>
                    </>
                  )}
                  <div className="ml-auto flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => openEditForm(st)}
                      aria-label={`Edit ${st.name}`}
                      className="glass-strong pressable grid h-10 w-10 place-items-center rounded-[12px] text-[var(--text)]"
                    >
                      <Edit3 className="h-4 w-4" />
                    </button>
                    <button
                      type="button"
                      onClick={() => onDeleteStaff(st.id)}
                      aria-label={`Delete ${st.name}`}
                      className="glass-strong pressable grid h-10 w-10 place-items-center rounded-[12px] text-[var(--bad)]"
                    >
                      <Trash2 className="h-4 w-4" />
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
        aria-label="Add Staff Member"
        className="glass-cta pressable fixed bottom-[102px] right-5 z-30 flex h-14 w-14 items-center justify-center rounded-[18px] shadow-xl sm:right-[max(24px,calc(50%-424px))]"
      >
        <Plus className="h-6 w-6" />
      </button>

      {/* STAFF FORM MODAL */}
      {formOpen && (
        <div
          className="fixed inset-0 z-50 flex items-end justify-center bg-black/75 p-0 sm:items-center sm:p-4"
          role="dialog"
          aria-modal="true"
          aria-label={editingId ? 'Edit Staff' : 'Add Staff'}
        >
          <form
            onSubmit={handleSaveStaff}
            className="glass-strong flex max-h-[92vh] w-full max-w-lg flex-col overflow-hidden rounded-t-[24px] sm:rounded-[24px]"
          >
            <div className="flex items-center justify-between border-b border-[var(--border)] px-4 py-3.5">
              <h2 className="text-[15px] font-bold text-[var(--text)]">
                {editingId ? 'Edit Staff Member' : 'Add Staff Member'}
              </h2>
              <button
                type="button"
                onClick={() => setFormOpen(false)}
                aria-label="Close staff dialog"
                className="glass-card grid h-10 w-10 place-items-center rounded-[12px] text-[var(--text)]"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="flex-1 space-y-3.5 overflow-y-auto overscroll-contain p-4">
              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div>
                  <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Full Name *</label>
                  <input
                    type="text"
                    value={name}
                    onChange={(e) => setName(e.target.value)}
                    placeholder="e.g. Sir Tariq Mahmood"
                    className="glass-input"
                    required
                  />
                </div>
                <div>
                  <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Designation *</label>
                  <input
                    type="text"
                    value={designation}
                    onChange={(e) => setDesignation(e.target.value)}
                    placeholder="e.g. Senior Lecturer"
                    className="glass-input"
                    required
                  />
                </div>
              </div>

              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div>
                  <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Subject / Dept</label>
                  <input
                    type="text"
                    value={subject}
                    onChange={(e) => setSubject(e.target.value)}
                    placeholder="e.g. Physics"
                    className="glass-input"
                  />
                </div>
                <div>
                  <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Phone Number</label>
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
                  <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Monthly Salary (Rs)</label>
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
                  <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Joining Date</label>
                  <input
                    type="date"
                    value={joiningDate}
                    onChange={(e) => setJoiningDate(e.target.value)}
                    className="glass-input"
                  />
                </div>
              </div>

              <div>
                <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Address</label>
                <input
                  type="text"
                  value={address}
                  onChange={(e) => setAddress(e.target.value)}
                  placeholder="Home address"
                  className="glass-input"
                />
              </div>

              {formError && <p className="text-xs font-semibold text-[var(--bad)]">{formError}</p>}
            </div>

            <div className="flex gap-3 border-t border-[var(--border)] p-4 pb-[max(16px,env(safe-area-inset-bottom))]">
              <button
                type="button"
                onClick={() => setFormOpen(false)}
                className="glass-card pressable min-h-[46px] flex-1 rounded-[14px] text-xs font-bold text-[var(--text)]"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="glass-cta pressable min-h-[46px] flex-1 rounded-[14px] text-xs font-bold"
              >
                {editingId ? 'Save Changes' : 'Save Staff'}
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
