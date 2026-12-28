import React, { useEffect, useMemo, useState } from 'react';
import {
  ChevronLeft,
  ChevronRight,
  Edit3,
  FileText,
  Plus,
  Printer,
  Trash2,
  X,
} from 'lucide-react';
import {
  AcademicsSubTab,
  AttendanceRecord,
  AttendanceStatus,
  EMSDatabase,
  EducationSystem,
  ExamScheduleItem,
  ReportCard,
  ReportCardSubjectScore,
  SubjectItem,
  calculateGrade,
  generateId,
  getClassesForSystem,
  getGroupsForClass,
  getTodayISO,
} from '../types';
import {
  GeneratedPdf,
  generateDateSheetPdf,
  generateReportCardPdf,
} from '../utils/pdfGenerator';

interface AcademicsViewProps {
  db: EMSDatabase;
  activeSubTab: AcademicsSubTab;
  onChangeSubTab: (tab: AcademicsSubTab) => void;
  onAddSubject: (subject: SubjectItem) => void;
  onUpdateSubject: (subject: SubjectItem) => void;
  onDeleteSubject: (subjectId: string) => void;
  onAddSchedule: (item: ExamScheduleItem) => void;
  onUpdateSchedule: (item: ExamScheduleItem) => void;
  onDeleteSchedule: (id: string) => void;
  onSetAttendance: (record: AttendanceRecord) => void;
  onSaveReportCard: (rc: ReportCard) => void;
  onDeleteReportCard: (id: string) => void;
  onPreviewPdf: (pdf: GeneratedPdf) => void;
}

export const AcademicsView: React.FC<AcademicsViewProps> = ({
  db,
  activeSubTab,
  onChangeSubTab,
  onAddSubject,
  onUpdateSubject,
  onDeleteSubject,
  onAddSchedule,
  onUpdateSchedule,
  onDeleteSchedule,
  onSetAttendance,
  onSaveReportCard,
  onDeleteReportCard,
  onPreviewPdf,
}) => {
  // Shared System / Class / Group Filter for Academics
  const [system, setSystem] = useState<EducationSystem>(db.settings.defaultSystem);
  const [classLevel, setClassLevel] = useState<string>(
    getClassesForSystem(db.settings.defaultSystem)[0]
  );
  const [group, setGroup] = useState<string>(
    getGroupsForClass(
      db.settings.defaultSystem,
      getClassesForSystem(db.settings.defaultSystem)[0]
    )[0]
  );

  // Subjects Manager Modal
  const [subjModalOpen, setSubjModalOpen] = useState(false);
  const [editingSubjId, setEditingSubjId] = useState<string | null>(null);
  const [subjName, setSubjName] = useState('');
  const [subjMaxMarks, setSubjMaxMarks] = useState('100');

  // Schedule Modal
  const [schedModalOpen, setSchedModalOpen] = useState(false);
  const [editingSchedId, setEditingSchedId] = useState<string | null>(null);
  const [schedTitle, setSchedTitle] = useState('Mid-Term Exam');
  const [schedSubjectId, setSchedSubjectId] = useState('');
  const [schedCustomSubject, setSchedCustomSubject] = useState('');
  const [schedDate, setSchedDate] = useState(getTodayISO());
  const [schedTime, setSchedTime] = useState('09:00 AM');
  const [schedRoom, setSchedRoom] = useState('');

  // Attendance State
  const [attDate, setAttDate] = useState(getTodayISO());
  const [calMonth, setCalMonth] = useState(() => {
    const now = new Date();
    return { year: now.getFullYear(), month: now.getMonth() }; // 0-indexed month
  });

  // Report Card State
  const [rcStudentId, setRcStudentId] = useState('');
  const [rcExamTitle, setRcExamTitle] = useState('Final Term Examination');
  const [rcTermDate, setRcTermDate] = useState(getTodayISO());
  const [rcScores, setRcScores] = useState<ReportCardSubjectScore[]>([]);
  const [rcError, setRcError] = useState('');

  const handleSystemChange = (nextSys: EducationSystem) => {
    setSystem(nextSys);
    const nextCls = getClassesForSystem(nextSys)[0];
    setClassLevel(nextCls);
    setGroup(getGroupsForClass(nextSys, nextCls)[0]);
  };

  const handleClassChange = (nextCls: string) => {
    setClassLevel(nextCls);
    const valid = getGroupsForClass(system, nextCls);
    if (!valid.includes(group)) setGroup(valid[0]);
  };

  const matchingSubjects = useMemo(() => {
    return db.subjects.filter(
      (s) => s.system === system && s.classLevel === classLevel && s.group === group
    );
  }, [db.subjects, system, classLevel, group]);

  const matchingSchedule = useMemo(() => {
    return db.schedule
      .filter((s) => s.system === system && s.classLevel === classLevel && s.group === group)
      .sort((a, b) => a.date.localeCompare(b.date));
  }, [db.schedule, system, classLevel, group]);

  const matchingStudents = useMemo(() => {
    return db.students.filter(
      (s) => s.system === system && s.classLevel === classLevel && s.group === group
    );
  }, [db.students, system, classLevel, group]);

  // Auto-load student's subjects when selected in Report Card builder
  const selectedRcStudent = db.students.find((s) => s.id === rcStudentId) || null;
  useEffect(() => {
    if (!selectedRcStudent) {
      setRcScores([]);
      return;
    }
    const stuSubjects = db.subjects.filter(
      (s) =>
        s.system === selectedRcStudent.system &&
        s.classLevel === selectedRcStudent.classLevel &&
        s.group === selectedRcStudent.group
    );
    setRcScores(
      stuSubjects.map((s) => ({
        subjectId: s.id,
        subjectName: s.name,
        maxMarks: s.maxMarks,
        obtainedMarks: 0,
      }))
    );
  }, [selectedRcStudent, db.subjects]);

  /* ---------------- SUBJECTS HANDLERS ---------------- */
  const openAddSubject = () => {
    setEditingSubjId(null);
    setSubjName('');
    setSubjMaxMarks('100');
    setSubjModalOpen(true);
  };

  const openEditSubject = (s: SubjectItem) => {
    setEditingSubjId(s.id);
    setSubjName(s.name);
    setSubjMaxMarks(String(s.maxMarks));
    setSubjModalOpen(true);
  };

  const handleSaveSubject = (e: React.FormEvent) => {
    e.preventDefault();
    if (!subjName.trim()) return;
    const payload: SubjectItem = {
      id: editingSubjId || generateId('sub'),
      name: subjName.trim(),
      system,
      classLevel,
      group,
      maxMarks: Math.max(1, Number(subjMaxMarks) || 100),
    };
    if (editingSubjId) onUpdateSubject(payload);
    else onAddSubject(payload);
    setSubjModalOpen(false);
  };

  /* ---------------- SCHEDULE HANDLERS ---------------- */
  const openAddScheduleModal = () => {
    setEditingSchedId(null);
    setSchedTitle('Mid-Term Exam');
    setSchedSubjectId(matchingSubjects[0]?.id || '');
    setSchedCustomSubject('');
    setSchedDate(getTodayISO());
    setSchedTime('09:00 AM');
    setSchedRoom('');
    setSchedModalOpen(true);
  };

  const openEditScheduleModal = (item: ExamScheduleItem) => {
    setEditingSchedId(item.id);
    setSchedTitle(item.title);
    setSchedSubjectId(item.subjectId);
    setSchedCustomSubject(item.subjectId ? '' : item.subjectName);
    setSchedDate(item.date);
    setSchedTime(item.time);
    setSchedRoom(item.room);
    setSchedModalOpen(true);
  };

  const handleSaveSchedule = (e: React.FormEvent) => {
    e.preventDefault();
    const chosenSubject = matchingSubjects.find((s) => s.id === schedSubjectId);
    const subjectName = chosenSubject ? chosenSubject.name : schedCustomSubject.trim();
    if (!subjectName) return;

    const payload: ExamScheduleItem = {
      id: editingSchedId || generateId('sch'),
      title: schedTitle.trim() || 'Examination',
      system,
      classLevel,
      group,
      subjectId: chosenSubject?.id || '',
      subjectName,
      date: schedDate,
      time: schedTime.trim() || '09:00 AM',
      room: schedRoom.trim(),
    };
    if (editingSchedId) onUpdateSchedule(payload);
    else onAddSchedule(payload);
    setSchedModalOpen(false);
  };

  /* ---------------- ATTENDANCE HANDLERS ---------------- */
  const attendanceMapForDay = useMemo(() => {
    const map = new Map<string, AttendanceStatus>();
    for (const a of db.attendance) {
      if (a.date === attDate) map.set(a.studentId, a.status);
    }
    return map;
  }, [db.attendance, attDate]);

  const calendarDays = useMemo(() => {
    const { year, month } = calMonth;
    const firstDay = new Date(year, month, 1).getDay(); // 0=Sun..6=Sat
    const daysInMonth = new Date(year, month + 1, 0).getDate();
    const cells: Array<{ day: number | null; iso: string }> = [];
    for (let i = 0; i < firstDay; i++) cells.push({ day: null, iso: '' });
    for (let d = 1; d <= daysInMonth; d++) {
      const iso = `${year}-${String(month + 1).padStart(2, '0')}-${String(d).padStart(2, '0')}`;
      cells.push({ day: d, iso });
    }
    return cells;
  }, [calMonth]);

  const attendanceSummaryByDate = useMemo(() => {
    const classStudentIds = new Set(matchingStudents.map((s) => s.id));
    const map = new Map<string, { p: number; a: number; l: number }>();
    for (const rec of db.attendance) {
      if (!classStudentIds.has(rec.studentId)) continue;
      const cur = map.get(rec.date) || { p: 0, a: 0, l: 0 };
      if (rec.status === 'P') cur.p += 1;
      if (rec.status === 'A') cur.a += 1;
      if (rec.status === 'L') cur.l += 1;
      map.set(rec.date, cur);
    }
    return map;
  }, [db.attendance, matchingStudents]);

  /* ---------------- REPORT CARD HANDLERS ---------------- */
  const rcTotals = useMemo(() => {
    const totalMax = rcScores.reduce((s, r) => s + (r.maxMarks || 0), 0);
    const totalObtained = rcScores.reduce((s, r) => s + (r.obtainedMarks || 0), 0);
    const percentage = totalMax > 0 ? (totalObtained / totalMax) * 100 : 0;
    const { grade, remarks } = calculateGrade(percentage);
    return { totalMax, totalObtained, percentage, grade, remarks };
  }, [rcScores]);

  const handleSaveAndExportReportCard = (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedRcStudent) {
      setRcError('Please select a student.');
      return;
    }
    if (rcScores.length === 0) {
      setRcError('Add subjects for this class & group in the Subjects tab first.');
      return;
    }
    const card: ReportCard = {
      id: generateId('rc'),
      studentId: selectedRcStudent.id,
      examTitle: rcExamTitle.trim() || 'Term Examination',
      termDate: rcTermDate,
      subjects: rcScores,
      totalMax: rcTotals.totalMax,
      totalObtained: rcTotals.totalObtained,
      percentage: rcTotals.percentage,
      grade: rcTotals.grade,
      remarks: rcTotals.remarks,
      createdAt: Date.now(),
    };
    onSaveReportCard(card);
    setRcError('');
    onPreviewPdf(
      generateReportCardPdf({
        branding: db.settings.branding,
        student: selectedRcStudent,
        reportCard: card,
      })
    );
  };

  return (
    <div className="space-y-3.5">
      {/* 4 Sub-Tabs */}
      <div className="glass-card grid grid-cols-4 gap-1 rounded-[18px] p-1.5">
        {(
          [
            { id: 'schedule', label: 'Schedule' },
            { id: 'attendance', label: 'Attendance' },
            { id: 'reportCard', label: 'Report Card' },
            { id: 'subjects', label: 'Subjects' },
          ] as const
        ).map((tab) => (
          <button
            key={tab.id}
            type="button"
            onClick={() => onChangeSubTab(tab.id)}
            className="pressable min-h-[40px] rounded-[13px] px-1 text-[11px] font-bold whitespace-nowrap shrink-0 transition-colors sm:text-xs"
            style={
              activeSubTab === tab.id
                ? { background: 'var(--accent)', color: 'var(--accent-ink)' }
                : { color: 'var(--muted)' }
            }
          >
            {tab.label}
          </button>
        ))}
      </div>

      {/* Live System / Class / Group Selector (used for Schedule, Attendance, Subjects) */}
      {activeSubTab !== 'reportCard' && (
        <div className="glass-card space-y-2.5 rounded-[20px] p-3.5">
          <div className="grid grid-cols-2 gap-2">
            {(['PACTA', 'CAMBRIDGE'] as const).map((sys) => (
              <button
                key={sys}
                type="button"
                onClick={() => handleSystemChange(sys)}
                className="pressable min-h-[40px] rounded-[13px] border border-[var(--border)] text-xs font-bold"
                style={
                  system === sys
                    ? { background: 'var(--accent)', color: 'var(--accent-ink)', borderColor: 'transparent' }
                    : { background: 'var(--glass-strong)', color: 'var(--text)' }
                }
              >
                {sys === 'PACTA' ? 'PACTA (KG–12)' : 'Cambridge O/A'}
              </button>
            ))}
          </div>

          <div className="grid grid-cols-2 gap-2">
            <select
              aria-label="Class Level"
              value={classLevel}
              onChange={(e) => handleClassChange(e.target.value)}
              className="glass-input !mb-0"
            >
              {getClassesForSystem(system).map((c) => (
                <option key={c} value={c}>
                  {c}
                </option>
              ))}
            </select>
            <select
              aria-label="Class Group"
              value={group}
              onChange={(e) => setGroup(e.target.value)}
              className="glass-input !mb-0"
            >
              {getGroupsForClass(system, classLevel).map((g) => (
                <option key={g} value={g}>
                  {g}
                </option>
              ))}
            </select>
          </div>
        </div>
      )}

      {/* ==================== 1. PAPER / TEST SCHEDULE ==================== */}
      {activeSubTab === 'schedule' && (
        <div className="space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h2 className="text-sm font-bold text-[var(--text)]">
              Date Sheet ({classLevel} · {group})
            </h2>
            <div className="flex gap-2">
              {matchingSchedule.length > 0 && (
                <button
                  type="button"
                  onClick={() =>
                    onPreviewPdf(
                      generateDateSheetPdf({
                        branding: db.settings.branding,
                        items: matchingSchedule,
                        filterLabel: `${system} — ${classLevel} (${group})`,
                      })
                    )
                  }
                  className="glass-card pressable flex min-h-[40px] items-center gap-1.5 rounded-[12px] px-3 text-xs font-bold text-[var(--text)]"
                >
                  <Printer className="h-3.5 w-3.5 text-[var(--accent)]" />
                  <span>Print PDF</span>
                </button>
              )}
              <button
                type="button"
                onClick={openAddScheduleModal}
                className="pressable flex min-h-[40px] items-center gap-1.5 rounded-[12px] px-3 text-xs font-bold"
                style={{ background: 'var(--accent)', color: 'var(--accent-ink)' }}
              >
                <Plus className="h-4 w-4" />
                <span>Add Paper</span>
              </button>
            </div>
          </div>

          {matchingSchedule.length === 0 ? (
            <div className="glass-card rounded-[20px] px-4 py-10 text-center">
              <p className="text-sm font-semibold text-[var(--text)]">No Papers Scheduled</p>
              <p className="mt-1 text-xs text-[var(--muted)]">
                Add subjects in the Subjects tab first (or enter a paper directly) to build your Date Sheet PDF.
              </p>
            </div>
          ) : (
            <div className="space-y-2.5">
              {matchingSchedule.map((item) => (
                <div
                  key={item.id}
                  className="glass-card flex items-center justify-between gap-3 rounded-[18px] p-3.5"
                >
                  <div className="min-w-0">
                    <h3 className="truncate text-sm font-bold text-[var(--text)]">
                      {item.subjectName}
                    </h3>
                    <p className="truncate text-xs text-[var(--muted)]">
                      {item.title}
                      {item.room ? ` · Room ${item.room}` : ''}
                    </p>
                    <p className="font-mono-data mt-1 text-xs text-[var(--accent)]">
                      {item.date} · {item.time}
                    </p>
                  </div>
                  <div className="flex shrink-0 items-center gap-1.5">
                    <button
                      type="button"
                      onClick={() => openEditScheduleModal(item)}
                      aria-label="Edit paper"
                      className="glass-strong pressable grid h-9 w-9 place-items-center rounded-[10px] text-[var(--text)]"
                    >
                      <Edit3 className="h-4 w-4" />
                    </button>
                    <button
                      type="button"
                      onClick={() => onDeleteSchedule(item.id)}
                      aria-label="Delete paper"
                      className="glass-strong pressable grid h-9 w-9 place-items-center rounded-[10px] text-[var(--bad)]"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {/* ==================== 2. DAILY & MONTHLY ATTENDANCE ==================== */}
      {activeSubTab === 'attendance' && (
        <div className="space-y-3.5">
          {/* Daily Marking */}
          <div className="glass-card space-y-3 rounded-[20px] p-4">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div>
                <h2 className="text-sm font-bold text-[var(--text)]">Daily Attendance</h2>
                <p className="text-xs text-[var(--muted)]">
                  {classLevel} ({group}) · {matchingStudents.length} students
                </p>
              </div>
              <input
                type="date"
                aria-label="Attendance Date"
                value={attDate}
                onChange={(e) => setAttDate(e.target.value)}
                className="glass-input !mb-0 !w-auto font-mono-data text-xs"
              />
            </div>

            {matchingStudents.length === 0 ? (
              <div className="glass-strong rounded-[14px] p-5 text-center text-xs text-[var(--muted)]">
                No students enrolled in {classLevel} ({group}) yet.
              </div>
            ) : (
              <div className="space-y-2">
                {matchingStudents.map((stu) => {
                  const status = attendanceMapForDay.get(stu.id);
                  return (
                    <div
                      key={stu.id}
                      className="glass-strong flex items-center justify-between gap-2 rounded-[14px] px-3 py-2.5"
                    >
                      <div className="min-w-0">
                        <div className="truncate text-xs font-bold text-[var(--text)]">
                          {stu.name}
                        </div>
                        <div className="text-[11px] text-[var(--muted)]">
                          Roll #{stu.rollNo || 'N/A'}
                        </div>
                      </div>
                      <div className="flex shrink-0 gap-1.5">
                        {(['P', 'A', 'L'] as const).map((code) => {
                          const active = status === code;
                          const color =
                            code === 'P'
                              ? 'var(--good)'
                              : code === 'A'
                                ? 'var(--bad)'
                                : 'var(--warn)';
                          return (
                            <button
                              key={code}
                              type="button"
                              onClick={() =>
                                onSetAttendance({
                                  id: `${attDate}_${stu.id}`,
                                  date: attDate,
                                  studentId: stu.id,
                                  status: code,
                                })
                              }
                              className="pressable h-9 w-9 rounded-[10px] border text-xs font-extrabold transition-colors"
                              style={
                                active
                                  ? {
                                      background: color,
                                      color: '#ffffff',
                                      borderColor: 'transparent',
                                    }
                                  : {
                                      background: 'var(--glass)',
                                      color: 'var(--text)',
                                      borderColor: 'var(--border)',
                                    }
                              }
                            >
                              {code}
                            </button>
                          );
                        })}
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>

          {/* 7-Column Interactive Monthly Attendance Calendar */}
          <div className="glass-card space-y-3 rounded-[20px] p-4">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-bold text-[var(--text)]">
                Monthly Calendar (
                {new Date(calMonth.year, calMonth.month, 1).toLocaleDateString('en-US', {
                  month: 'long',
                  year: 'numeric',
                })}
                )
              </h3>
              <div className="flex gap-1.5">
                <button
                  type="button"
                  aria-label="Previous month"
                  onClick={() =>
                    setCalMonth((prev) =>
                      prev.month === 0
                        ? { year: prev.year - 1, month: 11 }
                        : { year: prev.year, month: prev.month - 1 }
                    )
                  }
                  className="glass-strong pressable grid h-9 w-9 place-items-center rounded-[10px] text-[var(--text)]"
                >
                  <ChevronLeft className="h-4 w-4" />
                </button>
                <button
                  type="button"
                  aria-label="Next month"
                  onClick={() =>
                    setCalMonth((prev) =>
                      prev.month === 11
                        ? { year: prev.year + 1, month: 0 }
                        : { year: prev.year, month: prev.month + 1 }
                    )
                  }
                  className="glass-strong pressable grid h-9 w-9 place-items-center rounded-[10px] text-[var(--text)]"
                >
                  <ChevronRight className="h-4 w-4" />
                </button>
              </div>
            </div>

            <div className="grid grid-cols-7 gap-1 text-center text-[11px] font-semibold text-[var(--muted)]">
              {['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'].map((d) => (
                <div key={d} className="py-1">
                  {d}
                </div>
              ))}
            </div>

            <div className="grid grid-cols-7 gap-1.5">
              {calendarDays.map((cell, idx) => {
                if (!cell.day) {
                  return <div key={`empty-${idx}`} className="h-12 rounded-[10px]" />;
                }
                const summary = attendanceSummaryByDate.get(cell.iso);
                const isSelected = cell.iso === attDate;
                return (
                  <button
                    key={cell.iso}
                    type="button"
                    onClick={() => setAttDate(cell.iso)}
                    className="pressable flex h-12 flex-col items-center justify-center rounded-[12px] border text-xs transition-colors"
                    style={
                      isSelected
                        ? {
                            background: 'var(--accent)',
                            color: 'var(--accent-ink)',
                            borderColor: 'transparent',
                          }
                        : {
                            background: 'var(--glass-strong)',
                            color: 'var(--text)',
                            borderColor: 'var(--border)',
                          }
                    }
                  >
                    <span className="tabular-nums font-bold">{cell.day}</span>
                    {summary && (
                      <span
                        className="tabular-nums text-[9px] font-semibold"
                        style={{ color: isSelected ? 'var(--accent-ink)' : 'var(--good)' }}
                      >
                        {summary.p}P/{summary.a}A
                      </span>
                    )}
                  </button>
                );
              })}
            </div>
          </div>
        </div>
      )}

      {/* ==================== 3. REPORT CARD (PDF GENERATION) ==================== */}
      {activeSubTab === 'reportCard' && (
        <div className="space-y-3.5">
          <form onSubmit={handleSaveAndExportReportCard} className="glass-card space-y-3 rounded-[20px] p-4">
            <h2 className="text-sm font-bold text-[var(--text)]">Generate A4 Report Card</h2>

            <div>
              <label className="mb-1 block text-xs text-[var(--muted)]">Select Student *</label>
              <select
                value={rcStudentId}
                onChange={(e) => setRcStudentId(e.target.value)}
                className="glass-input !mb-0"
                required
              >
                <option value="">Choose student...</option>
                {db.students.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.name} ({s.system} · {s.classLevel} · {s.group})
                  </option>
                ))}
              </select>
            </div>

            <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
              <div>
                <label className="mb-1 block text-xs text-[var(--muted)]">Exam / Term Title</label>
                <input
                  type="text"
                  value={rcExamTitle}
                  onChange={(e) => setRcExamTitle(e.target.value)}
                  className="glass-input !mb-0"
                  required
                />
              </div>
              <div>
                <label className="mb-1 block text-xs text-[var(--muted)]">Result Date</label>
                <input
                  type="date"
                  value={rcTermDate}
                  onChange={(e) => setRcTermDate(e.target.value)}
                  className="glass-input !mb-0"
                  required
                />
              </div>
            </div>

            {selectedRcStudent && rcScores.length === 0 ? (
              <div className="glass-strong rounded-[14px] p-4 text-center text-xs text-[var(--muted)]">
                No subjects configured for <strong>{selectedRcStudent.system} · {selectedRcStudent.classLevel} ({selectedRcStudent.group})</strong>.
                <button
                  type="button"
                  onClick={() => {
                    setSystem(selectedRcStudent.system);
                    setClassLevel(selectedRcStudent.classLevel);
                    setGroup(selectedRcStudent.group);
                    onChangeSubTab('subjects');
                  }}
                  className="mt-2 block w-full font-bold text-[var(--accent)]"
                >
                  Open Subjects Manager to Add Subjects
                </button>
              </div>
            ) : null}

            {rcScores.length > 0 && (
              <div className="space-y-2">
                <div className="text-xs font-semibold text-[var(--muted)]">
                  Auto-loaded Subjects ({rcScores.length})
                </div>
                {rcScores.map((item, idx) => (
                  <div
                    key={item.subjectId}
                    className="glass-strong flex items-center justify-between gap-3 rounded-[14px] px-3 py-2"
                  >
                    <div className="min-w-0">
                      <div className="truncate text-xs font-bold text-[var(--text)]">
                        {item.subjectName}
                      </div>
                      <div className="tabular-nums text-[11px] text-[var(--muted)]">
                        Max Marks: {item.maxMarks}
                      </div>
                    </div>
                    <input
                      type="number"
                      min="0"
                      max={item.maxMarks}
                      aria-label={`${item.subjectName} obtained marks`}
                      value={item.obtainedMarks}
                      onChange={(e) => {
                        const val = Math.min(item.maxMarks, Math.max(0, Number(e.target.value) || 0));
                        setRcScores((prev) =>
                          prev.map((row, i) => (i === idx ? { ...row, obtainedMarks: val } : row))
                        );
                      }}
                      className="glass-input !mb-0 !w-24 text-right font-mono-data"
                    />
                  </div>
                ))}

                <div className="glass-strong grid grid-cols-3 gap-2 rounded-[14px] p-3 text-center text-xs">
                  <div>
                    <div className="text-[11px] text-[var(--muted)]">Total</div>
                    <div className="tabular-nums font-extrabold text-[var(--text)]">
                      {rcTotals.totalObtained}/{rcTotals.totalMax}
                    </div>
                  </div>
                  <div>
                    <div className="text-[11px] text-[var(--muted)]">Percentage</div>
                    <div className="tabular-nums font-extrabold text-[var(--accent)]">
                      {rcTotals.percentage.toFixed(1)}%
                    </div>
                  </div>
                  <div>
                    <div className="text-[11px] text-[var(--muted)]">Grade</div>
                    <div className="font-extrabold text-[var(--good)]">{rcTotals.grade}</div>
                  </div>
                </div>
              </div>
            )}

            {rcError && <p className="text-xs font-semibold text-[var(--bad)]">{rcError}</p>}

            <button
              type="submit"
              className="pressable flex min-h-[46px] w-full items-center justify-center gap-2 rounded-[14px] text-xs font-bold"
              style={{ background: 'var(--accent)', color: 'var(--accent-ink)' }}
            >
              <FileText className="h-4 w-4" />
              <span>Save & Generate Report Card PDF</span>
            </button>
          </form>

          {/* Saved Report Cards History */}
          {db.reportCards.length > 0 && (
            <div className="glass-card space-y-2.5 rounded-[20px] p-4">
              <h3 className="text-sm font-bold text-[var(--text)]">Saved Report Cards</h3>
              {db.reportCards
                .slice()
                .sort((a, b) => b.createdAt - a.createdAt)
                .map((rc) => {
                  const st = db.students.find((s) => s.id === rc.studentId);
                  if (!st) return null;
                  return (
                    <div
                      key={rc.id}
                      className="glass-strong flex items-center justify-between gap-2 rounded-[14px] p-3 text-xs"
                    >
                      <div className="min-w-0">
                        <div className="truncate font-bold text-[var(--text)]">
                          {st.name} — {rc.examTitle}
                        </div>
                        <div className="tabular-nums text-[11px] text-[var(--muted)]">
                          {rc.totalObtained}/{rc.totalMax} ({rc.percentage.toFixed(1)}%) · Grade {rc.grade}
                        </div>
                      </div>
                      <div className="flex shrink-0 items-center gap-1.5">
                        <button
                          type="button"
                          onClick={() =>
                            onPreviewPdf(
                              generateReportCardPdf({
                                branding: db.settings.branding,
                                student: st,
                                reportCard: rc,
                              })
                            )
                          }
                          className="glass-card pressable min-h-[34px] rounded-[10px] px-2.5 font-bold text-[var(--accent)]"
                        >
                          PDF
                        </button>
                        <button
                          type="button"
                          onClick={() => onDeleteReportCard(rc.id)}
                          aria-label="Delete report card"
                          className="glass-card pressable grid h-8 w-8 place-items-center rounded-[10px] text-[var(--bad)]"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                        </button>
                      </div>
                    </div>
                  );
                })}
            </div>
          )}
        </div>
      )}

      {/* ==================== 4. SUBJECTS MANAGER ==================== */}
      {activeSubTab === 'subjects' && (
        <div className="space-y-3">
          <div className="flex items-center justify-between gap-2">
            <div>
              <h2 className="text-sm font-bold text-[var(--text)]">Subjects Manager</h2>
              <p className="text-xs text-[var(--muted)]">
                {system} · {classLevel} ({group})
              </p>
            </div>
            <button
              type="button"
              onClick={openAddSubject}
              className="pressable flex min-h-[40px] items-center gap-1.5 rounded-[12px] px-3 text-xs font-bold"
              style={{ background: 'var(--accent)', color: 'var(--accent-ink)' }}
            >
              <Plus className="h-4 w-4" />
              <span>Add Subject</span>
            </button>
          </div>

          {matchingSubjects.length === 0 ? (
            <div className="glass-card rounded-[20px] px-4 py-10 text-center">
              <p className="text-sm font-semibold text-[var(--text)]">No Subjects Configured</p>
              <p className="mt-1 text-xs text-[var(--muted)]">
                Add subjects for {classLevel} ({group}). They auto-load into Date Sheet & Report Cards.
              </p>
            </div>
          ) : (
            <div className="space-y-2">
              {matchingSubjects.map((sub) => (
                <div
                  key={sub.id}
                  className="glass-card flex items-center justify-between gap-3 rounded-[18px] p-3.5"
                >
                  <div>
                    <h3 className="text-sm font-bold text-[var(--text)]">{sub.name}</h3>
                    <p className="tabular-nums text-xs text-[var(--muted)]">
                      Max Marks: {sub.maxMarks}
                    </p>
                  </div>
                  <div className="flex items-center gap-1.5">
                    <button
                      type="button"
                      onClick={() => openEditSubject(sub)}
                      aria-label={`Edit ${sub.name}`}
                      className="glass-strong pressable grid h-9 w-9 place-items-center rounded-[10px] text-[var(--text)]"
                    >
                      <Edit3 className="h-4 w-4" />
                    </button>
                    <button
                      type="button"
                      onClick={() => onDeleteSubject(sub.id)}
                      aria-label={`Delete ${sub.name}`}
                      className="glass-strong pressable grid h-9 w-9 place-items-center rounded-[10px] text-[var(--bad)]"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {/* SUBJECT MODAL */}
      {subjModalOpen && (
        <div
          className="fixed inset-0 z-50 flex items-end justify-center bg-black/75 p-0 sm:items-center sm:p-4"
          role="dialog"
          aria-modal="true"
          aria-label="Subject Editor"
        >
          <form
            onSubmit={handleSaveSubject}
            className="glass-strong w-full max-w-md rounded-t-[24px] p-4 sm:rounded-[24px]"
          >
            <div className="mb-3 flex items-center justify-between">
              <h3 className="text-sm font-bold text-[var(--text)]">
                {editingSubjId ? 'Edit Subject' : 'Add Subject'} ({classLevel} · {group})
              </h3>
              <button
                type="button"
                onClick={() => setSubjModalOpen(false)}
                className="glass-card grid h-9 w-9 place-items-center rounded-[10px] text-[var(--text)]"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
            <div className="space-y-3">
              <div>
                <label className="mb-1 block text-xs text-[var(--muted)]">Subject Name *</label>
                <input
                  type="text"
                  value={subjName}
                  onChange={(e) => setSubjName(e.target.value)}
                  placeholder="e.g. Mathematics"
                  className="glass-input !mb-0"
                  required
                />
              </div>
              <div>
                <label className="mb-1 block text-xs text-[var(--muted)]">Max Marks</label>
                <input
                  type="number"
                  min="1"
                  value={subjMaxMarks}
                  onChange={(e) => setSubjMaxMarks(e.target.value)}
                  className="glass-input !mb-0"
                  required
                />
              </div>
              <button
                type="submit"
                className="pressable min-h-[44px] w-full rounded-[14px] text-xs font-bold"
                style={{ background: 'var(--accent)', color: 'var(--accent-ink)' }}
              >
                Save Subject
              </button>
            </div>
          </form>
        </div>
      )}

      {/* SCHEDULE MODAL */}
      {schedModalOpen && (
        <div
          className="fixed inset-0 z-50 flex items-end justify-center bg-black/75 p-0 sm:items-center sm:p-4"
          role="dialog"
          aria-modal="true"
          aria-label="Schedule Editor"
        >
          <form
            onSubmit={handleSaveSchedule}
            className="glass-strong w-full max-w-md rounded-t-[24px] p-4 sm:rounded-[24px]"
          >
            <div className="mb-3 flex items-center justify-between">
              <h3 className="text-sm font-bold text-[var(--text)]">
                {editingSchedId ? 'Edit Paper Schedule' : 'Add Paper / Test'}
              </h3>
              <button
                type="button"
                onClick={() => setSchedModalOpen(false)}
                className="glass-card grid h-9 w-9 place-items-center rounded-[10px] text-[var(--text)]"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            <div className="space-y-3">
              <div>
                <label className="mb-1 block text-xs text-[var(--muted)]">Exam / Test Title</label>
                <input
                  type="text"
                  value={schedTitle}
                  onChange={(e) => setSchedTitle(e.target.value)}
                  className="glass-input !mb-0"
                  required
                />
              </div>

              {matchingSubjects.length > 0 ? (
                <div>
                  <label className="mb-1 block text-xs text-[var(--muted)]">Subject (from Subjects Manager)</label>
                  <select
                    value={schedSubjectId}
                    onChange={(e) => setSchedSubjectId(e.target.value)}
                    className="glass-input !mb-0"
                  >
                    {matchingSubjects.map((s) => (
                      <option key={s.id} value={s.id}>
                        {s.name}
                      </option>
                    ))}
                    <option value="">Other (Custom Subject)</option>
                  </select>
                </div>
              ) : null}

              {(!schedSubjectId || matchingSubjects.length === 0) && (
                <div>
                  <label className="mb-1 block text-xs text-[var(--muted)]">Subject Name *</label>
                  <input
                    type="text"
                    value={schedCustomSubject}
                    onChange={(e) => setSchedCustomSubject(e.target.value)}
                    placeholder="e.g. Chemistry"
                    className="glass-input !mb-0"
                    required
                  />
                </div>
              )}

              <div className="grid grid-cols-2 gap-2.5">
                <div>
                  <label className="mb-1 block text-xs text-[var(--muted)]">Date</label>
                  <input
                    type="date"
                    value={schedDate}
                    onChange={(e) => setSchedDate(e.target.value)}
                    className="glass-input !mb-0"
                    required
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs text-[var(--muted)]">Time</label>
                  <input
                    type="text"
                    value={schedTime}
                    onChange={(e) => setSchedTime(e.target.value)}
                    placeholder="09:00 AM"
                    className="glass-input !mb-0"
                    required
                  />
                </div>
              </div>

              <div>
                <label className="mb-1 block text-xs text-[var(--muted)]">Room / Hall (Optional)</label>
                <input
                  type="text"
                  value={schedRoom}
                  onChange={(e) => setSchedRoom(e.target.value)}
                  placeholder="e.g. Hall A"
                  className="glass-input !mb-0"
                />
              </div>

              <button
                type="submit"
                className="pressable min-h-[44px] w-full rounded-[14px] text-xs font-bold"
                style={{ background: 'var(--accent)', color: 'var(--accent-ink)' }}
              >
                Save Paper Schedule
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
