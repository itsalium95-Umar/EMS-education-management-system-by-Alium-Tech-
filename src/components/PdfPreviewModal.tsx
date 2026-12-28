import React, { useEffect, useState } from 'react';
import { Download, Printer, Share2, X } from 'lucide-react';
import { GeneratedPdf } from '../utils/pdfGenerator';
import { downloadBlob, sharePdfToWhatsApp } from '../utils/share';

interface PdfPreviewModalProps {
  pdf: GeneratedPdf | null;
  onClose: () => void;
}

export const PdfPreviewModal: React.FC<PdfPreviewModalProps> = ({ pdf, onClose }) => {
  const [blobUrl, setBlobUrl] = useState<string>('');
  const [statusNote, setStatusNote] = useState<string>('');

  useEffect(() => {
    if (!pdf) {
      setBlobUrl('');
      setStatusNote('');
      return;
    }
    const url = URL.createObjectURL(pdf.blob);
    setBlobUrl(url);
    return () => {
      URL.revokeObjectURL(url);
    };
  }, [pdf]);

  if (!pdf) return null;

  const handleDownload = () => {
    downloadBlob(pdf.blob, pdf.filename);
    setStatusNote(`Saved ${pdf.filename}`);
  };

  const handlePrint = () => {
    if (!blobUrl) return;
    const iframe = document.createElement('iframe');
    iframe.style.position = 'fixed';
    iframe.style.right = '0';
    iframe.style.bottom = '0';
    iframe.style.width = '0';
    iframe.style.height = '0';
    iframe.style.border = '0';
    iframe.src = blobUrl;
    document.body.appendChild(iframe);
    iframe.onload = () => {
      try {
        iframe.contentWindow?.focus();
        iframe.contentWindow?.print();
      } catch {
        downloadBlob(pdf.blob, pdf.filename);
      }
      setTimeout(() => {
        if (document.body.contains(iframe)) document.body.removeChild(iframe);
      }, 60000);
    };
  };

  const handleWhatsAppShare = async () => {
    const mode = await sharePdfToWhatsApp(
      pdf.blob,
      pdf.filename,
      pdf.phone,
      pdf.whatsappText
    );
    if (mode === 'whatsapp-fallback') {
      setStatusNote('PDF downloaded — attach the downloaded PDF in WhatsApp chat.');
    } else {
      setStatusNote('Share sheet opened.');
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-black/75 p-0 sm:items-center sm:p-4"
      role="dialog"
      aria-modal="true"
      aria-label={pdf.title}
    >
      <div className="glass-strong flex h-[92vh] w-full max-w-2xl flex-col overflow-hidden rounded-t-[24px] sm:h-[88vh] sm:rounded-[24px]">
        <div className="flex items-center justify-between gap-3 border-b border-[var(--border)] px-4 py-3">
          <div className="min-w-0">
            <h2 className="truncate text-sm font-bold text-[var(--text)]">{pdf.title}</h2>
            <p className="truncate font-mono-data text-xs text-[var(--muted)]">{pdf.filename}</p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close PDF preview"
            className="glass-card pressable grid h-10 w-10 shrink-0 place-items-center rounded-[12px] text-[var(--text)]"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="flex-1 bg-slate-900/60 p-2 sm:p-3">
          {blobUrl ? (
            <iframe
              src={blobUrl}
              title={pdf.title}
              className="h-full w-full rounded-[14px] border border-[var(--border)] bg-white"
            />
          ) : null}
        </div>

        {statusNote && (
          <div className="border-t border-[var(--border)] px-4 py-2 text-xs text-[var(--accent)]">
            {statusNote}
          </div>
        )}

        <div className="grid grid-cols-3 gap-2 border-t border-[var(--border)] p-3 pb-[max(14px,env(safe-area-inset-bottom))]">
          <button
            type="button"
            onClick={handleDownload}
            className="glass-card pressable flex min-h-[46px] items-center justify-center gap-1.5 rounded-[14px] px-2 text-[11.5px] font-semibold text-[var(--text)] whitespace-nowrap sm:px-3 sm:text-xs"
          >
            <Download className="h-4 w-4 shrink-0" />
            <span>Save PDF</span>
          </button>
          <button
            type="button"
            onClick={handlePrint}
            className="glass-card pressable flex min-h-[46px] items-center justify-center gap-1.5 rounded-[14px] px-2 text-[11.5px] font-semibold text-[var(--text)] whitespace-nowrap sm:px-3 sm:text-xs"
          >
            <Printer className="h-4 w-4 shrink-0" />
            <span>Print</span>
          </button>
          <button
            type="button"
            onClick={handleWhatsAppShare}
            className="glass-cta pressable flex min-h-[46px] items-center justify-center gap-1.5 rounded-[14px] px-2 text-[11.5px] font-bold whitespace-nowrap sm:px-3 sm:text-xs"
          >
            <Share2 className="h-4 w-4 shrink-0" />
            <span>WhatsApp</span>
          </button>
        </div>
      </div>
    </div>
  );
};
