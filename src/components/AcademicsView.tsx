import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  BookOpen,
  Calendar,
  CheckSquare,
  ChevronLeft,
  ChevronRight,
  FileText,
  Plus,
  Share2,
  Sparkles,
  Trash2,
  X,
} from 'lucide-react';
import {
  AcademicsSubTab,
  AttendanceRecord,
  AttendanceStatus,
  BOARD_SYSTEMS,
  EMSDatabase,
  EXAM_TYPES,
  EducationSystem,
  ExamScheduleItem,
  ExamType,
  PaperStatus,
  ReportCard,
  ReportCardSubjectScore,
  SubjectItem,
  calculateGrade,
  formatMonthLabel,
  generateId,
  getClassesForSystem,
  getDefaultSubjectsForClass,
  getGroupsForClass,
  getSystemLabel,
  getTodayISO,
  normalizeEducationSystem,
  normalizeGroupForClass,
} from '../types';
import {
  GeneratedPdf,
  generateAttendanceReportPdf,
  generateDateSheetPdf,
  generateReportCardPdf,
  generateTestResultSheetPdf,
} from '../utils/pdfGenerator';
import { openWhatsAppText } from '../utils/share';
import {
  ConfirmDialog,
  EmsAvatar,
  EmptyState,
  ExpandingSearchHeader,
  HoldToConfirmButton,
  OriginSelect,
  SectionHeader,
  SegmentedControl,
  StatusLabel,
  triggerHaptic,
} from './EmsUi';

interface AcademicsViewProps {
  db: EMSDatabase;
  activeSubTab: AcademicsSubTab;
  onChangeSubTab: (tab: AcademicsSubTab) => void;
  onAddSubject: (subject: SubjectItem) => void;
  onAddSubjectsBatch: (subjects: SubjectItem[]) => void;
  onUpdateSubject: (subject: SubjectItem) => void;
  onDeleteSubject: (subjectId: string) => void;
  onAddSchedule: (item: ExamScheduleItem) => void;
  onUpdateSchedule: (item: ExamScheduleItem) => void;
  onDeleteSchedule: (id: string) => void;
  onSetAttendance: (record: AttendanceRecord) => void;
  onSetAttendanceBatch: (records: AttendanceRecord[]) => void;
  onClearAttendanceForDate: (date: string, studentIds: string[]) => void;
  onSaveReportCard: (rc: ReportCard) => void;
  onDeleteReportCard: (id: string) => void;
  onPreviewPdf: (pdf: GeneratedPdf) => void;
  onShowMessage: (msg: string) => void;
  onNotifyIsland?: (runningLabel: string, completedLabel: string) => void;
}

export const AcademicsView: React.FC<AcademicsViewProps> = ({
  db,
  activeSubTab,
  onChangeSubTab,
  onAddSubject,
  onAddSubjectsBatch,
  onUpdateSubject,
  onDeleteSubject,
  onAddSchedule,
  onUpdateSchedule,
  onDeleteSchedule,
  onSetAttendance,
  onSetAttendanceBatch,
  onClearAttendanceForDate,
  onSaveReportCard,
  onDeleteReportCard,
  onPreviewPdf,
  onShowMessage,
  onNotifyIsland,
}) => {
  const today = getTodayISO();

  const initialSys = normalizeEducationSystem(db.settings.defaultSystem);
  const allClassOrder = useMemo(() => {
    const combined = [
      ...getClassesForSystem('PACTA'),
      ...getClassesForSystem('CAMBRIDGE'),
    ];
    const map = new Map<string, number>();
    combined.forEach((cls, idx) => {
      if (!map.has(cls)) map.set(cls, idx);
    });
    return map;
  }, []);

  const [system, setSystem] = useState<EducationSystem>(initialSys);
  const [classLevel, setClassLevel] = useState<string>('All Classes');
  const [group, setGroup] = useState<string>('All Streams');
  const isAllClasses = classLevel === 'All Classes';

  // Confirm Dialogs
  const [deletePaperCandidate, setDeletePaperCandidate] = useState<ExamScheduleItem | null>(null);
  const [deleteSubjectCandidate, setDeleteSubjectCandidate] = useState<SubjectItem | null>(null);
  const [deleteReportCandidate, setDeleteReportCandidate] = useState<ReportCard | null>(null);
  const [confirmClearAttOpen, setConfirmClearAttOpen] = useState(false);

  // Subjects State & Modal
  const [subjSearch, setSubjSearch] = useState('');
  const [subjModalOpen, setSubjModalOpen] = useState(false);
  const [editingSubjId, setEditingSubjId] = useState<string | null>(null);
  const [subjDlgSys, setSubjDlgSys] = useState<EducationSystem>(initialSys);
  const [subjDlgClass, setSubjDlgClass] = useState<string>('9th');
  const [subjDlgGroup, setSubjDlgGroup] = useState<string>('Science (Biology)');
  const [subjName, setSubjName] = useState('');
  const [subjMaxMarks, setSubjMaxMarks] = useState('100');
  const [attemptedSubjSubmit, setAttemptedSubjSubmit] = useState(false);

  // Papers / Schedule State & Modal
  const [schedScope, setSchedScope] = useState<'class' | 'all'>('all');
  const [schedStatusFilter, setSchedStatusFilter] = useState<'All' | PaperStatus>('All');
  const [schedSearch, setSchedSearch] = useState('');

  const [schedModalOpen, setSchedModalOpen] = useState(false);
  const [editingSchedId, setEditingSchedId] = useState<string | null>(null);
  const [schedDlgSys, setSchedDlgSys] = useState<EducationSystem>(initialSys);
  const [schedDlgClass, setSchedDlgClass] = useState<string>('9th');
  const [schedDlgGroup, setSchedDlgGroup] = useState<string>('Science (Biology)');
  const [schedExamType, setSchedExamType] = useState<ExamType>('Monthly Test');
  const [schedTitle, setSchedTitle] = useState('Monthly Test');
  const [schedSubjectId, setSchedSubjectId] = useState('');
  const [schedCustomSubject, setSchedCustomSubject] = useState('');
  const [schedDate, setSchedDate] = useState(today);
  const [schedTime, setSchedTime] = useState('09:00 AM');
  const [schedDuration, setSchedDuration] = useState('2 Hours');
  const [schedRoom, setSchedRoom] = useState('');
  const [schedTotalMarks, setSchedTotalMarks] = useState('100');
  const [schedPassingMarks, setSchedPassingMarks] = useState('40');
  const [schedSyllabus, setSchedSyllabus] = useState('');
  const [schedStatus, setSchedStatus] = useState<PaperStatus>('Scheduled');
  const [attemptedPaperSubmit, setAttemptedPaperSubmit] = useState(false);

  // Test Marks Sheet Modal
  const [marksPaper, setMarksPaper] = useState<ExamScheduleItem | null>(null);
  const [marksDraft, setMarksDraft] = useState<Record<string, number>>({});
  const [absentDraft, setAbsentDraft] = useState<Record<string, boolean>>({});

  // Attendance State
  const [attDate, setAttDate] = useState(today);
  const [attSearch, setAttSearch] = useState('');
  const [lastAttTapKey, setLastAttTapKey] = useState<string | null>(null);
  const [lastAbsentTapKey, setLastAbsentTapKey] = useState<string | null>(null);
  const [calMonth, setCalMonth] = useState(() => {
    const now = new Date();
    return { year: now.getFullYear(), month: now.getMonth() };
  });

  // Report Card State
  const [rcClassFilter, setRcClassFilter] = useState('All Classes');
  const [rcStudentSearch, setRcStudentSearch] = useState('');
  const rcClassOptions = useMemo(() => {
    const base = [...getClassesForSystem('PACTA'), ...getClassesForSystem('CAMBRIDGE')];
    const used = db.students.map((s) => s.classLevel);
    return ['All Classes', ...Array.from(new Set([...base, ...used]))];
  }, [db.students]);
  const filteredRcStudents = useMemo(() => {
    const q = rcStudentSearch.trim().toLowerCase();
    return db.students
      .filter((s) => {
        const clsOk = rcClassFilter === 'All Classes' || s.classLevel === rcClassFilter;
        const qOk =
          !q ||
          s.name.toLowerCase().includes(q) ||
          s.rollNo.toLowerCase().includes(q) ||
          s.classLevel.toLowerCase().includes(q);
        return clsOk && qOk;
      })
      .sort(
        (a, b) =>
          (allClassOrder.get(a.classLevel) ?? 999) - (allClassOrder.get(b.classLevel) ?? 999) ||
          a.rollNo.localeCompare(b.rollNo) ||
          a.name.localeCompare(b.name)
      );
  }, [db.students, rcClassFilter, rcStudentSearch, allClassOrder]);

  const [rcStudentId, setRcStudentId] = useState(() => db.students[0]?.id || '');
  const [rcExamTitle, setRcExamTitle] = useState('Final Term Examination');
  const [rcTermDate, setRcTermDate] = useState(today);
  const [rcScores, setRcScores] = useState<ReportCardSubjectScore[]>([]);
  const [rcError, setRcError] = useState('');
  const [rcHistoryFilter, setRcHistoryFilter] = useState<'all' | 'report' | 'test'>('all');
  const pendingRcLoadRef = useRef<ReportCardSubjectScore[] | null>(null);

  useEffect(() => {
    const pool = filteredRcStudents.length > 0 ? filteredRcStudents : db.students;
    if (!rcStudentId && pool.length > 0) {
      setRcStudentId(pool[0].id);
    } else if (rcStudentId && !pool.some((s) => s.id === rcStudentId)) {
      setRcStudentId(pool[0]?.id || '');
    }
  }, [db.students, filteredRcStudents, rcStudentId]);

  const handleSystemChange = (nextSys: EducationSystem) => {
    setSystem(nextSys);
    if (classLevel === 'All Classes') {
      setGroup('All Streams');
      return;
    }
    const classes = getClassesForSystem(nextSys);
    const nextCls = classes.includes(classLevel)
      ? classLevel
      : classes.includes('9th')
        ? '9th'
        : classes[0];
    setClassLevel(nextCls);
    setGroup(getGroupsForClass(nextSys, nextCls)[0]);
  };

  const handleClassChange = (nextCls: string) => {
    setClassLevel(nextCls);
    if (nextCls === 'All Classes') {
      setGroup('All Streams');
      setSchedScope('all');
      return;
    }
    setSchedScope('class');
    const valid = getGroupsForClass(system, nextCls);
    if (!valid.includes(group)) setGroup(valid[0]);
  };

  const matchingSubjects = useMemo(() => {
    if (isAllClasses) {
      return [...db.subjects].sort(
        (a, b) =>
          (allClassOrder.get(a.classLevel) ?? 999) - (allClassOrder.get(b.classLevel) ?? 999) ||
          a.classLevel.localeCompare(b.classLevel) ||
          a.name.localeCompare(b.name)
      );
    }
    return db.subjects.filter(
      (s) =>
        normalizeEducationSystem(s.system) === system &&
        s.classLevel === classLevel &&
        normalizeGroupForClass(system, classLevel, s.group) === group
    );
  }, [db.subjects, isAllClasses, system, classLevel, group, allClassOrder]);

  const visibleSubjects = useMemo(() => {
    const q = subjSearch.trim().toLowerCase();
    if (!q) return matchingSubjects;
    return matchingSubjects.filter(
      (s) =>
        s.name.toLowerCase().includes(q) ||
        s.classLevel.toLowerCase().includes(q) ||
        s.group.toLowerCase().includes(q)
    );
  }, [matchingSubjects, subjSearch]);

  const matchingStudents = useMemo(() => {
    if (isAllClasses) {
      return [...db.students].sort(
        (a, b) =>
          (allClassOrder.get(a.classLevel) ?? 999) - (allClassOrder.get(b.classLevel) ?? 999) ||
          a.classLevel.localeCompare(b.classLevel) ||
          a.rollNo.localeCompare(b.rollNo) ||
          a.name.localeCompare(b.name)
      );
    }
    return db.students.filter(
      (s) =>
        normalizeEducationSystem(s.system) === system &&
        s.classLevel === classLevel &&
        normalizeGroupForClass(system, classLevel, s.group) === group
    );
  }, [db.students, isAllClasses, system, classLevel, group, allClassOrder]);

  const schedDlgSubjects = useMemo(() => {
    return db.subjects.filter(
      (s) =>
        normalizeEducationSystem(s.system) === schedDlgSys &&
        s.classLevel === schedDlgClass &&
        normalizeGroupForClass(schedDlgSys, schedDlgClass, s.group) === schedDlgGroup
    );
  }, [db.subjects, schedDlgSys, schedDlgClass, schedDlgGroup]);

  const scopedScheduleStats = useMemo(() => {
    const list =
      schedScope === 'all' || isAllClasses
        ? db.schedule
        : db.schedule.filter(
            (s) =>
              normalizeEducationSystem(s.system) === system &&
              s.classLevel === classLevel &&
              normalizeGroupForClass(system, classLevel, s.group) === group
          );
    return {
      total: list.length,
      scheduled: list.filter((s) => (s.status || 'Scheduled') === 'Scheduled').length,
      completed: list.filter((s) => s.status === 'Completed').length,
    };
  }, [db.schedule, schedScope, isAllClasses, system, classLevel, group]);

  const matchingSchedule = useMemo(() => {
    const q = schedSearch.trim().toLowerCase();
    return db.schedule
      .filter((s) => {
        if (schedScope === 'class' && !isAllClasses) {
          if (
            normalizeEducationSystem(s.system) !== system ||
            s.classLevel !== classLevel ||
            normalizeGroupForClass(system, classLevel, s.group) !== group
          ) {
            return false;
          }
        }
        const status = s.status || 'Scheduled';
        if (schedStatusFilter !== 'All' && status !== schedStatusFilter) return false;
        if (!q) return true;
        return (
          s.subjectName.toLowerCase().includes(q) ||
          s.title.toLowerCase().includes(q) ||
          (s.examType || '').toLowerCase().includes(q) ||
          (s.syllabus || '').toLowerCase().includes(q) ||
          s.classLevel.toLowerCase().includes(q) ||
          s.group.toLowerCase().includes(q)
        );
      })
      .sort((a, b) => a.date.localeCompare(b.date) || a.time.localeCompare(b.time));
  }, [db.schedule, schedScope, isAllClasses, system, classLevel, group, schedStatusFilter, schedSearch]);

  const selectedRcStudent = db.students.find((s) => s.id === rcStudentId) || null;
  useEffect(() => {
    if (pendingRcLoadRef.current) {
      setRcScores(pendingRcLoadRef.current);
      pendingRcLoadRef.current = null;
      return;
    }
    if (!selectedRcStudent) {
      setRcScores([]);
      return;
    }
    const stuSys = normalizeEducationSystem(selectedRcStudent.system);
    const stuGroup = normalizeGroupForClass(
      stuSys,
      selectedRcStudent.classLevel,
      selectedRcStudent.group
    );
    const stuSubjects = db.subjects.filter(
      (s) =>
        normalizeEducationSystem(s.system) === stuSys &&
        s.classLevel === selectedRcStudent.classLevel &&
        normalizeGroupForClass(stuSys, selectedRcStudent.classLevel, s.group) === stuGroup
    );
    setRcScores(
      stuSubjects.map((s) => ({
        subjectId: s.id,
        subjectName: s.name,
        maxMarks: s.maxMarks,
        passingMarks: Math.round(s.maxMarks * 0.4),
        obtainedMarks: 0,
        isAbsent: false,
      }))
    );
  }, [selectedRcStudent, db.subjects]);

  /* ---------------- SUBJECTS HANDLERS ---------------- */
  const resolveConcreteScope = () => {
    const classes = getClassesForSystem(system);
    const cls = !isAllClasses && classes.includes(classLevel)
      ? classLevel
      : classes.includes('9th')
        ? '9th'
        : classes[0];
    const grp = normalizeGroupForClass(system, cls, group);
    return { sys: system, cls, grp };
  };

  const openAddSubject = () => {
    const { sys, cls, grp } = resolveConcreteScope();
    setEditingSubjId(null);
    setSubjDlgSys(sys);
    setSubjDlgClass(cls);
    setSubjDlgGroup(grp);
    setSubjName('');
    setSubjMaxMarks('100');
    setAttemptedSubjSubmit(false);
    setSubjModalOpen(true);
  };

  const openEditSubject = (s: SubjectItem) => {
    const sSys = normalizeEducationSystem(s.system);
    setEditingSubjId(s.id);
    setSubjDlgSys(sSys);
    setSubjDlgClass(s.classLevel);
    setSubjDlgGroup(normalizeGroupForClass(sSys, s.classLevel, s.group));
    setSubjName(s.name);
    setSubjMaxMarks(String(s.maxMarks));
    setAttemptedSubjSubmit(false);
    setSubjModalOpen(true);
  };

  const handleSaveSubject = (e: React.FormEvent) => {
    e.preventDefault();
    setAttemptedSubjSubmit(true);
    if (!subjName.trim()) return;
    const payload: SubjectItem = {
      id: editingSubjId || generateId('sub'),
      name: subjName.trim(),
      system: subjDlgSys,
      classLevel: subjDlgClass,
      group: subjDlgGroup,
      maxMarks: Math.max(1, Number(subjMaxMarks) || 100),
    };
    if (editingSubjId) {
      onUpdateSubject(payload);
      onShowMessage('Subject updated.');
    } else {
      onAddSubject(payload);
      onShowMessage('Subject added.');
    }
    setSubjModalOpen(false);
  };

  const handleLoadBoardSubjects = () => {
    if (isAllClasses) {
      const seenCombos = new Set<string>();
      const targets: Array<{ sys: EducationSystem; cls: string; grp: string }> = [];
      for (const s of db.students) {
        const sSys = normalizeEducationSystem(s.system);
        const sGrp = normalizeGroupForClass(sSys, s.classLevel, s.group);
        const key = `${sSys}|${s.classLevel}|${sGrp}`;
        if (!seenCombos.has(key)) {
          seenCombos.add(key);
          targets.push({ sys: sSys, cls: s.classLevel, grp: sGrp });
        }
      }
      if (targets.length === 0) {
        targets.push(
          { sys: system, cls: '9th', grp: getGroupsForClass(system, '9th')[0] },
          { sys: system, cls: '10th', grp: getGroupsForClass(system, '10th')[0] }
        );
      }
      const existingKeys = new Set(
        db.subjects.map((sub) => {
          const sSys = normalizeEducationSystem(sub.system);
          return `${sSys}|${sub.classLevel}|${normalizeGroupForClass(sSys, sub.classLevel, sub.group)}|${sub.name.trim().toLowerCase()}`;
        })
      );
      const toAdd: SubjectItem[] = [];
      for (const t of targets) {
        for (const tmpl of getDefaultSubjectsForClass(t.sys, t.cls, t.grp)) {
          const key = `${t.sys}|${t.cls}|${t.grp}|${tmpl.name.trim().toLowerCase()}`;
          if (!existingKeys.has(key)) {
            existingKeys.add(key);
            toAdd.push({
              id: generateId('sub'),
              name: tmpl.name,
              system: t.sys,
              classLevel: t.cls,
              group: t.grp,
              maxMarks: tmpl.maxMarks,
            });
          }
        }
      }
      if (toAdd.length === 0) {
        onShowMessage('All subjects for enrolled classes are already added.');
      } else {
        onAddSubjectsBatch(toAdd);
        onShowMessage(`Added ${toAdd.length} subject(s) across ${targets.length} class stream(s).`);
      }
      return;
    }

    const templates = getDefaultSubjectsForClass(system, classLevel, group);
    const existingNames = new Set(matchingSubjects.map((s) => s.name.trim().toLowerCase()));
    const toAdd: SubjectItem[] = templates
      .filter((t) => !existingNames.has(t.name.trim().toLowerCase()))
      .map((t) => ({
        id: generateId('sub'),
        name: t.name,
        system,
        classLevel,
        group,
        maxMarks: t.maxMarks,
      }));
    if (toAdd.length === 0) {
      onShowMessage(`All ${getSystemLabel(system, true)} subjects for ${classLevel} are already added.`);
      return;
    }
    onAddSubjectsBatch(toAdd);
    onShowMessage(`Added ${toAdd.length} ${getSystemLabel(system, true)} subject(s) for ${classLevel}.`);
  };

  /* ---------------- SCHEDULE HANDLERS ---------------- */
  const openAddScheduleModal = () => {
    const { sys, cls, grp } = resolveConcreteScope();
    const scopedSubs = db.subjects.filter(
      (s) =>
        normalizeEducationSystem(s.system) === sys &&
        s.classLevel === cls &&
        normalizeGroupForClass(sys, cls, s.group) === grp
    );
    const firstSub = scopedSubs[0];
    const maxM = firstSub?.maxMarks || 100;
    setEditingSchedId(null);
    setSchedDlgSys(sys);
    setSchedDlgClass(cls);
    setSchedDlgGroup(grp);
    setSchedExamType('Monthly Test');
    setSchedTitle('Monthly Test');
    setSchedSubjectId(firstSub?.id || '');
    setSchedCustomSubject('');
    setSchedDate(getTodayISO());
    setSchedTime('09:00 AM');
    setSchedDuration('2 Hours');
    setSchedRoom('');
    setSchedTotalMarks(String(maxM));
    setSchedPassingMarks(String(Math.round(maxM * 0.4)));
    setSchedSyllabus('');
    setSchedStatus('Scheduled');
    setAttemptedPaperSubmit(false);
    setSchedModalOpen(true);
  };

  const openEditScheduleModal = (item: ExamScheduleItem) => {
    const maxM = item.totalMarks ?? 100;
    const itemSys = normalizeEducationSystem(item.system);
    const itemGrp = normalizeGroupForClass(itemSys, item.classLevel, item.group);
    setEditingSchedId(item.id);
    setSchedDlgSys(itemSys);
    setSchedDlgClass(item.classLevel);
    setSchedDlgGroup(itemGrp);
    setSchedExamType(item.examType || 'Monthly Test');
    setSchedTitle(item.title);
    setSchedSubjectId(item.subjectId);
    setSchedCustomSubject(item.subjectId ? '' : item.subjectName);
    setSchedDate(item.date);
    setSchedTime(item.time);
    setSchedDuration(item.duration || '2 Hours');
    setSchedRoom(item.room);
    setSchedTotalMarks(String(maxM));
    setSchedPassingMarks(String(item.passingMarks ?? Math.round(maxM * 0.4)));
    setSchedSyllabus(item.syllabus || '');
    setSchedStatus(item.status || 'Scheduled');
    setAttemptedPaperSubmit(false);
    setSchedModalOpen(true);
  };

  const handleSaveSchedule = (e: React.FormEvent) => {
    e.preventDefault();
    setAttemptedPaperSubmit(true);
    const chosenSubject = schedDlgSubjects.find((s) => s.id === schedSubjectId);
    const subjectName = chosenSubject ? chosenSubject.name : schedCustomSubject.trim();
    if (!subjectName) return;

    const totalM = Math.max(1, Number(schedTotalMarks) || chosenSubject?.maxMarks || 100);
    const passM = Math.min(
      totalM,
      Math.max(0, Number(schedPassingMarks) || Math.round(totalM * 0.4))
    );

    const payload: ExamScheduleItem = {
      id: editingSchedId || generateId('sch'),
      title: schedTitle.trim() || schedExamType,
      examType: schedExamType,
      system: schedDlgSys,
      classLevel: schedDlgClass,
      group: schedDlgGroup,
      subjectId: chosenSubject?.id || '',
      subjectName,
      date: schedDate,
      time: schedTime.trim() || '09:00 AM',
      duration: schedDuration.trim() || '2 Hours',
      room: schedRoom.trim(),
      totalMarks: totalM,
      passingMarks: passM,
      syllabus: schedSyllabus.trim(),
      status: schedStatus,
    };
    if (editingSchedId) {
      onUpdateSchedule(payload);
      onShowMessage('Paper updated.');
    } else {
      onAddSchedule(payload);
      onShowMessage('Paper scheduled.');
    }
    setSchedModalOpen(false);
  };

  const getEnrolledForPaper = (paper: ExamScheduleItem) => {
    const pSys = normalizeEducationSystem(paper.system);
    const pGrp = normalizeGroupForClass(pSys, paper.classLevel, paper.group);
    return db.students.filter(
      (s) =>
        normalizeEducationSystem(s.system) === pSys &&
        s.classLevel === paper.classLevel &&
        normalizeGroupForClass(pSys, paper.classLevel, s.group) === pGrp
    );
  };

  const openMarksSheet = (paper: ExamScheduleItem) => {
    const enrolled = getEnrolledForPaper(paper);
    const initial: Record<string, number> = {};
    const initialAbsent: Record<string, boolean> = {};
    for (const st of enrolled) {
      const existing = db.reportCards.find(
        (rc) =>
          rc.studentId === st.id &&
          rc.examTitle === `${paper.title} — ${paper.subjectName}` &&
          rc.termDate === paper.date
      );
      initial[st.id] = existing?.totalObtained ?? 0;
      initialAbsent[st.id] = Boolean(existing?.subjects[0]?.isAbsent);
    }
    setMarksDraft(initial);
    setAbsentDraft(initialAbsent);
    setMarksPaper(paper);
  };

  const handleSaveMarksSheet = (e: React.FormEvent) => {
    e.preventDefault();
    if (!marksPaper) return;
    const maxM = marksPaper.totalMarks ?? 100;
    const passM = marksPaper.passingMarks ?? Math.round(maxM * 0.4);
    const enrolled = getEnrolledForPaper(marksPaper);

    const rows = enrolled.map((student) => {
      const isAbsent = Boolean(absentDraft[student.id]);
      const obtained = isAbsent ? 0 : Math.min(maxM, Math.max(0, marksDraft[student.id] || 0));
      const pct = maxM > 0 ? (obtained / maxM) * 100 : 0;
      const { grade, remarks } = isAbsent
        ? { grade: 'AB', remarks: 'Absent in Examination' }
        : calculateGrade(pct);
      const passed = !isAbsent && obtained >= passM;

      const card: ReportCard = {
        id: generateId('rc'),
        studentId: student.id,
        examTitle: `${marksPaper.title} — ${marksPaper.subjectName}`,
        termDate: marksPaper.date,
        subjects: [
          {
            subjectId: marksPaper.subjectId || marksPaper.id,
            subjectName: marksPaper.subjectName,
            maxMarks: maxM,
            passingMarks: passM,
            obtainedMarks: obtained,
            isAbsent,
          },
        ],
        totalMax: maxM,
        totalObtained: obtained,
        percentage: pct,
        grade,
        remarks: isAbsent ? 'Absent' : `${passed ? 'Passed' : 'Failed'} (${remarks})`,
        createdAt: Date.now(),
      };
      onSaveReportCard(card);
      return {
        student,
        obtainedMarks: obtained,
        maxMarks: maxM,
        passingMarks: passM,
        grade,
        passed,
        isAbsent,
      };
    });

    if (marksPaper.status !== 'Completed') {
      onUpdateSchedule({ ...marksPaper, status: 'Completed' });
    }
    const paperRef = marksPaper;
    setMarksPaper(null);
    triggerHaptic('confirm');
    onNotifyIsland?.('Generating result sheet PDF…', 'Result sheet PDF ready');
    onShowMessage(`Marks saved & ${paperRef.subjectName} completed.`);
    onPreviewPdf(
      generateTestResultSheetPdf({
        branding: db.settings.branding,
        paper: paperRef,
        rows,
      })
    );
  };

  /* ---------------- ATTENDANCE HANDLERS ---------------- */
  const attendanceMapForDay = useMemo(() => {
    const map = new Map<string, AttendanceStatus>();
    for (const a of db.attendance) {
      if (a.date === attDate) map.set(a.studentId, a.status);
    }
    return map;
  }, [db.attendance, attDate]);

  const dayStats = useMemo(() => {
    let p = 0;
    let a = 0;
    let l = 0;
    let unmarked = 0;
    for (const stu of matchingStudents) {
      const st = attendanceMapForDay.get(stu.id);
      if (st === 'P') p += 1;
      else if (st === 'A') a += 1;
      else if (st === 'L') l += 1;
      else unmarked += 1;
    }
    const marked = p + a + l;
    const rate = marked > 0 ? Math.round(((p + l * 0.5) / marked) * 100) : 0;
    return { p, a, l, unmarked, rate };
  }, [matchingStudents, attendanceMapForDay]);

  const filteredAttendanceStudents = useMemo(() => {
    const q = attSearch.trim().toLowerCase();
    if (!q) return matchingStudents;
    return matchingStudents.filter(
      (s) =>
        s.name.toLowerCase().includes(q) ||
        s.rollNo.toLowerCase().includes(q) ||
        s.classLevel.toLowerCase().includes(q) ||
        s.group.toLowerCase().includes(q)
    );
  }, [matchingStudents, attSearch]);

  const calMonthIso = `${calMonth.year}-${String(calMonth.month + 1).padStart(2, '0')}`;

  const calendarDays = useMemo(() => {
    const { year, month } = calMonth;
    const firstDay = new Date(year, month, 1).getDay();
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

  const handleMarkAllAttendance = (onlyUnmarked: boolean) => {
    const targets = onlyUnmarked
      ? matchingStudents.filter((s) => !attendanceMapForDay.has(s.id))
      : matchingStudents;
    if (targets.length === 0) {
      onShowMessage('All students are already marked for this date.');
      return;
    }
    onNotifyIsland?.('Updating attendance…', `Marked ${targets.length} Present`);
    onSetAttendanceBatch(
      targets.map((stu) => ({
        id: `${attDate}_${stu.id}`,
        date: attDate,
        studentId: stu.id,
        status: 'P',
      }))
    );
    triggerHaptic('confirm');
    onShowMessage(`Marked ${targets.length} student(s) Present for ${attDate}.`);
  };

  const handleShareAttendanceWhatsApp = () => {
    const scopeLabel = isAllClasses ? 'All Classes' : `${classLevel} (${group})`;
    const absentNames = matchingStudents
      .filter((s) => attendanceMapForDay.get(s.id) === 'A')
      .map(
        (s) =>
          `• ${s.name}${isAllClasses ? ` [${s.classLevel}]` : ''}${s.rollNo ? ` (Roll #${s.rollNo})` : ''}`
      );
    const lateNames = matchingStudents
      .filter((s) => attendanceMapForDay.get(s.id) === 'L')
      .map(
        (s) =>
          `• ${s.name}${isAllClasses ? ` [${s.classLevel}]` : ''}${s.rollNo ? ` (Roll #${s.rollNo})` : ''}`
      );

    const lines = [
      `*${db.settings.branding.name || 'EMS'} — Attendance Summary*`,
      `Class: *${scopeLabel}* · ${attDate}`,
      `Present: ${dayStats.p} | Absent: ${dayStats.a} | Late: ${dayStats.l} | Unmarked: ${dayStats.unmarked}`,
      absentNames.length > 0 ? `\n*Absent Students:*\n${absentNames.join('\n')}` : '',
      lateNames.length > 0 ? `\n*Late Arrivals:*\n${lateNames.join('\n')}` : '',
    ].filter(Boolean);
    openWhatsAppText('', lines.join('\n'));
  };

  /* ---------------- REPORT CARD HANDLERS ---------------- */
  const rcTotals = useMemo(() => {
    const totalMax = rcScores.reduce((s, r) => s + (r.maxMarks || 0), 0);
    const totalObtained = rcScores.reduce(
      (s, r) => s + (r.isAbsent ? 0 : r.obtainedMarks || 0),
      0
    );
    const percentage = totalMax > 0 ? (totalObtained / totalMax) * 100 : 0;
    const anyFailed = rcScores.some((r) => {
      const passM = r.passingMarks ?? Math.round(r.maxMarks * 0.4);
      return r.isAbsent || r.obtainedMarks < passM;
    });
    const { grade, remarks } = calculateGrade(percentage);
    return {
      totalMax,
      totalObtained,
      percentage,
      grade: anyFailed && grade === 'F' ? 'F' : grade,
      remarks: anyFailed ? `Subject(s) need attention — ${remarks}` : remarks,
      anyFailed,
    };
  }, [rcScores]);

  const handleAutoFillFromTests = () => {
    if (!selectedRcStudent || rcScores.length === 0) return;
    const studentCards = db.reportCards
      .filter((rc) => rc.studentId === selectedRcStudent.id)
      .sort((a, b) => b.createdAt - a.createdAt);

    let matchedCount = 0;
    const updated = rcScores.map((row) => {
      for (const rc of studentCards) {
        const hit = rc.subjects.find(
          (s) =>
            s.subjectId === row.subjectId ||
            s.subjectName.trim().toLowerCase() === row.subjectName.trim().toLowerCase()
        );
        if (hit) {
          matchedCount += 1;
          const scaledObtained =
            hit.maxMarks > 0 && hit.maxMarks !== row.maxMarks
              ? Math.round((hit.obtainedMarks / hit.maxMarks) * row.maxMarks)
              : hit.obtainedMarks;
          return {
            ...row,
            obtainedMarks: hit.isAbsent ? 0 : Math.min(row.maxMarks, Math.max(0, scaledObtained)),
            isAbsent: Boolean(hit.isAbsent),
          };
        }
      }
      return row;
    });
    setRcScores(updated);
    onShowMessage(
      matchedCount > 0
        ? `Auto-filled ${matchedCount} subject mark(s) from saved test records.`
        : `No saved test scores found yet for ${selectedRcStudent.name}.`
    );
  };

  const finalizeReportCard = () => {
    if (!selectedRcStudent) {
      setRcError('Please select a student.');
      return;
    }
    if (rcScores.length === 0) {
      setRcError('Add subjects for this class & stream in the Subjects tab first.');
      return;
    }
    const card: ReportCard = {
      id: generateId('rc'),
      studentId: selectedRcStudent.id,
      examTitle: rcExamTitle.trim() || 'Examination',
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
    triggerHaptic('confirm');
    onNotifyIsland?.('Generating report card PDF…', 'Report card PDF ready');
    onShowMessage(`Report card saved for ${selectedRcStudent.name}.`);
    onPreviewPdf(
      generateReportCardPdf({
        branding: db.settings.branding,
        student: selectedRcStudent,
        reportCard: card,
        attendance: db.attendance,
      })
    );
  };

  const handleSaveAndExportReportCard = (e: React.FormEvent) => {
    e.preventDefault();
    finalizeReportCard();
  };

  const filteredSavedReports = useMemo(() => {
    const q = rcStudentSearch.trim().toLowerCase();
    return db.reportCards
      .filter((rc) => {
        const isSingleTest = rc.subjects.length === 1;
        if (rcHistoryFilter === 'report' && isSingleTest) return false;
        if (rcHistoryFilter === 'test' && !isSingleTest) return false;
        const stMatch = db.students.find((s) => s.id === rc.studentId);
        if (rcClassFilter !== 'All Classes' && stMatch?.classLevel !== rcClassFilter) return false;
        if (q) {
          if (!stMatch) return false;
          const hit =
            stMatch.name.toLowerCase().includes(q) ||
            stMatch.rollNo.toLowerCase().includes(q) ||
            stMatch.classLevel.toLowerCase().includes(q) ||
            rc.examTitle.toLowerCase().includes(q);
          if (!hit) return false;
        }
        return true;
      })
      .sort((a, b) => b.createdAt - a.createdAt);
  }, [db.reportCards, db.students, rcHistoryFilter, rcClassFilter, rcStudentSearch]);

  return (
    <div className="space-y-3">
      {/* Sub-Tabs */}
      <SegmentedControl
        options={[
          { id: 'schedule', label: 'Papers' },
          { id: 'attendance', label: 'Attendance' },
          { id: 'reportCard', label: 'Reports' },
          { id: 'subjects', label: 'Subjects' },
        ]}
        selectedId={activeSubTab}
        onSelect={(id) => onChangeSubTab(id as AcademicsSubTab)}
        scrollable
      />

      {/* Board / Class / Stream Scope Card */}
      {activeSubTab !== 'reportCard' && (
        <div className="glass-card space-y-3 rounded-[20px] p-4 text-start">
          <div className="flex items-center justify-between gap-2">
            <span className="text-xs font-semibold text-[var(--muted)]">Board &amp; Stream</span>
            <span className="truncate text-xs font-semibold text-[var(--accent)]">
              {isAllClasses ? 'All Classes · Unified View' : getSystemLabel(system)}
            </span>
          </div>

          <SegmentedControl
            options={BOARD_SYSTEMS.map((b) => ({ id: b.id, label: b.compactLabel }))}
            selectedId={system}
            onSelect={(id) => handleSystemChange(id as EducationSystem)}
          />

          <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
            <OriginSelect
              label="Class / Level"
              value={classLevel}
              onChange={handleClassChange}
              options={[
                { value: 'All Classes', label: 'All Classes' },
                ...getClassesForSystem(system).map((c) => ({ value: c, label: c })),
              ]}
            />
            <OriginSelect
              label="Group / Stream"
              value={group}
              disabled={isAllClasses}
              onChange={setGroup}
              options={
                isAllClasses
                  ? [{ value: 'All Streams', label: 'All Streams' }]
                  : getGroupsForClass(system, classLevel).map((g) => ({ value: g, label: g }))
              }
            />
          </div>
        </div>
      )}

      {/* ==================== 1. PAPER & TEST CENTER ==================== */}
      {activeSubTab === 'schedule' && (
        <div className="space-y-3">
          {/* Compact Stat Strip */}
          <div className="glass-card grid grid-cols-3 divide-x divide-[var(--border-subtle)] overflow-hidden rounded-[16px] py-3">
            <div className="px-3 text-start">
              <div className="text-[11px] font-medium text-[var(--muted)]">Total</div>
              <div className="tabular-nums mt-0.5 text-sm font-bold text-[var(--text)]">
                {scopedScheduleStats.total}
              </div>
            </div>
            <div className="px-3 text-start">
              <div className="text-[11px] font-medium text-[var(--muted)]">Scheduled</div>
              <div className="tabular-nums mt-0.5 text-sm font-bold text-[var(--accent)]">
                {scopedScheduleStats.scheduled}
              </div>
            </div>
            <div className="px-3 text-start">
              <div className="text-[11px] font-medium text-[var(--muted)]">Completed</div>
              <div className="tabular-nums mt-0.5 text-sm font-bold text-[var(--good)]">
                {scopedScheduleStats.completed}
              </div>
            </div>
          </div>

          <SegmentedControl
            options={[
              { id: 'all', label: `All Classes (${db.schedule.length})` },
              { id: 'class', label: 'This Class' },
            ]}
            selectedId={schedScope === 'all' || isAllClasses ? 'all' : 'class'}
            onSelect={(id) => {
              if (id === 'all') {
                setSchedScope('all');
              } else {
                setSchedScope('class');
                if (isAllClasses) {
                  const { cls, grp } = resolveConcreteScope();
                  setClassLevel(cls);
                  setGroup(grp);
                }
              }
            }}
          />

          <ExpandingSearchHeader
            title="Date Sheet & Papers"
            countLabel={matchingSchedule.length > 0 ? String(matchingSchedule.length) : undefined}
            query={schedSearch}
            onQueryChange={setSchedSearch}
            placeholder="Search subject, class, exam title, or syllabus"
          />

          <div className="flex flex-wrap items-center gap-1.5">
            {(['All', 'Scheduled', 'Completed', 'Postponed'] as const).map((st) => {
              const selected = schedStatusFilter === st;
              return (
                <button
                  key={st}
                  type="button"
                  onClick={() => setSchedStatusFilter(st)}
                  className="pressable min-h-[34px] rounded-[10px] px-3 text-xs font-semibold whitespace-nowrap"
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
                  {st}
                </button>
              );
            })}
          </div>

          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={openAddScheduleModal}
              className="glass-cta pressable flex min-h-[46px] flex-1 items-center justify-center gap-1.5 rounded-[16px] px-3 text-sm font-semibold whitespace-nowrap"
            >
              <Plus className="h-4 w-4 shrink-0" />
              <span>Add Paper</span>
            </button>
            {matchingSchedule.length > 0 && (
              <>
                <button
                  type="button"
                  onClick={() => {
                    onNotifyIsland?.('Building date sheet PDF…', 'Date sheet PDF ready');
                    onPreviewPdf(
                      generateDateSheetPdf({
                        branding: db.settings.branding,
                        items: matchingSchedule,
                        filterLabel:
                          schedScope === 'all' || isAllClasses
                            ? 'All Classes'
                            : `${classLevel} (${group})`,
                      })
                    );
                  }}
                  className="pressable min-h-[46px] rounded-[16px] border border-[var(--border)] px-3.5 text-xs font-semibold text-[var(--accent)] whitespace-nowrap hover:bg-[var(--surface-subtle)]"
                >
                  Date Sheet
                </button>
                <button
                  type="button"
                  aria-label="Share Date Sheet"
                  onClick={() => {
                    const summary = [
                      `${db.settings.branding.name || 'EMS'} Date Sheet:`,
                      ...matchingSchedule
                        .slice(0, 15)
                        .map(
                          (i) =>
                            `• ${i.date} (${i.time}) - ${i.subjectName} [${i.classLevel}] | ${i.examType || i.title} (${i.totalMarks ?? 100}M)`
                        ),
                    ].join('\n');
                    openWhatsAppText('', summary);
                  }}
                  className="pressable grid h-[46px] w-[46px] shrink-0 place-items-center rounded-[16px] border border-[var(--border)] text-[var(--accent)] hover:bg-[var(--surface-subtle)]"
                >
                  <Share2 className="h-4 w-4" />
                </button>
              </>
            )}
          </div>

          {matchingSchedule.length === 0 ? (
            <EmptyState
              Icon={Calendar}
              title="No papers scheduled"
              subtitle="Add a paper or test to manage exam dates, syllabus, marks entry, and PDF date sheets."
              actionLabel="Add Paper"
              onAction={openAddScheduleModal}
            />
          ) : (
            <div className="space-y-3">
              {matchingSchedule.map((item) => {
                const status: PaperStatus = item.status || 'Scheduled';
                const maxM = item.totalMarks ?? 100;
                const passM = item.passingMarks ?? Math.round(maxM * 0.4);
                const isToday = item.date === today;
                const statusTone =
                  status === 'Completed'
                    ? 'good'
                    : status === 'Postponed'
                      ? 'warn'
                      : 'accent';
                const badgeText = isToday && status === 'Scheduled' ? 'Today' : status;
                const classStudentsCount = getEnrolledForPaper(item).length;

                return (
                  <div
                    key={item.id}
                    className="glass-card space-y-2 rounded-[20px] p-4 text-start"
                  >
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div className="flex min-w-0 flex-wrap items-center gap-1.5">
                        <StatusLabel text={badgeText} tone={statusTone} />
                        <StatusLabel text={item.classLevel} tone="accent" />
                        <span className="truncate text-[11px] font-medium text-[var(--muted)]">
                          {item.examType || 'Monthly Test'}
                        </span>
                      </div>
                      <span className="truncate text-[11px] font-medium text-[var(--muted)]">
                        {getSystemLabel(normalizeEducationSystem(item.system), true)} · {item.group}
                      </span>
                    </div>

                    <div className="space-y-0.5">
                      <h3 className="truncate text-[16px] font-semibold text-[var(--text)]">
                        {item.subjectName}
                      </h3>
                      <p className="text-xs text-[var(--accent)]">
                        {item.title} · {item.date} at {item.time} ({item.duration || '2 Hours'})
                      </p>
                    </div>

                    <p className="text-xs text-[var(--muted)]">
                      Marks: {maxM} (Pass {passM})
                      {item.room ? ` · Room ${item.room}` : ''}
                      {item.syllabus ? (
                        <span className="block pt-0.5">Syllabus: {item.syllabus}</span>
                      ) : null}
                    </p>

                    <div className="ems-divider" />

                    <div className="flex flex-wrap items-center gap-2 pt-0.5">
                      <button
                        type="button"
                        onClick={() => openMarksSheet(item)}
                        className="glass-cta pressable min-h-[40px] rounded-[12px] px-3 text-xs font-semibold whitespace-nowrap"
                      >
                        Marks ({classStudentsCount})
                      </button>

                      <button
                        type="button"
                        onClick={() => {
                          const nextStatus: PaperStatus =
                            status === 'Completed' ? 'Scheduled' : 'Completed';
                          onUpdateSchedule({ ...item, status: nextStatus });
                          onShowMessage(`Marked ${item.subjectName} as ${nextStatus}.`);
                        }}
                        className="pressable min-h-[40px] rounded-[12px] border border-[var(--border)] px-3 text-xs font-semibold text-[var(--accent)] whitespace-nowrap hover:bg-[var(--surface-subtle)]"
                      >
                        {status === 'Completed' ? 'Reopen' : 'Complete'}
                      </button>

                      <div className="ml-auto flex items-center gap-1">
                        <button
                          type="button"
                          onClick={() => openEditScheduleModal(item)}
                          className="pressable min-h-[40px] rounded-[10px] px-2.5 text-xs font-medium text-[var(--accent)] hover:bg-[var(--surface-subtle)]"
                        >
                          Edit
                        </button>
                        <button
                          type="button"
                          onClick={() => setDeletePaperCandidate(item)}
                          className="pressable min-h-[40px] rounded-[10px] px-2.5 text-xs font-medium text-[var(--bad)] hover:bg-[var(--surface-subtle)]"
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
        </div>
      )}

      {/* ==================== 2. DAILY & MONTHLY ATTENDANCE ==================== */}
      {activeSubTab === 'attendance' && (
        <div className="space-y-3">
          {/* Daily Summary Strip */}
          <div className="glass-card grid grid-cols-5 divide-x divide-[var(--border-subtle)] overflow-hidden rounded-[16px] py-2.5">
            <div className="px-1 text-center">
              <div className="text-[10px] font-medium tracking-tight text-[var(--muted)]">Present</div>
              <div className="tabular-nums mt-0.5 text-sm font-bold text-[var(--good)]">
                {dayStats.p}
              </div>
            </div>
            <div className="px-1 text-center">
              <div className="text-[10px] font-medium tracking-tight text-[var(--muted)]">Absent</div>
              <div className="tabular-nums mt-0.5 text-sm font-bold text-[var(--bad)]">
                {dayStats.a}
              </div>
            </div>
            <div className="px-1 text-center">
              <div className="text-[10px] font-medium tracking-tight text-[var(--muted)]">Late</div>
              <div className="tabular-nums mt-0.5 text-sm font-bold text-[var(--warn)]">
                {dayStats.l}
              </div>
            </div>
            <div className="px-1 text-center">
              <div className="text-[10px] font-medium tracking-tight text-[var(--muted)]">Unmarked</div>
              <div className="tabular-nums mt-0.5 text-sm font-bold text-[var(--muted)]">
                {dayStats.unmarked}
              </div>
            </div>
            <div className="px-1 text-center">
              <div className="text-[10px] font-medium tracking-tight text-[var(--muted)]">Rate</div>
              <div className="tabular-nums mt-0.5 text-sm font-bold text-[var(--accent)]">
                {dayStats.rate}%
              </div>
            </div>
          </div>

          {/* Monthly Calendar */}
          <div className="glass-card space-y-2.5 rounded-[20px] p-4 text-start">
            <div className="flex items-center justify-between gap-2">
              <SectionHeader
                title={formatMonthLabel(calMonthIso)}
                trailing={attDate}
                className="flex-1"
              />
              <div className="flex shrink-0 items-center gap-1">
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
                  className="ems-subtle pressable grid h-8 w-8 place-items-center rounded-[10px] text-[var(--text)]"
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
                  className="ems-subtle pressable grid h-8 w-8 place-items-center rounded-[10px] text-[var(--text)]"
                >
                  <ChevronRight className="h-4 w-4" />
                </button>
              </div>
            </div>

            <div className="grid grid-cols-7 gap-1 text-center text-[11px] font-medium text-[var(--muted)]">
              {['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'].map((d) => (
                <div key={d} className="py-0.5">
                  {d}
                </div>
              ))}
            </div>

            <div className="grid grid-cols-7 gap-1">
              {calendarDays.map((cell, idx) => {
                if (!cell.day) {
                  return <div key={`empty-${idx}`} className="h-10" />;
                }
                const summary = attendanceSummaryByDate.get(cell.iso);
                const isSelected = cell.iso === attDate;
                return (
                  <button
                    key={cell.iso}
                    type="button"
                    onClick={() => setAttDate(cell.iso)}
                    className="pressable flex h-10 flex-col items-center justify-center rounded-[8px] text-xs font-medium"
                    style={
                      isSelected
                        ? {
                            backgroundColor: 'var(--accent)',
                            color: 'var(--accent-ink)',
                            border: '1px solid var(--accent)',
                          }
                        : {
                            backgroundColor: 'var(--surface-subtle)',
                            color: 'var(--text)',
                            border: '1px solid var(--border-subtle)',
                          }
                    }
                  >
                    <span className="tabular-nums font-semibold leading-none">{cell.day}</span>
                    {summary && (
                      <span
                        className="tabular-nums mt-0.5 text-[9px] font-medium leading-none"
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

          {matchingStudents.length === 0 ? (
            <EmptyState
              Icon={CheckSquare}
              title={isAllClasses ? 'No students enrolled' : `No students in ${classLevel}`}
              subtitle={
                isAllClasses
                  ? 'Enroll students in any class to mark daily attendance.'
                  : `Students enrolled in ${classLevel} (${group}) will appear here for daily attendance.`
              }
            />
          ) : (
            <div className="space-y-2.5">
              {/* Bulk Actions & Monthly Report Export */}
              <div className="flex flex-wrap items-center gap-2">
                <button
                  type="button"
                  onClick={() => handleMarkAllAttendance(false)}
                  className="glass-cta pressable min-h-[40px] rounded-[12px] px-3.5 text-xs font-semibold whitespace-nowrap"
                >
                  Mark All Present
                </button>
                <button
                  type="button"
                  onClick={() => handleMarkAllAttendance(true)}
                  className="pressable min-h-[40px] rounded-[12px] border border-[var(--border)] px-3.5 text-xs font-semibold text-[var(--accent)] whitespace-nowrap hover:bg-[var(--surface-subtle)]"
                >
                  Unmarked → P
                </button>
                <button
                  type="button"
                  onClick={() => setConfirmClearAttOpen(true)}
                  className="pressable min-h-[40px] rounded-[12px] border border-[var(--border)] px-3.5 text-xs font-semibold text-[var(--bad)] whitespace-nowrap hover:bg-[var(--surface-subtle)]"
                >
                  Clear Day
                </button>
                <div className="ml-auto flex items-center gap-1.5">
                  <button
                    type="button"
                    onClick={() => {
                      onNotifyIsland?.('Building attendance PDF…', 'Attendance PDF ready');
                      onPreviewPdf(
                        generateAttendanceReportPdf({
                          branding: db.settings.branding,
                          classLabel: isAllClasses ? 'All Classes' : `${classLevel} (${group})`,
                          monthIso: calMonthIso,
                          students: matchingStudents,
                          attendance: db.attendance,
                        })
                      );
                    }}
                    className="pressable flex min-h-[40px] items-center gap-1.5 rounded-[12px] border border-[var(--border)] px-3 text-xs font-semibold text-[var(--accent)] whitespace-nowrap hover:bg-[var(--surface-subtle)]"
                  >
                    <FileText className="h-3.5 w-3.5 shrink-0" />
                    <span>Month PDF</span>
                  </button>
                  <button
                    type="button"
                    aria-label="Share attendance summary"
                    onClick={handleShareAttendanceWhatsApp}
                    className="pressable grid h-[40px] w-[40px] shrink-0 place-items-center rounded-[12px] border border-[var(--border)] text-[var(--accent)] hover:bg-[var(--surface-subtle)]"
                  >
                    <Share2 className="h-4 w-4" />
                  </button>
                </div>
              </div>

              <ExpandingSearchHeader
                title="Attendance Roll"
                countLabel={`${filteredAttendanceStudents.length}`}
                query={attSearch}
                onQueryChange={setAttSearch}
                placeholder="Search student by name, roll #, or class"
              />

              {filteredAttendanceStudents.map((stu) => {
                const status = attendanceMapForDay.get(stu.id);
                const stuSys = normalizeEducationSystem(stu.system);
                const stuGrp = normalizeGroupForClass(stuSys, stu.classLevel, stu.group);
                return (
                  <div
                    key={stu.id}
                    className="glass-card flex items-center gap-3 rounded-[16px] p-3 text-start"
                  >
                    <EmsAvatar name={stu.name} imageUrl={stu.photoDataUrl} size="sm" />
                    <div className="min-w-0 flex-1 space-y-0.5">
                      <div className="flex items-center gap-1.5">
                        <span className="truncate text-sm font-semibold text-[var(--text)]">
                          {stu.name}
                        </span>
                        <StatusLabel text={stu.classLevel} tone="accent" />
                      </div>
                      <div className="truncate text-xs text-[var(--muted)]">
                        Roll #{stu.rollNo || '—'} · {stuGrp}
                      </div>
                    </div>
                    <div className="flex shrink-0 gap-1.5">
                      {(['P', 'A', 'L'] as const).map((code) => {
                        const selected = status === code;
                        const tapKey = `${stu.id}_${code}`;
                        const activeColor =
                          code === 'P'
                            ? 'var(--good)'
                            : code === 'A'
                              ? 'var(--bad)'
                              : 'var(--warn)';
                        return (
                          <button
                            key={code}
                            type="button"
                            onClick={() => {
                              triggerHaptic('medium');
                              setLastAttTapKey(tapKey);
                              window.setTimeout(
                                () => setLastAttTapKey((k) => (k === tapKey ? null : k)),
                                300
                              );
                              onSetAttendance({
                                id: `${attDate}_${stu.id}`,
                                date: attDate,
                                studentId: stu.id,
                                status: code,
                              });
                            }}
                            className={`pressable grid h-10 w-10 place-items-center rounded-[12px] text-sm font-semibold ${
                              lastAttTapKey === tapKey ? 'squash-pop-active' : ''
                            }`}
                            style={
                              selected
                                ? {
                                    backgroundColor: activeColor,
                                    color: 'var(--accent-ink)',
                                    border: `1px solid ${activeColor}`,
                                  }
                                : {
                                    backgroundColor: 'var(--surface-subtle)',
                                    color: 'var(--text)',
                                    border: '1px solid var(--border-subtle)',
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
      )}

      {/* ==================== 3. REPORT CARD BUILDER ==================== */}
      {activeSubTab === 'reportCard' && (
        <div className="space-y-3">
          {db.students.length === 0 ? (
            <EmptyState
              Icon={FileText}
              title="No students enrolled"
              subtitle="Enroll students first to build and share PDF report cards."
            />
          ) : (
            <form
              onSubmit={handleSaveAndExportReportCard}
              className="glass-card space-y-3 rounded-[20px] p-4 text-start"
            >
              <div className="flex flex-wrap items-center justify-between gap-2">
                <SectionHeader title="Report Card Builder" className="min-w-0 flex-1" />
                {selectedRcStudent && rcScores.length > 0 && (
                  <button
                    type="button"
                    onClick={handleAutoFillFromTests}
                    className="pressable flex min-h-[34px] items-center gap-1 rounded-[10px] border border-[var(--border)] px-2.5 text-xs font-semibold text-[var(--accent)] whitespace-nowrap hover:bg-[var(--surface-subtle)]"
                  >
                    <Sparkles className="h-3.5 w-3.5 shrink-0" />
                    <span>Auto-Fill from Tests</span>
                  </button>
                )}
              </div>

              <OriginSelect
                label="Class Filter"
                value={rcClassFilter}
                onChange={setRcClassFilter}
                options={rcClassOptions.map((c) => ({ value: c, label: c }))}
              />

              <ExpandingSearchHeader
                title="Select Student"
                countLabel={`${filteredRcStudents.length}`}
                query={rcStudentSearch}
                onQueryChange={setRcStudentSearch}
                placeholder="Search student by name, roll #, or class"
              />

              {filteredRcStudents.length === 0 ? (
                <p className="text-xs text-[var(--muted)]">
                  No students match "{rcStudentSearch}".
                </p>
              ) : (
                <div className="max-h-56 divide-y divide-[var(--border-subtle)] overflow-y-auto rounded-[14px] border border-[var(--border-subtle)] bg-[var(--surface-subtle)]">
                  {filteredRcStudents.map((s) => {
                    const selected = selectedRcStudent?.id === s.id;
                    const sSys = normalizeEducationSystem(s.system);
                    const sGrp = normalizeGroupForClass(sSys, s.classLevel, s.group);
                    return (
                      <button
                        key={s.id}
                        type="button"
                        onClick={() => setRcStudentId(s.id)}
                        className="pressable flex w-full items-center gap-2.5 px-3 py-2 text-start transition-colors"
                        style={
                          selected
                            ? { backgroundColor: 'var(--accent-container)' }
                            : undefined
                        }
                      >
                        <EmsAvatar name={s.name} imageUrl={s.photoDataUrl} size="sm" />
                        <div className="min-w-0 flex-1">
                          <div
                            className="truncate text-xs font-semibold"
                            style={{ color: selected ? 'var(--accent)' : 'var(--text)' }}
                          >
                            {s.name}
                          </div>
                          <div className="truncate text-[11px] text-[var(--muted)]">
                            Roll #{s.rollNo || '—'} · {sGrp}
                          </div>
                        </div>
                        {selected ? (
                          <StatusLabel text={s.classLevel} tone="accent" />
                        ) : (
                          <span className="shrink-0 rounded-[8px] border border-[var(--border-subtle)] bg-[var(--surface)] px-2 py-0.5 text-[10px] font-semibold text-[var(--muted)]">
                            {s.classLevel}
                          </span>
                        )}
                      </button>
                    );
                  })}
                </div>
              )}

              {selectedRcStudent && (
                <p className="text-xs text-[var(--muted)]">
                  {getSystemLabel(normalizeEducationSystem(selectedRcStudent.system), true)} ·{' '}
                  {selectedRcStudent.classLevel} ({selectedRcStudent.group}) · Roll #
                  {selectedRcStudent.rollNo || '—'}
                </p>
              )}

              <div className="grid grid-cols-1 gap-3">
                <div>
                  <label className="mb-1.5 block text-xs font-semibold text-[var(--muted)]">
                    Exam Title
                  </label>
                  <input
                    type="text"
                    value={rcExamTitle}
                    onChange={(e) => setRcExamTitle(e.target.value)}
                    className="glass-input"
                  />
                </div>
                <div>
                  <label className="mb-1.5 block text-xs font-semibold text-[var(--muted)]">
                    Result Date
                  </label>
                  <input
                    type="date"
                    value={rcTermDate}
                    onChange={(e) => setRcTermDate(e.target.value)}
                    className="glass-input"
                  />
                </div>
              </div>

              {selectedRcStudent && rcScores.length === 0 ? (
                <div className="space-y-2 py-2 text-start">
                  <p className="text-xs text-[var(--muted)]">
                    Add subjects for {selectedRcStudent.classLevel} ({selectedRcStudent.group}) in
                    the Subjects tab first.
                  </p>
                  <button
                    type="button"
                    onClick={() => {
                      const stuSys = normalizeEducationSystem(selectedRcStudent.system);
                      setSystem(stuSys);
                      setClassLevel(selectedRcStudent.classLevel);
                      setGroup(
                        normalizeGroupForClass(
                          stuSys,
                          selectedRcStudent.classLevel,
                          selectedRcStudent.group
                        )
                      );
                      onChangeSubTab('subjects');
                    }}
                    className="pressable text-xs font-semibold text-[var(--accent)]"
                  >
                    Open Subjects Manager
                  </button>
                </div>
              ) : null}

              {rcScores.length > 0 && (
                <div className="space-y-2.5">
                  {rcScores.map((item, idx) => {
                    const passM = item.passingMarks ?? Math.round(item.maxMarks * 0.4);
                    const pctNum =
                      item.maxMarks > 0 ? (item.obtainedMarks / item.maxMarks) * 100 : 0;
                    const { grade: subGrade } = calculateGrade(pctNum);
                    return (
                      <div
                        key={item.subjectId}
                        className="flex items-center justify-between gap-2"
                      >
                        <div className="min-w-0 flex-1">
                          <label className="block truncate text-xs font-semibold text-[var(--text)]">
                            {item.subjectName}
                          </label>
                          <p className="tabular-nums text-[11px] text-[var(--muted)]">
                            Max {item.maxMarks} · Pass {passM} ·{' '}
                            <span
                              style={{
                                color:
                                  item.isAbsent || item.obtainedMarks < passM
                                    ? 'var(--bad)'
                                    : 'var(--good)',
                              }}
                            >
                              {item.isAbsent ? 'AB' : `${pctNum.toFixed(0)}% (${subGrade})`}
                            </span>
                          </p>
                        </div>

                        <button
                          type="button"
                          onClick={() => {
                            triggerHaptic('medium');
                            const key = `rc_${item.subjectId}`;
                            setLastAbsentTapKey(key);
                            window.setTimeout(
                              () => setLastAbsentTapKey((k) => (k === key ? null : k)),
                              300
                            );
                            setRcScores((prev) =>
                              prev.map((row, i) =>
                                i === idx
                                  ? {
                                      ...row,
                                      isAbsent: !row.isAbsent,
                                      obtainedMarks: !row.isAbsent ? 0 : row.obtainedMarks,
                                    }
                                  : row
                              )
                            );
                          }}
                          className={`pressable h-10 shrink-0 rounded-[10px] px-2.5 text-xs font-bold ${
                            lastAbsentTapKey === `rc_${item.subjectId}` ? 'squash-pop-active' : ''
                          }`}
                          style={
                            item.isAbsent
                              ? {
                                  backgroundColor: 'var(--bad)',
                                  color: 'var(--accent-ink)',
                                  border: '1px solid var(--bad)',
                                }
                              : {
                                  backgroundColor: 'var(--surface-subtle)',
                                  color: 'var(--muted)',
                                  border: '1px solid var(--border-subtle)',
                                }
                          }
                        >
                          AB
                        </button>

                        <input
                          type="number"
                          min="0"
                          max={item.maxMarks}
                          disabled={Boolean(item.isAbsent)}
                          aria-label={`${item.subjectName} obtained marks`}
                          value={item.isAbsent ? 0 : item.obtainedMarks}
                          onChange={(e) => {
                            const val = Math.min(
                              item.maxMarks,
                              Math.max(0, Number(e.target.value) || 0)
                            );
                            setRcScores((prev) =>
                              prev.map((row, i) =>
                                i === idx ? { ...row, obtainedMarks: val, isAbsent: false } : row
                              )
                            );
                          }}
                          className="glass-input w-20 text-right font-mono-data disabled:opacity-40"
                        />
                      </div>
                    );
                  })}

                  <div className="ems-divider" />

                  <div className="flex flex-wrap items-center justify-between gap-2 text-sm font-semibold">
                    <span className="tabular-nums text-[var(--text)]">
                      Total: {rcTotals.totalObtained} / {rcTotals.totalMax}
                    </span>
                    <span
                      className="tabular-nums"
                      style={{ color: rcTotals.anyFailed ? 'var(--warn)' : 'var(--accent)' }}
                    >
                      {rcTotals.percentage.toFixed(1)}% ({rcTotals.grade})
                    </span>
                  </div>

                  {rcError && <p className="text-xs text-[var(--bad)]">{rcError}</p>}

                  <HoldToConfirmButton
                    label="Finalize & Share Report Card PDF"
                    holdingLabel="Hold to finalize PDF…"
                    destructive={false}
                    fullWidth
                    onConfirm={finalizeReportCard}
                  />
                </div>
              )}
            </form>
          )}

          {db.reportCards.length > 0 && (
            <div className="glass-card divide-y divide-[var(--border-subtle)] rounded-[20px] px-4 py-1 text-start">
              <div className="space-y-2 py-2.5">
                <SectionHeader
                  title="Saved Results & Report Cards"
                  trailing={`${filteredSavedReports.length}`}
                />
                <div className="flex flex-wrap gap-1.5">
                  {(
                    [
                      { id: 'all', label: 'All' },
                      { id: 'report', label: 'Report Cards' },
                      { id: 'test', label: 'Test Results' },
                    ] as const
                  ).map((f) => {
                    const selected = rcHistoryFilter === f.id;
                    return (
                      <button
                        key={f.id}
                        type="button"
                        onClick={() => setRcHistoryFilter(f.id)}
                        className="pressable min-h-[32px] rounded-[10px] px-3 text-xs font-semibold"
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
                        {f.label}
                      </button>
                    );
                  })}
                </div>
              </div>

              {filteredSavedReports.length === 0 ? (
                <p className="py-4 text-xs text-[var(--muted)]">
                  No matching records in this filter.
                </p>
              ) : (
                filteredSavedReports.map((rc) => {
                  const st = db.students.find((s) => s.id === rc.studentId);
                  if (!st) return null;
                  return (
                    <div
                      key={rc.id}
                      className="flex items-center justify-between gap-2 py-2.5 text-xs"
                    >
                      <div className="min-w-0 flex-1">
                        <div className="flex items-start gap-1.5">
                          <p className="line-clamp-2 font-semibold leading-snug text-[var(--text)]">
                            {st.name} — {rc.examTitle}
                          </p>
                          <StatusLabel text={st.classLevel} tone="accent" />
                        </div>
                        <p className="tabular-nums text-[11px] text-[var(--muted)]">
                          {rc.termDate} · {rc.totalObtained}/{rc.totalMax} ({rc.percentage.toFixed(1)}%) · Grade {rc.grade}
                        </p>
                      </div>
                      <div className="flex shrink-0 items-center gap-1">
                        <button
                          type="button"
                          onClick={() => {
                            if (rcStudentId !== st.id) {
                              pendingRcLoadRef.current = rc.subjects;
                              setRcStudentId(st.id);
                            } else {
                              setRcScores(rc.subjects);
                            }
                            setRcExamTitle(rc.examTitle);
                            setRcTermDate(rc.termDate);
                            onShowMessage(`Loaded "${rc.examTitle}" for ${st.name}.`);
                          }}
                          className="pressable min-h-[36px] rounded-[10px] px-2 font-semibold text-[var(--text)] hover:bg-[var(--surface-subtle)]"
                        >
                          Edit
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            onNotifyIsland?.('Building report card PDF…', 'Report card PDF ready');
                            onPreviewPdf(
                              generateReportCardPdf({
                                branding: db.settings.branding,
                                student: st,
                                reportCard: rc,
                                attendance: db.attendance,
                              })
                            );
                          }}
                          className="pressable min-h-[36px] rounded-[10px] px-2 font-semibold text-[var(--accent)] hover:bg-[var(--surface-subtle)]"
                        >
                          PDF
                        </button>
                        <button
                          type="button"
                          onClick={() => setDeleteReportCandidate(rc)}
                          aria-label="Delete report card"
                          className="pressable grid h-[36px] w-[36px] place-items-center rounded-[10px] text-[var(--bad)] hover:bg-[var(--surface-subtle)]"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                        </button>
                      </div>
                    </div>
                  );
                })
              )}
            </div>
          )}
        </div>
      )}

      {/* ==================== 4. SUBJECTS MANAGER ==================== */}
      {activeSubTab === 'subjects' && (
        <div className="space-y-3">
          <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
            <button
              type="button"
              onClick={openAddSubject}
              className="glass-cta pressable flex min-h-[46px] items-center justify-center gap-2 rounded-[16px] px-3 text-sm font-semibold"
            >
              <Plus className="h-4 w-4 shrink-0" />
              <span>Add Subject</span>
            </button>
            <button
              type="button"
              onClick={handleLoadBoardSubjects}
              className="pressable flex min-h-[46px] items-center justify-center gap-2 rounded-[16px] border border-[var(--border)] px-3 text-xs font-semibold text-[var(--accent)] hover:bg-[var(--surface-subtle)]"
            >
              <Sparkles className="h-4 w-4 shrink-0" />
              <span>
                {isAllClasses
                  ? `Load All (${visibleSubjects.length})`
                  : `Load ${getSystemLabel(system, true)} Subjects`}
              </span>
            </button>
          </div>

          {matchingSubjects.length > 0 && (
            <ExpandingSearchHeader
              title="Curriculum Subjects"
              countLabel={`${visibleSubjects.length}`}
              query={subjSearch}
              onQueryChange={setSubjSearch}
              placeholder="Search subject, class, or stream"
            />
          )}

          {visibleSubjects.length === 0 ? (
            <EmptyState
              Icon={BookOpen}
              title={matchingSubjects.length === 0 ? 'No subjects configured' : 'No matching subjects'}
              subtitle={
                isAllClasses
                  ? 'Tap "Load All" to populate board subjects for your enrolled classes, or add subjects manually.'
                  : `Tap "Load Board Subjects" to populate standard ${getSystemLabel(system, true)} subjects for ${classLevel} (${group}), or add them manually.`
              }
              actionLabel={matchingSubjects.length === 0 ? 'Load Board Subjects' : undefined}
              onAction={matchingSubjects.length === 0 ? handleLoadBoardSubjects : undefined}
            />
          ) : (
            <div className="space-y-2.5">
              {visibleSubjects.map((sub) => {
                const subSys = normalizeEducationSystem(sub.system);
                const subGrp = normalizeGroupForClass(subSys, sub.classLevel, sub.group);
                return (
                  <div
                    key={sub.id}
                    className="glass-card flex items-center justify-between gap-3 rounded-[16px] px-4 py-3 text-start"
                  >
                    <div className="min-w-0 flex-1 space-y-0.5">
                      <div className="flex items-center gap-1.5">
                        <h3 className="truncate text-sm font-semibold text-[var(--text)]">
                          {sub.name}
                        </h3>
                        <StatusLabel text={sub.classLevel} tone="accent" />
                      </div>
                      <p className="tabular-nums truncate text-xs text-[var(--muted)]">
                        {getSystemLabel(subSys, true)} · {subGrp} · Max {sub.maxMarks} (Pass {Math.round(sub.maxMarks * 0.4)})
                      </p>
                    </div>
                    <div className="flex shrink-0 items-center gap-1">
                      <button
                        type="button"
                        onClick={() => openEditSubject(sub)}
                        className="pressable min-h-[40px] rounded-[10px] px-2.5 text-xs font-semibold text-[var(--accent)] hover:bg-[var(--surface-subtle)]"
                      >
                        Edit
                      </button>
                      <button
                        type="button"
                        onClick={() => setDeleteSubjectCandidate(sub)}
                        className="pressable min-h-[40px] rounded-[10px] px-2.5 text-xs font-semibold text-[var(--bad)] hover:bg-[var(--surface-subtle)]"
                      >
                        Delete
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      )}

      {/* SUBJECT FORM DIALOG */}
      {subjModalOpen && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4"
          role="dialog"
          aria-modal="true"
          aria-label={editingSubjId ? 'Edit Subject' : 'Add Subject'}
        >
          <form
            onSubmit={handleSaveSubject}
            noValidate
            className="glass-strong flex max-h-[90vh] w-full max-w-md flex-col overflow-hidden rounded-[20px]"
          >
            <div className="flex items-center justify-between gap-3 px-4 py-3">
              <div className="min-w-0 flex-1 text-start">
                <h3 className="truncate text-[18px] font-bold text-[var(--text)]">
                  {editingSubjId ? 'Edit Subject' : 'Add Subject'}
                </h3>
                <p className="mt-0.5 truncate text-xs text-[var(--muted)]">
                  {getSystemLabel(subjDlgSys, true)} · {subjDlgClass} ({subjDlgGroup})
                </p>
              </div>
              <button
                type="button"
                onClick={() => setSubjModalOpen(false)}
                aria-label="Close"
                className="pressable grid h-9 w-9 shrink-0 place-items-center rounded-[10px] text-[var(--muted)] hover:text-[var(--text)]"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="ems-divider" />

            <div className="space-y-3 overflow-y-auto p-4 text-start">
              {(isAllClasses || Boolean(editingSubjId)) && (
                <div className="space-y-2">
                  <SegmentedControl
                    options={BOARD_SYSTEMS.map((b) => ({ id: b.id, label: b.compactLabel }))}
                    selectedId={subjDlgSys}
                    onSelect={(id) => {
                      const nextSys = id as EducationSystem;
                      setSubjDlgSys(nextSys);
                      const valid = getClassesForSystem(nextSys);
                      const nextCls = valid.includes(subjDlgClass)
                        ? subjDlgClass
                        : valid.includes('9th')
                          ? '9th'
                          : valid[0];
                      setSubjDlgClass(nextCls);
                      setSubjDlgGroup(normalizeGroupForClass(nextSys, nextCls, subjDlgGroup));
                    }}
                  />
                  <div className="grid grid-cols-2 gap-2">
                    <div>
                      <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                        Class
                      </label>
                      <select
                        value={subjDlgClass}
                        onChange={(e) => {
                          const nextCls = e.target.value;
                          setSubjDlgClass(nextCls);
                          setSubjDlgGroup(normalizeGroupForClass(subjDlgSys, nextCls, subjDlgGroup));
                        }}
                        className="glass-input"
                      >
                        {getClassesForSystem(subjDlgSys).map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </select>
                    </div>
                    <div>
                      <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                        Stream
                      </label>
                      <select
                        value={subjDlgGroup}
                        onChange={(e) => setSubjDlgGroup(e.target.value)}
                        className="glass-input"
                      >
                        {getGroupsForClass(subjDlgSys, subjDlgClass).map((g) => (
                          <option key={g} value={g}>
                            {g}
                          </option>
                        ))}
                      </select>
                    </div>
                  </div>
                </div>
              )}

              <div>
                <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                  Subject Name *
                </label>
                <input
                  type="text"
                  value={subjName}
                  onChange={(e) => setSubjName(e.target.value)}
                  placeholder="e.g. Biology"
                  className="glass-input"
                  style={
                    attemptedSubjSubmit && !subjName.trim()
                      ? { borderColor: 'var(--bad)' }
                      : undefined
                  }
                />
                {attemptedSubjSubmit && !subjName.trim() && (
                  <p className="mt-1 text-xs text-[var(--bad)]">Enter subject name</p>
                )}
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                  Max Marks
                </label>
                <input
                  type="number"
                  min="1"
                  value={subjMaxMarks}
                  onChange={(e) => setSubjMaxMarks(e.target.value)}
                  className="glass-input"
                />
              </div>
            </div>

            <div className="ems-divider" />

            <div className="flex items-center justify-end gap-2 px-4 py-3">
              <button
                type="button"
                onClick={() => setSubjModalOpen(false)}
                className="pressable min-h-[40px] rounded-[12px] px-4 text-sm font-semibold text-[var(--accent)] hover:bg-[var(--surface-subtle)]"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="glass-cta pressable min-h-[46px] rounded-[12px] px-5 text-sm font-semibold"
              >
                Save
              </button>
            </div>
          </form>
        </div>
      )}

      {/* PAPER / SCHEDULE DIALOG */}
      {schedModalOpen && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4"
          role="dialog"
          aria-modal="true"
          aria-label={editingSchedId ? 'Edit Paper' : 'Schedule Paper'}
        >
          <form
            onSubmit={handleSaveSchedule}
            noValidate
            className="glass-strong flex max-h-[90vh] w-full max-w-lg flex-col overflow-hidden rounded-[20px]"
          >
            <div className="flex items-center justify-between gap-3 px-4 py-3">
              <div className="min-w-0 flex-1 text-start">
                <h3 className="truncate text-[18px] font-bold text-[var(--text)]">
                  {editingSchedId ? 'Edit Paper' : 'Schedule Paper'}
                </h3>
                <p className="mt-0.5 truncate text-xs text-[var(--muted)]">
                  {getSystemLabel(schedDlgSys, true)} · {schedDlgClass} ({schedDlgGroup})
                </p>
              </div>
              <button
                type="button"
                onClick={() => setSchedModalOpen(false)}
                aria-label="Close"
                className="pressable grid h-9 w-9 shrink-0 place-items-center rounded-[10px] text-[var(--muted)] hover:text-[var(--text)]"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="ems-divider" />

            <div className="flex-1 space-y-3 overflow-y-auto overscroll-contain p-4 text-start">
              {(isAllClasses || schedScope === 'all' || Boolean(editingSchedId)) && (
                <div className="space-y-2">
                  <SegmentedControl
                    options={BOARD_SYSTEMS.map((b) => ({ id: b.id, label: b.compactLabel }))}
                    selectedId={schedDlgSys}
                    onSelect={(id) => {
                      const nextSys = id as EducationSystem;
                      setSchedDlgSys(nextSys);
                      const valid = getClassesForSystem(nextSys);
                      const nextCls = valid.includes(schedDlgClass)
                        ? schedDlgClass
                        : valid.includes('9th')
                          ? '9th'
                          : valid[0];
                      const nextGrp = normalizeGroupForClass(nextSys, nextCls, schedDlgGroup);
                      setSchedDlgClass(nextCls);
                      setSchedDlgGroup(nextGrp);
                      const firstSub = db.subjects.find(
                        (s) =>
                          normalizeEducationSystem(s.system) === nextSys &&
                          s.classLevel === nextCls &&
                          normalizeGroupForClass(nextSys, nextCls, s.group) === nextGrp
                      );
                      setSchedSubjectId(firstSub?.id || '');
                    }}
                  />
                  <div className="grid grid-cols-2 gap-2">
                    <div>
                      <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                        Class
                      </label>
                      <select
                        value={schedDlgClass}
                        onChange={(e) => {
                          const nextCls = e.target.value;
                          const nextGrp = normalizeGroupForClass(schedDlgSys, nextCls, schedDlgGroup);
                          setSchedDlgClass(nextCls);
                          setSchedDlgGroup(nextGrp);
                          const firstSub = db.subjects.find(
                            (s) =>
                              normalizeEducationSystem(s.system) === schedDlgSys &&
                              s.classLevel === nextCls &&
                              normalizeGroupForClass(schedDlgSys, nextCls, s.group) === nextGrp
                          );
                          setSchedSubjectId(firstSub?.id || '');
                        }}
                        className="glass-input"
                      >
                        {getClassesForSystem(schedDlgSys).map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </select>
                    </div>
                    <div>
                      <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                        Stream
                      </label>
                      <select
                        value={schedDlgGroup}
                        onChange={(e) => {
                          const nextGrp = e.target.value;
                          setSchedDlgGroup(nextGrp);
                          const firstSub = db.subjects.find(
                            (s) =>
                              normalizeEducationSystem(s.system) === schedDlgSys &&
                              s.classLevel === schedDlgClass &&
                              normalizeGroupForClass(schedDlgSys, schedDlgClass, s.group) === nextGrp
                          );
                          setSchedSubjectId(firstSub?.id || '');
                        }}
                        className="glass-input"
                      >
                        {getGroupsForClass(schedDlgSys, schedDlgClass).map((g) => (
                          <option key={g} value={g}>
                            {g}
                          </option>
                        ))}
                      </select>
                    </div>
                  </div>
                </div>
              )}

              <div>
                <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                  Exam Type
                </label>
                <div className="flex flex-wrap gap-1.5">
                  {EXAM_TYPES.map((type) => {
                    const selected = schedExamType === type;
                    return (
                      <button
                        key={type}
                        type="button"
                        onClick={() => {
                          setSchedExamType(type);
                          if (!editingSchedId) setSchedTitle(type);
                        }}
                        className="pressable min-h-[34px] rounded-[10px] px-3 text-xs font-semibold whitespace-nowrap"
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
                        {type}
                      </button>
                    );
                  })}
                </div>
              </div>

              <div>
                <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                  Paper / Test Title
                </label>
                <input
                  type="text"
                  value={schedTitle}
                  onChange={(e) => setSchedTitle(e.target.value)}
                  placeholder="e.g. Chapter 1–4 Test"
                  className="glass-input"
                />
              </div>

              {schedDlgSubjects.length > 0 && (
                <div>
                  <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                    Subject
                  </label>
                  <select
                    value={schedSubjectId}
                    onChange={(e) => {
                      const nextId = e.target.value;
                      setSchedSubjectId(nextId);
                      const sub = schedDlgSubjects.find((x) => x.id === nextId);
                      if (sub) {
                        setSchedTotalMarks(String(sub.maxMarks));
                        setSchedPassingMarks(String(Math.round(sub.maxMarks * 0.4)));
                      }
                    }}
                    className="glass-input"
                  >
                    {schedDlgSubjects.map((s) => (
                      <option key={s.id} value={s.id}>
                        {s.name} (Max {s.maxMarks})
                      </option>
                    ))}
                    <option value="">Other (Custom Subject)</option>
                  </select>
                </div>
              )}

              {(!schedSubjectId || schedDlgSubjects.length === 0) && (
                <div>
                  <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                    Subject Name *
                  </label>
                  <input
                    type="text"
                    value={schedCustomSubject}
                    onChange={(e) => setSchedCustomSubject(e.target.value)}
                    placeholder="e.g. Biology"
                    className="glass-input"
                    style={
                      attemptedPaperSubmit && !schedCustomSubject.trim()
                        ? { borderColor: 'var(--bad)' }
                        : undefined
                    }
                  />
                  {attemptedPaperSubmit && !schedCustomSubject.trim() && (
                    <p className="mt-1 text-xs text-[var(--bad)]">Enter subject name</p>
                  )}
                </div>
              )}

              <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                <div>
                  <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                    Exam Date
                  </label>
                  <input
                    type="date"
                    value={schedDate}
                    onChange={(e) => setSchedDate(e.target.value)}
                    className="glass-input"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                    Time
                  </label>
                  <input
                    type="text"
                    value={schedTime}
                    onChange={(e) => setSchedTime(e.target.value)}
                    placeholder="09:00 AM"
                    className="glass-input"
                  />
                </div>
              </div>

              <div className="grid grid-cols-2 gap-2">
                <div>
                  <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                    Duration
                  </label>
                  <input
                    type="text"
                    value={schedDuration}
                    onChange={(e) => setSchedDuration(e.target.value)}
                    placeholder="e.g. 2 Hours"
                    className="glass-input"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                    Room / Hall
                  </label>
                  <input
                    type="text"
                    value={schedRoom}
                    onChange={(e) => setSchedRoom(e.target.value)}
                    placeholder="e.g. Hall A"
                    className="glass-input"
                  />
                </div>
              </div>

              <div className="grid grid-cols-2 gap-2">
                <div>
                  <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                    Total Marks
                  </label>
                  <input
                    type="number"
                    min="1"
                    value={schedTotalMarks}
                    onChange={(e) => {
                      const val = e.target.value;
                      setSchedTotalMarks(val);
                      const num = Number(val);
                      if (num > 0) setSchedPassingMarks(String(Math.round(num * 0.4)));
                    }}
                    className="glass-input"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                    Passing Marks
                  </label>
                  <input
                    type="number"
                    min="0"
                    value={schedPassingMarks}
                    onChange={(e) => setSchedPassingMarks(e.target.value)}
                    className="glass-input"
                  />
                </div>
              </div>

              <div>
                <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                  Syllabus / Chapters (Optional)
                </label>
                <input
                  type="text"
                  value={schedSyllabus}
                  onChange={(e) => setSchedSyllabus(e.target.value)}
                  placeholder="e.g. Chapters 1–4"
                  className="glass-input"
                />
              </div>

              <div>
                <label className="mb-1 block text-xs font-medium text-[var(--muted)]">
                  Status
                </label>
                <SegmentedControl
                  options={[
                    { id: 'Scheduled', label: 'Scheduled' },
                    { id: 'Completed', label: 'Completed' },
                    { id: 'Postponed', label: 'Postponed' },
                  ]}
                  selectedId={schedStatus}
                  onSelect={(s) => setSchedStatus(s as PaperStatus)}
                />
              </div>
            </div>

            <div className="ems-divider" />

            <div className="flex items-center justify-end gap-2 px-4 py-3">
              <button
                type="button"
                onClick={() => setSchedModalOpen(false)}
                className="pressable min-h-[40px] rounded-[12px] px-4 text-sm font-semibold text-[var(--accent)] hover:bg-[var(--surface-subtle)]"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="glass-cta pressable min-h-[46px] rounded-[12px] px-5 text-sm font-semibold"
              >
                Save Paper
              </button>
            </div>
          </form>
        </div>
      )}

      {/* MARKS ENTRY & RESULT SHEET DIALOG */}
      {marksPaper && (() => {
        const enrolled = getEnrolledForPaper(marksPaper);
        const maxM = marksPaper.totalMarks ?? 100;
        const passM = marksPaper.passingMarks ?? Math.round(maxM * 0.4);
        const appeared = enrolled.filter((s) => !absentDraft[s.id]);
        const absentCount = enrolled.length - appeared.length;
        const passedCount = appeared.filter((s) => (marksDraft[s.id] ?? 0) >= passM).length;
        const highest = appeared.reduce((m, s) => Math.max(m, marksDraft[s.id] ?? 0), 0);
        const avgPct =
          appeared.length > 0 && maxM > 0
            ? (appeared.reduce((sum, s) => sum + (marksDraft[s.id] ?? 0), 0) /
                (appeared.length * maxM)) *
              100
            : 0;

        return (
          <div
            className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4"
            role="dialog"
            aria-modal="true"
            aria-label="Enter Marks"
          >
            <form
              onSubmit={handleSaveMarksSheet}
              className="glass-strong flex max-h-[90vh] w-full max-w-lg flex-col overflow-hidden rounded-[20px]"
            >
              <div className="flex items-center justify-between gap-3 px-4 py-3">
                <div className="min-w-0 flex-1 text-start">
                  <h3 className="truncate text-[18px] font-bold text-[var(--text)]">
                    Marks: {marksPaper.subjectName}
                  </h3>
                  <p className="mt-0.5 truncate text-xs text-[var(--muted)]">
                    {marksPaper.classLevel} ({marksPaper.group}) · Max {maxM} (Pass {passM})
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => setMarksPaper(null)}
                  aria-label="Close"
                  className="pressable grid h-9 w-9 shrink-0 place-items-center rounded-[10px] text-[var(--muted)] hover:text-[var(--text)]"
                >
                  <X className="h-5 w-5" />
                </button>
              </div>

              {enrolled.length > 0 && (
                <div className="grid grid-cols-4 divide-x divide-[var(--border-subtle)] border-y border-[var(--border-subtle)] bg-[var(--surface-subtle)] py-2 text-center">
                  <div>
                    <div className="text-[10px] text-[var(--muted)]">Appeared</div>
                    <div className="tabular-nums text-xs font-bold text-[var(--text)]">
                      {appeared.length}/{enrolled.length}
                    </div>
                  </div>
                  <div>
                    <div className="text-[10px] text-[var(--muted)]">Passed</div>
                    <div className="tabular-nums text-xs font-bold text-[var(--good)]">
                      {passedCount}
                    </div>
                  </div>
                  <div>
                    <div className="text-[10px] text-[var(--muted)]">Absent</div>
                    <div className="tabular-nums text-xs font-bold text-[var(--bad)]">
                      {absentCount}
                    </div>
                  </div>
                  <div>
                    <div className="text-[10px] text-[var(--muted)]">Avg / High</div>
                    <div className="tabular-nums text-xs font-bold text-[var(--accent)]">
                      {avgPct.toFixed(0)}% / {highest}
                    </div>
                  </div>
                </div>
              )}

              <div className="flex-1 space-y-2.5 overflow-y-auto overscroll-contain p-4 text-start">
                {enrolled.length === 0 ? (
                  <p className="text-sm text-[var(--muted)]">
                    No students enrolled in {marksPaper.classLevel} ({marksPaper.group}).
                  </p>
                ) : (
                  enrolled.map((stu) => {
                    const isAbs = Boolean(absentDraft[stu.id]);
                    const obt = marksDraft[stu.id] ?? 0;
                    const passed = !isAbs && obt >= passM;
                    return (
                      <div key={stu.id} className="flex items-center justify-between gap-2">
                        <div className="min-w-0 flex-1">
                          <div className="truncate text-sm font-semibold text-[var(--text)]">
                            {stu.name}
                          </div>
                          <div className="text-xs text-[var(--muted)]">
                            Roll #{stu.rollNo || '—'} ·{' '}
                            <span
                              style={{
                                color: isAbs
                                  ? 'var(--warn)'
                                  : passed
                                    ? 'var(--good)'
                                    : 'var(--bad)',
                              }}
                            >
                              {isAbs ? 'Absent' : passed ? 'Pass' : 'Fail'}
                            </span>
                          </div>
                        </div>

                        <button
                          type="button"
                          onClick={() => {
                            triggerHaptic('medium');
                            const key = `mp_${stu.id}`;
                            setLastAbsentTapKey(key);
                            window.setTimeout(
                              () => setLastAbsentTapKey((k) => (k === key ? null : k)),
                              300
                            );
                            setAbsentDraft((prev) => ({
                              ...prev,
                              [stu.id]: !prev[stu.id],
                            }));
                          }}
                          className={`pressable h-10 shrink-0 rounded-[10px] px-2.5 text-xs font-bold ${
                            lastAbsentTapKey === `mp_${stu.id}` ? 'squash-pop-active' : ''
                          }`}
                          style={
                            isAbs
                              ? {
                                  backgroundColor: 'var(--warn)',
                                  color: 'var(--accent-ink)',
                                  border: '1px solid var(--warn)',
                                }
                              : {
                                  backgroundColor: 'var(--surface-subtle)',
                                  color: 'var(--muted)',
                                  border: '1px solid var(--border-subtle)',
                                }
                          }
                        >
                          AB
                        </button>

                        <input
                          type="number"
                          min="0"
                          max={maxM}
                          disabled={isAbs}
                          aria-label={`${stu.name} marks`}
                          value={isAbs ? 0 : obt}
                          onChange={(e) => {
                            const val = Math.min(maxM, Math.max(0, Number(e.target.value) || 0));
                            setMarksDraft((prev) => ({ ...prev, [stu.id]: val }));
                          }}
                          className="glass-input w-20 text-right font-mono-data disabled:opacity-40"
                        />
                      </div>
                    );
                  })
                )}
              </div>

              <div className="ems-divider" />

              <div className="flex items-center justify-end gap-2 px-4 py-3">
                <button
                  type="button"
                  onClick={() => setMarksPaper(null)}
                  className="pressable min-h-[40px] rounded-[12px] px-4 text-sm font-semibold text-[var(--accent)] hover:bg-[var(--surface-subtle)]"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={enrolled.length === 0}
                  className="glass-cta pressable min-h-[46px] rounded-[12px] px-4 text-sm font-semibold disabled:opacity-40"
                >
                  Save &amp; Result PDF
                </button>
              </div>
            </form>
          </div>
        );
      })()}

      <ConfirmDialog
        open={confirmClearAttOpen}
        title="Clear Day Attendance?"
        message={`Remove marked attendance on ${attDate} for ${isAllClasses ? 'All Classes' : `${classLevel} (${group})`}?`}
        confirmLabel="Clear Day"
        requireHold
        onDismiss={() => setConfirmClearAttOpen(false)}
        onConfirm={() => {
          onClearAttendanceForDate(
            attDate,
            matchingStudents.map((s) => s.id)
          );
          onShowMessage(`Cleared attendance on ${attDate}.`);
          setConfirmClearAttOpen(false);
        }}
      />

      <ConfirmDialog
        open={Boolean(deletePaperCandidate)}
        title="Delete Paper?"
        message={
          deletePaperCandidate
            ? `Remove ${deletePaperCandidate.subjectName} (${deletePaperCandidate.title}) from the schedule?`
            : ''
        }
        confirmLabel="Delete"
        requireHold
        onDismiss={() => setDeletePaperCandidate(null)}
        onConfirm={() => {
          if (deletePaperCandidate) {
            onDeleteSchedule(deletePaperCandidate.id);
            onShowMessage('Paper deleted.');
          }
          setDeletePaperCandidate(null);
        }}
      />

      <ConfirmDialog
        open={Boolean(deleteSubjectCandidate)}
        title="Delete Subject?"
        message={
          deleteSubjectCandidate
            ? `Remove ${deleteSubjectCandidate.name} from ${deleteSubjectCandidate.classLevel}?`
            : ''
        }
        confirmLabel="Delete"
        requireHold
        onDismiss={() => setDeleteSubjectCandidate(null)}
        onConfirm={() => {
          if (deleteSubjectCandidate) {
            onDeleteSubject(deleteSubjectCandidate.id);
            onShowMessage('Subject deleted.');
          }
          setDeleteSubjectCandidate(null);
        }}
      />

      <ConfirmDialog
        open={Boolean(deleteReportCandidate)}
        title="Delete Report Card?"
        message={
          deleteReportCandidate
            ? `Delete report card "${deleteReportCandidate.examTitle}"?`
            : ''
        }
        confirmLabel="Delete"
        requireHold
        onDismiss={() => setDeleteReportCandidate(null)}
        onConfirm={() => {
          if (deleteReportCandidate) {
            onDeleteReportCard(deleteReportCandidate.id);
            onShowMessage('Report card deleted.');
          }
          setDeleteReportCandidate(null);
        }}
      />
    </div>
  );
};
