import { useEffect, useState } from 'react';
import { doc, getDoc, onSnapshot } from 'firebase/firestore';
import { db } from '../firebase';
import { CURRENT_VERSION_CODE } from '../config/version';

export interface AppUpdateStatus {
  /** true فقط عندما يكون إصدار التطبيق أقدم من minVersionCode في Firestore. */
  updateRequired: boolean;
  /** رابط تثبيت/تحميل الإصدار الجديد (قد يكون فارغًا). */
  updateUrl: string;
  /** رسالة اختيارية من المطوّر تُعرض على شاشة التحديث. */
  message?: string;
  /** أقل رقم إصدار مسموح له بالعمل. */
  minVersionCode: number | null;
  /** أحدث رقم إصدار معروف، أو null إذا لم يُقرأ. */
  latestVersionCode: number | null;
  /** اسم أحدث إصدار (مثل 1.1.1) إن وُجد. */
  latestVersionName?: string | null;
}

const FAIL_OPEN: AppUpdateStatus = {
  updateRequired: false,
  updateUrl: '',
  minVersionCode: null,
  latestVersionCode: null,
  latestVersionName: null,
};

function isValidVersionCode(value: unknown): value is number {
  return typeof value === 'number' && Number.isFinite(value) && value >= 0;
}

export function parseVersionSnapshot(data: Record<string, unknown> | undefined): AppUpdateStatus {
  if (!data) return FAIL_OPEN;

  const minVersionCode = data.minVersionCode;
  if (!isValidVersionCode(minVersionCode)) {
    return FAIL_OPEN;
  }

  const latestVersionCode = isValidVersionCode(data.latestVersionCode)
    ? data.latestVersionCode
    : minVersionCode;
  const latestVersionName =
    typeof data.latestVersionName === 'string' && data.latestVersionName.trim().length > 0
      ? data.latestVersionName.trim()
      : null;
  const updateUrl = typeof data.updateUrl === 'string' ? data.updateUrl.trim() : '';
  const message =
    typeof data.message === 'string' && data.message.trim().length > 0
      ? data.message.trim()
      : undefined;

  return {
    updateRequired: CURRENT_VERSION_CODE < minVersionCode,
    updateUrl,
    message,
    minVersionCode,
    latestVersionCode,
    latestVersionName,
  };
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
    return parseVersionSnapshot(snapshot.data() as Record<string, unknown>);
  } catch {
    return FAIL_OPEN;
  }
}

/**
 * Hook يفحص التحديث الإجباري عند بدء التطبيق ويستمع لحظيًا لتحديثات appConfig/version:
 * تبدأ الحالة بـ updateRequired=false، وتظهر لافتة التحديث الإجباري فورًا بمجرد
 * نشر إصدار أحدث يتطلب التحديث.
 */
export function useForcedUpdateCheck(): AppUpdateStatus {
  const [status, setStatus] = useState<AppUpdateStatus>(FAIL_OPEN);

  useEffect(() => {
    let cancelled = false;
    const ref = doc(db, 'appConfig', 'version');

    const unsubscribe = onSnapshot(
      ref,
      (snapshot) => {
        if (cancelled) return;
        if (!snapshot.exists()) {
          setStatus(FAIL_OPEN);
          return;
        }
        setStatus(parseVersionSnapshot(snapshot.data() as Record<string, unknown>));
      },
      () => {
        if (!cancelled) setStatus(FAIL_OPEN);
      }
    );

    const runCheck = () => {
      checkForForcedUpdate().then((result) => {
        if (!cancelled) {
          setStatus(result);
        }
      });
    };
    const onVisibilityChange = () => {
      if (document.visibilityState === 'visible') {
        runCheck();
      }
    };
    document.addEventListener('visibilitychange', onVisibilityChange);
    return () => {
      cancelled = true;
      unsubscribe();
      document.removeEventListener('visibilitychange', onVisibilityChange);
    };
  }, []);

  return status;
}
