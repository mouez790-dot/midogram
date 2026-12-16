import { useEffect, useState } from 'react';
import { doc, getDoc } from 'firebase/firestore';
import { db } from '../firebase';
import { CURRENT_VERSION_CODE } from '../config/version';

export interface AppUpdateStatus {
  /** true فقط عندما يكون إصدار التطبيق أقدم من minVersionCode في Firestore. */
  updateRequired: boolean;
  /** رابط تثبيت/تحميل الإصدار الجديد (قد يكون فارغًا). */
  updateUrl: string;
  /** رسالة اختيارية من المطوّر تُعرض على شاشة التحديث. */
  message?: string;
  /** أحدث رقم إصدار معروف، أو null إذا لم يُقرأ. */
  latestVersionCode: number | null;
}

const FAIL_OPEN: AppUpdateStatus = {
  updateRequired: false,
  updateUrl: '',
  latestVersionCode: null,
};

function isValidVersionCode(value: unknown): value is number {
  return typeof value === 'number' && Number.isFinite(value) && value >= 0;
}

/**
 * يقرأ مستند appConfig/version من Firestore ويقرّر إن كان التحديث إجباريًا.
 *
 * Fail-open: إذا كان المستند مفقودًا، أو الحقول غير صالحة، أو فشلت القراءة
 * (انقطاع الشبكة / قواعد الأمان)، يُرجَع updateRequired=false حتى لا يُقفل
 * التطبيق على أي مستخدم بالخطأ.
 */
export async function checkForForcedUpdate(): Promise<AppUpdateStatus> {
  try {
    const snapshot = await getDoc(doc(db, 'appConfig', 'version'));
    if (!snapshot.exists()) {
      return FAIL_OPEN;
    }

    const data = snapshot.data();
    const minVersionCode = data?.minVersionCode;
    if (!isValidVersionCode(minVersionCode)) {
      return FAIL_OPEN;
    }

    const latestVersionCode = isValidVersionCode(data?.latestVersionCode)
      ? data.latestVersionCode
      : null;
    const updateUrl = typeof data?.updateUrl === 'string' ? data.updateUrl.trim() : '';
    const message =
      typeof data?.message === 'string' && data.message.trim().length > 0
        ? data.message.trim()
        : undefined;

    return {
      updateRequired: CURRENT_VERSION_CODE < minVersionCode,
      updateUrl,
      message,
      latestVersionCode,
    };
  } catch {
    return FAIL_OPEN;
  }
}

/**
 * Hook يفحص التحديث الإجباري عند بدء التطبيق دون حجب الواجهة:
 * تبدأ الحالة بـ updateRequired=false، ولا تتغيّر إلا إذا تأكدنا
 * من Firestore أن هذا الإصدار أقدم من الحد الأدنى المسموح.
 */
export function useForcedUpdateCheck(): AppUpdateStatus {
  const [status, setStatus] = useState<AppUpdateStatus>(FAIL_OPEN);

  useEffect(() => {
    let cancelled = false;
    checkForForcedUpdate().then((result) => {
      if (!cancelled) {
        setStatus(result);
      }
    });
    return () => {
      cancelled = true;
    };
  }, []);

  return status;
}
