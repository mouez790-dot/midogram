import React from 'react';
import { ArrowUpCircle, Download } from 'lucide-react';
import { MidogramAnimatedEmblem } from './MidogramEmblem';
import { CURRENT_VERSION_CODE, CURRENT_VERSION_NAME } from '../config/version';

interface ForceUpdateScreenProps {
  /** رابط تثبيت الإصدار الجديد؛ إذا كان فارغًا يُعاد تحميل الصفحة كحل احتياطي. */
  updateUrl: string;
  /** رسالة اختيارية من المطوّر تحلّ محل نص الشرح الافتراضي. */
  message?: string;
  /** اسم أحدث إصدار (مثل 1.1.1) إن وُجد. */
  latestVersionName?: string | null;
  /** رقم أحدث إصدار منشور في Firestore. */
  latestVersionCode?: number | null;
  /** أقل رقم إصدار مطلوب للعمل. */
  minVersionCode?: number | null;
}

export const ForceUpdateScreen: React.FC<ForceUpdateScreenProps> = ({
  updateUrl,
  message,
  latestVersionName,
  latestVersionCode,
  minVersionCode,
}) => {
  const handleInstallUpdate = () => {
    if (updateUrl) {
      window.open(updateUrl, '_blank', 'noopener,noreferrer');
    } else {
      window.location.reload();
    }
  };

  const targetCode = latestVersionCode ?? minVersionCode;

  return (
    <div
      dir="rtl"
      className="min-h-[100dvh] flex items-center justify-center bg-white dark:bg-black text-[#111111] dark:text-[#F5F5F5] p-6"
    >
      <div className="max-w-sm w-full text-center space-y-5">
        <MidogramAnimatedEmblem size={88} className="mx-auto" />

        <div className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-[#FF3040]/10 text-[#FF3040] text-xs font-extrabold">
          <ArrowUpCircle className="w-4 h-4" />
          <span>إصدار قديم — يتطلب التحديث</span>
        </div>

        <h1 className="text-2xl font-extrabold">يرجى التحديث للمتابعة</h1>

        <p className="text-sm leading-relaxed text-[#737373] dark:text-[#A8A8A8]">
          {message ||
            'أنت تستخدم إصدارًا قديمًا من midogram. يرجى التحديث إلى آخر إصدار لتتمكن من متابعة استخدام التطبيق والاستمتاع بالمميزات الجديدة.'}
        </p>

        {/* Version Comparison Card */}
        <div className="rounded-2xl border border-[#EFEFEF] dark:border-[#242424] bg-[#FAFAFA] dark:bg-[#121212] p-3.5 grid grid-cols-2 gap-3 text-center">
          <div className="space-y-0.5">
            <p className="text-[11px] text-[#737373] dark:text-[#A8A8A8]">إصدارك الحالي</p>
            <p dir="ltr" className="text-sm font-extrabold text-[#FF3040]">
              v{CURRENT_VERSION_NAME} (#{CURRENT_VERSION_CODE})
            </p>
          </div>
          <div className="space-y-0.5 border-r border-[#EFEFEF] dark:border-[#242424] pr-3">
            <p className="text-[11px] text-[#737373] dark:text-[#A8A8A8]">آخر إصدار</p>
            <p dir="ltr" className="text-sm font-extrabold text-[#0095F6]">
              {latestVersionName ? `v${latestVersionName}` : 'الأحدث'}
              {targetCode ? ` (#${targetCode})` : ''}
            </p>
          </div>
        </div>

        <button
          type="button"
          onClick={handleInstallUpdate}
          className="w-full h-12 rounded-xl bg-[#0095F6] hover:bg-[#1877F2] active:opacity-90 transition text-white text-sm font-bold flex items-center justify-center gap-2 cursor-pointer"
        >
          <Download className="w-4 h-4" />
          <span>التحديث إلى آخر إصدار</span>
        </button>

        <p dir="ltr" className="text-xs text-[#737373] dark:text-[#A8A8A8]">
          midogram v{CURRENT_VERSION_NAME}
        </p>
      </div>
    </div>
  );
};

export default ForceUpdateScreen;
