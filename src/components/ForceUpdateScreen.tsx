import React from 'react';
import { Download } from 'lucide-react';
import { MidogramAnimatedEmblem } from './MidogramEmblem';
import { CURRENT_VERSION_NAME } from '../config/version';

interface ForceUpdateScreenProps {
  /** رابط تثبيت الإصدار الجديد؛ إذا كان فارغًا يُعاد تحميل الصفحة كحل احتياطي. */
  updateUrl: string;
  /** رسالة اختيارية من المطوّر تحلّ محل نص الشرح الافتراضي. */
  message?: string;
}

export const ForceUpdateScreen: React.FC<ForceUpdateScreenProps> = ({
  updateUrl,
  message,
}) => {
  const handleInstallUpdate = () => {
    if (updateUrl) {
      window.open(updateUrl, '_blank', 'noopener,noreferrer');
    } else {
      window.location.reload();
    }
  };

  return (
    <div
      dir="rtl"
      className="min-h-[100dvh] flex items-center justify-center bg-white dark:bg-black text-[#111111] dark:text-[#F5F5F5] p-6"
    >
      <div className="max-w-sm w-full text-center space-y-5">
        <MidogramAnimatedEmblem size={88} className="mx-auto" />

        <h1 className="text-2xl font-extrabold">يرجى التحديث للمتابعة</h1>

        <p className="text-sm leading-relaxed text-[#737373] dark:text-[#A8A8A8]">
          {message ||
            'هذا الإصدار من midogram أصبح قديمًا ولم يعد مدعومًا. ثبّت أحدث إصدار للمتابعة والاستمتاع بآخر المميزات والإصلاحات.'}
        </p>

        <button
          type="button"
          onClick={handleInstallUpdate}
          className="w-full h-12 rounded-xl bg-[#0095F6] hover:bg-[#1877F2] active:opacity-90 transition text-white text-sm font-bold flex items-center justify-center gap-2 cursor-pointer"
        >
          <Download className="w-4 h-4" />
          <span>تثبيت التحديث</span>
        </button>

        <p dir="ltr" className="text-xs text-[#737373] dark:text-[#A8A8A8]">
          midogram v{CURRENT_VERSION_NAME}
        </p>
      </div>
    </div>
  );
};

export default ForceUpdateScreen;
