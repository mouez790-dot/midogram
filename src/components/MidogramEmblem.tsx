import React, { useEffect, useState } from 'react';
import { useActiveAppIcon } from '../services/appIcon';

export const MidogramAnimatedEmblem: React.FC<{ size?: number; className?: string }> = ({
  size = 96,
  className = '',
}) => {
  const activeIcon = useActiveAppIcon();
  return (
    <div
      className={`relative inline-flex items-center justify-center ${className}`}
      style={{ width: size * 1.45, height: size * 1.45 }}
    >
      <div
        className="animate-halo absolute inset-0 rounded-full blur-xl opacity-80"
        style={{
          background:
            'radial-gradient(circle, rgba(221,42,123,0.28) 0%, rgba(129,52,175,0.20) 45%, rgba(0,149,246,0.06) 75%, transparent 100%)',
        }}
      />
      <div
        className="animate-levitate relative overflow-hidden shadow-2xl border border-white/25 bg-[#111111]"
        style={{
          width: size,
          height: size,
          borderRadius: Math.round(size * 0.28),
        }}
      >
        <img
          src={activeIcon.src}
          alt="midogram"
          className="w-full h-full object-cover"
        />
      </div>
    </div>
  );
};

export const MidogramHelloSplashOverlay: React.FC<{ onFinished: () => void }> = ({
  onFinished,
}) => {
  const [revealProgress, setRevealProgress] = useState(0);
  const [fadingOut, setFadingOut] = useState(false);

  useEffect(() => {
    const start = performance.now();
    let rafId = 0;
    const drawDuration = 1700;

    const tick = (now: number) => {
      const elapsed = now - start;
      const t = Math.min(1, elapsed / drawDuration);
      setRevealProgress(t);
      if (t < 1) {
        rafId = requestAnimationFrame(tick);
      } else {
        setTimeout(() => setFadingOut(true), 220);
        setTimeout(() => onFinished(), 560);
      }
    };
    rafId = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(rafId);
  }, [onFinished]);

  return (
    <div
      onClick={onFinished}
      className={`fixed inset-0 z-50 flex flex-col items-center justify-center bg-white dark:bg-black transition-opacity duration-300 select-none ${
        fadingOut ? 'opacity-0 pointer-events-none' : 'opacity-100'
      }`}
    >
      <div className="relative flex items-center justify-center px-6">
        <div
          className="overflow-hidden transition-none"
          style={{
            clipPath: `inset(0 ${(1 - revealProgress) * 100}% 0 0)`,
          }}
        >
          <span
            dir="ltr"
            className="font-brand text-6xl sm:text-7xl tracking-tight bg-gradient-to-r from-[#F58529] via-[#DD2A7B] to-[#8134AF] bg-clip-text text-transparent inline-block py-3 px-2"
          >
            midogram
          </span>
        </div>
      </div>
      <p className="mt-3 text-xs text-[#737373] dark:text-[#A8A8A8] tracking-wide">
        شارك لحظاتك مع العالم
      </p>
    </div>
  );
};
