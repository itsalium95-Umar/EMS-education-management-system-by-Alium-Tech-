import { jsPDF } from 'jspdf';
import {
  AttendanceRecord,
  ExamScheduleItem,
  FeePayment,
  InstituteBranding,
  ReportCard,
  Student,
  formatMonthLabel,
} from '../types';

export interface GeneratedPdf {
  blob: Blob;
  dataUrl: string;
  filename: string;
  title: string;
  whatsappText: string;
  phone: string;
}

function safeFile(name: string): string {
  return name.replace(/[^a-zA-Z0-9_-]+/g, '_').replace(/^_+|_+$/g, '') || 'Document';
}

function addImageSafe(
  doc: jsPDF,
  dataUrl: string,
  x: number,
  y: number,
  w: number,
  h: number
): boolean {
  if (!dataUrl || !dataUrl.startsWith('data:image/')) return false;
  try {
    const fmt = dataUrl.includes('image/png') ? 'PNG' : 'JPEG';
    doc.addImage(dataUrl, fmt, x, y, w, h);
    return true;
  } catch {
    return false;
  }
}

function drawInstituteHeader(
  doc: jsPDF,
  branding: InstituteBranding,
  documentTitle: string,
  subtitle: string
): number {
  const pageWidth = doc.internal.pageSize.getWidth();

  // Deep navy academic header band
  doc.setFillColor(10, 22, 46);
  doc.rect(0, 0, pageWidth, 34, 'F');
  doc.setFillColor(56, 189, 248);
  doc.rect(0, 34, pageWidth, 1.4, 'F');

  // Logo or monogram
  const hasLogo = addImageSafe(doc, branding.logoDataUrl, 14, 6, 22, 22);
  if (!hasLogo) {
    doc.setFillColor(56, 189, 248);
    doc.roundedRect(14, 6, 22, 22, 4, 4, 'F');
    doc.setTextColor(2, 16, 25);
    doc.setFont('helvetica', 'bold');
    doc.setFontSize(14);
    const letter = (branding.name || 'E').trim().charAt(0).toUpperCase() || 'E';
    doc.text(letter, 25, 20, { align: 'center' });
  }

  // Institute Name & Tagline
  doc.setTextColor(248, 250, 252);
  doc.setFont('helvetica', 'bold');
  doc.setFontSize(15);
  doc.text((branding.name || 'EMS').slice(0, 42), 42, 14);

  doc.setTextColor(148, 163, 184);
  doc.setFont('helvetica', 'normal');
  doc.setFontSize(9);
  const tag = branding.tagline || 'Education Management System';
  doc.text(tag.slice(0, 62), 42, 20);

  const contactParts = [branding.phone, branding.address].filter(Boolean);
  if (contactParts.length > 0) {
    doc.text(contactParts.join('  |  ').slice(0, 74), 42, 26);
  }

  // Right-aligned Document Title badge
  doc.setTextColor(56, 189, 248);
  doc.setFont('helvetica', 'bold');
  doc.setFontSize(11);
  doc.text(documentTitle.toUpperCase(), pageWidth - 14, 15, { align: 'right' });

  doc.setTextColor(203, 213, 225);
  doc.setFont('helvetica', 'normal');
  doc.setFontSize(8.5);
  doc.text(subtitle, pageWidth - 14, 21, { align: 'right' });
  doc.text(`Generated: ${new Date().toLocaleDateString()}`, pageWidth - 14, 27, { align: 'right' });

  return 44;
}

function drawFooter(doc: jsPDF, branding: InstituteBranding): void {
  const pageCount = doc.getNumberOfPages();
  const pageWidth = doc.internal.pageSize.getWidth();
  const pageHeight = doc.internal.pageSize.getHeight();
  for (let i = 1; i <= pageCount; i++) {
    doc.setPage(i);
    doc.setDrawColor(203, 213, 225);
    doc.setLineWidth(0.3);
    doc.line(14, pageHeight - 14, pageWidth - 14, pageHeight - 14);
    doc.setFont('helvetica', 'normal');
    doc.setFontSize(8);
    doc.setTextColor(100, 116, 139);
    doc.text(
      `${branding.name || 'EMS'} — Official Academic & Financial Record`,
      14,
      pageHeight - 8.5
    );
    doc.text(`Page ${i} of ${pageCount}`, pageWidth - 14, pageHeight - 8.5, { align: 'right' });
  }
}

function ensureSpace(doc: jsPDF, y: number, needed: number, branding: InstituteBranding, title: string, sub: string): number {
  const pageHeight = doc.internal.pageSize.getHeight();
  if (y + needed > pageHeight - 20) {
    doc.addPage();
    return drawInstituteHeader(doc, branding, title, sub);
  }
  return y;
}

function drawSectionBanner(doc: jsPDF, y: number, label: string): number {
  const pageWidth = doc.internal.pageSize.getWidth();
  doc.setFillColor(241, 245, 249);
  doc.roundedRect(14, y, pageWidth - 28, 8, 1.5, 1.5, 'F');
  doc.setDrawColor(203, 213, 225);
  doc.roundedRect(14, y, pageWidth - 28, 8, 1.5, 1.5, 'S');
  doc.setFont('helvetica', 'bold');
  doc.setFontSize(9.5);
  doc.setTextColor(15, 23, 42);
  doc.text(label, 18, y + 5.5);
  return y + 12;
}

function finalizePdf(
  doc: jsPDF,
  branding: InstituteBranding,
  filename: string,
  title: string,
  whatsappText: string,
  phone: string
): GeneratedPdf {
  drawFooter(doc, branding);
  const blob = doc.output('blob');
  const dataUrl = doc.output('datauristring');
  return { blob, dataUrl, filename, title, whatsappText, phone };
}

/* ============================================================
   1. STUDENT FULL RECORD ELEGANT A4 PDF
   ============================================================ */
export function generateStudentFullRecordPdf(params: {
  branding: InstituteBranding;
  student: Student;
  attendance: AttendanceRecord[];
  fees: FeePayment[];
  reportCards: ReportCard[];
}): GeneratedPdf {
  const { branding, student, attendance, fees, reportCards } = params;
  const doc = new jsPDF({ orientation: 'portrait', unit: 'mm', format: 'a4' });
  const pageWidth = doc.internal.pageSize.getWidth();

  let y = drawInstituteHeader(
    doc,
    branding,
    'Student Full Record',
    `Roll #${student.rollNo || 'N/A'} | ${student.system}`
  );

  // Bio Card + Photo
  doc.setFillColor(248, 250, 252);
  doc.roundedRect(14, y, pageWidth - 28, 42, 3, 3, 'F');
  doc.setDrawColor(203, 213, 225);
  doc.roundedRect(14, y, pageWidth - 28, 42, 3, 3, 'S');

  const photoX = 18;
  const photoY = y + 4;
  const photoLoaded = addImageSafe(doc, student.photoDataUrl, photoX, photoY, 30, 34);
  if (!photoLoaded) {
    doc.setFillColor(226, 232, 240);
    doc.roundedRect(photoX, photoY, 30, 34, 2, 2, 'F');
    doc.setFont('helvetica', 'bold');
    doc.setFontSize(18);
    doc.setTextColor(71, 85, 105);
    doc.text((student.name || 'S').charAt(0).toUpperCase(), photoX + 15, photoY + 20, { align: 'center' });
  }

  const infoX = 54;
  doc.setTextColor(15, 23, 42);
  doc.setFont('helvetica', 'bold');
  doc.setFontSize(13);
  doc.text(student.name, infoX, y + 10);

  doc.setFont('helvetica', 'normal');
  doc.setFontSize(9);
  doc.setTextColor(51, 65, 85);
  doc.text(`Class / Group: ${student.classLevel} (${student.group})   |   System: ${student.system}`, infoX, y + 16.5);
  doc.text(`Roll No: ${student.rollNo || '-'}   |   Monthly Fee: Rs ${student.monthlyFee.toLocaleString()}`, infoX, y + 22);
  doc.text(`Father / Guardian: ${student.guardianName || '-'}   |   Contact: ${student.guardianPhone || '-'}`, infoX, y + 27.5);
  doc.text(`Address: ${(student.address || '-').slice(0, 65)}`, infoX, y + 33);
  doc.text(`Admission Date: ${student.admissionDate || '-'}`, infoX, y + 38.5);

  y += 48;

  // Attendance Summary
  const stAtt = attendance
    .filter((a) => a.studentId === student.id)
    .sort((a, b) => b.date.localeCompare(a.date));
  const present = stAtt.filter((a) => a.status === 'P').length;
  const absent = stAtt.filter((a) => a.status === 'A').length;
  const late = stAtt.filter((a) => a.status === 'L').length;
  const attRate = stAtt.length > 0 ? Math.round(((present + late * 0.5) / stAtt.length) * 100) : 0;

  y = ensureSpace(doc, y, 36, branding, 'Student Full Record', student.name);
  y = drawSectionBanner(doc, y, '1. Attendance Summary & Recent Log');

  const statW = (pageWidth - 28 - 9) / 4;
  const stats = [
    { label: 'Present', val: String(present), color: [22, 163, 74] as const },
    { label: 'Absent', val: String(absent), color: [220, 38, 38] as const },
    { label: 'Late', val: String(late), color: [217, 119, 6] as const },
    { label: 'Attendance %', val: `${attRate}%`, color: [2, 132, 199] as const },
  ];
  stats.forEach((s, idx) => {
    const bx = 14 + idx * (statW + 3);
    doc.setFillColor(255, 255, 255);
    doc.roundedRect(bx, y, statW, 15, 2, 2, 'F');
    doc.setDrawColor(226, 232, 240);
    doc.roundedRect(bx, y, statW, 15, 2, 2, 'S');
    doc.setFont('helvetica', 'normal');
    doc.setFontSize(8);
    doc.setTextColor(100, 116, 139);
    doc.text(s.label, bx + 4, y + 5.5);
    doc.setFont('helvetica', 'bold');
    doc.setFontSize(11);
    doc.setTextColor(s.color[0], s.color[1], s.color[2]);
    doc.text(s.val, bx + 4, y + 12);
  });
  y += 20;

  if (stAtt.length === 0) {
    doc.setFont('helvetica', 'italic');
    doc.setFontSize(8.5);
    doc.setTextColor(100, 116, 139);
    doc.text('No attendance records logged for this student yet.', 16, y + 4);
    y += 10;
  } else {
    const recent = stAtt.slice(0, 18);
    doc.setFont('helvetica', 'normal');
    doc.setFontSize(8.5);
    doc.setTextColor(51, 65, 85);
    const chips = recent.map((r) => `${r.date}: ${r.status}`).join('   |   ');
    const lines = doc.splitTextToSize(chips, pageWidth - 32);
    doc.text(lines, 16, y + 3);
    y += lines.length * 4.5 + 5;
  }

  // Fee History
  const stFees = fees
    .filter((f) => f.studentId === student.id)
    .sort((a, b) => b.paidDate.localeCompare(a.paidDate));
  const totalPaid = stFees.reduce((sum, f) => sum + f.amount, 0);

  y = ensureSpace(doc, y, 36, branding, 'Student Full Record', student.name);
  y = drawSectionBanner(doc, y, `2. Fee Payment History (Total Paid: Rs ${totalPaid.toLocaleString()})`);

  if (stFees.length === 0) {
    doc.setFont('helvetica', 'italic');
    doc.setFontSize(8.5);
    doc.setTextColor(100, 116, 139);
    doc.text('No fee payments recorded yet.', 16, y + 4);
    y += 10;
  } else {
    doc.setFillColor(226, 232, 240);
    doc.rect(14, y, pageWidth - 28, 7, 'F');
    doc.setFont('helvetica', 'bold');
    doc.setFontSize(8.5);
    doc.setTextColor(15, 23, 42);
    doc.text('Receipt #', 16, y + 5);
    doc.text('Month', 54, y + 5);
    doc.text('Paid Date', 90, y + 5);
    doc.text('Method', 124, y + 5);
    doc.text('Amount', pageWidth - 16, y + 5, { align: 'right' });
    y += 8;

    for (const fee of stFees) {
      y = ensureSpace(doc, y, 8, branding, 'Student Full Record', student.name);
      doc.setFont('helvetica', 'normal');
      doc.setFontSize(8.5);
      doc.setTextColor(30, 41, 59);
      doc.text(fee.receiptNo, 16, y + 4);
      doc.text(formatMonthLabel(fee.month), 54, y + 4);
      doc.text(fee.paidDate, 90, y + 4);
      doc.text(fee.method, 124, y + 4);
      doc.setFont('helvetica', 'bold');
      doc.text(`Rs ${fee.amount.toLocaleString()}`, pageWidth - 16, y + 4, { align: 'right' });
      doc.setDrawColor(241, 245, 249);
      doc.line(14, y + 6, pageWidth - 14, y + 6);
      y += 6.5;
    }
    y += 4;
  }

  // Exam & Report Card Results
  const stReports = reportCards
    .filter((r) => r.studentId === student.id)
    .sort((a, b) => b.createdAt - a.createdAt);

  y = ensureSpace(doc, y, 36, branding, 'Student Full Record', student.name);
  y = drawSectionBanner(doc, y, '3. Exam & Report Card Results');

  if (stReports.length === 0) {
    doc.setFont('helvetica', 'italic');
    doc.setFontSize(8.5);
    doc.setTextColor(100, 116, 139);
    doc.text('No exam report cards recorded yet.', 16, y + 4);
    y += 10;
  } else {
    for (const rc of stReports) {
      y = ensureSpace(doc, y, 28, branding, 'Student Full Record', student.name);
      doc.setFont('helvetica', 'bold');
      doc.setFontSize(9.5);
      doc.setTextColor(15, 23, 42);
      doc.text(
        `${rc.examTitle} (${rc.termDate})  —  ${rc.totalObtained}/${rc.totalMax} (${rc.percentage.toFixed(1)}%)  |  Grade: ${rc.grade}`,
        16,
        y + 4
      );
      y += 7;

      doc.setFillColor(241, 245, 249);
      doc.rect(16, y, pageWidth - 32, 6, 'F');
      doc.setFontSize(8);
      doc.text('Subject', 18, y + 4.2);
      doc.text('Max Marks', 120, y + 4.2, { align: 'right' });
      doc.text('Obtained', 154, y + 4.2, { align: 'right' });
      doc.text('%', pageWidth - 18, y + 4.2, { align: 'right' });
      y += 7;

      for (const s of rc.subjects) {
        y = ensureSpace(doc, y, 7, branding, 'Student Full Record', student.name);
        const pct = s.maxMarks > 0 ? ((s.obtainedMarks / s.maxMarks) * 100).toFixed(0) : '0';
        doc.setFont('helvetica', 'normal');
        doc.setFontSize(8.5);
        doc.setTextColor(51, 65, 85);
        doc.text(s.subjectName, 18, y + 3.8);
        doc.text(String(s.maxMarks), 120, y + 3.8, { align: 'right' });
        doc.text(String(s.obtainedMarks), 154, y + 3.8, { align: 'right' });
        doc.text(`${pct}%`, pageWidth - 18, y + 3.8, { align: 'right' });
        y += 5.5;
      }
      doc.setFont('helvetica', 'italic');
      doc.setFontSize(8);
      doc.setTextColor(71, 85, 105);
      doc.text(`Remarks: ${rc.remarks}`, 16, y + 3);
      y += 9;
    }
  }

  const filename = `${safeFile(student.name)}_Full_Record.pdf`;
  const whatsappText = [
    `*${branding.name || 'EMS'} — Student Full Record*`,
    `Student: *${student.name}* (Roll #${student.rollNo || 'N/A'})`,
    `Class: ${student.classLevel} (${student.group}) · ${student.system}`,
    `Attendance: ${attRate}% (${present}P / ${absent}A / ${late}L)`,
    `Total Fees Paid: Rs ${totalPaid.toLocaleString()}`,
    stReports[0]
      ? `Latest Result (${stReports[0].examTitle}): ${stReports[0].totalObtained}/${stReports[0].totalMax} (${stReports[0].percentage.toFixed(1)}% · Grade ${stReports[0].grade})`
      : '',
  ]
    .filter(Boolean)
    .join('\n');

  return finalizePdf(doc, branding, filename, `${student.name} — Full Record`, whatsappText, student.guardianPhone);
}

/* ============================================================
   2. FEE RECEIPT A4 PDF
   ============================================================ */
export function generateFeeReceiptPdf(params: {
  branding: InstituteBranding;
  student: Student;
  fee: FeePayment;
}): GeneratedPdf {
  const { branding, student, fee } = params;
  const doc = new jsPDF({ orientation: 'portrait', unit: 'mm', format: 'a4' });
  const pageWidth = doc.internal.pageSize.getWidth();

  let y = drawInstituteHeader(doc, branding, 'Official Fee Receipt', `Receipt #${fee.receiptNo}`);

  doc.setFillColor(248, 250, 252);
  doc.roundedRect(14, y, pageWidth - 28, 86, 3, 3, 'F');
  doc.setDrawColor(203, 213, 225);
  doc.roundedRect(14, y, pageWidth - 28, 86, 3, 3, 'S');

  const rows: Array<[string, string]> = [
    ['Receipt Number', fee.receiptNo],
    ['Payment Date', fee.paidDate],
    ['Fee Month', formatMonthLabel(fee.month)],
    ['Student Name', student.name],
    ['Roll Number', student.rollNo || '-'],
    ['Class / Level', `${student.classLevel} (${student.group}) — ${student.system}`],
    ['Father / Guardian', `${student.guardianName || '-'} (${student.guardianPhone || '-'})`],
    ['Payment Method', fee.method],
    ['Amount Paid', `Rs ${fee.amount.toLocaleString()}`],
    ['Status', 'PAID'],
  ];

  let ry = y + 10;
  rows.forEach(([k, v], i) => {
    doc.setFont('helvetica', 'bold');
    doc.setFontSize(9.5);
    doc.setTextColor(71, 85, 105);
    doc.text(k, 20, ry);

    doc.setFont('helvetica', i >= 8 ? 'bold' : 'normal');
    doc.setTextColor(i === 9 ? 22 : 15, i === 9 ? 163 : 23, i === 9 ? 74 : 42);
    doc.text(v, pageWidth - 20, ry, { align: 'right' });

    if (i < rows.length - 1) {
      doc.setDrawColor(226, 232, 240);
      doc.line(20, ry + 2.5, pageWidth - 20, ry + 2.5);
    }
    ry += 7.5;
  });

  if (fee.notes) {
    y += 92;
    doc.setFont('helvetica', 'normal');
    doc.setFontSize(9);
    doc.setTextColor(71, 85, 105);
    doc.text(`Notes: ${fee.notes}`, 16, y);
  } else {
    y += 92;
  }

  y += 20;
  doc.setDrawColor(148, 163, 184);
  doc.line(18, y, 78, y);
  doc.line(pageWidth - 78, y, pageWidth - 18, y);
  doc.setFontSize(8.5);
  doc.setTextColor(71, 85, 105);
  doc.text('Accountant / Collector Signature', 48, y + 5, { align: 'center' });
  doc.text('Principal / Stamp', pageWidth - 48, y + 5, { align: 'center' });

  const filename = `Fee_Receipt_${safeFile(fee.receiptNo)}_${safeFile(student.name)}.pdf`;
  const whatsappText = [
    `*${branding.name || 'EMS'} — Fee Receipt*`,
    `Receipt #: *${fee.receiptNo}*`,
    `Student: *${student.name}* (Roll #${student.rollNo || 'N/A'})`,
    `Class: ${student.classLevel} (${student.group})`,
    `Month: ${formatMonthLabel(fee.month)}`,
    `Amount Paid: *Rs ${fee.amount.toLocaleString()}* (${fee.method})`,
    `Date: ${fee.paidDate}`,
    `Thank you!`,
  ].join('\n');

  return finalizePdf(doc, branding, filename, `Fee Receipt #${fee.receiptNo}`, whatsappText, student.guardianPhone);
}

/* ============================================================
   3. REPORT CARD A4 PDF
   ============================================================ */
export function generateReportCardPdf(params: {
  branding: InstituteBranding;
  student: Student;
  reportCard: ReportCard;
}): GeneratedPdf {
  const { branding, student, reportCard } = params;
  const doc = new jsPDF({ orientation: 'portrait', unit: 'mm', format: 'a4' });
  const pageWidth = doc.internal.pageSize.getWidth();

  let y = drawInstituteHeader(
    doc,
    branding,
    'Academic Report Card',
    `${reportCard.examTitle} | ${reportCard.termDate}`
  );

  // Student summary box
  doc.setFillColor(248, 250, 252);
  doc.roundedRect(14, y, pageWidth - 28, 30, 3, 3, 'F');
  doc.setDrawColor(203, 213, 225);
  doc.roundedRect(14, y, pageWidth - 28, 30, 3, 3, 'S');

  const hasPhoto = addImageSafe(doc, student.photoDataUrl, 18, y + 3, 22, 24);
  const textX = hasPhoto ? 45 : 20;
  doc.setFont('helvetica', 'bold');
  doc.setFontSize(12);
  doc.setTextColor(15, 23, 42);
  doc.text(student.name, textX, y + 9);
  doc.setFont('helvetica', 'normal');
  doc.setFontSize(9);
  doc.setTextColor(51, 65, 85);
  doc.text(`Roll #: ${student.rollNo || '-'}   |   ${student.system} — ${student.classLevel} (${student.group})`, textX, y + 16);
  doc.text(`Father / Guardian: ${student.guardianName || '-'}   |   Phone: ${student.guardianPhone || '-'}`, textX, y + 22.5);

  y += 38;

  // Marks Table
  doc.setFillColor(10, 22, 46);
  doc.rect(14, y, pageWidth - 28, 9, 'F');
  doc.setFont('helvetica', 'bold');
  doc.setFontSize(9);
  doc.setTextColor(248, 250, 252);
  doc.text('Subject', 18, y + 6);
  doc.text('Max Marks', 118, y + 6, { align: 'right' });
  doc.text('Obtained', 152, y + 6, { align: 'right' });
  doc.text('Percentage', pageWidth - 18, y + 6, { align: 'right' });
  y += 10;

  for (const sub of reportCard.subjects) {
    y = ensureSpace(doc, y, 8, branding, 'Academic Report Card', reportCard.examTitle);
    const pct = sub.maxMarks > 0 ? ((sub.obtainedMarks / sub.maxMarks) * 100).toFixed(1) : '0.0';
    doc.setFont('helvetica', 'normal');
    doc.setFontSize(9.5);
    doc.setTextColor(15, 23, 42);
    doc.text(sub.subjectName, 18, y + 5);
    doc.text(String(sub.maxMarks), 118, y + 5, { align: 'right' });
    doc.setFont('helvetica', 'bold');
    doc.text(String(sub.obtainedMarks), 152, y + 5, { align: 'right' });
    doc.setFont('helvetica', 'normal');
    doc.text(`${pct}%`, pageWidth - 18, y + 5, { align: 'right' });
    doc.setDrawColor(226, 232, 240);
    doc.line(14, y + 7.5, pageWidth - 14, y + 7.5);
    y += 8;
  }

  // Grand Total Band
  y += 4;
  doc.setFillColor(241, 245, 249);
  doc.roundedRect(14, y, pageWidth - 28, 22, 2.5, 2.5, 'F');
  doc.setDrawColor(203, 213, 225);
  doc.roundedRect(14, y, pageWidth - 28, 22, 2.5, 2.5, 'S');

  doc.setFont('helvetica', 'bold');
  doc.setFontSize(10.5);
  doc.setTextColor(15, 23, 42);
  doc.text(`Total Marks: ${reportCard.totalObtained} / ${reportCard.totalMax}`, 20, y + 9);
  doc.text(`Percentage: ${reportCard.percentage.toFixed(1)}%`, pageWidth / 2, y + 9, { align: 'center' });
  doc.setTextColor(2, 132, 199);
  doc.text(`Grade: ${reportCard.grade}`, pageWidth - 20, y + 9, { align: 'right' });

  doc.setFont('helvetica', 'normal');
  doc.setFontSize(9.5);
  doc.setTextColor(51, 65, 85);
  doc.text(`Remarks: ${reportCard.remarks}`, 20, y + 17);

  y += 42;
  doc.setDrawColor(148, 163, 184);
  doc.line(18, y, 74, y);
  doc.line(pageWidth - 74, y, pageWidth - 18, y);
  doc.setFontSize(8.5);
  doc.text('Class Teacher Signature', 46, y + 5, { align: 'center' });
  doc.text('Principal Signature', pageWidth - 46, y + 5, { align: 'center' });

  const filename = `Report_Card_${safeFile(student.name)}_${safeFile(reportCard.examTitle)}.pdf`;
  const whatsappText = [
    `*${branding.name || 'EMS'} — Report Card*`,
    `Exam: *${reportCard.examTitle}* (${reportCard.termDate})`,
    `Student: *${student.name}* (Roll #${student.rollNo || 'N/A'})`,
    `Class: ${student.classLevel} (${student.group})`,
    `Total: *${reportCard.totalObtained} / ${reportCard.totalMax}* (${reportCard.percentage.toFixed(1)}%)`,
    `Grade: *${reportCard.grade}* — ${reportCard.remarks}`,
  ].join('\n');

  return finalizePdf(doc, branding, filename, `${student.name} — Report Card`, whatsappText, student.guardianPhone);
}

/* ============================================================
   4. DATE SHEET / PAPER SCHEDULE A4 PDF
   ============================================================ */
export function generateDateSheetPdf(params: {
  branding: InstituteBranding;
  items: ExamScheduleItem[];
  filterLabel: string;
}): GeneratedPdf {
  const { branding, items, filterLabel } = params;
  const doc = new jsPDF({ orientation: 'portrait', unit: 'mm', format: 'a4' });
  const pageWidth = doc.internal.pageSize.getWidth();

  let y = drawInstituteHeader(doc, branding, 'Exam Date Sheet', filterLabel);

  const sorted = [...items].sort((a, b) => a.date.localeCompare(b.date));

  doc.setFillColor(10, 22, 46);
  doc.rect(14, y, pageWidth - 28, 9, 'F');
  doc.setFont('helvetica', 'bold');
  doc.setFontSize(8.5);
  doc.setTextColor(248, 250, 252);
  doc.text('Date & Time', 17, y + 6);
  doc.text('Class / Group', 60, y + 6);
  doc.text('Subject & Syllabus', 102, y + 6);
  doc.text('Marks', 158, y + 6, { align: 'right' });
  doc.text('Room / Type', pageWidth - 17, y + 6, { align: 'right' });
  y += 10;

  for (const item of sorted) {
    const hasSyllabus = Boolean(item.syllabus?.trim());
    y = ensureSpace(doc, y, hasSyllabus ? 14 : 10, branding, 'Exam Date Sheet', filterLabel);

    doc.setFont('helvetica', 'bold');
    doc.setFontSize(8.5);
    doc.setTextColor(15, 23, 42);
    doc.text(item.date, 17, y + 4.5);
    doc.setFont('helvetica', 'normal');
    doc.setFontSize(7.8);
    doc.setTextColor(71, 85, 105);
    doc.text(`${item.time}${item.duration ? ` (${item.duration})` : ''}`.slice(0, 24), 17, y + 8.5);

    doc.setFontSize(8.3);
    doc.setTextColor(15, 23, 42);
    doc.text(`${item.classLevel} (${item.group})`.slice(0, 22), 60, y + 5.5);

    doc.setFont('helvetica', 'bold');
    doc.text(item.subjectName.slice(0, 24), 102, y + 4.5);
    doc.setFont('helvetica', 'normal');
    doc.setFontSize(7.6);
    doc.setTextColor(71, 85, 105);
    doc.text(
      (item.syllabus?.trim() || item.title || 'Standard Syllabus').slice(0, 32),
      102,
      y + 8.5
    );

    const maxM = item.totalMarks ?? 100;
    const passM = item.passingMarks ?? Math.round(maxM * 0.4);
    doc.setFont('helvetica', 'bold');
    doc.setFontSize(8.3);
    doc.setTextColor(15, 23, 42);
    doc.text(`${maxM} / ${passM}`, 158, y + 5.5, { align: 'right' });

    doc.setFont('helvetica', 'normal');
    doc.setFontSize(8);
    doc.text(
      `${item.examType || item.title}${item.room ? ` · ${item.room}` : ''}`.slice(0, 22),
      pageWidth - 17,
      y + 5.5,
      { align: 'right' }
    );

    doc.setDrawColor(226, 232, 240);
    doc.line(14, y + 10.5, pageWidth - 14, y + 10.5);
    y += 11;
  }

  y = ensureSpace(doc, y, 28, branding, 'Exam Date Sheet', filterLabel);
  y += 14;
  doc.setDrawColor(148, 163, 184);
  doc.line(18, y, 78, y);
  doc.line(pageWidth - 78, y, pageWidth - 18, y);
  doc.setFontSize(8.5);
  doc.setTextColor(71, 85, 105);
  doc.text('Controller of Examinations', 48, y + 5, { align: 'center' });
  doc.text('Principal Signature & Stamp', pageWidth - 48, y + 5, { align: 'center' });

  const filename = `Date_Sheet_${safeFile(filterLabel)}.pdf`;
  const whatsappText = [
    `*${branding.name || 'EMS'} — Exam Date Sheet*`,
    `Scope: ${filterLabel}`,
    ...sorted
      .slice(0, 15)
      .map(
        (i) =>
          `• ${i.date} (${i.time}): *${i.subjectName}* [${i.examType || i.title}] — ${i.classLevel} (Max ${i.totalMarks ?? 100}${i.room ? `, ${i.room}` : ''})`
      ),
  ].join('\n');

  return finalizePdf(doc, branding, filename, 'Exam Date Sheet', whatsappText, '');
}

/* ============================================================
   5. CLASS TEST / PAPER RESULT SHEET A4 PDF
   ============================================================ */
export function generateTestResultSheetPdf(params: {
  branding: InstituteBranding;
  paper: ExamScheduleItem;
  rows: Array<{
    student: Student;
    obtainedMarks: number;
    maxMarks: number;
    passingMarks: number;
    grade: string;
    passed: boolean;
  }>;
}): GeneratedPdf {
  const { branding, paper, rows } = params;
  const doc = new jsPDF({ orientation: 'portrait', unit: 'mm', format: 'a4' });
  const pageWidth = doc.internal.pageSize.getWidth();

  const maxM = paper.totalMarks ?? 100;
  const passM = paper.passingMarks ?? Math.round(maxM * 0.4);
  let y = drawInstituteHeader(
    doc,
    branding,
    'Test Result Sheet',
    `${paper.subjectName} | ${paper.classLevel} (${paper.group})`
  );

  // Paper Summary Card
  doc.setFillColor(248, 250, 252);
  doc.roundedRect(14, y, pageWidth - 28, 22, 2.5, 2.5, 'F');
  doc.setDrawColor(203, 213, 225);
  doc.roundedRect(14, y, pageWidth - 28, 22, 2.5, 2.5, 'S');

  const passedCount = rows.filter((r) => r.passed).length;
  const avgPct =
    rows.length > 0
      ? rows.reduce((s, r) => s + (r.maxMarks > 0 ? (r.obtainedMarks / r.maxMarks) * 100 : 0), 0) /
        rows.length
      : 0;

  doc.setFont('helvetica', 'bold');
  doc.setFontSize(10.5);
  doc.setTextColor(15, 23, 42);
  doc.text(`${paper.title} (${paper.examType || 'Test'}) — ${paper.subjectName}`, 18, y + 8);
  doc.setFont('helvetica', 'normal');
  doc.setFontSize(8.8);
  doc.setTextColor(51, 65, 85);
  doc.text(
    `Date: ${paper.date}   |   Max Marks: ${maxM}   |   Pass Marks: ${passM}   |   Passed: ${passedCount}/${rows.length}   |   Class Avg: ${avgPct.toFixed(1)}%`,
    18,
    y + 15.5
  );
  y += 28;

  doc.setFillColor(10, 22, 46);
  doc.rect(14, y, pageWidth - 28, 8.5, 'F');
  doc.setFont('helvetica', 'bold');
  doc.setFontSize(8.5);
  doc.setTextColor(248, 250, 252);
  doc.text('Roll #', 17, y + 5.8);
  doc.text('Student Name', 42, y + 5.8);
  doc.text('Obtained', 132, y + 5.8, { align: 'right' });
  doc.text('%', 156, y + 5.8, { align: 'right' });
  doc.text('Grade', 174, y + 5.8, { align: 'right' });
  doc.text('Status', pageWidth - 17, y + 5.8, { align: 'right' });
  y += 9.5;

  for (const row of rows) {
    y = ensureSpace(doc, y, 8, branding, 'Test Result Sheet', paper.subjectName);
    const pct = row.maxMarks > 0 ? ((row.obtainedMarks / row.maxMarks) * 100).toFixed(1) : '0.0';
    doc.setFont('helvetica', 'normal');
    doc.setFontSize(8.5);
    doc.setTextColor(15, 23, 42);
    doc.text(row.student.rollNo || '-', 17, y + 5);
    doc.setFont('helvetica', 'bold');
    doc.text(row.student.name.slice(0, 34), 42, y + 5);
    doc.text(`${row.obtainedMarks} / ${row.maxMarks}`, 132, y + 5, { align: 'right' });
    doc.setFont('helvetica', 'normal');
    doc.text(`${pct}%`, 156, y + 5, { align: 'right' });
    doc.text(row.grade, 174, y + 5, { align: 'right' });
    doc.setFont('helvetica', 'bold');
    doc.setTextColor(row.passed ? 22 : 220, row.passed ? 163 : 38, row.passed ? 74 : 38);
    doc.text(row.passed ? 'PASS' : 'FAIL', pageWidth - 17, y + 5, { align: 'right' });
    doc.setDrawColor(226, 232, 240);
    doc.line(14, y + 7.2, pageWidth - 14, y + 7.2);
    y += 7.8;
  }

  const filename = `Test_Result_${safeFile(paper.subjectName)}_${safeFile(paper.date)}.pdf`;
  const whatsappText = [
    `*${branding.name || 'EMS'} — ${paper.title} Result*`,
    `Subject: *${paper.subjectName}* (${paper.classLevel})`,
    `Date: ${paper.date} · Max: ${maxM} · Pass: ${passM}`,
    `Passed: ${passedCount}/${rows.length} · Average: ${avgPct.toFixed(1)}%`,
  ].join('\n');

  return finalizePdf(doc, branding, filename, `${paper.subjectName} Result Sheet`, whatsappText, '');
}
