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
      <div className="glass-strong flex h-[92vh] w-full max-w-2xl flex-col overflow-hidden rounded-t-[20px] sm:h-[88vh] sm:rounded-[20px]">
        <div className="flex items-center justify-between gap-3 px-5 py-4">
          <div className="min-w-0 flex-1 text-start">
            <h2 className="type-section truncate text-[var(--text)]">
              {pdf.title}
            </h2>
            <p className="type-label truncate font-mono-data text-[var(--muted)]">{pdf.filename}</p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close PDF preview"
            className="pressable grid h-10 w-10 shrink-0 place-items-center rounded-[12px] text-[var(--muted)] hover:text-[var(--text)]"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="ems-divider" />

        <div className="flex-1 bg-[var(--bg)] p-2 sm:p-3">
          {blobUrl ? (
            <iframe
              src={blobUrl}
              title={pdf.title}
              className="h-full w-full rounded-[12px] border border-[var(--border-subtle)] bg-white"
            />
          ) : null}
        </div>

        {statusNote && (
          <>
            <div className="ems-divider" />
            <div className="px-4 py-2 text-start text-xs font-medium text-[var(--accent)]">
              {statusNote}
            </div>
          </>
        )}

        <div className="ems-divider" />

        <div className="grid grid-cols-3 gap-2 p-4 pb-[max(16px,env(safe-area-inset-bottom))]">
          <button
            type="button"
            onClick={handleDownload}
            className="ems-subtle pressable type-label flex min-h-[46px] items-center justify-center gap-1.5 rounded-[12px] border border-[var(--border)] px-2 text-[var(--text)] whitespace-nowrap sm:px-3"
          >
            <Download className="h-4 w-4 shrink-0" />
            <span>Save PDF</span>
          </button>
          <button
            type="button"
            onClick={handlePrint}
            className="ems-subtle pressable type-label flex min-h-[46px] items-center justify-center gap-1.5 rounded-[12px] border border-[var(--border)] px-2 text-[var(--text)] whitespace-nowrap sm:px-3"
          >
            <Printer className="h-4 w-4 shrink-0" />
            <span>Print</span>
          </button>
          <button
            type="button"
            onClick={handleWhatsAppShare}
            className="glass-cta pressable type-label flex min-h-[46px] items-center justify-center gap-1.5 rounded-[12px] px-2 font-bold whitespace-nowrap sm:px-3"
          >
            <Share2 className="h-4 w-4 shrink-0" />
            <span>WhatsApp</span>
          </button>
        </div>
      </div>
    </div>
  );
};
