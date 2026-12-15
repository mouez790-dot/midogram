import { Timestamp } from 'firebase/firestore';

export function formatRelativeArabicTime(timestamp?: Timestamp | null): string {
  if (!timestamp) return 'الآن';
  const dateMs = timestamp.toDate().getTime();
  const diffSec = Math.max(0, Math.floor((Date.now() - dateMs) / 1000));
  if (diffSec < 60) return 'الآن';
  if (diffSec < 3600) return `منذ ${Math.floor(diffSec / 60)} د`;
  if (diffSec < 86400) return `منذ ${Math.floor(diffSec / 3600)} س`;
  return `منذ ${Math.floor(diffSec / 86400)} ي`;
}

export function formatExactArabicTimestamp(timestamp?: Timestamp | null): string {
  if (!timestamp) return 'الآن';
  const d = timestamp.toDate();
  const dd = String(d.getDate()).padStart(2, '0');
  const mm = String(d.getMonth() + 1).padStart(2, '0');
  const hh = String(d.getHours()).padStart(2, '0');
  const min = String(d.getMinutes()).padStart(2, '0');
  return `${dd}/${mm} ${hh}:${min}`;
}

export function resolveMediaSrc(raw?: string | null, mime = 'image/jpeg'): string | null {
  if (!raw || !raw.trim()) return null;
  const trimmed = raw.trim();
  if (trimmed.startsWith('http://') || trimmed.startsWith('https://') || trimmed.startsWith('data:')) {
    return trimmed;
  }
  return `data:${mime};base64,${trimmed}`;
}

export function resolveVideoSrc(raw?: string | null): string | null {
  return resolveMediaSrc(raw, 'video/mp4');
}

export function resolveAudioSrc(raw?: string | null): string | null {
  if (!raw || !raw.trim()) return null;
  const trimmed = raw.trim();
  if (trimmed.startsWith('http://') || trimmed.startsWith('https://') || trimmed.startsWith('data:')) {
    return trimmed;
  }
  return `data:audio/webm;base64,${trimmed}`;
}

export function isValidHexColor(hex?: string | null): boolean {
  if (!hex) return false;
  return /^#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?$/.test(hex.trim());
}

export function parseHexColor(hex?: string | null, fallback = '#DD2A7B'): string {
  return isValidHexColor(hex) ? hex!.trim() : fallback;
}

export function compressCanvasToJpegBase64(
  source: HTMLImageElement | HTMLCanvasElement | HTMLVideoElement,
  srcWidth: number,
  srcHeight: number,
  options?: {
    maxDimension?: number;
    initialQuality?: number;
    maxBase64Length?: number;
    wrapDataUri?: boolean;
  }
): string {
  const maxDim = options?.maxDimension ?? 960;
  const initialQuality = options?.initialQuality ?? 0.82;
  const maxLen = options?.maxBase64Length ?? 240_000;
  const wrapDataUri = options?.wrapDataUri ?? true;

  let width = srcWidth || 640;
  let height = srcHeight || 640;
  const maxSide = Math.max(width, height);
  if (maxSide > maxDim) {
    const scale = maxDim / maxSide;
    width = Math.max(1, Math.round(width * scale));
    height = Math.max(1, Math.round(height * scale));
  }

  const canvas = document.createElement('canvas');
  canvas.width = width;
  canvas.height = height;
  const ctx = canvas.getContext('2d');
  if (!ctx) {
    throw new Error('تعذر إنشاء سياق معالجة الصورة');
  }
  ctx.drawImage(source, 0, 0, width, height);

  let quality = initialQuality;
  let dataUri = canvas.toDataURL('image/jpeg', quality);
  let rawBase64 = dataUri.split(',')[1] || '';

  while ((wrapDataUri ? dataUri.length : rawBase64.length) > maxLen && quality > 0.3) {
    quality -= 0.1;
    dataUri = canvas.toDataURL('image/jpeg', quality);
    rawBase64 = dataUri.split(',')[1] || '';
  }

  while ((wrapDataUri ? dataUri.length : rawBase64.length) > maxLen && canvas.width > 120) {
    const nextW = Math.max(120, Math.round(canvas.width * 0.78));
    const nextH = Math.max(120, Math.round(canvas.height * 0.78));
    const shrinkCanvas = document.createElement('canvas');
    shrinkCanvas.width = nextW;
    shrinkCanvas.height = nextH;
    const sCtx = shrinkCanvas.getContext('2d');
    if (sCtx) {
      sCtx.drawImage(canvas, 0, 0, nextW, nextH);
      canvas.width = nextW;
      canvas.height = nextH;
      ctx.drawImage(shrinkCanvas, 0, 0);
      dataUri = canvas.toDataURL('image/jpeg', Math.max(quality, 0.35));
      rawBase64 = dataUri.split(',')[1] || '';
    } else {
      break;
    }
  }

  return wrapDataUri ? dataUri : rawBase64;
}

export async function encodeImageFileToBase64(
  file: File,
  options?: {
    maxDimension?: number;
    initialQuality?: number;
    maxBase64Length?: number;
    wrapDataUri?: boolean;
  }
): Promise<string> {
  const objectUrl = URL.createObjectURL(file);
  try {
    const img = await new Promise<HTMLImageElement>((resolve, reject) => {
      const el = new Image();
      el.onload = () => resolve(el);
      el.onerror = () => reject(new Error('تعذر قراءة ملف الصورة'));
      el.src = objectUrl;
    });
    return compressCanvasToJpegBase64(img, img.naturalWidth, img.naturalHeight, options);
  } finally {
    URL.revokeObjectURL(objectUrl);
  }
}

export async function encodeAvatarFileToBase64(file: File): Promise<string> {
  return encodeImageFileToBase64(file, {
    maxDimension: 420,
    initialQuality: 0.78,
    maxBase64Length: 110_000,
    wrapDataUri: true,
  });
}

export async function encodePhotoFileToBase64(file: File, highQuality = true): Promise<string> {
  return encodeImageFileToBase64(file, {
    maxDimension: highQuality ? 1080 : 840,
    initialQuality: highQuality ? 0.84 : 0.72,
    maxBase64Length: 240_000,
    wrapDataUri: true,
  });
}

export async function encodeVideoFileWithThumbnail(
  file: File
): Promise<{ videoBase64: string; thumbnailBase64: string | null }> {
  // Firestore rule enforces videoData.size() <= 920000 chars (~670KB binary)
  if (file.size > 670 * 1024) {
    throw new Error('حجم الفيديو يتجاوز الحد المسموح (670 كيلوبايت تقريباً). اختر فيديو أقصر.');
  }

  const buffer = await file.arrayBuffer();
  const bytes = new Uint8Array(buffer);
  let binary = '';
  const chunkSize = 0x8000;
  for (let i = 0; i < bytes.length; i += chunkSize) {
    binary += String.fromCharCode(...bytes.subarray(i, i + chunkSize));
  }
  const videoBase64 = btoa(binary);
  if (videoBase64.length > 915_000) {
    throw new Error('حجم الفيديو بعد الترميز يتجاوز الحد المسموح.');
  }

  let thumbnailBase64: string | null = null;
  const objectUrl = URL.createObjectURL(file);
  try {
    thumbnailBase64 = await new Promise<string | null>((resolve) => {
      const video = document.createElement('video');
      video.preload = 'metadata';
      video.muted = true;
      video.playsInline = true;
      video.onloadeddata = () => {
        try {
          video.currentTime = Math.min(0.2, video.duration || 0);
        } catch {
          resolve(null);
        }
      };
      video.onseeked = () => {
        try {
          const thumb = compressCanvasToJpegBase64(
            video,
            video.videoWidth || 480,
            video.videoHeight || 640,
            {
              maxDimension: 420,
              initialQuality: 0.65,
              maxBase64Length: 68_000,
              wrapDataUri: true,
            }
          );
          resolve(thumb);
        } catch {
          resolve(null);
        }
      };
      video.onerror = () => resolve(null);
      video.src = objectUrl;
      setTimeout(() => resolve(null), 2500);
    });
  } finally {
    URL.revokeObjectURL(objectUrl);
  }

  return { videoBase64, thumbnailBase64 };
}

export async function encodeAudioFileToBase64(
  file: File
): Promise<{ audioBase64: string; durationSec: number }> {
  if (file.size > 165 * 1024) {
    throw new Error('حجم الملف الصوتي يتجاوز الحد المسموح (165 كيلوبايت). اختر مقطعاً أقصر.');
  }
  const buffer = await file.arrayBuffer();
  const bytes = new Uint8Array(buffer);
  let binary = '';
  const chunkSize = 0x8000;
  for (let i = 0; i < bytes.length; i += chunkSize) {
    binary += String.fromCharCode(...bytes.subarray(i, i + chunkSize));
  }
  const mime = file.type || 'audio/mpeg';
  const audioBase64 = `data:${mime};base64,${btoa(binary)}`;
  if (audioBase64.length > 228_000) {
    throw new Error('المقطع الصوتي كبير جداً للمشاركة.');
  }
  return { audioBase64, durationSec: 15 };
}

export class WebVoiceRecorder {
  private mediaRecorder: MediaRecorder | null = null;
  private stream: MediaStream | null = null;
  private chunks: Blob[] = [];
  private startedAt = 0;

  async start(): Promise<void> {
    if (!navigator.mediaDevices?.getUserMedia) {
      throw new Error('الميكروفون غير مدعوم في هذا المتصفح');
    }
    this.stream = await navigator.mediaDevices.getUserMedia({ audio: true });
    this.chunks = [];
    const mimeType = MediaRecorder.isTypeSupported('audio/webm;codecs=opus')
      ? 'audio/webm;codecs=opus'
      : MediaRecorder.isTypeSupported('audio/webm')
        ? 'audio/webm'
        : '';
    this.mediaRecorder = mimeType
      ? new MediaRecorder(this.stream, { mimeType, audioBitsPerSecond: 24000 })
      : new MediaRecorder(this.stream);
    this.mediaRecorder.ondataavailable = (e) => {
      if (e.data.size > 0) this.chunks.push(e.data);
    };
    this.startedAt = Date.now();
    this.mediaRecorder.start(250);
  }

  stopAndDiscard(): void {
    try {
      if (this.mediaRecorder && this.mediaRecorder.state !== 'inactive') {
        this.mediaRecorder.stop();
      }
    } catch {
      // ignore
    }
    this.cleanupStream();
  }

  async stopAndEncode(): Promise<{ audioBase64: string; durationSec: number }> {
    const recorder = this.mediaRecorder;
    if (!recorder) throw new Error('لم يبدأ التسجيل');
    const durationSec = Math.max(1, Math.min(120, Math.round((Date.now() - this.startedAt) / 1000)));

    await new Promise<void>((resolve) => {
      recorder.onstop = () => resolve();
      if (recorder.state !== 'inactive') recorder.stop();
      else resolve();
    });

    this.cleanupStream();

    const blob = new Blob(this.chunks, { type: recorder.mimeType || 'audio/webm' });
    this.chunks = [];
    if (blob.size === 0) throw new Error('التسجيل فارغ');

    const dataUri = await new Promise<string>((resolve, reject) => {
      const reader = new FileReader();
      reader.onloadend = () => resolve(String(reader.result || ''));
      reader.onerror = () => reject(new Error('تعذر ترميز الصوت'));
      reader.readAsDataURL(blob);
    });

    if (dataUri.length > 228_000) {
      throw new Error('الرسالة الصوتية طويلة جداً. يرجى تسجيل رسالة أقصر.');
    }
    return { audioBase64: dataUri, durationSec };
  }

  private cleanupStream(): void {
    this.stream?.getTracks().forEach((t) => t.stop());
    this.stream = null;
    this.mediaRecorder = null;
  }
}

export function getInitialLetter(name?: string | null): string {
  const clean = name?.trim();
  if (!clean) return 'M';
  return clean.charAt(0).toUpperCase();
}

export function getAvatarPaletteColor(name?: string | null): string {
  const palette = ['#DD2A7B', '#0095F6', '#8134AF', '#F58529', '#10B981'];
  const str = name || 'M';
  let hash = 0;
  for (let i = 0; i < str.length; i++) {
    hash = (hash << 5) - hash + str.charCodeAt(i);
    hash |= 0;
  }
  return palette[Math.abs(hash) % palette.length];
}
