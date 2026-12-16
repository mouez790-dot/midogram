import { useEffect, useState } from 'react';

// أيقونة التطبيق القابلة للتغيير — ميزة Plus.
// في نسخة الويب الحالية يبدّل هذا الاختيار favicon وapple-touch-icon
// وأيقونات الـ Web App Manifest ديناميكيًا (تظهر عند تثبيت التطبيق من
// المتصفح على الشاشة الرئيسية)، كما يتحدث شعار التطبيق داخل الواجهة مباشرة.

export interface AppIconOption {
  key: string;
  label: string;
  src: string;
  type: string;
}

export const APP_ICON_OPTIONS: AppIconOption[] = [
  { key: 'default', label: 'الأصلية', src: '/assets/midogram_icon_fg.png', type: 'image/png' },
  { key: 'gold', label: 'ذهبي', src: '/icons/icon-gold.svg', type: 'image/svg+xml' },
  { key: 'midnight', label: 'ليلي', src: '/icons/icon-midnight.svg', type: 'image/svg+xml' },
  { key: 'rose', label: 'وردي', src: '/icons/icon-rose.svg', type: 'image/svg+xml' },
  { key: 'mint', label: 'نعناعي', src: '/icons/icon-mint.svg', type: 'image/svg+xml' },
  { key: 'sunset', label: 'غروب', src: '/icons/icon-sunset.svg', type: 'image/svg+xml' },
  { key: 'royal', label: 'ملكي', src: '/icons/icon-royal.svg', type: 'image/svg+xml' },
  { key: 'neon', label: 'نيون', src: '/icons/icon-neon.svg', type: 'image/svg+xml' },
];

const STORAGE_KEY = 'midogram-app-icon';
const ICON_CHANGE_EVENT = 'midogram-app-icon-changed';

export function resolveAppIcon(key: string | null | undefined): AppIconOption {
  return APP_ICON_OPTIONS.find((o) => o.key === key) ?? APP_ICON_OPTIONS[0];
}

export function getCachedAppIconKey(): string {
  try {
    return localStorage.getItem(STORAGE_KEY) || 'default';
  } catch {
    return 'default';
  }
}

function setLink(rel: string, href: string, type?: string): void {
  let link = document.querySelector<HTMLLinkElement>(`link[rel="${rel}"]`);
  if (!link) {
    link = document.createElement('link');
    link.rel = rel;
    document.head.appendChild(link);
  }
  if (type) link.type = type;
  link.href = href;
}

let manifestObjectUrl: string | null = null;

export function applyAppIcon(key: string | null | undefined): void {
  if (typeof document === 'undefined') return;
  const icon = resolveAppIcon(key);
  setLink('icon', icon.src, icon.type);
  setLink('apple-touch-icon', icon.src);
  // Manifest ديناميكي حتى يستعمل التثبيت من المتصفح الأيقونة المختارة.
  const manifest = {
    name: 'midogram',
    short_name: 'midogram',
    start_url: '/',
    display: 'standalone',
    background_color: '#000000',
    theme_color: '#000000',
    icons: [{ src: icon.src, sizes: 'any', type: icon.type, purpose: 'any' }],
  };
  if (manifestObjectUrl) URL.revokeObjectURL(manifestObjectUrl);
  manifestObjectUrl = URL.createObjectURL(
    new Blob([JSON.stringify(manifest)], { type: 'application/manifest+json' })
  );
  setLink('manifest', manifestObjectUrl);
  try {
    localStorage.setItem(STORAGE_KEY, icon.key);
  } catch {
    // التخزين المحلي غير متاح — الاختيار محفوظ في Firestore على أي حال.
  }
  window.dispatchEvent(new CustomEvent<string>(ICON_CHANGE_EVENT, { detail: icon.key }));
}

/** تطبيق الاختيار المحفوظ محليًا فورًا قبل تحميل البروفايل من Firestore. */
export function applyCachedAppIcon(): void {
  applyAppIcon(getCachedAppIconKey());
}

/** Hook تفاعلي يرجع الأيقونة النشطة حاليًا ويتحدث تلقائيًا عند تغييرها. */
export function useActiveAppIcon(): AppIconOption {
  const [iconKey, setIconKey] = useState<string>(() => getCachedAppIconKey());

  useEffect(() => {
    const onIconChanged = (ev: Event) => {
      const custom = ev as CustomEvent<string>;
      setIconKey(custom.detail || getCachedAppIconKey());
    };
    window.addEventListener(ICON_CHANGE_EVENT, onIconChanged);
    return () => window.removeEventListener(ICON_CHANGE_EVENT, onIconChanged);
  }, []);

  return resolveAppIcon(iconKey);
}
