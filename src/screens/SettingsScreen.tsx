import React, { useMemo, useState } from 'react';
import {
  ArrowRight,
  Bell,
  Bookmark,
  Camera,
  Check,
  Info,
  Crown,
  KeyRound,
  Lock,
  LogOut,
  Moon,
  Palette,
  Rocket,
  Shield,
  ShieldAlert,
  ShieldCheck,
  Sun,
  UserCheck,
  X,
} from 'lucide-react';
import { useSocial } from '../context/SocialContext';
import { useAppPreferences, type AppThemeMode } from '../services/preferences';
import type { UserProfile } from '../types/social';
import { encodeAvatarFileToBase64, formatRelativeArabicTime } from '../utils/media';
import { BadgeColorPickerSheet, UserAvatar, VerifiedBadge } from '../components/CommonComponents';
import { APP_ICON_OPTIONS, resolveAppIcon } from '../services/appIcon';
import { CURRENT_VERSION_CODE, CURRENT_VERSION_NAME } from '../config/version';
import { useForcedUpdateCheck } from '../services/appUpdate';

interface SettingsScreenProps {
  onBack: () => void;
  onOpenSavedPosts: () => void;
}

export const SettingsScreen: React.FC<SettingsScreenProps> = ({ onBack, onOpenSavedPosts }) => {
  const {
    personalProfile,
    currentProfile,
    activeAccountId,
    personalUserId,
    isDeveloper,
    hasPlusAccess,
    managedAccounts,
    developerUsersState,
    loginEventsState,
    isSubmitting,
    showToast,
    updateProfile,
    updateProfilePhoto,
    setPresenceOnline,
    unlockDeveloperMode,
    switchActingAccount,
    setUserVerified,
    setUserBanned,
    setUserPlus,
    setUserWalletBalance,
    setAppIcon,
    publishAppVersionConfig,
    signOut,
  } = useSocial();

  const {
    settings,
    setThemeMode,
    setShowOnlineStatus,
    setAutoSaveStories,
    setNotifyLikesAndComments,
    setNotifyDirectMessages,
    setHighQualityUploads,
    setPreventChatScreenshots,
  } = useAppPreferences();

  const [showAboutModal, setShowAboutModal] = useState(false);
  const [passcode, setPasscode] = useState('');
  const [passcodeError, setPasscodeError] = useState<string | null>(null);
  const [devTab, setDevTab] = useState<0 | 1 | 2>(0);
  const [badgePickerTarget, setBadgePickerTarget] = useState<UserProfile | null>(null);
  const [banTarget, setBanTarget] = useState<UserProfile | null>(null);
  const [releaseUrl, setReleaseUrl] = useState('');
  const [releaseMessage, setReleaseMessage] = useState('');
  const [publishingRelease, setPublishingRelease] = useState(false);
  const versionStatus = useForcedUpdateCheck();
  const [notifPerm, setNotifPerm] = useState<NotificationPermission>(
    typeof window !== 'undefined' && 'Notification' in window ? Notification.permission : 'denied'
  );

  const devUsers = developerUsersState.data || [];
  const onlineUsers = useMemo(() => devUsers.filter((u) => u.online), [devUsers]);
  const verifiedCount = useMemo(() => devUsers.filter((u) => u.verified).length, [devUsers]);
  const bannedCount = useMemo(() => devUsers.filter((u) => u.banned).length, [devUsers]);

  const handlePhotoUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    try {
      const encoded = await encodeAvatarFileToBase64(file);
      await updateProfilePhoto(encoded);
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'تعذر تحديث الصورة');
    }
  };

  const handleUnlockDeveloper = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!passcode.trim() || isSubmitting) return;
    setPasscodeError(null);
    const res = await unlockDeveloperMode(passcode);
    if (res.ok) {
      setPasscode('');
    } else {
      setPasscodeError(res.error || 'كلمة مرور غير صحيحة');
    }
  };

  const requestBrowserNotifications = async () => {
    if (!('Notification' in window)) return;
    try {
      const result = await Notification.requestPermission();
      setNotifPerm(result);
    } catch {
      // ignore
    }
  };

  return (
    <div className="min-h-full flex flex-col bg-[#FAFAFA] dark:bg-black">
      <header className="sticky top-0 z-20 bg-white/95 dark:bg-black/95 backdrop-blur border-b border-[#EFEFEF] dark:border-[#1F1F1F]">
        <div className="max-w-2xl mx-auto px-3 py-2 flex items-center gap-2">
          <button
            type="button"
            onClick={onBack}
            aria-label="رجوع"
            className="w-10 h-10 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
          >
            <ArrowRight className="w-5 h-5" />
          </button>
          <h1 className="text-lg font-extrabold">الإعدادات والخصوصية</h1>
        </div>
      </header>

      <main className="flex-1 w-full max-w-2xl mx-auto px-4 py-5 space-y-5 pb-12">
        {/* Account Card */}
        <section className="rounded-2xl bg-white dark:bg-[#121212] border border-[#EFEFEF] dark:border-[#242424] p-4 space-y-3">
          <div className="flex items-center gap-3.5">
            <label className="relative cursor-pointer shrink-0">
              <UserAvatar
                photoUrl={currentProfile.photoUrl}
                displayName={currentProfile.displayName}
                size={64}
              />
              <span className="absolute -bottom-1 -right-1 w-6 h-6 rounded-full bg-[#0095F6] text-white flex items-center justify-center border-2 border-white dark:border-[#121212]">
                <Camera className="w-3 h-3" />
              </span>
              <input type="file" accept="image/*" className="hidden" onChange={handlePhotoUpload} />
            </label>
            <div className="flex-1 min-w-0">
              <p className="text-base font-extrabold truncate flex items-center gap-1.5">
                <span className="truncate">{currentProfile.displayName}</span>
                {currentProfile.verified && (
                  <VerifiedBadge size={16} colorKey={currentProfile.verifiedColor} />
                )}
              </p>
              <p className="text-xs text-[#737373]">@{currentProfile.username}</p>
              {activeAccountId !== personalUserId && (
                <span className="inline-block mt-1 px-2 py-0.5 rounded-full bg-[#0095F6]/15 text-[#0095F6] text-[10px] font-bold">
                  حساب رسمي مُدار
                </span>
              )}
            </div>
          </div>

          <button
            type="button"
            onClick={onOpenSavedPosts}
            className="w-full px-3 py-2.5 rounded-xl bg-[#F5F5F5] dark:bg-[#1E1E1E] flex items-center justify-between text-sm font-bold cursor-pointer"
          >
            <span className="flex items-center gap-2.5">
              <Bookmark className="w-4 h-4 text-[#0095F6]" />
              <span>العناصر المحفوظة</span>
            </span>
            <span className="text-xs text-[#737373]">عرض</span>
          </button>

          <ToggleRow
            label="الظهور في الاكتشاف العام"
            description="السماح للآخرين بالعثور على حسابك في صفحة الاستكشاف"
            checked={currentProfile.discoverable}
            onChange={(checked) =>
              updateProfile({
                displayName: currentProfile.displayName,
                username: currentProfile.username,
                bio: currentProfile.bio || '',
                discoverable: checked,
              })
            }
          />
        </section>

        {/* Privacy Card */}
        <section className="rounded-2xl bg-white dark:bg-[#121212] border border-[#EFEFEF] dark:border-[#242424] p-4 space-y-3">
          <div className="flex items-center gap-2 text-sm font-extrabold">
            <Shield className="w-4 h-4 text-[#0095F6]" />
            <span>الخصوصية والحماية</span>
          </div>

          <ToggleRow
            label="حالة الاتصال (نشط الآن)"
            description="إظهار النقطة الخضراء لأصدقائك أثناء استخدام التطبيق"
            checked={settings.showOnlineStatus}
            onChange={(checked) => {
              setShowOnlineStatus(checked);
              setPresenceOnline(checked);
            }}
          />

          <ToggleRow
            label="حماية خصوصية المحادثات"
            description="إظهار شريط حماية الخصوصية داخل المحادثات المباشرة"
            checked={settings.preventChatScreenshots}
            onChange={(checked) => {
              setPreventChatScreenshots(checked);
              updateProfile({
                displayName: currentProfile.displayName,
                username: currentProfile.username,
                bio: currentProfile.bio || '',
                preventChatScreenshots: checked,
              });
            }}
          />

          <ToggleRow
            label="حفظ القصص تلقائياً في الأرشيف"
            description="الاحتفاظ بسجل لقصصك المنشورة"
            checked={settings.autoSaveStories}
            onChange={setAutoSaveStories}
          />
        </section>

        {/* Notifications Card */}
        <section className="rounded-2xl bg-white dark:bg-[#121212] border border-[#EFEFEF] dark:border-[#242424] p-4 space-y-3">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2 text-sm font-extrabold">
              <Bell className="w-4 h-4 text-[#DD2A7B]" />
              <span>الإشعارات</span>
            </div>
            {typeof window !== 'undefined' &&
              'Notification' in window &&
              notifPerm === 'default' && (
                <button
                  type="button"
                  onClick={requestBrowserNotifications}
                  className="px-3 py-1 rounded-lg bg-[#0095F6]/15 text-[#0095F6] text-xs font-bold cursor-pointer"
                >
                  تفعيل إشعارات المتصفح
                </button>
              )}
          </div>

          <ToggleRow
            label="الإعجابات والتعليقات"
            description="تنبيهات التفاعل على منشوراتك وقصصك"
            checked={settings.notifyLikesAndComments}
            onChange={setNotifyLikesAndComments}
          />

          <ToggleRow
            label="الرسائل المباشرة والمجموعات"
            description="تنبيهات الرسائل الواردة الجديدة"
            checked={settings.notifyDirectMessages}
            onChange={setNotifyDirectMessages}
          />
        </section>

        {/* Appearance Card */}
        <section className="rounded-2xl bg-white dark:bg-[#121212] border border-[#EFEFEF] dark:border-[#242424] p-4 space-y-3">
          <div className="flex items-center gap-2 text-sm font-extrabold">
            <Palette className="w-4 h-4 text-[#8134AF]" />
            <span>المظهر والجودة</span>
          </div>

          <div className="grid grid-cols-3 gap-2">
            {(
              [
                { mode: 'SYSTEM' as AppThemeMode, label: 'النظام', icon: Palette },
                { mode: 'LIGHT' as AppThemeMode, label: 'فاتح', icon: Sun },
                { mode: 'DARK' as AppThemeMode, label: 'داكن', icon: Moon },
              ] as const
            ).map((opt) => {
              const Icon = opt.icon;
              const active = settings.themeMode === opt.mode;
              return (
                <button
                  key={opt.mode}
                  type="button"
                  onClick={() => setThemeMode(opt.mode)}
                  className={`h-11 rounded-xl border text-xs font-bold flex items-center justify-center gap-1.5 cursor-pointer ${
                    active
                      ? 'border-[#0095F6] bg-[#0095F6]/10 text-[#0095F6]'
                      : 'border-[#DBDBDB] dark:border-[#262626]'
                  }`}
                >
                  <Icon className="w-4 h-4" />
                  <span>{opt.label}</span>
                </button>
              );
            })}
          </div>

          <ToggleRow
            label="رفع الصور بجودة عالية"
            description="الحفاظ على دقة أعلى عند ضغط ومشاركة الصور"
            checked={settings.highQualityUploads}
            onChange={setHighQualityUploads}
          />
        </section>

        {/* App Icon (Plus) */}
        <section className="rounded-2xl bg-white dark:bg-[#121212] border border-[#EFEFEF] dark:border-[#242424] p-4 space-y-3">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2 text-sm font-extrabold">
              <Crown className="w-4 h-4 text-[#F5C518]" />
              <span>تغيير أيقونة التطبيق</span>
            </div>
            <span className="px-2 py-0.5 rounded-full bg-[#F5C518]/15 text-[#B8860B] dark:text-[#F5C518] text-[10px] font-extrabold">
              {hasPlusAccess ? 'Plus مفعّل' : 'Plus'}
            </span>
          </div>
          <p className="text-xs text-[#737373] dark:text-[#A8A8A8]">
            {hasPlusAccess
              ? 'اختر شكل أيقونة midogram — يتغير الشعار داخل التطبيق وأيقونة التثبيت والمتصفح فوراً.'
              : 'هذه الميزة خاصة بمشتركي Plus. يمكنك شراؤها من المحفظة أو ترقية حسابك لتغيير أيقونة التطبيق.'}
          </p>
          <div className="grid grid-cols-4 gap-2">
            {APP_ICON_OPTIONS.map((opt) => {
              const selected =
                resolveAppIcon(hasPlusAccess ? personalProfile.appIcon : 'default').key ===
                opt.key;
              const locked = !hasPlusAccess && opt.key !== 'default';
              return (
                <button
                  key={opt.key}
                  type="button"
                  aria-label={`أيقونة ${opt.label}`}
                  onClick={() => {
                    if (!hasPlusAccess) {
                      showToast('تغيير الأيقونة ميزة Plus — اشترك من المحفظة أولاً');
                      return;
                    }
                    if (!selected) void setAppIcon(opt.key);
                  }}
                  className={`relative rounded-2xl border p-1.5 flex flex-col items-center gap-1 cursor-pointer ${
                    selected
                      ? 'border-[#0095F6] bg-[#0095F6]/10'
                      : 'border-[#DBDBDB] dark:border-[#262626]'
                  }`}
                >
                  <img
                    src={opt.src}
                    alt={opt.label}
                    className={`w-11 h-11 rounded-xl object-cover ${locked ? 'opacity-50' : ''}`}
                  />
                  <span className="text-[10px] font-bold">{opt.label}</span>
                  {locked && (
                    <span className="absolute top-1 left-1 w-4 h-4 rounded-full bg-black/60 text-white flex items-center justify-center">
                      <Lock className="w-2.5 h-2.5" />
                    </span>
                  )}
                  {selected && (
                    <span className="absolute top-1 right-1 w-4 h-4 rounded-full bg-[#0095F6] text-white flex items-center justify-center">
                      <Check className="w-2.5 h-2.5" />
                    </span>
                  )}
                </button>
              );
            })}
          </div>
        </section>

        {/* About */}
        <button
          type="button"
          onClick={() => setShowAboutModal(true)}
          className="w-full rounded-2xl bg-white dark:bg-[#121212] border border-[#EFEFEF] dark:border-[#242424] p-4 flex items-center justify-between text-sm font-bold cursor-pointer"
        >
          <span className="flex items-center gap-2.5">
            <Info className="w-4 h-4 text-[#0095F6]" />
            <span>حول midogram والمساعدة</span>
          </span>
          <span dir="ltr" className="text-xs text-[#737373]">
            v{CURRENT_VERSION_NAME} (#{CURRENT_VERSION_CODE})
          </span>
        </button>

        {/* Developer Mode */}
        <section className="rounded-2xl bg-white dark:bg-[#121212] border border-[#EFEFEF] dark:border-[#242424] p-4 space-y-4">
          <div className="flex items-center gap-2 text-sm font-extrabold">
            <KeyRound className="w-4 h-4 text-[#F58529]" />
            <span>قسم المطور والإدارة</span>
          </div>

          {!isDeveloper ? (
            <form onSubmit={handleUnlockDeveloper} className="space-y-2.5">
              <p className="text-xs text-[#737373] dark:text-[#A8A8A8]">
                أدخل رمز التحقق الخاص بالمطور للوصول إلى لوحة الإدارة وتوثيق الحسابات.
              </p>
              <div className="flex gap-2">
                <input
                  type="password"
                  value={passcode}
                  onChange={(e) => setPasscode(e.target.value)}
                  placeholder="رمز المطور..."
                  className="flex-1 h-10 px-3.5 rounded-xl bg-[#F5F5F5] dark:bg-[#1E1E1E] border border-[#DBDBDB] dark:border-[#262626] text-sm outline-none focus:border-[#0095F6]"
                />
                <button
                  type="submit"
                  disabled={!passcode.trim() || isSubmitting}
                  className="px-4 h-10 rounded-xl bg-[#0095F6] text-white text-xs font-bold disabled:opacity-50 cursor-pointer"
                >
                  تفعيل
                </button>
              </div>
              {passcodeError && <p className="text-xs text-[#FF3040] font-semibold">{passcodeError}</p>}
            </form>
          ) : (
            <div className="space-y-4">
              {/* Metrics */}
              <div className="grid grid-cols-4 gap-2 text-center">
                <MetricBox label="المستخدمون" value={devUsers.length} />
                <MetricBox label="متصلون" value={onlineUsers.length} color="text-[#1CD14F]" />
                <MetricBox label="موثقون" value={verifiedCount} color="text-[#0095F6]" />
                <MetricBox label="محظورون" value={bannedCount} color="text-[#FF3040]" />
              </div>

              {/* Developer Release / Force Update Control */}
              <div className="rounded-xl border border-[#0095F6]/30 bg-[#0095F6]/5 p-3 space-y-2.5">
                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-1.5 text-xs font-extrabold">
                    <Rocket className="w-4 h-4 text-[#0095F6]" />
                    <span>إطلاق التحديث وإلزام النسخ القديمة</span>
                  </div>
                  <span dir="ltr" className="text-[11px] font-bold text-[#0095F6]">
                    v{CURRENT_VERSION_NAME} (#{CURRENT_VERSION_CODE})
                  </span>
                </div>
                <p className="text-[11px] text-[#737373] dark:text-[#A8A8A8]">
                  الحد الأدنى المفعل حالياً في السيرفر:{' '}
                  {versionStatus.minVersionCode
                    ? `#${versionStatus.minVersionCode}${versionStatus.latestVersionName ? ` (v${versionStatus.latestVersionName})` : ''}`
                    : 'غير مضبوط بعد'}
                </p>
                <input
                  type="url"
                  value={releaseUrl}
                  onChange={(e) => setReleaseUrl(e.target.value)}
                  placeholder="رابط التحديث (اختياري، مثل رابط GitHub أو التطبيق)"
                  dir="ltr"
                  className="w-full h-9 px-3 rounded-lg bg-white dark:bg-[#1E1E1E] border border-[#DBDBDB] dark:border-[#262626] text-xs outline-none focus:border-[#0095F6]"
                />
                <input
                  type="text"
                  value={releaseMessage}
                  onChange={(e) => setReleaseMessage(e.target.value)}
                  placeholder="رسالة اختيارية تظهر على لافتة التحديث..."
                  className="w-full h-9 px-3 rounded-lg bg-white dark:bg-[#1E1E1E] border border-[#DBDBDB] dark:border-[#262626] text-xs outline-none focus:border-[#0095F6]"
                />
                <button
                  type="button"
                  disabled={publishingRelease}
                  onClick={async () => {
                    setPublishingRelease(true);
                    await publishAppVersionConfig({
                      minVersionCode: CURRENT_VERSION_CODE,
                      latestVersionCode: CURRENT_VERSION_CODE,
                      latestVersionName: CURRENT_VERSION_NAME,
                      updateUrl: releaseUrl,
                      message: releaseMessage,
                    });
                    setPublishingRelease(false);
                  }}
                  className="w-full h-9 rounded-lg bg-[#0095F6] text-white text-xs font-extrabold disabled:opacity-50 cursor-pointer"
                >
                  {publishingRelease
                    ? 'جاري النشر...'
                    : `إلزام الجميع بالتحديث إلى v${CURRENT_VERSION_NAME} (#${CURRENT_VERSION_CODE})`}
                </button>
              </div>

              {/* Managed Official Accounts Switcher */}
              <div className="space-y-2">
                <p className="text-xs font-bold text-[#737373]">التحكم بالحسابات الرسمية</p>
                <div className="space-y-1.5">
                  {[personalProfile, ...managedAccounts].map((acc) => {
                    const selected = acc.userId === activeAccountId;
                    return (
                      <button
                        key={acc.userId}
                        type="button"
                        onClick={() =>
                          switchActingAccount(
                            acc.userId === personalProfile.userId ? null : acc.userId,
                            `@${acc.username}`
                          )
                        }
                        className={`w-full flex items-center gap-2.5 p-2 rounded-xl border cursor-pointer ${
                          selected
                            ? 'border-[#0095F6] bg-[#0095F6]/10'
                            : 'border-[#DBDBDB] dark:border-[#262626]'
                        }`}
                      >
                        <UserAvatar
                          photoUrl={acc.photoUrl}
                          displayName={acc.displayName}
                          size={34}
                        />
                        <div className="flex-1 text-right min-w-0">
                          <p className="text-xs font-bold truncate flex items-center gap-1">
                            <span>{acc.displayName}</span>
                            {acc.verified && <VerifiedBadge size={13} colorKey={acc.verifiedColor} />}
                          </p>
                          <p className="text-[11px] text-[#737373]">@{acc.username}</p>
                        </div>
                        {selected && <Check className="w-4 h-4 text-[#0095F6]" />}
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* Dev Tabs */}
              <div className="grid grid-cols-3 gap-1 p-1 rounded-xl bg-[#F5F5F5] dark:bg-[#1E1E1E]">
                {[
                  { idx: 0 as const, label: 'الحسابات' },
                  { idx: 1 as const, label: `المتصلون (${onlineUsers.length})` },
                  { idx: 2 as const, label: 'سجل الدخول' },
                ].map((t) => (
                  <button
                    key={t.idx}
                    type="button"
                    onClick={() => setDevTab(t.idx)}
                    className={`h-8 rounded-lg text-xs font-bold cursor-pointer ${
                      devTab === t.idx
                        ? 'bg-white dark:bg-[#2A2A2A] shadow-xs'
                        : 'text-[#737373]'
                    }`}
                  >
                    {t.label}
                  </button>
                ))}
              </div>

              {devTab === 0 && (
                <div className="space-y-2 max-h-72 overflow-y-auto">
                  {devUsers.map((u) => (
                    <div
                      key={u.userId}
                      className="flex items-center justify-between gap-2 p-2 rounded-xl bg-[#FAFAFA] dark:bg-[#1A1A1A]"
                    >
                      <div className="flex items-center gap-2 min-w-0">
                        <UserAvatar
                          photoUrl={u.photoUrl}
                          displayName={u.displayName}
                          size={36}
                          isOnline={u.online}
                        />
                        <div className="min-w-0">
                          <p className="text-xs font-bold truncate flex items-center gap-1">
                            <span className="truncate">{u.displayName}</span>
                            {u.verified && <VerifiedBadge size={12} colorKey={u.verifiedColor} />}
                          </p>
                          <p className="text-[11px] text-[#737373] truncate">
                            @{u.username} · ${(u.walletBalance ?? 0).toLocaleString('en-US')}
                          </p>
                        </div>
                      </div>
                      <div className="flex items-center gap-1 flex-wrap justify-end shrink-0">
                        <button
                          type="button"
                          onClick={() =>
                            void setUserWalletBalance(u.userId, (u.walletBalance ?? 0) + 500)
                          }
                          className="px-2 py-1 rounded-lg bg-[#10B981]/15 text-[#10B981] text-[11px] font-bold cursor-pointer"
                        >
                          +500$
                        </button>
                        <button
                          type="button"
                          onClick={() => setUserPlus(u.userId, !u.plus)}
                          className={`px-2.5 py-1 rounded-lg text-[11px] font-bold cursor-pointer ${
                            u.plus
                              ? 'bg-[#F5C518]/20 text-[#B8860B] dark:text-[#F5C518]'
                              : 'bg-[#F5F5F5] dark:bg-[#1E1E1E] text-[#737373]'
                          }`}
                        >
                          {u.plus ? 'Plus ✓' : 'Plus'}
                        </button>
                        <button
                          type="button"
                          onClick={() => setBadgePickerTarget(u)}
                          className="px-2.5 py-1 rounded-lg bg-[#0095F6]/15 text-[#0095F6] text-[11px] font-bold cursor-pointer"
                        >
                          التوثيق
                        </button>
                        {u.userId !== personalUserId && (
                          <button
                            type="button"
                            onClick={() => setBanTarget(u)}
                            className={`px-2.5 py-1 rounded-lg text-[11px] font-bold cursor-pointer ${
                              u.banned
                                ? 'bg-[#1CD14F]/15 text-[#10B981]'
                                : 'bg-[#FF3040]/15 text-[#FF3040]'
                            }`}
                          >
                            {u.banned ? 'رفع الحظر' : 'حظر'}
                          </button>
                        )}
                      </div>
                    </div>
                  ))}
                </div>
              )}

              {devTab === 1 && (
                <div className="space-y-2 max-h-72 overflow-y-auto">
                  {onlineUsers.length === 0 ? (
                    <p className="text-center text-xs text-[#737373] py-6">
                      لا يوجد مستخدمون متصلون حالياً
                    </p>
                  ) : (
                    onlineUsers.map((u) => (
                      <div
                        key={u.userId}
                        className="flex items-center gap-2.5 p-2 rounded-xl bg-[#FAFAFA] dark:bg-[#1A1A1A]"
                      >
                        <UserAvatar
                          photoUrl={u.photoUrl}
                          displayName={u.displayName}
                          size={36}
                          isOnline
                        />
                        <div className="flex-1 min-w-0">
                          <p className="text-xs font-bold truncate flex items-center gap-1">
                            <UserCheck className="w-3.5 h-3.5 text-[#1CD14F]" />
                            <span className="truncate">{u.displayName}</span>
                            {u.verified && <VerifiedBadge size={12} colorKey={u.verifiedColor} />}
                          </p>
                          <p className="text-[11px] text-[#737373] truncate">@{u.username}</p>
                        </div>
                      </div>
                    ))
                  )}
                </div>
              )}

              {devTab === 2 && (
                <div className="space-y-2 max-h-72 overflow-y-auto">
                  {(loginEventsState.data || []).map((ev) => (
                    <div
                      key={ev.id}
                      className="flex items-center justify-between gap-2 p-2 rounded-xl bg-[#FAFAFA] dark:bg-[#1A1A1A]"
                    >
                      <div className="flex items-center gap-2 min-w-0">
                        <UserAvatar
                          photoUrl={ev.photoUrl}
                          displayName={ev.displayName}
                          size={34}
                        />
                        <div className="min-w-0">
                          <p className="text-xs font-bold truncate">{ev.displayName}</p>
                          <p className="text-[11px] text-[#737373] truncate">@{ev.username}</p>
                        </div>
                      </div>
                      <span className="text-[11px] text-[#737373] shrink-0">
                        {formatRelativeArabicTime(ev.createdAt)}
                      </span>
                    </div>
                  ))}
                </div>
              )}
            </div>
          )}
        </section>

        {/* Sign Out */}
        <button
          type="button"
          onClick={signOut}
          className="w-full h-12 rounded-2xl border border-[#FF3040]/40 text-[#FF3040] font-bold text-sm flex items-center justify-center gap-2 hover:bg-[#FF3040]/10 cursor-pointer"
        >
          <LogOut className="w-4 h-4" />
          <span>تسجيل الخروج</span>
        </button>
      </main>

      {showAboutModal && (
        <div
          className="fixed inset-0 z-50 bg-black/60 flex items-center justify-center p-4"
          onClick={() => setShowAboutModal(false)}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-sm rounded-2xl bg-white dark:bg-[#121212] border border-[#DBDBDB] dark:border-[#262626] p-5 space-y-3"
          >
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-bold">حول midogram</h3>
              <button
                type="button"
                onClick={() => setShowAboutModal(false)}
                className="w-8 h-8 rounded-full flex items-center justify-center cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>
            <p className="text-sm text-[#737373] dark:text-[#A8A8A8] leading-relaxed">
              منصة تواصل اجتماعي عربية لمشاركة الصور، الريلز، القصص، البث المباشر، والمحادثات الفورية والخاصة مع الأصدقاء.
            </p>
          </div>
        </div>
      )}

      {banTarget && (
        <div
          className="fixed inset-0 z-50 bg-black/60 flex items-center justify-center p-4"
          onClick={() => setBanTarget(null)}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-sm rounded-2xl bg-white dark:bg-[#121212] border border-[#DBDBDB] dark:border-[#262626] p-5 space-y-4"
          >
            <h3 className="text-base font-bold">
              {banTarget.banned
                ? `رفع الحظر عن ${banTarget.displayName} (@${banTarget.username})؟`
                : `حظر ${banTarget.displayName} (@${banTarget.username}) من التطبيق؟`}
            </h3>
            <p className="text-sm text-[#737373] dark:text-[#A8A8A8]">
              {banTarget.banned
                ? 'سيستطيع هذا الحساب استعمال التطبيق من جديد.'
                : 'سيُمنع هذا الحساب من استعمال التطبيق (لا فيد، لا نشر، لا رسائل). الحظر قابل للتراجع ولا يحذف بياناته.'}
            </p>
            <div className="flex gap-2">
              <button
                type="button"
                onClick={() => setBanTarget(null)}
                className="flex-1 h-10 rounded-xl bg-[#EFEFEF] dark:bg-[#262626] text-sm font-bold cursor-pointer"
              >
                إلغاء
              </button>
              <button
                type="button"
                onClick={async () => {
                  const target = banTarget;
                  setBanTarget(null);
                  await setUserBanned(target.userId, !target.banned);
                }}
                className={`flex-1 h-10 rounded-xl text-white text-sm font-bold cursor-pointer ${
                  banTarget.banned ? 'bg-[#10B981]' : 'bg-[#FF3040]'
                }`}
              >
                {banTarget.banned ? 'رفع الحظر' : 'تنفيذ الحظر'}
              </button>
            </div>
          </div>
        </div>
      )}

      {badgePickerTarget && (
        <BadgeColorPickerSheet
          targetDisplayName={badgePickerTarget.displayName}
          isCurrentlyVerified={badgePickerTarget.verified}
          currentColorKey={badgePickerTarget.verifiedColor}
          onSelectBadgeColor={async (style) => {
            await setUserVerified(badgePickerTarget.userId, true, style.key);
            setBadgePickerTarget(null);
          }}
          onRemoveVerification={async () => {
            await setUserVerified(badgePickerTarget.userId, false, null);
            setBadgePickerTarget(null);
          }}
          onDismiss={() => setBadgePickerTarget(null)}
        />
      )}
    </div>
  );
};

const ToggleRow: React.FC<{
  label: string;
  description: string;
  checked: boolean;
  onChange: (next: boolean) => void;
}> = ({ label, description, checked, onChange }) => (
  <div className="flex items-center justify-between gap-3 py-1">
    <div className="min-w-0">
      <p className="text-sm font-bold">{label}</p>
      <p className="text-xs text-[#737373] dark:text-[#A8A8A8]">{description}</p>
    </div>
    <button
      type="button"
      role="switch"
      aria-checked={checked}
      onClick={() => onChange(!checked)}
      className={`w-12 h-7 rounded-full p-1 transition-colors shrink-0 cursor-pointer flex items-center ${
        checked ? 'bg-[#0095F6] justify-end' : 'bg-[#DBDBDB] dark:bg-[#333333] justify-start'
      }`}
    >
      <span className="w-5 h-5 rounded-full bg-white shadow" />
    </button>
  </div>
);

const MetricBox: React.FC<{ label: string; value: number; color?: string }> = ({
  label,
  value,
  color = '',
}) => (
  <div className="p-2 rounded-xl bg-[#F5F5F5] dark:bg-[#1E1E1E]">
    <p className={`text-base font-extrabold ${color}`}>{value}</p>
    <p className="text-[10px] text-[#737373]">{label}</p>
  </div>
);
