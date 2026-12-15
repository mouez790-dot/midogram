import { useEffect, useState, useCallback } from 'react';

export type AppThemeMode = 'SYSTEM' | 'LIGHT' | 'DARK';

export interface AppSettingsState {
  themeMode: AppThemeMode;
  showOnlineStatus: boolean;
  autoSaveStories: boolean;
  notifyLikesAndComments: boolean;
  notifyDirectMessages: boolean;
  highQualityUploads: boolean;
  preventChatScreenshots: boolean;
  mutedChatIds: string[];
}

const STORAGE_KEY = 'midogram_app_preferences_v1';

const DEFAULT_SETTINGS: AppSettingsState = {
  themeMode: 'SYSTEM',
  showOnlineStatus: true,
  autoSaveStories: true,
  notifyLikesAndComments: true,
  notifyDirectMessages: true,
  highQualityUploads: true,
  preventChatScreenshots: false,
  mutedChatIds: [],
};

export function loadSettings(): AppSettingsState {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return DEFAULT_SETTINGS;
    const parsed = JSON.parse(raw) as Partial<AppSettingsState>;
    return {
      themeMode:
        parsed.themeMode === 'LIGHT' || parsed.themeMode === 'DARK' || parsed.themeMode === 'SYSTEM'
          ? parsed.themeMode
          : 'SYSTEM',
      showOnlineStatus: parsed.showOnlineStatus ?? true,
      autoSaveStories: parsed.autoSaveStories ?? true,
      notifyLikesAndComments: parsed.notifyLikesAndComments ?? true,
      notifyDirectMessages: parsed.notifyDirectMessages ?? true,
      highQualityUploads: parsed.highQualityUploads ?? true,
      preventChatScreenshots: parsed.preventChatScreenshots ?? false,
      mutedChatIds: Array.isArray(parsed.mutedChatIds) ? parsed.mutedChatIds : [],
    };
  } catch {
    return DEFAULT_SETTINGS;
  }
}

function saveSettings(next: AppSettingsState) {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(next));
    window.dispatchEvent(new CustomEvent('midogram-prefs-updated', { detail: next }));
  } catch {
    // Ignore storage quota errors
  }
}

export function resolveIsDark(mode: AppThemeMode): boolean {
  if (mode === 'DARK') return true;
  if (mode === 'LIGHT') return false;
  return window.matchMedia?.('(prefers-color-scheme: dark)').matches ?? false;
}

export function useAppPreferences() {
  const [settings, setSettings] = useState<AppSettingsState>(() => loadSettings());

  useEffect(() => {
    const onCustom = (e: Event) => {
      const custom = e as CustomEvent<AppSettingsState>;
      if (custom.detail) setSettings(custom.detail);
    };
    const onStorage = () => setSettings(loadSettings());
    window.addEventListener('midogram-prefs-updated', onCustom);
    window.addEventListener('storage', onStorage);
    return () => {
      window.removeEventListener('midogram-prefs-updated', onCustom);
      window.removeEventListener('storage', onStorage);
    };
  }, []);

  useEffect(() => {
    const applyTheme = () => {
      const dark = resolveIsDark(settings.themeMode);
      document.documentElement.classList.toggle('dark', dark);
    };
    applyTheme();
    if (settings.themeMode === 'SYSTEM' && window.matchMedia) {
      const mql = window.matchMedia('(prefers-color-scheme: dark)');
      mql.addEventListener('change', applyTheme);
      return () => mql.removeEventListener('change', applyTheme);
    }
  }, [settings.themeMode]);

  const updateSettings = useCallback((patch: Partial<AppSettingsState>) => {
    setSettings((prev) => {
      const next = { ...prev, ...patch };
      saveSettings(next);
      return next;
    });
  }, []);

  const setChatMuted = useCallback((chatId: string, muted: boolean) => {
    setSettings((prev) => {
      const set = new Set(prev.mutedChatIds);
      if (muted) set.add(chatId);
      else set.delete(chatId);
      const next = { ...prev, mutedChatIds: Array.from(set) };
      saveSettings(next);
      return next;
    });
  }, []);

  return {
    settings,
    setThemeMode: (themeMode: AppThemeMode) => updateSettings({ themeMode }),
    setShowOnlineStatus: (showOnlineStatus: boolean) => updateSettings({ showOnlineStatus }),
    setAutoSaveStories: (autoSaveStories: boolean) => updateSettings({ autoSaveStories }),
    setNotifyLikesAndComments: (notifyLikesAndComments: boolean) =>
      updateSettings({ notifyLikesAndComments }),
    setNotifyDirectMessages: (notifyDirectMessages: boolean) =>
      updateSettings({ notifyDirectMessages }),
    setHighQualityUploads: (highQualityUploads: boolean) =>
      updateSettings({ highQualityUploads }),
    setPreventChatScreenshots: (preventChatScreenshots: boolean) =>
      updateSettings({ preventChatScreenshots }),
    setChatMuted,
  };
}
