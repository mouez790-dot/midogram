/**
 * إصدار التطبيق الحالي.
 *
 * عند نشر إصدار جديد:
 * 1. ارفع CURRENT_VERSION_CODE برقم واحد على الأقل (مثال: 1 ← 2).
 * 2. حدّث CURRENT_VERSION_NAME ونسخة package.json (مثال: '1.1.0').
 * 3. انشر البناء الجديد، ثم حدّث مستند appConfig/version في Firestore
 *    حتى تُجبَر الإصدارات القديمة على التحديث (انظر قسم «التحديث الإجباري» في README).
 */
export const CURRENT_VERSION_CODE = 3;
export const CURRENT_VERSION_NAME = '1.1.1';
