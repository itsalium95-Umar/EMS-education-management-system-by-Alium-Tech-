import React, { useEffect, useMemo, useState } from 'react';
import {
  Camera,
  Edit3,
  FileText,
  MessageCircle,
  Phone,
  Plus,
  Search,
  Trash2,
  User,
  Wallet,
  X,
} from 'lucide-react';
import {
  EMSDatabase,
  EducationSystem,
  FeePayment,
  PaymentMethod,
  Student,
  formatMonthLabel,
  generateId,
  getClassesForSystem,
  getCurrentMonthISO,
  getGroupsForClass,
  getTodayISO,
} from '../types';
import {
  GeneratedPdf,
  generateFeeReceiptPdf,
  generateStudentFullRecordPdf,
} from '../utils/pdfGenerator';
import { compressImageFile, dialPhone, openWhatsAppText } from '../utils/share';

interface StudentsViewProps {
  db: EMSDatabase;
  initialMode: 'directory' | 'fees';
  openAddTrigger: number;
  openCollectTrigger: number;
  onAddStudent: (student: Student) => void;
  onUpdateStudent: (student: Student) => void;
  onDeleteStudent: (studentId: string) => void;
  onAddFee: (fee: FeePayment) => void;
  onDeleteFee: (feeId: string) => void;
  onPreviewPdf: (pdf: GeneratedPdf) => void;
}

export const StudentsView: React.FC<StudentsViewProps> = ({
  db,
  initialMode,
  openAddTrigger,
  openCollectTrigger,
  onAddStudent,
  onUpdateStudent,
  onDeleteStudent,
  onAddFee,
  onDeleteFee,
  onPreviewPdf,
}) => {
  const [subMode, setSubMode] = useState<'directory' | 'fees'>(initialMode);
  const [search, setSearch] = useState('');
  const [systemFilter, setSystemFilter] = useState<'ALL' | EducationSystem>('ALL');
  const [classFilter, setClassFilter] = useState<string>('ALL');

  // Student Add/Edit Modal State
  const [formOpen, setFormOpen] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [name, setName] = useState('');
  const [rollNo, setRollNo] = useState('');
  const [system, setSystem] = useState<EducationSystem>(db.settings.defaultSystem);
  const [classLevel, setClassLevel] = useState(
    getClassesForSystem(db.settings.defaultSystem)[0]
  );
  const [group, setGroup] = useState(
    getGroupsForClass(
      db.settings.defaultSystem,
      getClassesForSystem(db.settings.defaultSystem)[0]
    )[0]
  );
  const [monthlyFee, setMonthlyFee] = useState('');
  const [address, setAddress] = useState('');
  const [guardianName, setGuardianName] = useState('');
  const [guardianPhone, setGuardianPhone] = useState('');
  const [photoDataUrl, setPhotoDataUrl] = useState('');
  const [admissionDate, setAdmissionDate] = useState(getTodayISO());
  const [formError, setFormError] = useState('');

  // Profile Drawer State
  const [selectedStudentId, setSelectedStudentId] = useState<string | null>(null);

  // Fee Ledger & Collect Modal State
  const [feeMonth, setFeeMonth] = useState(getCurrentMonthISO());
  const [feeFilter, setFeeFilter] = useState<'all' | 'defaulters' | 'paid'>('all');
  const [collectModalOpen, setCollectModalOpen] = useState(false);
  const [feeStudentId, setFeeStudentId] = useState('');
  const [feeAmount, setFeeAmount] = useState('');
  const [feeMethod, setFeeMethod] = useState<PaymentMethod>('Cash');
  const [feeDate, setFeeDate] = useState(getTodayISO());
  const [feeNotes, setFeeNotes] = useState('');
  const [feeError, setFeeError] = useState('');

  useEffect(() => {
    setSubMode(initialMode);
  }, [initialMode]);

  useEffect(() => {
    if (openAddTrigger > 0) {
      openCreateStudent();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [openAddTrigger]);

  useEffect(() => {
    if (openCollectTrigger > 0) {
      setSubMode('fees');
      openCollectFeeModal(db.students[0]?.id || '');
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [openCollectTrigger]);

  const availableClassesForFilter = useMemo(() => {
    if (systemFilter === 'ALL') {
      return [...getClassesForSystem('PACTA'), ...getClassesForSystem('CAMBRIDGE')];
    }
    return getClassesForSystem(systemFilter);
  }, [systemFilter]);

  const filteredStudents = useMemo(() => {
    const q = search.trim().toLowerCase();
    return db.students.filter((s) => {
      if (systemFilter !== 'ALL' && s.system !== systemFilter) return false;
      if (classFilter !== 'ALL' && s.classLevel !== classFilter) return false;
      if (!q) return true;
      return (
        s.name.toLowerCase().includes(q) ||
        s.rollNo.toLowerCase().includes(q) ||
        s.guardianName.toLowerCase().includes(q) ||
        s.guardianPhone.toLowerCase().includes(q)
      );
    });
  }, [db.students, search, systemFilter, classFilter]);

  const paidInMonthMap = useMemo(() => {
    const map = new Map<string, FeePayment[]>();
    for (const f of db.fees) {
      if (f.month === feeMonth) {
        const list = map.get(f.studentId) || [];
        list.push(f);
        map.set(f.studentId, list);
      }
    }
    return map;
  }, [db.fees, feeMonth]);

  const feeStats = useMemo(() => {
    const expected = db.students.reduce((s, st) => s + (st.monthlyFee || 0), 0);
    const collected = db.fees
      .filter((f) => f.month === feeMonth)
      .reduce((s, f) => s + f.amount, 0);
    const pending = Math.max(0, expected - collected);
    const defaulters = db.students.filter(
      (st) => st.monthlyFee > 0 && !(paidInMonthMap.get(st.id)?.length)
    ).length;
    return { expected, collected, pending, defaulters };
  }, [db.students, db.fees, feeMonth, paidInMonthMap]);

  const filteredFeeStudents = useMemo(() => {
    return filteredStudents.filter((st) => {
      const paidList = paidInMonthMap.get(st.id) || [];
      const isPaid = paidList.length > 0;
      if (feeFilter === 'defaulters') return !isPaid;
      if (feeFilter === 'paid') return isPaid;
      return true;
    });
  }, [filteredStudents, paidInMonthMap, feeFilter]);

  function openCreateStudent() {
    const defSys = db.settings.defaultSystem;
    const cls = getClassesForSystem(defSys)[0];
    const grp = getGroupsForClass(defSys, cls)[0];
    setEditingId(null);
    setName('');
    setRollNo('');
    setSystem(defSys);
    setClassLevel(cls);
    setGroup(grp);
    setMonthlyFee('');
    setAddress('');
    setGuardianName('');
    setGuardianPhone('');
    setPhotoDataUrl('');
    setAdmissionDate(getTodayISO());
    setFormError('');
    setFormOpen(true);
  }

  function openEditStudent(s: Student) {
    setEditingId(s.id);
    setName(s.name);
    setRollNo(s.rollNo);
    setSystem(s.system);
    setClassLevel(s.classLevel);
    setGroup(s.group);
    setMonthlyFee(String(s.monthlyFee || ''));
    setAddress(s.address);
    setGuardianName(s.guardianName);
    setGuardianPhone(s.guardianPhone);
    setPhotoDataUrl(s.photoDataUrl);
    setAdmissionDate(s.admissionDate || getTodayISO());
    setFormError('');
    setFormOpen(true);
  }

  const handleSystemChange = (nextSys: EducationSystem) => {
    setSystem(nextSys);
    const nextCls = getClassesForSystem(nextSys)[0];
    setClassLevel(nextCls);
    setGroup(getGroupsForClass(nextSys, nextCls)[0]);
  };

  const handleClassChange = (nextCls: string) => {
    setClassLevel(nextCls);
    const validGroups = getGroupsForClass(system, nextCls);
    if (!validGroups.includes(group)) {
      setGroup(validGroups[0]);
    }
  };

  const handlePhotoUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const dataUrl = await compressImageFile(file, 320);
      setPhotoDataUrl(dataUrl);
    } catch {
      setFormError('Could not process selected photo.');
    }
  };

  const handleSubmitStudent = (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) {
      setFormError('Student name is required.');
      return;
    }
    if (!guardianPhone.trim()) {
      setFormError('Parent / Guardian phone number is required.');
      return;
    }

    const payload: Student = {
      id: editingId || generateId('stu'),
      name: name.trim(),
      rollNo: rollNo.trim(),
      system,
      classLevel,
      group,
      monthlyFee: Math.max(0, Number(monthlyFee) || 0),
      address: address.trim(),
      guardianName: guardianName.trim(),
      guardianPhone: guardianPhone.trim(),
      photoDataUrl,
      admissionDate,
      createdAt: editingId
        ? db.students.find((x) => x.id === editingId)?.createdAt || Date.now()
        : Date.now(),
    };

    if (editingId) {
      onUpdateStudent(payload);
    } else {
      onAddStudent(payload);
    }
    setFormOpen(false);
  };

  function openCollectFeeModal(studentId: string) {
    const stu = db.students.find((s) => s.id === studentId) || db.students[0];
    setFeeStudentId(stu?.id || '');
    setFeeAmount(stu ? String(stu.monthlyFee || '') : '');
    setFeeMethod('Cash');
    setFeeDate(getTodayISO());
    setFeeNotes('');
    setFeeError('');
    setCollectModalOpen(true);
  }

  const handleSaveFee = (e: React.FormEvent) => {
    e.preventDefault();
    const stu = db.students.find((s) => s.id === feeStudentId);
    if (!stu) {
      setFeeError('Please select a student.');
      return;
    }
    const amt = Number(feeAmount);
    if (!amt || amt <= 0) {
      setFeeError('Enter a valid fee amount greater than 0.');
      return;
    }
    const receiptNo = `RCP-${Date.now().toString().slice(-6)}`;
    const newFee: FeePayment = {
      id: generateId('fee'),
      receiptNo,
      studentId: stu.id,
      month: feeMonth,
      amount: amt,
      method: feeMethod,
      paidDate: feeDate,
      notes: feeNotes.trim(),
      createdAt: Date.now(),
    };
    onAddFee(newFee);
    setCollectModalOpen(false);

    const pdf = generateFeeReceiptPdf({
      branding: db.settings.branding,
      student: stu,
      fee: newFee,
    });
    onPreviewPdf(pdf);
  };

  const selectedStudent = db.students.find((s) => s.id === selectedStudentId) || null;

  const handleExportStudentFullPdf = (stu: Student) => {
    const pdf = generateStudentFullRecordPdf({
      branding: db.settings.branding,
      student: stu,
      attendance: db.attendance,
      fees: db.fees,
      reportCards: db.reportCards,
    });
    onPreviewPdf(pdf);
  };

  return (
    <div className="space-y-4">
      {/* Sub-mode Segmented Switcher */}
      <div className="glass-card grid grid-cols-2 gap-1.5 rounded-[22px] p-1.5">
        <button
          type="button"
          onClick={() => setSubMode('directory')}
          className={`pressable min-h-[44px] rounded-[16px] px-2 text-xs font-bold whitespace-nowrap shrink-0 transition-all ${
            subMode === 'directory' ? 'glass-cta' : 'text-[var(--muted)] hover:text-[var(--text)]'
          }`}
        >
          Students
        </button>
        <button
          type="button"
          onClick={() => setSubMode('fees')}
          className={`pressable min-h-[44px] rounded-[16px] px-2 text-xs font-bold whitespace-nowrap shrink-0 transition-all ${
            subMode === 'fees' ? 'glass-cta' : 'text-[var(--muted)] hover:text-[var(--text)]'
          }`}
        >
          Fee Ledger
        </button>
      </div>

      {/* Search & Filters */}
      <div className="glass-card space-y-3 rounded-[22px] p-4">
        <div className="relative">
          <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[var(--muted)]" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search by name, roll no, or phone..."
            className="glass-input pl-10"
          />
        </div>

        <div className="grid grid-cols-2 gap-2.5">
          <select
            aria-label="Filter by education system"
            value={systemFilter}
            onChange={(e) => {
              const val = e.target.value as 'ALL' | EducationSystem;
              setSystemFilter(val);
              setClassFilter('ALL');
            }}
            className="glass-input"
          >
            <option value="ALL">All Systems (PACTA & O/A)</option>
            <option value="PACTA">PACTA (KG–12)</option>
            <option value="CAMBRIDGE">Cambridge (O/A-Level)</option>
          </select>

          <select
            aria-label="Filter by class"
            value={classFilter}
            onChange={(e) => setClassFilter(e.target.value)}
            className="glass-input"
          >
            <option value="ALL">All Classes</option>
            {availableClassesForFilter.map((c) => (
              <option key={c} value={c}>
                {c}
              </option>
            ))}
          </select>
        </div>
      </div>

      {/* DIRECTORY MODE */}
      {subMode === 'directory' && (
        <>
          {filteredStudents.length === 0 ? (
            <div className="glass-card rounded-[22px] px-4 py-10 text-center">
              <p className="text-sm font-semibold text-[var(--text)]">
                {db.students.length === 0 ? 'No Students Added Yet' : 'No Matching Students'}
              </p>
              <p className="mt-1.5 text-xs leading-relaxed text-[var(--muted)]">
                {db.students.length === 0
                  ? 'Tap the + button below to enroll your first student.'
                  : 'Try clearing your search or changing class filters.'}
              </p>
            </div>
          ) : (
            <div className="space-y-3">
              {filteredStudents.map((stu) => {
                const currentPaid = (paidInMonthMap.get(stu.id) || []).reduce(
                  (sum, p) => sum + p.amount,
                  0
                );
                const isPaid = currentPaid > 0 || stu.monthlyFee === 0;
                return (
                  <div key={stu.id} className="glass-card rounded-[22px] p-4">
                    <div className="flex items-start gap-3">
                      {stu.photoDataUrl ? (
                        <img
                          src={stu.photoDataUrl}
                          alt={stu.name}
                          referrerPolicy="no-referrer"
                          className="h-12 w-12 shrink-0 rounded-[14px] border border-[var(--border)] object-cover"
                        />
                      ) : (
                        <div className="glass-strong grid h-12 w-12 shrink-0 place-items-center rounded-[14px] text-base font-bold text-[var(--accent)]">
                          {stu.name.charAt(0).toUpperCase()}
                        </div>
                      )}

                      <div className="min-w-0 flex-1">
                        <div className="flex items-start justify-between gap-2">
                          <button
                            type="button"
                            onClick={() => setSelectedStudentId(stu.id)}
                            className="min-w-0 flex-1 text-left"
                          >
                            <h3 className="truncate text-[15px] font-bold leading-snug text-[var(--text)]">
                              {stu.name}
                            </h3>
                            <p className="mt-0.5 truncate text-xs leading-snug text-[var(--muted)]">
                              Roll #{stu.rollNo || 'N/A'} · {stu.system} · {stu.classLevel} ({stu.group})
                            </p>
                          </button>

                          <span
                            className="tabular-nums shrink-0 text-xs font-bold leading-snug"
                            style={{ color: isPaid ? 'var(--good)' : 'var(--warn)' }}
                          >
                            {isPaid ? 'Fee Paid' : `Due Rs ${stu.monthlyFee.toLocaleString()}`}
                          </span>
                        </div>

                        <p className="mt-1.5 truncate text-xs text-[var(--muted)]">
                          Guardian: {stu.guardianName || '-'} · {stu.guardianPhone}
                        </p>

                        <div className="mt-3 flex flex-wrap items-center gap-2">
                          <button
                            type="button"
                            onClick={() => dialPhone(stu.guardianPhone)}
                            className="glass-strong pressable flex min-h-[40px] items-center gap-1.5 rounded-[12px] px-3.5 text-xs font-semibold text-[var(--text)] whitespace-nowrap shrink-0"
                          >
                            <Phone className="h-3.5 w-3.5 text-[var(--accent)]" />
                            <span>Call</span>
                          </button>
                          <button
                            type="button"
                            onClick={() =>
                              openWhatsAppText(
                                stu.guardianPhone,
                                `Assalam-o-Alaikum, message from ${db.settings.branding.name || 'EMS'} regarding ${stu.name} (${stu.classLevel}).`
                              )
                            }
                            className="glass-strong pressable flex min-h-[40px] items-center gap-1.5 rounded-[12px] px-3.5 text-xs font-semibold text-[var(--text)] whitespace-nowrap shrink-0"
                          >
                            <MessageCircle className="h-3.5 w-3.5 text-[var(--good)]" />
                            <span>WhatsApp</span>
                          </button>
                          <button
                            type="button"
                            onClick={() => handleExportStudentFullPdf(stu)}
                            className="glass-strong pressable flex min-h-[40px] items-center gap-1.5 rounded-[12px] px-3.5 text-xs font-semibold text-[var(--text)] whitespace-nowrap shrink-0"
                          >
                            <FileText className="h-3.5 w-3.5 text-[var(--accent)]" />
                            <span>Full PDF</span>
                          </button>
                          <button
                            type="button"
                            onClick={() => setSelectedStudentId(stu.id)}
                            className="glass-cta pressable ml-auto flex min-h-[40px] items-center gap-1.5 rounded-[12px] px-3.5 text-xs font-bold whitespace-nowrap shrink-0"
                          >
                            <User className="h-3.5 w-3.5" />
                            <span>Profile</span>
                          </button>
                        </div>
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          )}

          {/* Floating + Button */}
          <button
            type="button"
            onClick={openCreateStudent}
            aria-label="Add Student"
            className="glass-cta pressable fixed bottom-[102px] right-5 z-30 flex h-14 w-14 items-center justify-center rounded-[18px] shadow-xl sm:right-[max(24px,calc(50%-424px))]"
          >
            <Plus className="h-6 w-6" />
          </button>
        </>
      )}

      {/* FEE LEDGER MODE */}
      {subMode === 'fees' && (
        <div className="space-y-3.5">
          <div className="glass-card space-y-3.5 rounded-[22px] p-4">
            <div className="flex flex-wrap items-center justify-between gap-2.5">
              <div>
                <h2 className="text-[15px] font-bold leading-snug text-[var(--text)]">
                  Fee Dashboard ({formatMonthLabel(feeMonth)})
                </h2>
                <p className="mt-0.5 text-xs text-[var(--muted)]">
                  Select month to view defaulters or print A4 receipts
                </p>
              </div>
              <input
                type="month"
                aria-label="Fee Month"
                value={feeMonth}
                onChange={(e) => setFeeMonth(e.target.value)}
                className="glass-input w-auto font-mono-data text-xs"
              />
            </div>

            <div className="grid grid-cols-2 gap-2.5 sm:grid-cols-4">
              <div className="glass-strong rounded-[16px] p-3.5">
                <div className="text-[11px] font-medium text-[var(--muted)]">Expected</div>
                <div className="tabular-nums mt-1 break-words text-[13px] font-extrabold text-[var(--text)] sm:text-sm">
                  Rs {feeStats.expected.toLocaleString()}
                </div>
              </div>
              <div className="glass-strong rounded-[16px] p-3.5">
                <div className="text-[11px] font-medium text-[var(--muted)]">Collected</div>
                <div className="tabular-nums mt-1 break-words text-[13px] font-extrabold text-[var(--good)] sm:text-sm">
                  Rs {feeStats.collected.toLocaleString()}
                </div>
              </div>
              <div className="glass-strong rounded-[16px] p-3.5">
                <div className="text-[11px] font-medium text-[var(--muted)]">Pending</div>
                <div className="tabular-nums mt-1 break-words text-[13px] font-extrabold text-[var(--warn)] sm:text-sm">
                  Rs {feeStats.pending.toLocaleString()}
                </div>
              </div>
              <div className="glass-strong rounded-[16px] p-3.5">
                <div className="text-[11px] font-medium text-[var(--muted)]">Defaulters</div>
                <div className="tabular-nums mt-1 text-[13px] font-extrabold text-[var(--bad)] sm:text-sm">
                  {feeStats.defaulters}
                </div>
              </div>
            </div>

            <div className="grid grid-cols-3 gap-2">
              {(['all', 'defaulters', 'paid'] as const).map((f) => (
                <button
                  key={f}
                  type="button"
                  onClick={() => setFeeFilter(f)}
                  className={`pressable min-h-[42px] rounded-[12px] text-xs font-bold capitalize whitespace-nowrap ${
                    feeFilter === f
                      ? 'glass-cta'
                      : 'glass-strong border border-[var(--border)] text-[var(--text)]'
                  }`}
                >
                  {f}
                </button>
              ))}
            </div>
          </div>

          {filteredFeeStudents.length === 0 ? (
            <div className="glass-card rounded-[20px] px-4 py-10 text-center">
              <p className="text-sm font-semibold text-[var(--text)]">No Records in This View</p>
              <p className="mt-1 text-xs text-[var(--muted)]">
                Add students first, then collect monthly fees to generate A4 PDF receipts.
              </p>
            </div>
          ) : (
            <div className="space-y-2.5">
              {filteredFeeStudents.map((stu) => {
                const payments = paidInMonthMap.get(stu.id) || [];
                const totalPaid = payments.reduce((sum, p) => sum + p.amount, 0);
                const latestPayment = payments[payments.length - 1];
                return (
                  <div key={stu.id} className="glass-card rounded-[20px] p-4">
                    <div className="flex items-start justify-between gap-3">
                      <div className="min-w-0">
                        <h3 className="truncate text-[15px] font-bold text-[var(--text)]">{stu.name}</h3>
                        <p className="truncate text-xs text-[var(--muted)]">
                          Roll #{stu.rollNo || 'N/A'} · {stu.classLevel} ({stu.group})
                        </p>
                        <p className="tabular-nums mt-1 text-xs text-[var(--muted)]">
                          Monthly Fee: Rs {stu.monthlyFee.toLocaleString()} · Paid:{' '}
                          <span style={{ color: totalPaid > 0 ? 'var(--good)' : 'var(--warn)' }}>
                            Rs {totalPaid.toLocaleString()}
                          </span>
                        </p>
                      </div>

                      <div className="flex shrink-0 flex-col items-end gap-2">
                        {latestPayment ? (
                          <button
                            type="button"
                            onClick={() =>
                              onPreviewPdf(
                                generateFeeReceiptPdf({
                                  branding: db.settings.branding,
                                  student: stu,
                                  fee: latestPayment,
                                })
                              )
                            }
                            className="glass-strong pressable flex min-h-[38px] items-center gap-1.5 rounded-[12px] px-3 text-xs font-semibold text-[var(--accent)] whitespace-nowrap"
                          >
                            <FileText className="h-3.5 w-3.5" />
                            <span>Receipt PDF</span>
                          </button>
                        ) : (
                          <button
                            type="button"
                            onClick={() => openCollectFeeModal(stu.id)}
                            className="glass-cta pressable flex min-h-[38px] items-center gap-1.5 rounded-[12px] px-3 text-xs font-bold whitespace-nowrap"
                          >
                            <Wallet className="h-3.5 w-3.5" />
                            <span>Collect</span>
                          </button>
                        )}
                      </div>
                    </div>

                    {payments.length > 0 && (
                      <div className="mt-2.5 flex flex-wrap items-center justify-between gap-2 border-t border-[var(--border)] pt-2 text-[11px] text-[var(--muted)]">
                        <span className="font-mono-data">
                          {latestPayment.receiptNo} · {latestPayment.method} · {latestPayment.paidDate}
                        </span>
                        <div className="flex items-center gap-2">
                          <button
                            type="button"
                            onClick={() => openCollectFeeModal(stu.id)}
                            className="font-semibold text-[var(--accent)]"
                          >
                            + Add Payment
                          </button>
                          <button
                            type="button"
                            onClick={() => onDeleteFee(latestPayment.id)}
                            className="font-semibold text-[var(--bad)]"
                          >
                            Void
                          </button>
                        </div>
                      </div>
                    )}
                  </div>
                );
              })}
            </div>
          )}
        </div>
      )}

      {/* STUDENT ADD / EDIT MODAL */}
      {formOpen && (
        <div
          className="fixed inset-0 z-50 flex items-end justify-center bg-black/75 p-0 sm:items-center sm:p-4"
          role="dialog"
          aria-modal="true"
          aria-label={editingId ? 'Edit Student' : 'Add Student'}
        >
          <form
            onSubmit={handleSubmitStudent}
            className="glass-strong flex max-h-[92vh] w-full max-w-lg flex-col overflow-hidden rounded-t-[24px] sm:rounded-[24px]"
          >
            <div className="flex items-center justify-between border-b border-[var(--border)] px-4 py-3.5">
              <h2 className="text-[15px] font-bold text-[var(--text)]">
                {editingId ? 'Edit Student Profile' : 'Enroll New Student'}
              </h2>
              <button
                type="button"
                onClick={() => setFormOpen(false)}
                aria-label="Close form"
                className="glass-card grid h-10 w-10 place-items-center rounded-[12px] text-[var(--text)]"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="flex-1 space-y-3.5 overflow-y-auto overscroll-contain p-4">
              {/* Photo Picker */}
              <div className="flex items-center gap-3">
                {photoDataUrl ? (
                  <img
                    src={photoDataUrl}
                    alt="Student preview"
                    referrerPolicy="no-referrer"
                    className="h-16 w-16 rounded-[16px] border border-[var(--border)] object-cover"
                  />
                ) : (
                  <div className="glass-card grid h-16 w-16 place-items-center rounded-[16px] text-[var(--muted)]">
                    <Camera className="h-6 w-6" />
                  </div>
                )}
                <div className="flex flex-wrap gap-2">
                  <label className="glass-card pressable flex min-h-[42px] cursor-pointer items-center gap-1.5 rounded-[12px] px-3.5 text-xs font-semibold text-[var(--text)]">
                    <Camera className="h-4 w-4 text-[var(--accent)]" />
                    <span>{photoDataUrl ? 'Change Photo' : 'Upload Photo'}</span>
                    <input
                      type="file"
                      accept="image/*"
                      onChange={handlePhotoUpload}
                      className="hidden"
                    />
                  </label>
                  {photoDataUrl && (
                    <button
                      type="button"
                      onClick={() => setPhotoDataUrl('')}
                      className="glass-card min-h-[42px] rounded-[12px] px-3.5 text-xs font-semibold text-[var(--bad)]"
                    >
                      Remove
                    </button>
                  )}
                </div>
              </div>

              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div>
                  <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Student Full Name *</label>
                  <input
                    type="text"
                    value={name}
                    onChange={(e) => setName(e.target.value)}
                    placeholder="e.g. Ayesha Khan"
                    className="glass-input"
                    required
                  />
                </div>
                <div>
                  <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Roll Number</label>
                  <input
                    type="text"
                    value={rollNo}
                    onChange={(e) => setRollNo(e.target.value)}
                    placeholder="e.g. 104"
                    className="glass-input"
                  />
                </div>
              </div>

              <div>
                <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Education System</label>
                <div className="grid grid-cols-2 gap-2.5">
                  {(['PACTA', 'CAMBRIDGE'] as const).map((sys) => (
                    <button
                      key={sys}
                      type="button"
                      onClick={() => handleSystemChange(sys)}
                      className={`pressable min-h-[44px] rounded-[14px] px-2 text-xs font-bold whitespace-nowrap ${
                        system === sys
                          ? 'glass-cta'
                          : 'glass-strong border border-[var(--border)] text-[var(--text)]'
                      }`}
                    >
                      {sys === 'PACTA' ? 'PACTA (KG–12)' : 'Cambridge O/A'}
                    </button>
                  ))}
                </div>
              </div>

              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div>
                  <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Class / Level</label>
                  <select
                    value={classLevel}
                    onChange={(e) => handleClassChange(e.target.value)}
                    className="glass-input"
                  >
                    {getClassesForSystem(system).map((c) => (
                      <option key={c} value={c}>
                        {c}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Group / Stream</label>
                  <select
                    value={group}
                    onChange={(e) => setGroup(e.target.value)}
                    className="glass-input"
                  >
                    {getGroupsForClass(system, classLevel).map((g) => (
                      <option key={g} value={g}>
                        {g}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div>
                  <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Monthly Fee (Rs)</label>
                  <input
                    type="number"
                    min="0"
                    value={monthlyFee}
                    onChange={(e) => setMonthlyFee(e.target.value)}
                    placeholder="e.g. 5000"
                    className="glass-input"
                  />
                </div>
                <div>
                  <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Admission Date</label>
                  <input
                    type="date"
                    value={admissionDate}
                    onChange={(e) => setAdmissionDate(e.target.value)}
                    className="glass-input"
                  />
                </div>
              </div>

              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div>
                  <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Father / Guardian Name</label>
                  <input
                    type="text"
                    value={guardianName}
                    onChange={(e) => setGuardianName(e.target.value)}
                    placeholder="Guardian full name"
                    className="glass-input"
                  />
                </div>
                <div>
                  <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Parent / Guardian Phone *</label>
                  <input
                    type="tel"
                    value={guardianPhone}
                    onChange={(e) => setGuardianPhone(e.target.value)}
                    placeholder="03XX-XXXXXXX"
                    className="glass-input"
                    required
                  />
                </div>
              </div>

              <div>
                <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Home Address</label>
                <input
                  type="text"
                  value={address}
                  onChange={(e) => setAddress(e.target.value)}
                  placeholder="Street, sector, city"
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
                {editingId ? 'Save Changes' : 'Save Student'}
              </button>
            </div>
          </form>
        </div>
      )}

      {/* STUDENT FULL PROFILE DRAWER */}
      {selectedStudent && (
        <div
          className="fixed inset-0 z-50 flex items-end justify-center bg-black/75 p-0 sm:items-center sm:p-4"
          role="dialog"
          aria-modal="true"
          aria-label={selectedStudent.name}
        >
          <div className="glass-strong flex max-h-[92vh] w-full max-w-xl flex-col overflow-hidden rounded-t-[24px] sm:rounded-[24px]">
            <div className="flex items-center justify-between border-b border-[var(--border)] px-4 py-3.5">
              <div className="flex min-w-0 items-center gap-3">
                {selectedStudent.photoDataUrl ? (
                  <img
                    src={selectedStudent.photoDataUrl}
                    alt={selectedStudent.name}
                    referrerPolicy="no-referrer"
                    className="h-11 w-11 shrink-0 rounded-[12px] border border-[var(--border)] object-cover"
                  />
                ) : (
                  <div
                    className="grid h-11 w-11 shrink-0 place-items-center rounded-[12px] text-sm font-bold"
                    style={{ background: 'var(--accent)', color: 'var(--accent-ink)' }}
                  >
                    {selectedStudent.name.charAt(0).toUpperCase()}
                  </div>
                )}
                <div className="min-w-0">
                  <h2 className="truncate text-sm font-bold text-[var(--text)]">
                    {selectedStudent.name}
                  </h2>
                  <p className="truncate text-xs text-[var(--muted)]">
                    Roll #{selectedStudent.rollNo || 'N/A'} · {selectedStudent.system} · {selectedStudent.classLevel} ({selectedStudent.group})
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setSelectedStudentId(null)}
                className="glass-card grid h-10 w-10 shrink-0 place-items-center rounded-[12px] text-[var(--text)]"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="flex-1 space-y-3.5 overflow-y-auto overscroll-contain p-4">
              {/* Primary Export Full Record PDF CTA */}
              <button
                type="button"
                onClick={() => handleExportStudentFullPdf(selectedStudent)}
                className="glass-cta pressable flex min-h-[46px] w-full items-center justify-center gap-2 rounded-[16px] px-4 text-sm font-bold"
              >
                <FileText className="h-4 w-4 shrink-0" />
                <span>Export Full Record (PDF) & Share</span>
              </button>

              {/* Contact & Bio Card */}
              <div className="glass-card space-y-2.5 rounded-[22px] p-4 text-xs">
                <div className="flex justify-between gap-3">
                  <span className="shrink-0 text-[var(--muted)]">Guardian</span>
                  <span className="text-right font-semibold text-[var(--text)]">
                    {selectedStudent.guardianName || '-'}
                  </span>
                </div>
                <div className="flex justify-between gap-3">
                  <span className="shrink-0 text-[var(--muted)]">Phone</span>
                  <span className="font-mono-data text-right font-semibold text-[var(--text)]">
                    {selectedStudent.guardianPhone}
                  </span>
                </div>
                <div className="flex justify-between gap-3">
                  <span className="shrink-0 text-[var(--muted)]">Monthly Fee</span>
                  <span className="tabular-nums text-right font-semibold text-[var(--text)]">
                    Rs {selectedStudent.monthlyFee.toLocaleString()}
                  </span>
                </div>
                <div className="flex justify-between gap-3">
                  <span className="shrink-0 text-[var(--muted)]">Address</span>
                  <span className="break-words text-right text-[var(--text)]">
                    {selectedStudent.address || '-'}
                  </span>
                </div>

                <div className="grid grid-cols-3 gap-2 pt-2">
                  <button
                    type="button"
                    onClick={() => dialPhone(selectedStudent.guardianPhone)}
                    className="glass-strong pressable flex min-h-[42px] items-center justify-center gap-1.5 rounded-[12px] px-2 font-semibold text-[var(--text)]"
                  >
                    <Phone className="h-3.5 w-3.5 shrink-0 text-[var(--accent)]" />
                    <span>Call</span>
                  </button>
                  <button
                    type="button"
                    onClick={() =>
                      openWhatsAppText(
                        selectedStudent.guardianPhone,
                        `Assalam-o-Alaikum, update from ${db.settings.branding.name || 'EMS'} for ${selectedStudent.name}.`
                      )
                    }
                    className="glass-strong pressable flex min-h-[42px] items-center justify-center gap-1.5 rounded-[12px] px-2 font-semibold text-[var(--text)]"
                  >
                    <MessageCircle className="h-3.5 w-3.5 shrink-0 text-[var(--good)]" />
                    <span>WhatsApp</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      const sId = selectedStudent.id;
                      setSelectedStudentId(null);
                      openCollectFeeModal(sId);
                    }}
                    className="glass-strong pressable flex min-h-[42px] items-center justify-center gap-1.5 rounded-[12px] px-2 font-semibold text-[var(--accent)]"
                  >
                    <Wallet className="h-3.5 w-3.5 shrink-0" />
                    <span>Collect</span>
                  </button>
                </div>
              </div>

              {/* Attendance Summary */}
              {(() => {
                const stAtt = db.attendance.filter((a) => a.studentId === selectedStudent.id);
                const p = stAtt.filter((a) => a.status === 'P').length;
                const a = stAtt.filter((a) => a.status === 'A').length;
                const l = stAtt.filter((a) => a.status === 'L').length;
                const pct = stAtt.length > 0 ? Math.round(((p + l * 0.5) / stAtt.length) * 100) : 0;
                return (
                  <div className="glass-card rounded-[22px] p-4">
                    <h3 className="mb-2.5 text-xs font-bold text-[var(--text)]">
                      Attendance Record ({stAtt.length} days)
                    </h3>
                    <div className="grid grid-cols-2 gap-2 text-center text-xs sm:grid-cols-4">
                      <div className="glass-strong rounded-[14px] p-2.5">
                        <div className="text-[11px] text-[var(--muted)]">Present</div>
                        <div className="mt-0.5 tabular-nums font-bold text-[var(--good)]">{p}</div>
                      </div>
                      <div className="glass-strong rounded-[14px] p-2.5">
                        <div className="text-[11px] text-[var(--muted)]">Absent</div>
                        <div className="mt-0.5 tabular-nums font-bold text-[var(--bad)]">{a}</div>
                      </div>
                      <div className="glass-strong rounded-[14px] p-2.5">
                        <div className="text-[11px] text-[var(--muted)]">Late</div>
                        <div className="mt-0.5 tabular-nums font-bold text-[var(--warn)]">{l}</div>
                      </div>
                      <div className="glass-strong rounded-[14px] p-2.5">
                        <div className="text-[11px] text-[var(--muted)]">Rate</div>
                        <div className="mt-0.5 tabular-nums font-bold text-[var(--accent)]">{pct}%</div>
                      </div>
                    </div>
                  </div>
                );
              })()}

              {/* Fee History */}
              {(() => {
                const stFees = db.fees
                  .filter((f) => f.studentId === selectedStudent.id)
                  .sort((a, b) => b.paidDate.localeCompare(a.paidDate));
                return (
                  <div className="glass-card rounded-[22px] p-4">
                    <h3 className="mb-2.5 text-xs font-bold text-[var(--text)]">
                      Fee History ({stFees.length})
                    </h3>
                    {stFees.length === 0 ? (
                      <p className="text-xs text-[var(--muted)]">No fee payments recorded yet.</p>
                    ) : (
                      <div className="space-y-2">
                        {stFees.map((f) => (
                          <div
                            key={f.id}
                            className="glass-strong flex items-center justify-between gap-3 rounded-[14px] px-3.5 py-2.5 text-xs"
                          >
                            <div className="min-w-0">
                              <div className="font-semibold text-[var(--text)]">
                                {formatMonthLabel(f.month)} · Rs {f.amount.toLocaleString()}
                              </div>
                              <div className="font-mono-data text-[11px] text-[var(--muted)]">
                                {f.receiptNo} · {f.method} · {f.paidDate}
                              </div>
                            </div>
                            <button
                              type="button"
                              onClick={() =>
                                onPreviewPdf(
                                  generateFeeReceiptPdf({
                                    branding: db.settings.branding,
                                    student: selectedStudent,
                                    fee: f,
                                  })
                                )
                              }
                              className="glass-card pressable min-h-[36px] shrink-0 rounded-[10px] px-3 text-xs font-semibold text-[var(--accent)]"
                            >
                              Receipt
                            </button>
                          </div>
                        ))}
                      </div>
                    )}
                  </div>
                );
              })()}

              {/* Exam Results */}
              {(() => {
                const stReports = db.reportCards.filter(
                  (r) => r.studentId === selectedStudent.id
                );
                return (
                  <div className="glass-card rounded-[22px] p-4">
                    <h3 className="mb-2.5 text-xs font-bold text-[var(--text)]">
                      Exam Results ({stReports.length})
                    </h3>
                    {stReports.length === 0 ? (
                      <p className="text-xs text-[var(--muted)]">No report cards saved yet.</p>
                    ) : (
                      <div className="space-y-2">
                        {stReports.map((rc) => (
                          <div
                            key={rc.id}
                            className="glass-strong flex items-center justify-between gap-2 rounded-[14px] px-3.5 py-2.5 text-xs"
                          >
                            <div className="min-w-0">
                              <div className="font-semibold text-[var(--text)]">
                                {rc.examTitle} ({rc.termDate})
                              </div>
                              <div className="tabular-nums text-[11px] text-[var(--muted)]">
                                {rc.totalObtained}/{rc.totalMax} · {rc.percentage.toFixed(1)}% · Grade {rc.grade}
                              </div>
                            </div>
                          </div>
                        ))}
                      </div>
                    )}
                  </div>
                );
              })()}
            </div>

            <div className="grid grid-cols-2 gap-3 border-t border-[var(--border)] p-4 pb-[max(16px,env(safe-area-inset-bottom))]">
              <button
                type="button"
                onClick={() => {
                  const target = selectedStudent;
                  setSelectedStudentId(null);
                  openEditStudent(target);
                }}
                className="glass-card pressable flex min-h-[46px] items-center justify-center gap-1.5 rounded-[14px] text-xs font-bold text-[var(--text)]"
              >
                <Edit3 className="h-4 w-4" />
                <span>Edit Bio</span>
              </button>
              <button
                type="button"
                onClick={() => {
                  const id = selectedStudent.id;
                  setSelectedStudentId(null);
                  onDeleteStudent(id);
                }}
                className="glass-card pressable flex min-h-[46px] items-center justify-center gap-1.5 rounded-[14px] text-xs font-bold text-[var(--bad)]"
              >
                <Trash2 className="h-4 w-4" />
                <span>Delete Student</span>
              </button>
            </div>
          </div>
        </div>
      )}

      {/* COLLECT FEE MODAL */}
      {collectModalOpen && (
        <div
          className="fixed inset-0 z-50 flex items-end justify-center bg-black/75 p-0 sm:items-center sm:p-4"
          role="dialog"
          aria-modal="true"
          aria-label="Collect Fee"
        >
          <form
            onSubmit={handleSaveFee}
            className="glass-strong flex max-h-[92vh] w-full max-w-md flex-col overflow-hidden rounded-t-[24px] sm:rounded-[24px]"
          >
            <div className="flex items-center justify-between border-b border-[var(--border)] px-4 py-3.5">
              <h2 className="text-[15px] font-bold text-[var(--text)]">Collect Monthly Fee</h2>
              <button
                type="button"
                onClick={() => setCollectModalOpen(false)}
                aria-label="Close fee dialog"
                className="glass-card grid h-10 w-10 place-items-center rounded-[12px] text-[var(--text)]"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="flex-1 space-y-3.5 overflow-y-auto overscroll-contain p-4">
              <div>
                <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Student *</label>
                <select
                  value={feeStudentId}
                  onChange={(e) => {
                    const id = e.target.value;
                    setFeeStudentId(id);
                    const s = db.students.find((x) => x.id === id);
                    if (s) setFeeAmount(String(s.monthlyFee || ''));
                  }}
                  className="glass-input"
                  required
                >
                  <option value="">Select student...</option>
                  {db.students.map((s) => (
                    <option key={s.id} value={s.id}>
                      {s.name} ({s.classLevel} · Roll #{s.rollNo || 'N/A'})
                    </option>
                  ))}
                </select>
              </div>

              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div>
                  <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Fee Month</label>
                  <input
                    type="month"
                    value={feeMonth}
                    onChange={(e) => setFeeMonth(e.target.value)}
                    className="glass-input"
                    required
                  />
                </div>
                <div>
                  <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Amount (Rs) *</label>
                  <input
                    type="number"
                    min="1"
                    value={feeAmount}
                    onChange={(e) => setFeeAmount(e.target.value)}
                    className="glass-input"
                    required
                  />
                </div>
              </div>

              <div>
                <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Payment Method</label>
                <div className="grid grid-cols-2 gap-2 sm:grid-cols-4">
                  {(['Cash', 'Easypaisa', 'JazzCash', 'Bank'] as const).map((m) => (
                    <button
                      key={m}
                      type="button"
                      onClick={() => setFeeMethod(m)}
                      className={`pressable min-h-[42px] rounded-[12px] px-2 text-xs font-bold whitespace-nowrap ${
                        feeMethod === m
                          ? 'glass-cta'
                          : 'glass-strong border border-[var(--border)] text-[var(--text)]'
                      }`}
                    >
                      {m}
                    </button>
                  ))}
                </div>
              </div>

              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div>
                  <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Payment Date</label>
                  <input
                    type="date"
                    value={feeDate}
                    onChange={(e) => setFeeDate(e.target.value)}
                    className="glass-input"
                    required
                  />
                </div>
                <div>
                  <label className="mb-1.5 block text-xs font-medium text-[var(--muted)]">Notes</label>
                  <input
                    type="text"
                    value={feeNotes}
                    onChange={(e) => setFeeNotes(e.target.value)}
                    placeholder="Optional"
                    className="glass-input"
                  />
                </div>
              </div>

              {feeError && <p className="text-xs font-semibold text-[var(--bad)]">{feeError}</p>}
            </div>

            <div className="flex gap-3 border-t border-[var(--border)] p-4 pb-[max(16px,env(safe-area-inset-bottom))]">
              <button
                type="button"
                onClick={() => setCollectModalOpen(false)}
                className="glass-card pressable min-h-[46px] flex-1 rounded-[14px] text-xs font-bold text-[var(--text)]"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="glass-cta pressable min-h-[46px] flex-1 rounded-[14px] text-xs font-bold"
              >
                Save &amp; Print Receipt
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
