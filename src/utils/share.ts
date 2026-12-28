export function normalizePhoneForWhatsApp(rawPhone: string): string {
  const digits = rawPhone.replace(/[^\d+]/g, '');
  if (!digits) return '';
  if (digits.startsWith('+')) return digits.slice(1);
  if (digits.startsWith('00')) return digits.slice(2);
  // Common Pakistan local format 03xxxxxxxxx -> 923xxxxxxxxx
  if (digits.startsWith('0') && digits.length === 11) {
    return '92' + digits.slice(1);
  }
  return digits;
}

export function dialPhone(rawPhone: string): void {
  const cleaned = rawPhone.replace(/[^\d+]/g, '');
  if (!cleaned) return;
  const a = document.createElement('a');
  a.href = `tel:${cleaned}`;
  a.click();
}

export function openWhatsAppText(rawPhone: string, message: string): void {
  const waPhone = normalizePhoneForWhatsApp(rawPhone);
  const encoded = encodeURIComponent(message);
  const url = waPhone
    ? `https://wa.me/${waPhone}?text=${encoded}`
    : `https://wa.me/?text=${encoded}`;
  const a = document.createElement('a');
  a.href = url;
  a.target = '_blank';
  a.rel = 'noopener noreferrer';
  a.click();
}

export async function sharePdfToWhatsApp(
  blob: Blob,
  filename: string,
  phone: string,
  summaryMessage: string
): Promise<'native-share' | 'whatsapp-fallback'> {
  const file = new File([blob], filename, { type: 'application/pdf' });
  const nav = navigator as Navigator & {
    canShare?: (data: ShareData) => boolean;
  };

  if (typeof nav.share === 'function') {
    try {
      const shareData: ShareData = {
        title: filename.replace(/\.pdf$/i, ''),
        text: summaryMessage,
        files: [file],
      };
      if (!nav.canShare || nav.canShare(shareData)) {
        await nav.share(shareData);
        return 'native-share';
      }
    } catch (err) {
      if ((err as Error)?.name === 'AbortError') {
        return 'native-share';
      }
    }
  }

  // Fallback: download the PDF and open WhatsApp chat with pre-filled official summary
  downloadBlob(blob, filename);
  openWhatsAppText(phone, summaryMessage);
  return 'whatsapp-fallback';
}

export function downloadBlob(blob: Blob, filename: string): void {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  setTimeout(() => URL.revokeObjectURL(url), 4000);
}

export function compressImageFile(file: File, maxDim = 320): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => {
      const img = new Image();
      img.onload = () => {
        const scale = Math.min(1, maxDim / Math.max(img.width, img.height));
        const w = Math.max(1, Math.round(img.width * scale));
        const h = Math.max(1, Math.round(img.height * scale));
        const canvas = document.createElement('canvas');
        canvas.width = w;
        canvas.height = h;
        const ctx = canvas.getContext('2d');
        if (!ctx) {
          resolve(String(reader.result || ''));
          return;
        }
        ctx.drawImage(img, 0, 0, w, h);
        resolve(canvas.toDataURL('image/jpeg', 0.82));
      };
      img.onerror = () => reject(new Error('Could not decode selected image.'));
      img.src = String(reader.result || '');
    };
    reader.onerror = () => reject(new Error('Failed to read image file.'));
    reader.readAsDataURL(file);
  });
}
