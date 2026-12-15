import { useEffect, useState } from 'react';
import { resolveAudioSrc } from '../utils/media';

type Listener = (key: string | null) => void;

class SharedAudioPlayer {
  private audio: HTMLAudioElement | null = null;
  private currentKey: string | null = null;
  private listeners = new Set<Listener>();

  subscribe(listener: Listener): () => void {
    this.listeners.add(listener);
    listener(this.currentKey);
    return () => {
      this.listeners.delete(listener);
    };
  }

  getPlayingKey(): string | null {
    return this.currentKey;
  }

  private notify() {
    this.listeners.forEach((l) => l(this.currentKey));
  }

  stop(): void {
    if (this.audio) {
      try {
        this.audio.pause();
        this.audio.src = '';
      } catch {
        // ignore
      }
      this.audio = null;
    }
    if (this.currentKey !== null) {
      this.currentKey = null;
      this.notify();
    }
  }

  togglePlay(key: string, audioBase64: string, looping = false): void {
    if (this.currentKey === key) {
      this.stop();
      return;
    }
    this.stop();
    const src = resolveAudioSrc(audioBase64);
    if (!src) return;

    const el = new Audio(src);
    el.loop = looping;
    el.onended = () => {
      if (!looping && this.currentKey === key) {
        this.currentKey = null;
        this.audio = null;
        this.notify();
      }
    };
    el.onerror = () => {
      if (this.currentKey === key) {
        this.currentKey = null;
        this.audio = null;
        this.notify();
      }
    };
    this.audio = el;
    this.currentKey = key;
    this.notify();
    el.play().catch(() => {
      if (this.currentKey === key) {
        this.currentKey = null;
        this.audio = null;
        this.notify();
      }
    });
  }
}

export const sharedAudioPlayer = new SharedAudioPlayer();

export function usePlayingAudioKey(): string | null {
  const [key, setKey] = useState<string | null>(() => sharedAudioPlayer.getPlayingKey());
  useEffect(() => sharedAudioPlayer.subscribe(setKey), []);
  return key;
}
