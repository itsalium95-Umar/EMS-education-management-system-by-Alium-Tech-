import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowLeft,
  ChevronDown,
  FileSpreadsheet,
  FileText,
  Printer,
  Search,
  X,
} from 'lucide-react';
import {
  CAMBRIDGE_CLASSES,
  EMSDatabase,
  PAKISTAN_CLASSES,
  formatMonthLabel,
  getCurrentMonthISO,
  getSystemLabel,
} from '../types';
import {
  GeneratedPdf,
  PdfTableColumn,
  PdfTableSection,
  generateLandscapeMasterReportPdf,
} from '../utils/pdfGenerator';

type SheetTab = 'overview' | 'students' | 'attendance' | 'fees' | 'results' | 'staff';

const SHEET_TABS: Array<{ id: SheetTab; label: string }> = [
  { id: 'overview', label: 'Overview' },
  { id: 'students', label: 'Students' },
  { id: 'attendance', label: 'Attendance' },
  { id: 'fees', label: 'Fees & Accounts' },
  { id: 'results', label: 'Results / Reports' },
  { id: 'staff', label: 'Staff & Payroll' },
];

interface MasterSheetViewProps {
  db: EMSDatabase;
  onClose: () => void;
  onPreviewPdf: (pdf: GeneratedPdf) => void;
  onNotifyIsland?: (runningLabel: string, completedLabel: string) => void;
}

interface GridColumn {
  key: string;
  label: string;
  widthPx: number;
  align?: 'left' | 'right' | 'center';
}

interface GridRow {
  id: string;
  isTotal?: boolean;
  cells: string[];
}

function getStatusBadgeClass(raw: string, isTotal?: boolean): string {
  if (isTotal) return 'font-bold text-[var(--text)]';
  const v = raw.trim().toUpperCase();
  if (v === 'P' || v === 'PAID' || v === 'PASS' || v === 'A+' || v === 'A') {
    return 'font-bold text-[var(--good)]';
  }
  if (v === 'A' || v === 'UNPAID' || v === 'FAIL' || v === 'F') {
    return 'font-bold text-[var(--bad)]';
  }
  if (v === 'L' || v === 'PARTIAL' || v === 'PENDING') {
    return 'font-bold text-[var(--warn)]';
  }
  return 'text-[var(--text)]';
}

function formatRs(amount: number): string {
  return `Rs ${Math.round(amount).toLocaleString()}`;
}

export const MasterSheetView: React.FC<MasterSheetViewProps> = ({
  db,
  onClose,
  onPreviewPdf,
  onNotifyIsland,
}) => {
  const [activeTab, setActiveTab] = useState<SheetTab>('overview');
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedClass, setSelectedClass] = useState<string>('ALL');
  const [selectedMonth, setSelectedMonth] = useState<string>(() => getCurrentMonthISO());
  const [exportMenuOpen, setExportMenuOpen] = useState(false);

  const exportMenuRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        if (exportMenuOpen) setExportMenuOpen(false);
        else onClose();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [exportMenuOpen, onClose]);

  useEffect(() => {
    if (!exportMenuOpen) return;
    const handleClickOutside = (e: MouseEvent) => {
      if (exportMenuRef.current && !exportMenuRef.current.contains(e.target as Node)) {
        setExportMenuOpen(false);
      }
    };
    document.addEventListener('mousedown', handleClickOutside);
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, [exportMenuOpen]);

  // Available classes preserving standard Pakistan & Cambridge order + custom classes
  const classOptions = useMemo(() => {
    const ordered = [...PAKISTAN_CLASSES, ...CAMBRIDGE_CLASSES];
    const used = new Set<string>([
      ...db.students.map((s) => s.classLevel),
      ...db.schedule.map((s) => s.classLevel),
      ...db.subjects.map((s) => s.classLevel),
    ]);
    const known = ordered.filter((c) => used.has(c) || PAKISTAN_CLASSES.includes(c));
    const extras = Array.from(used).filter((c) => c && !ordered.includes(c)).sort();
    return ['ALL', ...Array.from(new Set([...known, ...extras]))];
  }, [db.students, db.schedule, db.subjects]);

  // Available months (current + recent 11 + any recorded months)
  const monthOptions = useMemo(() => {
    const set = new Set<string>([getCurrentMonthISO()]);
    const now = new Date();
    for (let i = 0; i < 12; i++) {
      const d = new Date(now.getFullYear(), now.getMonth() - i, 1);
      set.add(`${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`);
    }
    for (const f of db.fees) if (f.month) set.add(f.month);
    for (const p of db.payroll) if (p.month) set.add(p.month);
    for (const a of db.attendance) if (a.date && a.date.length >= 7) set.add(a.date.slice(0, 7));
    return Array.from(set).sort((a, b) => b.localeCompare(a));
  }, [db.fees, db.payroll, db.attendance]);

  const query = searchQuery.trim().toLowerCase();

  // Filtered students (shared across Overview class breakdown, Students, Attendance, Fees, Results)
  const filteredStudents = useMemo(() => {
    return [...db.students]
      .filter((s) => selectedClass === 'ALL' || s.classLevel === selectedClass)
      .filter((s) => {
        if (!query) return true;
        return (
          s.name.toLowerCase().includes(query) ||
          s.rollNo.toLowerCase().includes(query) ||
          s.guardianName.toLowerCase().includes(query) ||
          s.guardianPhone.toLowerCase().includes(query) ||
          s.classLevel.toLowerCase().includes(query) ||
          s.group.toLowerCase().includes(query)
        );
      })
      .sort((a, b) => {
        const clsCmp = a.classLevel.localeCompare(b.classLevel);
        if (clsCmp !== 0) return clsCmp;
        return (a.rollNo || '').localeCompare(b.rollNo || '', undefined, { numeric: true }) ||
          a.name.localeCompare(b.name);
      });
  }, [db.students, selectedClass, query]);

  const studentById = useMemo(
    () => new Map(db.students.map((s) => [s.id, s])),
    [db.students]
  );

  // Attendance dates & lookup
  const attendanceDates = useMemo(() => {
    const monthDates = Array.from(
      new Set(db.attendance.filter((a) => a.date.startsWith(selectedMonth)).map((a) => a.date))
    ).sort();
    if (monthDates.length > 0) return monthDates;
    // Fallback to all recorded dates if selected month has none, so user sees existing logs cleanly
    return Array.from(new Set(db.attendance.map((a) => a.date))).sort();
  }, [db.attendance, selectedMonth]);

  const attendanceLookup = useMemo(() => {
    const map = new Map<string, 'P' | 'A' | 'L'>();
    for (const rec of db.attendance) {
      map.set(`${rec.studentId}__${rec.date}`, rec.status);
    }
    return map;
  }, [db.attendance]);

  // Overview KPI summary
  const overviewStats = useMemo(() => {
    const studentIds = new Set(filteredStudents.map((s) => s.id));
    const expectedFee = filteredStudents.reduce((sum, s) => sum + (s.monthlyFee || 0), 0);
    const monthFees = db.fees.filter(
      (f) => f.month === selectedMonth && studentIds.has(f.studentId)
    );
    const collectedFee = monthFees.reduce((sum, f) => sum + (f.amount || 0), 0);
    const pendingFee = Math.max(0, expectedFee - collectedFee);
    const classCount = new Set(filteredStudents.map((s) => s.classLevel)).size;

    const totalPayroll = db.staff.reduce((sum, st) => sum + (st.monthlySalary || 0), 0);
    const paidStaffIds = new Set(
      db.payroll
        .filter((p) => p.month === selectedMonth && p.status === 'Paid')
        .map((p) => p.staffId)
    );
    const payrollPaid = db.payroll
      .filter((p) => p.month === selectedMonth && p.status === 'Paid')
      .reduce((sum, p) => sum + (p.amount || 0), 0);
    const payrollPending = Math.max(0, totalPayroll - payrollPaid);

    return {
      totalStudents: filteredStudents.length,
      classCount,
      expectedFee,
      collectedFee,
      pendingFee,
      staffCount: db.staff.length,
      paidStaffCount: paidStaffIds.size,
      totalPayroll,
      payrollPaid,
      payrollPending,
    };
  }, [filteredStudents, db.fees, db.staff, db.payroll, selectedMonth]);

  // Build Sheet Sections (reused for BOTH Excel Grid UI AND Landscape PDF Export)
  const buildOverviewData = useMemo(() => {
    const columns: GridColumn[] = [
      { key: 'metric', label: 'Class / Category', widthPx: 185, align: 'left' },
      { key: 'system', label: 'Board / Scope', widthPx: 130, align: 'left' },
      { key: 'students', label: 'Students', widthPx: 90, align: 'right' },
      { key: 'expected', label: 'Monthly Fee', widthPx: 120, align: 'right' },
      { key: 'collected', label: 'Collected', widthPx: 120, align: 'right' },
      { key: 'pending', label: 'Pending', widthPx: 120, align: 'right' },
      { key: 'attRate', label: 'Att. Rate', widthPx: 95, align: 'right' },
      { key: 'reports', label: 'Reports', widthPx: 90, align: 'right' },
    ];

    const classesInScope = Array.from(new Set(filteredStudents.map((s) => s.classLevel))).sort();
    const rows: GridRow[] = classesInScope.map((cls) => {
      const clsStudents = filteredStudents.filter((s) => s.classLevel === cls);
      const clsIds = new Set(clsStudents.map((s) => s.id));
      const expected = clsStudents.reduce((sum, s) => sum + (s.monthlyFee || 0), 0);
      const collected = db.fees
        .filter((f) => f.month === selectedMonth && clsIds.has(f.studentId))
        .reduce((sum, f) => sum + (f.amount || 0), 0);
      const pending = Math.max(0, expected - collected);

      const attLogs = db.attendance.filter(
        (a) => clsIds.has(a.studentId) && a.date.startsWith(selectedMonth)
      );
      const presentWeighted = attLogs.reduce(
        (sum, a) => sum + (a.status === 'P' ? 1 : a.status === 'L' ? 0.5 : 0),
        0
      );
      const attRate =
        attLogs.length > 0 ? `${Math.round((presentWeighted / attLogs.length) * 100)}%` : '—';
      const reportsCount = db.reportCards.filter((r) => clsIds.has(r.studentId)).length;
      const boards = Array.from(new Set(clsStudents.map((s) => getSystemLabel(s.system, true)))).join(', ');

      return {
        id: `cls_${cls}`,
        cells: [
          cls,
          boards || '—',
          String(clsStudents.length),
          formatRs(expected),
          formatRs(collected),
          formatRs(pending),
          attRate,
          String(reportsCount),
        ],
      };
    });

    rows.push({
      id: 'overview_students_total',
      isTotal: true,
      cells: [
        'TOTAL',
        `${overviewStats.classCount} Classes (${formatMonthLabel(selectedMonth)})`,
        String(overviewStats.totalStudents),
        formatRs(overviewStats.expectedFee),
        formatRs(overviewStats.collectedFee),
        formatRs(overviewStats.pendingFee),
        '—',
        String(db.reportCards.filter((r) => filteredStudents.some((s) => s.id === r.studentId)).length),
      ],
    });

    rows.push({
      id: 'overview_staff_summary',
      isTotal: true,
      cells: [
        'Staff & Payroll',
        `${overviewStats.paidStaffCount}/${overviewStats.staffCount} Paid`,
        `${overviewStats.staffCount} Staff`,
        formatRs(overviewStats.totalPayroll),
        formatRs(overviewStats.payrollPaid),
        formatRs(overviewStats.payrollPending),
        '—',
        '—',
      ],
    });

    return { columns, rows };
  }, [filteredStudents, db.fees, db.attendance, db.reportCards, selectedMonth, overviewStats]);

  const buildStudentsData = useMemo(() => {
    const columns: GridColumn[] = [
      { key: 'name', label: 'Roll # · Student Name', widthPx: 195, align: 'left' },
      { key: 'father', label: 'Father / Guardian', widthPx: 155, align: 'left' },
      { key: 'class', label: 'Class', widthPx: 115, align: 'left' },
      { key: 'group', label: 'Stream / Group', widthPx: 165, align: 'left' },
      { key: 'board', label: 'Board', widthPx: 115, align: 'left' },
      { key: 'phone', label: 'Phone', widthPx: 125, align: 'left' },
      { key: 'address', label: 'Address', widthPx: 210, align: 'left' },
      { key: 'fee', label: 'Monthly Fee', widthPx: 110, align: 'right' },
      { key: 'admission', label: 'Admission Date', widthPx: 115, align: 'center' },
    ];

    const rows: GridRow[] = filteredStudents.map((s) => ({
      id: s.id,
      cells: [
        `${s.rollNo || '—'} · ${s.name}`,
        s.guardianName || '—',
        s.classLevel,
        s.group || 'General',
        getSystemLabel(s.system, true),
        s.guardianPhone || '—',
        s.address || '—',
        formatRs(s.monthlyFee || 0),
        s.admissionDate || '—',
      ],
    }));

    return { columns, rows };
  }, [filteredStudents]);

  const buildAttendanceData = useMemo(() => {
    const dateCols: GridColumn[] = attendanceDates.map((d) => ({
      key: `date_${d}`,
      label: d.slice(5), // MM-DD
      widthPx: 62,
      align: 'center',
    }));

    const columns: GridColumn[] = [
      { key: 'name', label: 'Roll # · Student Name', widthPx: 195, align: 'left' },
      { key: 'class', label: 'Class', widthPx: 105, align: 'left' },
      { key: 'present', label: 'P', widthPx: 54, align: 'right' },
      { key: 'absent', label: 'A', widthPx: 54, align: 'right' },
      { key: 'late', label: 'L', widthPx: 54, align: 'right' },
      { key: 'rate', label: 'Rate %', widthPx: 74, align: 'right' },
      ...dateCols,
    ];

    const rows: GridRow[] = filteredStudents.map((s) => {
      let p = 0;
      let a = 0;
      let l = 0;
      const dateStatuses = attendanceDates.map((d) => {
        const st = attendanceLookup.get(`${s.id}__${d}`);
        if (st === 'P') p += 1;
        else if (st === 'A') a += 1;
        else if (st === 'L') l += 1;
        return st || '—';
      });
      const marked = p + a + l;
      const rate = marked > 0 ? `${Math.round(((p + l * 0.5) / marked) * 100)}%` : '—';

      return {
        id: s.id,
        cells: [
          `${s.rollNo || '—'} · ${s.name}`,
          s.classLevel,
          String(p),
          String(a),
          String(l),
          rate,
          ...dateStatuses,
        ],
      };
    });

    return { columns, rows };
  }, [filteredStudents, attendanceDates, attendanceLookup]);

  const buildFeesData = useMemo(() => {
    const columns: GridColumn[] = [
      { key: 'name', label: 'Roll # · Student Name', widthPx: 195, align: 'left' },
      { key: 'class', label: 'Class', widthPx: 110, align: 'left' },
      { key: 'month', label: 'Month', widthPx: 105, align: 'center' },
      { key: 'totalFee', label: 'Total Fee', widthPx: 115, align: 'right' },
      { key: 'paid', label: 'Paid', widthPx: 115, align: 'right' },
      { key: 'pending', label: 'Pending', widthPx: 115, align: 'right' },
      { key: 'status', label: 'Status', widthPx: 95, align: 'center' },
      { key: 'paidDate', label: 'Paid Date', widthPx: 110, align: 'center' },
      { key: 'method', label: 'Method', widthPx: 105, align: 'center' },
    ];

    let totalFeeSum = 0;
    let totalPaidSum = 0;
    let totalPendingSum = 0;

    const rows: GridRow[] = filteredStudents.map((s) => {
      const payments = db.fees
        .filter((f) => f.studentId === s.id && f.month === selectedMonth)
        .sort((a, b) => b.createdAt - a.createdAt);
      const totalFee = s.monthlyFee || 0;
      const paid = payments.reduce((sum, p) => sum + (p.amount || 0), 0);
      const pending = Math.max(0, totalFee - paid);
      const status =
        totalFee <= 0 && paid <= 0
          ? 'N/A'
          : pending === 0
            ? 'PAID'
            : paid > 0
              ? 'PARTIAL'
              : 'UNPAID';

      totalFeeSum += totalFee;
      totalPaidSum += paid;
      totalPendingSum += pending;

      return {
        id: s.id,
        cells: [
          `${s.rollNo || '—'} · ${s.name}`,
          s.classLevel,
          formatMonthLabel(selectedMonth),
          formatRs(totalFee),
          formatRs(paid),
          formatRs(pending),
          status,
          payments[0]?.paidDate || '—',
          payments[0]?.method || '—',
        ],
      };
    });

    if (rows.length > 0) {
      rows.push({
        id: 'fees_total',
        isTotal: true,
        cells: [
          'TOTAL',
          `${filteredStudents.length} Students`,
          formatMonthLabel(selectedMonth),
          formatRs(totalFeeSum),
          formatRs(totalPaidSum),
          formatRs(totalPendingSum),
          totalPendingSum === 0 ? 'PAID' : 'Pending',
          '—',
          '—',
        ],
      });
    }

    return { columns, rows };
  }, [filteredStudents, db.fees, selectedMonth]);

  const buildResultsData = useMemo(() => {
    const columns: GridColumn[] = [
      { key: 'name', label: 'Roll # · Student Name', widthPx: 195, align: 'left' },
      { key: 'class', label: 'Class', widthPx: 110, align: 'left' },
      { key: 'exam', label: 'Exam Title', widthPx: 150, align: 'left' },
      { key: 'date', label: 'Term Date', widthPx: 105, align: 'center' },
      { key: 'subjects', label: 'Subject Marks', widthPx: 300, align: 'left' },
      { key: 'score', label: 'Obtained / Max', widthPx: 115, align: 'right' },
      { key: 'pct', label: 'Percentage', widthPx: 95, align: 'right' },
      { key: 'grade', label: 'Grade', widthPx: 75, align: 'center' },
      { key: 'remarks', label: 'Remarks', widthPx: 170, align: 'left' },
    ];

    const filteredCards = [...db.reportCards]
      .filter((rc) => {
        const stu = studentById.get(rc.studentId);
        if (!stu) return false;
        if (selectedClass !== 'ALL' && stu.classLevel !== selectedClass) return false;
        if (!query) return true;
        return (
          stu.name.toLowerCase().includes(query) ||
          stu.rollNo.toLowerCase().includes(query) ||
          stu.classLevel.toLowerCase().includes(query) ||
          rc.examTitle.toLowerCase().includes(query) ||
          rc.grade.toLowerCase().includes(query)
        );
      })
      .sort((a, b) => b.termDate.localeCompare(a.termDate) || b.percentage - a.percentage);

    const rows: GridRow[] = filteredCards.map((rc) => {
      const stu = studentById.get(rc.studentId)!;
      const subjSummary = rc.subjects
        .map((sub) =>
          sub.isAbsent
            ? `${sub.subjectName}: AB/${sub.maxMarks}`
            : `${sub.subjectName}: ${sub.obtainedMarks}/${sub.maxMarks}`
        )
        .join(' · ');

      return {
        id: rc.id,
        cells: [
          `${stu.rollNo || '—'} · ${stu.name}`,
          stu.classLevel,
          rc.examTitle,
          rc.termDate || '—',
          subjSummary || '—',
          `${rc.totalObtained} / ${rc.totalMax}`,
          `${rc.percentage.toFixed(1)}%`,
          rc.grade || '—',
          rc.remarks || '—',
        ],
      };
    });

    return { columns, rows };
  }, [db.reportCards, studentById, selectedClass, query]);

  const buildStaffData = useMemo(() => {
    const columns: GridColumn[] = [
      { key: 'name', label: 'Staff Name', widthPx: 185, align: 'left' },
      { key: 'designation', label: 'Designation', widthPx: 135, align: 'left' },
      { key: 'subject', label: 'Subject / Dept', widthPx: 150, align: 'left' },
      { key: 'phone', label: 'Phone', widthPx: 125, align: 'left' },
      { key: 'salary', label: 'Monthly Salary', widthPx: 120, align: 'right' },
      { key: 'month', label: 'Month', widthPx: 105, align: 'center' },
      { key: 'paid', label: 'Paid Amount', widthPx: 115, align: 'right' },
      { key: 'status', label: 'Payment Status', widthPx: 110, align: 'center' },
      { key: 'paidDate', label: 'Paid Date', widthPx: 110, align: 'center' },
    ];

    const filteredStaff = [...db.staff]
      .filter((st) => {
        if (!query) return true;
        return (
          st.name.toLowerCase().includes(query) ||
          st.designation.toLowerCase().includes(query) ||
          st.subject.toLowerCase().includes(query) ||
          st.phone.toLowerCase().includes(query)
        );
      })
      .sort((a, b) => a.name.localeCompare(b.name));

    let totalSalarySum = 0;
    let totalPaidSum = 0;

    const rows: GridRow[] = filteredStaff.map((st) => {
      const rec = db.payroll.find((p) => p.staffId === st.id && p.month === selectedMonth);
      const isPaid = rec?.status === 'Paid';
      const paidAmt = isPaid ? rec.amount || st.monthlySalary : 0;
      totalSalarySum += st.monthlySalary || 0;
      totalPaidSum += paidAmt;

      return {
        id: st.id,
        cells: [
          st.name,
          st.designation || 'Teacher',
          st.subject || '—',
          st.phone || '—',
          formatRs(st.monthlySalary || 0),
          formatMonthLabel(selectedMonth),
          formatRs(paidAmt),
          isPaid ? 'Paid' : 'Pending',
          isPaid && rec?.paidDate ? rec.paidDate : '—',
        ],
      };
    });

    if (rows.length > 0) {
      rows.push({
        id: 'staff_total',
        isTotal: true,
        cells: [
          'TOTAL',
          `${filteredStaff.length} Staff`,
          '—',
          '—',
          formatRs(totalSalarySum),
          formatMonthLabel(selectedMonth),
          formatRs(totalPaidSum),
          totalPaidSum >= totalSalarySum ? 'Paid' : 'Pending',
          '—',
        ],
      });
    }

    return { columns, rows };
  }, [db.staff, db.payroll, query, selectedMonth]);

  const activeGrid = useMemo(() => {
    switch (activeTab) {
      case 'overview':
        return buildOverviewData;
      case 'students':
        return buildStudentsData;
      case 'attendance':
        return buildAttendanceData;
      case 'fees':
        return buildFeesData;
      case 'results':
        return buildResultsData;
      case 'staff':
        return buildStaffData;
    }
  }, [
    activeTab,
    buildOverviewData,
    buildStudentsData,
    buildAttendanceData,
    buildFeesData,
    buildResultsData,
    buildStaffData,
  ]);

  // Convert UI GridColumns to weighted PDF columns
  const toPdfColumns = (cols: GridColumn[]): PdfTableColumn[] =>
    cols.map((c) => ({
      title: c.label,
      weight: c.widthPx,
      align: c.align,
    }));

  // Build Attendance PDF sections chunking dates by 10 per table so every date stays readable
  const buildAttendancePdfSections = (): PdfTableSection[] => {
    const chunkSize = 10;
    const baseCols: GridColumn[] = buildAttendanceData.columns.slice(0, 6);
    if (attendanceDates.length <= chunkSize) {
      return [
        {
          sectionTitle: 'Attendance Grid',
          subtitle: `${filteredStudents.length} Students · ${attendanceDates.length} Date(s)`,
          summaryLines: [
            `Legend: P = Present | A = Absent | L = Late | Period: ${formatMonthLabel(selectedMonth)}`,
          ],
          columns: toPdfColumns(buildAttendanceData.columns),
          rows: buildAttendanceData.rows.map((r) => r.cells),
        },
      ];
    }

    const sections: PdfTableSection[] = [];
    for (let i = 0; i < attendanceDates.length; i += chunkSize) {
      const sliceDates = attendanceDates.slice(i, i + chunkSize);
      const sliceCols: GridColumn[] = [
        ...baseCols,
        ...sliceDates.map((d) => ({
          key: `date_${d}`,
          label: d.slice(5),
          widthPx: 46,
          align: 'center' as const,
        })),
      ];
      const sliceRows = buildAttendanceData.rows.map((r) => [
        ...r.cells.slice(0, 6),
        ...r.cells.slice(6 + i, 6 + i + sliceDates.length),
      ]);
      sections.push({
        sectionTitle: `Attendance Grid (${sliceDates[0]} to ${sliceDates[sliceDates.length - 1]})`,
        subtitle: `${filteredStudents.length} Students`,
        columns: toPdfColumns(sliceCols),
        rows: sliceRows,
      });
    }
    return sections;
  };

  const buildSectionForTab = (tab: SheetTab): PdfTableSection[] => {
    const scopeLabel = selectedClass === 'ALL' ? 'All Classes' : selectedClass;
    switch (tab) {
      case 'overview':
        return [
          {
            sectionTitle: 'Institute Overview & Class Summary',
            subtitle: `${scopeLabel} · ${formatMonthLabel(selectedMonth)}`,
            summaryLines: [
              `Students: ${overviewStats.totalStudents} (${overviewStats.classCount} Classes) | Fees Collected: ${formatRs(overviewStats.collectedFee)} | Pending: ${formatRs(overviewStats.pendingFee)}`,
              `Staff: ${overviewStats.staffCount} (${overviewStats.paidStaffCount} Paid) | Monthly Payroll: ${formatRs(overviewStats.totalPayroll)} | Paid: ${formatRs(overviewStats.payrollPaid)}`,
            ],
            columns: toPdfColumns(buildOverviewData.columns),
            rows: buildOverviewData.rows.map((r) => r.cells),
          },
        ];
      case 'students':
        return [
          {
            sectionTitle: 'Students Directory',
            subtitle: `${scopeLabel} · ${buildStudentsData.rows.length} Student(s)`,
            columns: toPdfColumns(buildStudentsData.columns),
            rows: buildStudentsData.rows.map((r) => r.cells),
          },
        ];
      case 'attendance':
        return buildAttendancePdfSections();
      case 'fees':
        return [
          {
            sectionTitle: 'Fees & Accounts Ledger',
            subtitle: `${scopeLabel} · ${formatMonthLabel(selectedMonth)}`,
            summaryLines: [
              `Expected: ${formatRs(overviewStats.expectedFee)} | Collected: ${formatRs(overviewStats.collectedFee)} | Pending: ${formatRs(overviewStats.pendingFee)}`,
            ],
            columns: toPdfColumns(buildFeesData.columns),
            rows: buildFeesData.rows.map((r) => r.cells),
          },
        ];
      case 'results':
        return [
          {
            sectionTitle: 'Academic Results & Report Cards',
            subtitle: `${scopeLabel} · ${buildResultsData.rows.length} Record(s)`,
            columns: toPdfColumns(buildResultsData.columns),
            rows: buildResultsData.rows.map((r) => r.cells),
          },
        ];
      case 'staff':
        return [
          {
            sectionTitle: 'Staff & Payroll Register',
            subtitle: `${formatMonthLabel(selectedMonth)} · ${db.staff.length} Staff`,
            summaryLines: [
              `Total Payroll: ${formatRs(overviewStats.totalPayroll)} | Paid: ${formatRs(overviewStats.payrollPaid)} | Pending: ${formatRs(overviewStats.payrollPending)}`,
            ],
            columns: toPdfColumns(buildStaffData.columns),
            rows: buildStaffData.rows.map((r) => r.cells),
          },
        ];
    }
  };

  const handleExportCurrentSheet = () => {
    setExportMenuOpen(false);
    const tabLabel = SHEET_TABS.find((t) => t.id === activeTab)?.label || 'Sheet';
    const scopeLabel = selectedClass === 'ALL' ? 'All Classes' : selectedClass;
    onNotifyIsland?.(`Exporting ${tabLabel} PDF…`, `${tabLabel} PDF ready`);
    const pdf = generateLandscapeMasterReportPdf({
      branding: db.settings.branding,
      reportTitle: `${tabLabel} — Master Sheet`,
      subtitle: `${scopeLabel} | ${formatMonthLabel(selectedMonth)}`,
      filenamePrefix: `EMS_${tabLabel}`,
      sections: buildSectionForTab(activeTab),
    });
    onPreviewPdf(pdf);
  };

  const handleExportCompleteReport = () => {
    setExportMenuOpen(false);
    const scopeLabel = selectedClass === 'ALL' ? 'All Classes' : selectedClass;
    onNotifyIsland?.('Building Master Report PDF…', 'Complete Report PDF ready');
    const allSections: PdfTableSection[] = [
      ...buildSectionForTab('overview'),
      ...buildSectionForTab('students'),
      ...buildSectionForTab('attendance'),
      ...buildSectionForTab('fees'),
      ...buildSectionForTab('results'),
      ...buildSectionForTab('staff'),
    ];
    const pdf = generateLandscapeMasterReportPdf({
      branding: db.settings.branding,
      reportTitle: 'Complete Institute Master Report',
      subtitle: `${scopeLabel} | ${formatMonthLabel(selectedMonth)}`,
      filenamePrefix: 'EMS_Complete_Institute_Report',
      sections: allSections,
    });
    onPreviewPdf(pdf);
  };

  const showMonthFilter =
    activeTab === 'overview' ||
    activeTab === 'attendance' ||
    activeTab === 'fees' ||
    activeTab === 'staff';
  const showClassFilter = activeTab !== 'staff';

  const totalTableWidth = activeGrid.columns.reduce((sum, c) => sum + c.widthPx, 0);

  return (
    <div
      className="fixed inset-0 z-40 flex flex-col bg-[var(--bg)] text-[var(--text)]"
      role="dialog"
      aria-modal="true"
      aria-label="Master Institute Sheet"
    >
      {/* Top Bar */}
      <header className="glass-strong border-x-0 border-t-0 px-5 py-3">
        <div className="mx-auto flex max-w-7xl items-center justify-between gap-3">
          <div className="flex min-w-0 items-center gap-3">
            <button
              type="button"
              onClick={onClose}
              aria-label="Back to Settings"
              className="ems-subtle pressable grid h-10 w-10 shrink-0 place-items-center rounded-[12px] text-[var(--text)] hover:border-[var(--accent)]"
            >
              <ArrowLeft className="h-5 w-5" />
            </button>
            <div className="min-w-0 text-start">
              <div className="flex items-center gap-2">
                <FileSpreadsheet className="h-4 w-4 shrink-0 text-[var(--accent)]" />
                <h1 className="type-card line-clamp-2 text-[var(--text)]">
                  Master Institute Sheet
                </h1>
              </div>
              <p className="type-caption truncate text-[var(--muted)]">
                {db.settings.branding.name || 'EMS'} · Excel Grid View
              </p>
            </div>
          </div>

          {/* Export Landscape PDF Menu */}
          <div className="relative shrink-0" ref={exportMenuRef}>
            <button
              type="button"
              onClick={() => setExportMenuOpen((v) => !v)}
              className="glass-cta pressable type-label flex min-h-[40px] items-center gap-1.5 rounded-[12px] px-3 font-bold whitespace-nowrap sm:px-3.5"
            >
              <Printer className="h-4 w-4 shrink-0" />
              <span>Export PDF</span>
              <ChevronDown className="h-4 w-4 shrink-0" />
            </button>

            {exportMenuOpen && (
              <div className="glass-strong origin-menu-surface-right absolute right-0 top-12 z-50 w-72 overflow-hidden rounded-[16px] p-2 shadow-2xl">
                <button
                  type="button"
                  onClick={handleExportCurrentSheet}
                  className="pressable flex w-full items-start gap-3 rounded-[12px] p-2.5 text-start hover:bg-[var(--surface-subtle)]"
                >
                  <FileText className="mt-0.5 h-4 w-4 shrink-0 text-[var(--accent)]" />
                  <div className="min-w-0">
                    <p className="type-secondary font-semibold text-[var(--text)]">
                      Export Current Sheet
                    </p>
                    <p className="type-caption leading-snug text-[var(--muted)]">
                      A4 Landscape PDF of {SHEET_TABS.find((t) => t.id === activeTab)?.label}
                    </p>
                  </div>
                </button>
                <div className="ems-divider my-1" />
                <button
                  type="button"
                  onClick={handleExportCompleteReport}
                  className="pressable flex w-full items-start gap-3 rounded-[12px] p-2.5 text-start hover:bg-[var(--surface-subtle)]"
                >
                  <FileSpreadsheet className="mt-0.5 h-4 w-4 shrink-0 text-[var(--good)]" />
                  <div className="min-w-0">
                    <p className="type-secondary font-semibold text-[var(--text)]">
                      Export Complete Institute Report
                    </p>
                    <p className="type-caption leading-snug text-[var(--muted)]">
                      Multi-page A4 Landscape PDF combining all 6 sheets
                    </p>
                  </div>
                </button>
              </div>
            )}
          </div>
        </div>
      </header>

      {/* Workbook Sheet Tabs + Filters */}
      <div className="border-b border-[var(--border-subtle)] bg-[var(--glass-lo)] px-5 py-3">
        <div className="mx-auto max-w-7xl space-y-3">
          {/* Top Sheet Tabs */}
          <div className="-mx-5 flex gap-2 overflow-x-auto px-5 pb-0.5">
            {SHEET_TABS.map((tab) => {
              const active = activeTab === tab.id;
              return (
                <button
                  key={tab.id}
                  type="button"
                  onClick={() => setActiveTab(tab.id)}
                  className={`pressable type-label inline-flex min-h-[38px] shrink-0 items-center rounded-[12px] border px-3.5 whitespace-nowrap transition-colors ${
                    active
                      ? 'glass-cta font-bold shadow-sm'
                      : 'border-[var(--border-subtle)] bg-[var(--surface-subtle)] text-[var(--muted)] hover:text-[var(--text)]'
                  }`}
                >
                  {tab.label}
                </button>
              );
            })}
            <span className="w-2 shrink-0" aria-hidden="true" />
          </div>

          {/* Search + Class + Month Filters */}
          <div className="flex flex-wrap items-center gap-2">
            <div className="relative min-w-[200px] flex-1">
              <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[var(--muted)]" />
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder={
                  activeTab === 'staff'
                    ? 'Search staff, designation, subject...'
                    : 'Search name, roll #, guardian, phone...'
                }
                className="glass-input !min-h-[44px] !rounded-[12px] !py-2 !pl-9 !pr-8"
              />
              {searchQuery && (
                <button
                  type="button"
                  onClick={() => setSearchQuery('')}
                  aria-label="Clear search"
                  className="absolute right-2.5 top-1/2 -translate-y-1/2 text-[var(--muted)] hover:text-[var(--text)]"
                >
                  <X className="h-4 w-4" />
                </button>
              )}
            </div>

            {showClassFilter && (
              <select
                value={selectedClass}
                onChange={(e) => setSelectedClass(e.target.value)}
                aria-label="Filter by class"
                className="glass-input !min-h-[44px] !w-auto min-w-[140px] !rounded-[12px] !py-2 font-medium"
              >
                {classOptions.map((cls) => (
                  <option key={cls} value={cls}>
                    {cls === 'ALL' ? 'All Classes' : cls}
                  </option>
                ))}
              </select>
            )}

            {showMonthFilter && (
              <select
                value={selectedMonth}
                onChange={(e) => setSelectedMonth(e.target.value)}
                aria-label="Filter by month"
                className="glass-input !min-h-[44px] !w-auto min-w-[128px] !rounded-[12px] !py-2 font-medium"
              >
                {monthOptions.map((m) => (
                  <option key={m} value={m}>
                    {formatMonthLabel(m)}
                  </option>
                ))}
              </select>
            )}
          </div>

          {/* Overview KPI Ribbon when Overview tab active */}
          {activeTab === 'overview' && (
            <div className="grid grid-cols-2 gap-2 sm:grid-cols-5">
              <div className="ems-subtle rounded-[12px] px-3 py-2 text-start">
                <p className="type-caption text-[var(--muted)]">Students</p>
                <p className="type-body tabular-nums font-bold text-[var(--text)]">
                  {overviewStats.totalStudents}{' '}
                  <span className="type-caption font-normal text-[var(--muted)]">
                    ({overviewStats.classCount} cls)
                  </span>
                </p>
              </div>
              <div className="ems-subtle rounded-[12px] px-3 py-2 text-start">
                <p className="type-caption text-[var(--muted)]">Fees Collected</p>
                <p className="type-body tabular-nums font-bold text-[var(--good)]">
                  {formatRs(overviewStats.collectedFee)}
                </p>
              </div>
              <div className="ems-subtle rounded-[12px] px-3 py-2 text-start">
                <p className="type-caption text-[var(--muted)]">Fees Pending</p>
                <p className="type-body tabular-nums font-bold text-[var(--warn)]">
                  {formatRs(overviewStats.pendingFee)}
                </p>
              </div>
              <div className="ems-subtle rounded-[12px] px-3 py-2 text-start">
                <p className="type-caption text-[var(--muted)]">Staff</p>
                <p className="type-body tabular-nums font-bold text-[var(--text)]">
                  {overviewStats.staffCount}{' '}
                  <span className="type-caption font-normal text-[var(--muted)]">
                    ({overviewStats.paidStaffCount} paid)
                  </span>
                </p>
              </div>
              <div className="ems-subtle col-span-2 rounded-[12px] px-3 py-2 text-start sm:col-span-1">
                <p className="type-caption text-[var(--muted)]">Total Payroll</p>
                <p className="type-body tabular-nums font-bold text-[var(--accent)]">
                  {formatRs(overviewStats.totalPayroll)}
                </p>
              </div>
            </div>
          )}
        </div>
      </div>

      {/* Excel-Style Scrollable Grid with Sticky Header & Pinned First Column */}
      <div className="flex-1 overflow-auto bg-[var(--bg)]">
        {activeGrid.rows.length === 0 ? (
          <div className="flex h-full min-h-[240px] flex-col items-center justify-center p-6 text-center">
            <FileSpreadsheet className="mb-2 h-9 w-9 text-[var(--muted)] opacity-60" />
            <p className="type-card text-[var(--text)]">No records found</p>
            <p className="type-secondary mt-1 max-w-sm text-[var(--muted)]">
              Add records or adjust the class, month, or search filter above.
            </p>
          </div>
        ) : (
          <table
            className="border-separate border-spacing-0 text-xs"
            style={{ minWidth: `${totalTableWidth}px`, width: '100%' }}
          >
            <thead>
              <tr>
                {activeGrid.columns.map((col, colIdx) => {
                  const isFirst = colIdx === 0;
                  return (
                    <th
                      key={col.key}
                      style={{
                        width: `${col.widthPx}px`,
                        minWidth: `${col.widthPx}px`,
                      }}
                      className={`type-label sticky top-0 border-b border-[var(--border)] bg-[var(--glass-strong)] px-3 py-3 tracking-wide text-[var(--text)] uppercase select-none ${
                        isFirst
                          ? 'left-0 z-30 border-r-2 border-r-[var(--border)] shadow-[2px_0_8px_rgba(0,0,0,0.08)]'
                          : 'z-20 border-r border-r-[var(--border)]'
                      } ${
                        col.align === 'right'
                          ? 'text-right'
                          : col.align === 'center'
                            ? 'text-center'
                            : 'text-left'
                      }`}
                    >
                      {col.label}
                    </th>
                  );
                })}
              </tr>
            </thead>
            <tbody>
              {activeGrid.rows.map((row, rowIdx) => {
                const rowBg = row.isTotal
                  ? 'bg-[var(--surface-subtle)]'
                  : rowIdx % 2 === 1
                    ? 'bg-[var(--glass-lo)]'
                    : 'bg-[var(--bg)]';

                return (
                  <tr key={row.id} className={rowBg}>
                    {activeGrid.columns.map((col, colIdx) => {
                      const isFirst = colIdx === 0;
                      const value = row.cells[colIdx] ?? '—';
                      return (
                        <td
                          key={`${row.id}_${col.key}`}
                          style={{
                            width: `${col.widthPx}px`,
                            minWidth: `${col.widthPx}px`,
                          }}
                          className={`type-secondary border-b border-[var(--border-subtle)] px-3 py-3 leading-snug ${
                            isFirst
                              ? `sticky left-0 z-10 border-r-2 border-r-[var(--border)] font-semibold shadow-[2px_0_8px_rgba(0,0,0,0.08)] ${
                                  row.isTotal
                                    ? 'bg-[var(--surface-subtle)]'
                                    : rowIdx % 2 === 1
                                      ? 'bg-[var(--glass-lo)]'
                                      : 'bg-[var(--bg)]'
                                }`
                              : 'border-r border-r-[var(--border-subtle)]'
                          } ${
                            col.align === 'right'
                              ? 'tabular-nums text-right'
                              : col.align === 'center'
                                ? 'text-center'
                                : 'text-left'
                          } ${getStatusBadgeClass(value, row.isTotal)}`}
                        >
                          <span className="block truncate" title={value}>
                            {value}
                          </span>
                        </td>
                      );
                    })}
                  </tr>
                );
              })}
            </tbody>
          </table>
        )}
      </div>

      {/* Bottom Workbook Status Bar */}
      <footer className="type-caption border-t border-[var(--border-subtle)] bg-[var(--glass-lo)] px-4 py-2.5 pb-[max(10px,env(safe-area-inset-bottom))] text-[var(--muted)] sm:px-5">
        <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-2">
          <span>
            Sheet: <strong className="text-[var(--text)]">{SHEET_TABS.find((t) => t.id === activeTab)?.label}</strong> ·{' '}
            {activeGrid.rows.filter((r) => !r.isTotal).length} row(s)
          </span>
          <span>1st column pinned · Scroll horizontally &amp; vertically</span>
        </div>
      </footer>
    </div>
  );
};
