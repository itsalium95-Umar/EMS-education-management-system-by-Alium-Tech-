import React, { useEffect, useMemo, useState } from 'react';
import {
  Camera,
  FileText,
  GraduationCap,
  MessageCircle,
  Phone,
  Plus,
  Wallet,
  X,
} from 'lucide-react';
import {
  BOARD_SYSTEMS,
  EMSDatabase,
  EducationSystem,
  FeePayment,
  PaymentMethod,
  Student,
  generateId,
  getClassesForSystem,
  getCurrentMonthISO,
  getGroupsForClass,
  getSystemLabel,
  getTodayISO,
  normalizeEducationSystem,
  normalizeGroupForClass,
} from '../types';
import { GeneratedPdf, generateFeeReceiptPdf, generateStudentFullRecordPdf } from '../utils/pdfGenerator';
import { isDemoStudentId } from '../db/demoData';
import { compressImageFile, dialPhone, openWhatsAppText } from '../utils/share';
import {
  ConfirmDialog,
  EmsAvatar,
  EmptyState,
  ExpandingSearchHeader,
  OriginSelect,
  SegmentedControl,
  StatusLabel,
  triggerHaptic,
} from './EmsUi';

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
  onRemoveDemoStudents: () => void;
  onPreviewPdf: (pdf: GeneratedPdf) => void;
  onShowMessage: (msg: string) => void;
  onNotifyIsland?: (runningLabel: string, completedLabel: string) => void;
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
  onRemoveDemoStudents,
  onPreviewPdf,
  onShowMessage,
  onNotifyIsland,
}) => {
  const demoCount = useMemo(
    () => db.students.filter((s) => isDemoStudentId(s.id)).length,
    [db.students]
  );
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
  const [attemptedStudentSubmit, setAttemptedStudentSubmit] = useState(false);
  const [photoError, setPhotoError] = useState('');

  // Profile & Confirm Dialog State
  const [selectedStudentId, setSelectedStudentId] = useState<string | null>(null);
  const [deleteCandidate, setDeleteCandidate] = useState<Student | null>(null);
  const [voidFeeCandidate, setVoidFeeCandidate] = useState<FeePayment | null>(null);

  // Fee Ledger & Collect Modal State
  const [feeMonth, setFeeMonth] = useState(getCurrentMonthISO());
  const [feeFilter, setFeeFilter] = useState<'all' | 'defaulters' | 'paid'>('all');
  const [collectModalOpen, setCollectModalOpen] = useState(false);
  const [feeStudentId, setFeeStudentId] = useState('');
  const [feeAmount, setFeeAmount] = useState('');
  const [feeMethod, setFeeMethod] = useState<PaymentMethod>('Cash');
  const [feeDate, setFeeDate] = useState(getTodayISO());
  const [feeNotes, setFeeNotes] = useState('');
  const [attemptedFeeSubmit, setAttemptedFeeSubmit] = useState(false);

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
      if (db.students.length === 0) {
        onShowMessage('Enroll a student first to collect fees.');
      } else {
        openCollectFeeModal(db.students[0].id);
      }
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
        s.guardianPhone.toLowerCase().includes(q) ||
        s.group.toLowerCase().includes(q)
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
    const defaulters = db.students.filter(
      (st) => st.monthlyFee > 0 && !(paidInMonthMap.get(st.id)?.length)
    ).length;
    return { expected, collected, defaulters };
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
    const defSys = normalizeEducationSystem(db.settings.defaultSystem);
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
    setAttemptedStudentSubmit(false);
    setPhotoError('');
    setFormOpen(true);
  }

  function openEditStudent(s: Student) {
    const normSys = normalizeEducationSystem(s.system);
    setEditingId(s.id);
    setName(s.name);
    setRollNo(s.rollNo);
    setSystem(normSys);
    setClassLevel(s.classLevel);
    setGroup(normalizeGroupForClass(normSys, s.classLevel, s.group));
    setMonthlyFee(s.monthlyFee > 0 ? String(s.monthlyFee) : '');
    setAddress(s.address);
    setGuardianName(s.guardianName);
    setGuardianPhone(s.guardianPhone);
    setPhotoDataUrl(s.photoDataUrl);
    setAdmissionDate(s.admissionDate || getTodayISO());
    setAttemptedStudentSubmit(false);
    setPhotoError('');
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
      setPhotoError('');
    } catch {
      setPhotoError('Could not process selected photo.');
    }
  };

  const handleSubmitStudent = (e: React.FormEvent) => {
    e.preventDefault();
    setAttemptedStudentSubmit(true);
    if (!name.trim() || !guardianPhone.trim()) return;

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
      onShowMessage(`${payload.name} updated.`);
    } else {
      onAddStudent(payload);
      onShowMessage(`${payload.name} enrolled.`);
    }
    setFormOpen(false);
  };

  function openCollectFeeModal(studentId: string) {
    const stu = db.students.find((s) => s.id === studentId) || db.students[0];
    setFeeStudentId(stu?.id || '');
    setFeeAmount(stu && stu.monthlyFee > 0 ? String(stu.monthlyFee) : '');
    setFeeMethod('Cash');
    setFeeDate(getTodayISO());
    setFeeNotes('');
    setAttemptedFeeSubmit(false);
    setCollectModalOpen(true);
  }

  const handleSaveFee = (e: React.FormEvent) => {
    e.preventDefault();
    setAttemptedFeeSubmit(true);
    const stu = db.students.find((s) => s.id === feeStudentId);
    const amt = Number(feeAmount) || 0;
    if (!stu || amt <= 0) return;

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
    onShowMessage(`Fee recorded: Rs ${amt.toLocaleString()}`);
    setCollectModalOpen(false);

    onNotifyIsland?.('Generating receipt PDF…', 'Receipt PDF ready');
    const pdf = generateFeeReceiptPdf({
      branding: db.settings.branding,
      student: stu,
      fee: newFee,
    });
    triggerHaptic('confirm');
    onPreviewPdf(pdf);
  };

  const selectedStudent = db.students.find((s) => s.id === selectedStudentId) || null;
  const collectTargetStudent = db.students.find((s) => s.id === feeStudentId) || null;

  const handleExportStudentFullPdf = (stu: Student) => {
    onNotifyIsland?.('Building student PDF…', `${stu.name} PDF ready`);
    const pdf = generateStudentFullRecordPdf({
      branding: db.settings.branding,
      student: stu,
      attendance: db.attendance,
      fees: db.fees,
      reportCards: db.reportCards,
    });
    triggerHaptic('confirm');
    onPreviewPdf(pdf);
  };

  const displayedList = subMode === 'fees' ? filteredFeeStudents : filteredStudents;

  return (
    <div className="space-y-3">
      <SegmentedControl
        options={[
          { id: 'directory', label: 'Directory' },
          { id: 'fees', label: 'Fee Ledger' },
        ]}
        selectedId={subMode}
        onSelect={(id) => setSubMode(id as 'directory' | 'fees')}
      />

      {/* Expanding Search & Origin-Aware Filters */}
      <div className="space-y-2">
        <ExpandingSearchHeader
          title={subMode === 'fees' ? 'Fee Ledger' : 'Students'}
          countLabel={displayedList.length > 0 ? String(displayedList.length) : undefined}
          query={search}
          onQueryChange={setSearch}
          placeholder="Search name, roll no, or phone"
        />

        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex flex-wrap items-center gap-2">
            {(
              [
                { code: 'ALL', label: 'All' },
                ...BOARD_SYSTEMS.map((b) => ({ code: b.id, label: b.shortLabel })),
              ] as Array<{ code: 'ALL' | EducationSystem; label: string }>
            ).map(({ code, label }) => {
              const selected = systemFilter === code;
              return (
                <button
                  key={code}
                  type="button"
                  onClick={() => {
                    triggerHaptic('light');
                    setSystemFilter(code);
                    setClassFilter('ALL');
                  }}
                  className="pressable type-label min-h-[36px] rounded-[12px] px-3 whitespace-nowrap"
                  style={
                    selected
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
                  {label}
                </button>
              );
            })}
          </div>

          <OriginSelect
            value={classFilter}
            alignRight
            onChange={setClassFilter}
            options={[
              { value: 'ALL', label: 'All Classes' },
              ...availableClassesForFilter.map((c) => ({ value: c, label: c })),
            ]}
            className="min-w-[144px]"
          />
        </div>
      </div>

      {/* Fee Ledger Compact Stat Strip & Filter */}
      {subMode === 'fees' && (
        <div className="space-y-2.5">
          <div className="glass-card grid grid-cols-3 divide-x divide-[var(--border-subtle)] overflow-hidden rounded-[16px] py-3">
            <div className="px-3 text-start">
              <div className="text-[11px] font-medium text-[var(--muted)]">Expected</div>
              <div className="tabular-nums mt-0.5 truncate text-sm font-bold text-[var(--text)]">
                Rs {feeStats.expected.toLocaleString()}
              </div>
            </div>
            <div className="px-3 text-start">
              <div className="text-[11px] font-medium text-[var(--muted)]">Collected</div>
              <div className="tabular-nums mt-0.5 truncate text-sm font-bold text-[var(--good)]">
                Rs {feeStats.collected.toLocaleString()}
              </div>
            </div>
            <div className="px-3 text-start">
              <div className="text-[11px] font-medium text-[var(--muted)]">Pending</div>
              <div className="tabular-nums mt-0.5 truncate text-sm font-bold text-[var(--bad)]">
                {feeStats.defaulters}
              </div>
            </div>
          </div>

          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="flex items-center gap-1.5">
              {(['all', 'defaulters', 'paid'] as const).map((f) => {
                const active = feeFilter === f;
                return (
                  <button
                    key={f}
                    type="button"
                    onClick={() => setFeeFilter(f)}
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
                    {f === 'all' ? 'All' : f === 'defaulters' ? 'Pending' : 'Paid'}
                  </button>
                );
              })}
            </div>
            <input
              type="month"
              aria-label="Fee Month"
              value={feeMonth}
              onChange={(e) => setFeeMonth(e.target.value)}
              className="glass-input min-h-[36px] w-auto py-1.5 font-mono-data text-xs"
            />
          </div>
        </div>
      )}

      {subMode === 'directory' && demoCount > 0 && (
        <div className="glass-card flex items-center justify-between gap-2 rounded-[16px] px-4 py-2 text-start">
          <span className="truncate text-xs font-medium text-[var(--muted)]">
            {demoCount} sample students loaded
          </span>
          <button
            type="button"
            onClick={onRemoveDemoStudents}
            className="pressable shrink-0 rounded-[10px] px-2.5 py-1.5 text-xs font-semibold text-[var(--bad)] hover:bg-[var(--surface-subtle)]"
          >
            Remove Sample
          </button>
        </div>
      )}

      {/* STUDENT CARDS */}
      {displayedList.length === 0 ? (
        <EmptyState
          Icon={GraduationCap}
          title={db.students.length === 0 ? 'No students enrolled' : 'No matching students'}
          subtitle={
            db.students.length === 0
              ? 'Enroll your first student to manage classes, fee receipts, and report cards.'
              : 'Adjust your search or system filter.'
          }
          actionLabel={db.students.length === 0 && subMode === 'directory' ? 'Enroll Student' : undefined}
          onAction={
            db.students.length === 0 && subMode === 'directory' ? openCreateStudent : undefined
          }
        />
      ) : (
        <div className={`space-y-3 ${subMode === 'directory' ? 'pb-24' : 'pb-4'}`}>
          {displayedList.map((stu) => {
            const monthPayments = paidInMonthMap.get(stu.id) || [];
            const paidThisMonth = monthPayments.reduce((sum, p) => sum + p.amount, 0);
            const latestPayment = monthPayments[monthPayments.length - 1];
            const isPaid = paidThisMonth > 0 || stu.monthlyFee === 0;

            return (
              <div
                key={stu.id}
                className="glass-card space-y-3 rounded-[20px] p-4 text-start"
              >
                <div className="flex items-center gap-3">
                  <EmsAvatar name={stu.name} imageUrl={stu.photoDataUrl} size="md" />

                  <button
                    type="button"
                    onClick={() => setSelectedStudentId(stu.id)}
                    className="min-w-0 flex-1 text-start"
                  >
                    <h3 className="truncate text-[16px] font-semibold leading-snug text-[var(--text)]">
                      {stu.name}
                    </h3>
                    <p className="mt-0.5 truncate text-xs leading-snug text-[var(--muted)]">
                      Roll #{stu.rollNo || '—'} · {stu.classLevel} ({stu.group})
                    </p>
                  </button>

                  <StatusLabel
                    text={isPaid ? 'Paid' : `Due Rs ${stu.monthlyFee.toLocaleString()}`}
                    tone={isPaid ? 'good' : 'warn'}
                  />
                </div>

                <div className="ems-divider" />

                <div className="flex flex-wrap items-center gap-1">
                  <button
                    type="button"
                    onClick={() => dialPhone(stu.guardianPhone)}
                    className="pressable inline-flex min-h-[40px] items-center gap-1 rounded-[10px] px-2.5 text-xs font-medium text-[var(--accent)] hover:bg-[var(--surface-subtle)]"
                  >
                    <Phone className="h-4 w-4 shrink-0" />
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
                    className="pressable inline-flex min-h-[40px] items-center gap-1 rounded-[10px] px-2.5 text-xs font-medium text-[var(--accent)] hover:bg-[var(--surface-subtle)]"
                  >
                    <MessageCircle className="h-4 w-4 shrink-0" />
                    <span>WhatsApp</span>
                  </button>

                  <div className="ml-auto flex items-center gap-1.5">
                    {subMode === 'fees' && latestPayment ? (
                      <>
                        <button
                          type="button"
                          onClick={() => setVoidFeeCandidate(latestPayment)}
                          className="pressable min-h-[40px] rounded-[10px] px-2 text-xs font-medium text-[var(--bad)] hover:bg-[var(--surface-subtle)]"
                        >
                          Void
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            onNotifyIsland?.('Generating receipt PDF…', 'Receipt PDF ready');
                            onPreviewPdf(
                              generateFeeReceiptPdf({
                                branding: db.settings.branding,
                                student: stu,
                                fee: latestPayment,
                              })
                            );
                          }}
                          className="pressable inline-flex min-h-[40px] items-center gap-1 rounded-[10px] px-2.5 text-xs font-medium text-[var(--accent)] hover:bg-[var(--surface-subtle)]"
                        >
                          <FileText className="h-4 w-4 shrink-0" />
                          <span>Receipt</span>
                        </button>
                      </>
                    ) : subMode === 'fees' ? (
                      <button
                        type="button"
                        onClick={() => openCollectFeeModal(stu.id)}
                        className="glass-cta pressable inline-flex min-h-[40px] items-center gap-1 rounded-[12px] px-3 text-xs font-semibold whitespace-nowrap"
                      >
                        <Wallet className="h-4 w-4 shrink-0" />
                        <span>Collect</span>
                      </button>
                    ) : (
                      <button
                        type="button"
                        onClick={() => handleExportStudentFullPdf(stu)}
                        className="pressable inline-flex min-h-[40px] items-center gap-1 rounded-[10px] px-2.5 text-xs font-medium text-[var(--accent)] hover:bg-[var(--surface-subtle)]"
                      >
                        <FileText className="h-4 w-4 shrink-0" />
                        <span>Record PDF</span>
                      </button>
                    )}
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Floating + Button in Directory mode */}
      {subMode === 'directory' && (
        <button
          type="button"
          onClick={openCreateStudent}
          aria-label="Enroll Student"
          className="glass-cta pressable fixed bottom-[92px] right-4 z-30 flex h-14 w-14 items-center justify-center rounded-[16px] shadow-lg sm:right-[max(24px,calc(50%-424px))]"
        >
          <Plus className="h-6 w-6" />
        </button>
      )}

      {/* STUDENT ADD / EDIT DIALOG */}
      {formOpen && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4"
          role="dialog"
          aria-modal="true"
          aria-label={editingId ? 'Edit Student' : 'Enroll Student'}
        >
          <form
            onSubmit={handleSubmitStudent}
            noValidate
            className="glass-strong flex max-h-[90vh] w-full max-w-lg flex-col overflow-hidden rounded-[20px]"
          >
            <div className="flex items-center justify-between gap-3 px-4 py-3">
              <h2 className="truncate text-[18px] font-bold text-[var(--text)]">
                {editingId ? 'Edit Student' : 'Enroll Student'}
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
              {/* Photo Picker */}
              <div className="flex items-center gap-3">
                <EmsAvatar name={name || 'S'} imageUrl={photoDataUrl} size="md" />
                <label className="pressable flex min-h-[46px] flex-1 cursor-pointer items-center justify-center gap-2 rounded-[12px] border border-[var(--border)] px-3 text-sm font-semibold text-[var(--accent)] hover:bg-[var(--surface-subtle)]">
                  <Camera className="h-4 w-4 shrink-0" />
                  <span>{photoDataUrl ? 'Change Photo' : 'Add Student Photo'}</span>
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
                    className="pressable min-h-[46px] rounded-[12px] px-3 text-xs font-semibold text-[var(--bad)]"
                  >
                    Remove
                  </button>
                )}
              </div>
              {photoError && <p className="text-xs text-[var(--bad)]">{photoError}</p>}

              <div>
                <label className="mb-1.5 block text-xs font-semibold text-[var(--muted)]">
                  Student Name *
                </label>
                <input
                  type="text"
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="e.g. Ayesha Khan"
                  className="glass-input"
                  style={
                    attemptedStudentSubmit && !name.trim()
                      ? { borderColor: 'var(--bad)' }
                      : undefined
                  }
                />
                {attemptedStudentSubmit && !name.trim() && (
                  <p className="mt-1 text-xs text-[var(--bad)]">
                    Enter student&apos;s full name
                  </p>
                )}
              </div>

              <div className="grid grid-cols-2 gap-2">
                <div>
                  <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                    Roll No
                  </label>
                  <input
                    type="text"
                    value={rollNo}
                    onChange={(e) => setRollNo(e.target.value)}
                    placeholder="e.g. 104"
                    className="glass-input"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                    Monthly Fee (Rs)
                  </label>
                  <input
                    type="number"
                    min="0"
                    value={monthlyFee}
                    onChange={(e) => setMonthlyFee(e.target.value)}
                    placeholder="e.g. 5000"
                    className="glass-input"
                  />
                </div>
              </div>

              <div>
                <div className="mb-1 flex items-center justify-between gap-2">
                  <label className="block text-xs font-medium text-[var(--muted)]">
                    Education Board
                  </label>
                  <span className="truncate text-[11px] font-medium text-[var(--accent)]">
                    {getSystemLabel(system)}
                  </span>
                </div>
                <SegmentedControl
                  options={BOARD_SYSTEMS.map((b) => ({ id: b.id, label: b.compactLabel }))}
                  selectedId={system}
                  onSelect={(id) => handleSystemChange(id as EducationSystem)}
                />
              </div>

              <div className="grid grid-cols-2 gap-2">
                <div>
                  <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                    Class / Level
                  </label>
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
                  <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                    Group / Stream
                  </label>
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

              <div>
                <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                  Guardian Name
                </label>
                <input
                  type="text"
                  value={guardianName}
                  onChange={(e) => setGuardianName(e.target.value)}
                  placeholder="Guardian full name"
                  className="glass-input"
                />
              </div>

              <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                <div>
                  <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                    Guardian Phone *
                  </label>
                  <input
                    type="tel"
                    value={guardianPhone}
                    onChange={(e) => setGuardianPhone(e.target.value)}
                    placeholder="03XX-XXXXXXX"
                    className="glass-input"
                    style={
                      attemptedStudentSubmit && !guardianPhone.trim()
                        ? { borderColor: 'var(--bad)' }
                        : undefined
                    }
                  />
                  {attemptedStudentSubmit && !guardianPhone.trim() && (
                    <p className="mt-1 text-xs text-[var(--bad)]">
                      Enter guardian contact number
                    </p>
                  )}
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                    Admission Date
                  </label>
                  <input
                    type="date"
                    value={admissionDate}
                    onChange={(e) => setAdmissionDate(e.target.value)}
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
                  placeholder="Street, sector, city"
                  className="glass-input"
                />
              </div>
            </div>

            <div className="flex items-center justify-center gap-1 bg-[var(--accent-container)] px-4 py-1 text-[11px] font-semibold text-[var(--accent)]">
              <span>Scroll down to review all fields</span>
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
                {editingId ? 'Save Changes' : 'Enroll'}
              </button>
            </div>
          </form>
        </div>
      )}

      {/* STUDENT PROFILE DIALOG */}
      {selectedStudent && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4"
          role="dialog"
          aria-modal="true"
          aria-label={selectedStudent.name}
        >
          <div className="glass-strong flex max-h-[90vh] w-full max-w-lg flex-col overflow-hidden rounded-[20px]">
            <div className="flex items-center justify-between gap-3 px-4 py-3">
              <div className="min-w-0 flex-1 text-start">
                <h2 className="truncate text-[18px] font-bold text-[var(--text)]">
                  {selectedStudent.name}
                </h2>
                <p className="mt-0.5 truncate text-xs text-[var(--muted)]">
                  Roll #{selectedStudent.rollNo || '—'} · {selectedStudent.classLevel} (
                  {selectedStudent.group})
                </p>
              </div>
              <button
                type="button"
                onClick={() => setSelectedStudentId(null)}
                aria-label="Close"
                className="pressable grid h-9 w-9 shrink-0 place-items-center rounded-[10px] text-[var(--muted)] hover:text-[var(--text)]"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="ems-divider" />

            <div className="flex-1 space-y-3 overflow-y-auto overscroll-contain p-4 text-start">
              <div className="flex items-center gap-4">
                <EmsAvatar
                  name={selectedStudent.name}
                  imageUrl={selectedStudent.photoDataUrl}
                  size="lg"
                />
                <div className="min-w-0 flex-1 space-y-0.5">
                  <p className="truncate text-sm font-semibold text-[var(--text)]">
                    {selectedStudent.guardianName || 'Guardian Not Set'}
                  </p>
                  <p className="font-mono-data text-xs text-[var(--muted)]">
                    {selectedStudent.guardianPhone}
                  </p>
                  {selectedStudent.address && (
                    <p className="line-clamp-2 text-xs text-[var(--muted)]">
                      {selectedStudent.address}
                    </p>
                  )}
                </div>
              </div>

              <div className="ems-divider" />

              {(() => {
                const stAtt = db.attendance.filter((a) => a.studentId === selectedStudent.id);
                const pCount = stAtt.filter((a) => a.status === 'P').length;
                const aCount = stAtt.filter((a) => a.status === 'A').length;
                const lCount = stAtt.filter((a) => a.status === 'L').length;
                const stFees = db.fees
                  .filter((f) => f.studentId === selectedStudent.id)
                  .sort((a, b) => b.paidDate.localeCompare(a.paidDate));
                const stReports = db.reportCards.filter(
                  (r) => r.studentId === selectedStudent.id
                );

                return (
                  <div className="space-y-2 text-xs">
                    <div className="flex items-center justify-between gap-3">
                      <span className="text-[var(--muted)]">Attendance</span>
                      <span className="font-medium text-[var(--text)]">
                        {pCount} Present · {aCount} Absent · {lCount} Leave
                      </span>
                    </div>
                    <div className="flex items-center justify-between gap-3">
                      <span className="text-[var(--muted)]">Fees Paid</span>
                      <span className="tabular-nums font-medium text-[var(--text)]">
                        Rs {stFees.reduce((s, f) => s + f.amount, 0).toLocaleString()} (
                        {stFees.length} receipt(s))
                      </span>
                    </div>
                    <div className="flex items-center justify-between gap-3">
                      <span className="text-[var(--muted)]">Report Cards</span>
                      <span className="font-medium text-[var(--text)]">
                        {stReports.length} saved
                      </span>
                    </div>

                    {stFees.length > 0 && (
                      <>
                        <div className="ems-divider my-2" />
                        <p className="text-xs font-semibold text-[var(--text)]">
                          Recent Receipts
                        </p>
                        <div className="divide-y divide-[var(--border-subtle)]">
                          {stFees.slice(0, 4).map((f) => (
                            <div
                              key={f.id}
                              className="flex items-center justify-between gap-2 py-2"
                            >
                              <div className="min-w-0">
                                <p className="truncate font-semibold text-[var(--text)]">
                                  {f.month} · Rs {f.amount.toLocaleString()}
                                </p>
                                <p className="font-mono-data text-[11px] text-[var(--muted)]">
                                  {f.receiptNo} · {f.method} · {f.paidDate}
                                </p>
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
                                className="pressable min-h-[34px] shrink-0 rounded-[10px] px-2.5 text-xs font-semibold text-[var(--accent)] hover:bg-[var(--surface-subtle)]"
                              >
                                Receipt
                              </button>
                            </div>
                          ))}
                        </div>
                      </>
                    )}
                  </div>
                );
              })()}

              <div className="ems-divider" />

              <button
                type="button"
                onClick={() => handleExportStudentFullPdf(selectedStudent)}
                className="glass-cta pressable flex min-h-[46px] w-full items-center justify-center gap-2 rounded-[16px] text-sm font-semibold"
              >
                <FileText className="h-4 w-4 shrink-0" />
                <span>Export Full Record (PDF)</span>
              </button>

              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() => {
                    const sId = selectedStudent.id;
                    setSelectedStudentId(null);
                    openCollectFeeModal(sId);
                  }}
                  className="pressable min-h-[46px] flex-1 rounded-[16px] border border-[var(--border)] text-sm font-semibold text-[var(--accent)] hover:bg-[var(--surface-subtle)]"
                >
                  Collect Fee
                </button>
                <button
                  type="button"
                  onClick={() => {
                    const stu = selectedStudent;
                    setSelectedStudentId(null);
                    setDeleteCandidate(stu);
                  }}
                  className="pressable min-h-[46px] rounded-[16px] px-4 text-sm font-semibold text-[var(--bad)] hover:bg-[var(--surface-subtle)]"
                >
                  Delete
                </button>
              </div>
            </div>

            <div className="ems-divider" />

            <div className="flex items-center justify-end gap-2 px-4 py-3">
              <button
                type="button"
                onClick={() => setSelectedStudentId(null)}
                className="pressable min-h-[40px] rounded-[12px] px-4 text-sm font-semibold text-[var(--accent)] hover:bg-[var(--surface-subtle)]"
              >
                Close
              </button>
              <button
                type="button"
                onClick={() => {
                  const target = selectedStudent;
                  setSelectedStudentId(null);
                  openEditStudent(target);
                }}
                className="glass-cta pressable min-h-[46px] rounded-[12px] px-5 text-sm font-semibold"
              >
                Edit
              </button>
            </div>
          </div>
        </div>
      )}

      {/* COLLECT FEE DIALOG */}
      {collectModalOpen && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4"
          role="dialog"
          aria-modal="true"
          aria-label="Collect Fee"
        >
          <form
            onSubmit={handleSaveFee}
            noValidate
            className="glass-strong flex max-h-[90vh] w-full max-w-md flex-col overflow-hidden rounded-[20px]"
          >
            <div className="flex items-center justify-between gap-3 px-4 py-3">
              <div className="min-w-0 flex-1 text-start">
                <h2 className="truncate text-[18px] font-bold text-[var(--text)]">
                  Collect Fee
                </h2>
                {collectTargetStudent && (
                  <p className="mt-0.5 truncate text-xs text-[var(--muted)]">
                    {collectTargetStudent.name} · {collectTargetStudent.classLevel}
                  </p>
                )}
              </div>
              <button
                type="button"
                onClick={() => setCollectModalOpen(false)}
                aria-label="Close"
                className="pressable grid h-9 w-9 shrink-0 place-items-center rounded-[10px] text-[var(--muted)] hover:text-[var(--text)]"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="ems-divider" />

            <div className="flex-1 space-y-3 overflow-y-auto overscroll-contain p-4 text-start">
              <div>
                <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                  Student *
                </label>
                <select
                  value={feeStudentId}
                  onChange={(e) => {
                    const id = e.target.value;
                    setFeeStudentId(id);
                    const s = db.students.find((x) => x.id === id);
                    if (s) setFeeAmount(s.monthlyFee > 0 ? String(s.monthlyFee) : '');
                  }}
                  className="glass-input"
                >
                  <option value="">Select student...</option>
                  {db.students.map((s) => (
                    <option key={s.id} value={s.id}>
                      {s.name} ({s.classLevel} · Roll #{s.rollNo || '—'})
                    </option>
                  ))}
                </select>
                {attemptedFeeSubmit && !collectTargetStudent && (
                  <p className="mt-1 text-xs text-[var(--bad)]">Please select a student</p>
                )}
              </div>

              <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                <div>
                  <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                    Month (YYYY-MM)
                  </label>
                  <input
                    type="month"
                    value={feeMonth}
                    onChange={(e) => setFeeMonth(e.target.value)}
                    className="glass-input"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                    Amount (Rs) *
                  </label>
                  <input
                    type="number"
                    min="1"
                    value={feeAmount}
                    onChange={(e) => setFeeAmount(e.target.value)}
                    className="glass-input"
                    style={
                      attemptedFeeSubmit && (Number(feeAmount) || 0) <= 0
                        ? { borderColor: 'var(--bad)' }
                        : undefined
                    }
                  />
                  {attemptedFeeSubmit && (Number(feeAmount) || 0) <= 0 && (
                    <p className="mt-1 text-xs text-[var(--bad)]">
                      Enter an amount greater than 0
                    </p>
                  )}
                </div>
              </div>

              <div>
                <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                  Payment Method
                </label>
                <SegmentedControl
                  options={[
                    { id: 'Cash', label: 'Cash' },
                    { id: 'Easypaisa', label: 'Easypaisa' },
                    { id: 'JazzCash', label: 'JazzCash' },
                    { id: 'Bank', label: 'Bank' },
                  ]}
                  selectedId={feeMethod}
                  onSelect={(m) => setFeeMethod(m as PaymentMethod)}
                />
              </div>

              <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                <div>
                  <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                    Payment Date
                  </label>
                  <input
                    type="date"
                    value={feeDate}
                    onChange={(e) => setFeeDate(e.target.value)}
                    className="glass-input"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                    Notes (Optional)
                  </label>
                  <input
                    type="text"
                    value={feeNotes}
                    onChange={(e) => setFeeNotes(e.target.value)}
                    placeholder="Optional"
                    className="glass-input"
                  />
                </div>
              </div>
            </div>

            <div className="ems-divider" />

            <div className="flex items-center justify-end gap-2 px-4 py-3">
              <button
                type="button"
                onClick={() => setCollectModalOpen(false)}
                className="pressable min-h-[40px] rounded-[12px] px-4 text-sm font-semibold text-[var(--accent)] hover:bg-[var(--surface-subtle)]"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="glass-cta pressable min-h-[46px] rounded-[12px] px-4 text-sm font-semibold whitespace-nowrap"
              >
                Save &amp; Receipt PDF
              </button>
            </div>
          </form>
        </div>
      )}

      <ConfirmDialog
        open={Boolean(deleteCandidate)}
        title="Delete Student?"
        message={
          deleteCandidate
            ? `Remove ${deleteCandidate.name} along with their fee receipts, attendance, and report cards?`
            : ''
        }
        confirmLabel="Delete"
        requireHold
        onDismiss={() => setDeleteCandidate(null)}
        onConfirm={() => {
          if (deleteCandidate) {
            onDeleteStudent(deleteCandidate.id);
            onShowMessage(`${deleteCandidate.name} removed.`);
          }
          setDeleteCandidate(null);
        }}
      />

      <ConfirmDialog
        open={Boolean(voidFeeCandidate)}
        title="Void Fee Receipt?"
        message={
          voidFeeCandidate
            ? `Delete receipt ${voidFeeCandidate.receiptNo} (Rs ${voidFeeCandidate.amount.toLocaleString()})?`
            : ''
        }
        confirmLabel="Void Receipt"
        requireHold
        onDismiss={() => setVoidFeeCandidate(null)}
        onConfirm={() => {
          if (voidFeeCandidate) {
            onDeleteFee(voidFeeCandidate.id);
            onShowMessage(`Receipt ${voidFeeCandidate.receiptNo} removed.`);
          }
          setVoidFeeCandidate(null);
        }}
      />
    </div>
  );
};
