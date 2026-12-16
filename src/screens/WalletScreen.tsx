import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  Clock,
  Crown,
  Infinity as InfinityIcon,
  Send,
  Sparkles,
  TrendingUp,
  Wallet as WalletIcon,
} from 'lucide-react';
import { useSocial } from '../context/SocialContext';
import { UserAvatar, VerifiedBadge } from '../components/CommonComponents';

interface WalletScreenProps {
  onOpenSettings: () => void;
}

function formatRemainingTime(expiresAt: number, nowMs: number): string {
  const diff = Math.max(0, expiresAt - nowMs);
  const totalSec = Math.floor(diff / 1000);
  const days = Math.floor(totalSec / 86400);
  const hours = Math.floor((totalSec % 86400) / 3600);
  const mins = Math.floor((totalSec % 3600) / 60);
  const secs = totalSec % 60;
  if (days > 0) return `${days}ي ${hours}س`;
  if (hours > 0) return `${hours}س ${mins}د`;
  return `${mins}د ${secs}ث`;
}

export const WalletScreen: React.FC<WalletScreenProps> = ({ onOpenSettings }) => {
  const {
    personalProfile,
    personalUserId,
    isDeveloper,
    hasPlusAccess,
    developerUsersState,
    syncWalletEarnings,
    purchasePlusWithWallet,
    setUserWalletBalance,
    showToast,
  } = useSocial();

  const [pendingEarned, setPendingEarned] = useState(0);
  const [buyingPlan, setBuyingPlan] = useState<'1h' | '1w' | null>(null);
  const [nowMs, setNowMs] = useState(() => Date.now());
  const [giftAmountInput, setGiftAmountInput] = useState('500');
  const [searchUser, setSearchUser] = useState('');

  const pendingRef = useRef(0);
  const syncingRef = useRef(false);
  const initializedClaimRef = useRef(false);

  const savedBalance = Math.max(0, personalProfile.walletBalance ?? 0);
  const displayedBalance = savedBalance + pendingEarned;

  // تهيئة عداد $1/ثانية عند فتح المحفظة لأول مرة
  useEffect(() => {
    if (!personalProfile.userId || isDeveloper || initializedClaimRef.current) return;
    initializedClaimRef.current = true;
    void syncWalletEarnings(0);
  }, [personalProfile.userId, isDeveloper, syncWalletEarnings]);

  // عداد يزيد 1 دولار كل ثانية تلقائياً + مزامنة دورية مع Firestore كل 5 ثوانٍ
  useEffect(() => {
    if (!personalProfile.userId) return;

    const timer = window.setInterval(() => {
      setNowMs(Date.now());
      if (isDeveloper) return;

      pendingRef.current += 1;
      setPendingEarned(pendingRef.current);

      if (pendingRef.current >= 5 && !syncingRef.current) {
        const toSync = pendingRef.current;
        syncingRef.current = true;
        void syncWalletEarnings(toSync).finally(() => {
          pendingRef.current = Math.max(0, pendingRef.current - toSync);
          setPendingEarned(pendingRef.current);
          syncingRef.current = false;
        });
      }
    }, 1000);

    return () => {
      window.clearInterval(timer);
      if (!isDeveloper && pendingRef.current > 0) {
        const remaining = pendingRef.current;
        pendingRef.current = 0;
        void syncWalletEarnings(remaining);
      }
    };
  }, [personalProfile.userId, isDeveloper, syncWalletEarnings]);

  const handleBuyPlus = async (plan: '1h' | '1w') => {
    if (buyingPlan) return;
    if (isDeveloper) {
      showToast('أنت المطور ولديك جميع ميزات Plus مفعّلة دائماً مجاناً');
      return;
    }
    const cost = plan === '1h' ? 100 : 1000;
    if (displayedBalance < cost) {
      showToast(`رصيدك الحالي ${displayedBalance}$ — تحتاج إلى ${cost}$`);
      return;
    }

    setBuyingPlan(plan);
    try {
      if (pendingRef.current > 0) {
        const toFlush = pendingRef.current;
        pendingRef.current = 0;
        setPendingEarned(0);
        await syncWalletEarnings(toFlush);
      }
      await purchasePlusWithWallet(plan);
    } finally {
      setBuyingPlan(null);
    }
  };

  const devUsers = useMemo(() => {
    const list = developerUsersState.data || [];
    const q = searchUser.trim().toLowerCase();
    if (!q) return list;
    return list.filter(
      (u) =>
        u.displayName.toLowerCase().includes(q) ||
        u.username.toLowerCase().includes(q)
    );
  }, [developerUsersState.data, searchUser]);

  const activeTimedExpiry =
    personalProfile.plusActive &&
    typeof personalProfile.plusExpiresAt === 'number' &&
    personalProfile.plusExpiresAt > nowMs
      ? personalProfile.plusExpiresAt
      : null;

  return (
    <div className="min-h-full flex flex-col bg-[#FAFAFA] dark:bg-black">
      {/* Header */}
      <header className="sticky top-0 z-20 bg-white/95 dark:bg-black/95 backdrop-blur border-b border-[#EFEFEF] dark:border-[#1F1F1F]">
        <div className="max-w-xl mx-auto px-4 py-3 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <WalletIcon className="w-5 h-5 text-[#0095F6]" />
            <h1 className="text-lg font-extrabold">المحفظة</h1>
          </div>

          {hasPlusAccess ? (
            <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full bg-[#F5C518]/15 text-[#B8860B] dark:text-[#F5C518] text-xs font-extrabold">
              <Crown className="w-3.5 h-3.5" />
              <span>
                {isDeveloper
                  ? 'Plus مطور'
                  : personalProfile.plus
                    ? 'Plus دائم'
                    : activeTimedExpiry
                      ? `Plus · ${formatRemainingTime(activeTimedExpiry, nowMs)}`
                      : 'Plus مفعّل'}
              </span>
            </span>
          ) : (
            <span className="text-xs font-bold text-[#737373]">حساب عادي</span>
          )}
        </div>
      </header>

      <main className="flex-1 w-full max-w-xl mx-auto px-4 py-5 space-y-4 pb-20">
        {/* 1. Balance Hero Card */}
        <section className="relative overflow-hidden rounded-3xl p-5 text-white bg-gradient-to-br from-[#111827] via-[#1E1B4B] to-[#0F172A] shadow-lg border border-white/10">
          <div className="absolute -top-12 -left-12 w-40 h-40 rounded-full bg-[#0095F6]/20 blur-2xl pointer-events-none" />
          <div className="absolute -bottom-12 -right-12 w-40 h-40 rounded-full bg-[#F5C518]/15 blur-2xl pointer-events-none" />

          <div className="relative space-y-4">
            <div className="flex items-center justify-between">
              <span className="text-xs font-bold text-white/75">الرصيد الحالي في المحفظة</span>
              <span className="px-2.5 py-0.5 rounded-full bg-white/10 text-[11px] font-bold">
                USD $
              </span>
            </div>

            {isDeveloper ? (
              <div className="flex items-center gap-3">
                <div className="w-12 h-12 rounded-2xl bg-[#F5C518]/20 text-[#F5C518] flex items-center justify-center">
                  <InfinityIcon className="w-7 h-7" />
                </div>
                <div>
                  <p className="text-3xl font-black tracking-tight">رصيد غير نهائي</p>
                  <p className="text-xs text-white/70">
                    بصفتك المطور، رصيدك غير محدود ويمكنك إرسال أي مبلغ للأعضاء
                  </p>
                </div>
              </div>
            ) : (
              <div className="flex items-baseline gap-2">
                <span dir="ltr" className="text-4xl font-black tracking-tight tabular-nums">
                  ${displayedBalance.toLocaleString('en-US')}
                </span>
                <span className="text-xs font-bold text-[#34D399]">دولار</span>
              </div>
            )}

            <div className="pt-2 border-t border-white/10 flex items-center justify-between text-xs text-white/75">
              <span>@{personalProfile.username}</span>
              <span>
                {isDeveloper
                  ? 'صلاحية المطور مفعّلة'
                  : 'الرصيد الأساسي للجميع: 0$ + التعدين اللحظي'}
              </span>
            </div>
          </div>
        </section>

        {/* 2. Per-Second Auto Income Card (+1$ / sec) */}
        <section className="rounded-2xl bg-white dark:bg-[#121212] border border-[#EFEFEF] dark:border-[#242424] p-4 flex items-center justify-between gap-3">
          <div className="flex items-center gap-3 min-w-0">
            <div className="w-11 h-11 rounded-2xl bg-[#10B981]/15 text-[#10B981] flex items-center justify-center shrink-0">
              <TrendingUp className="w-5 h-5" />
            </div>
            <div className="min-w-0">
              <p className="text-sm font-extrabold flex items-center gap-1.5">
                <span>عداد الأرباح التلقائي</span>
                <span className="inline-block w-2 h-2 rounded-full bg-[#10B981] animate-pulse" />
              </p>
              <p className="text-xs text-[#737373] dark:text-[#A8A8A8]">
                {isDeveloper
                  ? 'حساب المطور يمتلك رصيداً غير نهائي بالفعل'
                  : 'يزيد رصيدك +1$ تلقائياً في كل ثانية ويبقى يصعد'}
              </p>
            </div>
          </div>

          <div className="shrink-0 text-left">
            <span
              dir="ltr"
              className="inline-flex items-center px-3 py-1.5 rounded-xl bg-[#10B981]/12 text-[#10B981] text-sm font-black tabular-nums"
            >
              +$1 / ثانية
            </span>
          </div>
        </section>

        {/* 3. Plus Store (1 Hour for $100 | 1 Week for $1,000) */}
        <section className="rounded-2xl bg-white dark:bg-[#121212] border border-[#EFEFEF] dark:border-[#242424] p-4 space-y-3">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <Crown className="w-4 h-4 text-[#F5C518]" />
              <h2 className="text-sm font-extrabold">شراء ميزات Plus</h2>
            </div>
            {hasPlusAccess && (
              <button
                type="button"
                onClick={onOpenSettings}
                className="text-xs font-bold text-[#0095F6] hover:underline cursor-pointer"
              >
                فتح الأيقونات والميزات ←
              </button>
            )}
          </div>

          <p className="text-xs text-[#737373] dark:text-[#A8A8A8]">
            افتح ميزات Plus (تغيير أيقونة التطبيق إلى 8 أشكال، الشارة الملكية، والتخصيص) من رصيد محفظتك:
          </p>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            {/* 1 Hour Package — $100 */}
            <div className="rounded-2xl border border-[#DBDBDB] dark:border-[#262626] p-3.5 flex flex-col justify-between gap-3 bg-[#FAFAFA] dark:bg-[#181818]">
              <div className="space-y-1">
                <div className="flex items-center justify-between">
                  <span className="inline-flex items-center gap-1 text-xs font-extrabold text-[#0095F6]">
                    <Clock className="w-3.5 h-3.5" />
                    <span>لمدة ساعة</span>
                  </span>
                  <span dir="ltr" className="text-base font-black text-[#111111] dark:text-white">
                    $100
                  </span>
                </div>
                <p className="text-xs text-[#737373] dark:text-[#A8A8A8]">
                  تفعيل كامل لميزات Plus لمدة 60 دقيقة
                </p>
              </div>
              <button
                type="button"
                disabled={buyingPlan !== null || (!isDeveloper && displayedBalance < 100)}
                onClick={() => handleBuyPlus('1h')}
                className="w-full h-10 rounded-xl bg-[#0095F6] text-white text-xs font-extrabold disabled:opacity-45 hover:bg-[#1877F2] transition cursor-pointer"
              >
                {buyingPlan === '1h'
                  ? 'جاري التفعيل...'
                  : isDeveloper
                    ? 'مفعّل للمطور'
                    : displayedBalance >= 100
                      ? 'شراء Plus (ساعة بـ 100$)'
                      : `متبقي ${100 - displayedBalance}$`}
              </button>
            </div>

            {/* 1 Week Package — $1,000 */}
            <div className="rounded-2xl border border-[#F5C518]/50 p-3.5 flex flex-col justify-between gap-3 bg-gradient-to-b from-[#F5C518]/10 to-transparent">
              <div className="space-y-1">
                <div className="flex items-center justify-between">
                  <span className="inline-flex items-center gap-1 text-xs font-extrabold text-[#B8860B] dark:text-[#F5C518]">
                    <Sparkles className="w-3.5 h-3.5" />
                    <span>لمدة أسبوع</span>
                  </span>
                  <span dir="ltr" className="text-base font-black text-[#111111] dark:text-white">
                    $1,000
                  </span>
                </div>
                <p className="text-xs text-[#737373] dark:text-[#A8A8A8]">
                  اشتراك Plus كامل لمدة 7 أيام متواصلة
                </p>
              </div>
              <button
                type="button"
                disabled={buyingPlan !== null || (!isDeveloper && displayedBalance < 1000)}
                onClick={() => handleBuyPlus('1w')}
                className="w-full h-10 rounded-xl bg-gradient-to-r from-[#F58529] via-[#DD2A7B] to-[#8134AF] text-white text-xs font-extrabold disabled:opacity-45 hover:opacity-95 transition cursor-pointer"
              >
                {buyingPlan === '1w'
                  ? 'جاري التفعيل...'
                  : isDeveloper
                    ? 'مفعّل للمطور'
                    : displayedBalance >= 1000
                      ? 'شراء Plus (أسبوع بـ 1000$)'
                      : `متبقي ${1000 - displayedBalance}$`}
              </button>
            </div>
          </div>
        </section>

        {/* 4. Developer-Only Money Granting Panel */}
        {isDeveloper && (
          <section className="rounded-2xl bg-white dark:bg-[#121212] border border-[#F58529]/40 p-4 space-y-3">
            <div className="flex items-center justify-between gap-2">
              <div className="flex items-center gap-2 text-sm font-extrabold">
                <Send className="w-4 h-4 text-[#F58529]" />
                <span>منح نقود للأعضاء (المطور فقط)</span>
              </div>
              <span className="text-[11px] font-bold text-[#737373]">رصيدك ∞</span>
            </div>

            <div className="grid grid-cols-2 gap-2">
              <input
                type="text"
                value={searchUser}
                onChange={(e) => setSearchUser(e.target.value)}
                placeholder="بحث عن عضو..."
                className="h-9 px-3 rounded-xl bg-[#F5F5F5] dark:bg-[#1E1E1E] border border-[#DBDBDB] dark:border-[#262626] text-xs outline-none focus:border-[#0095F6]"
              />
              <input
                type="number"
                min={1}
                value={giftAmountInput}
                onChange={(e) => setGiftAmountInput(e.target.value)}
                placeholder="المبلغ المخصص $"
                dir="ltr"
                className="h-9 px-3 rounded-xl bg-[#F5F5F5] dark:bg-[#1E1E1E] border border-[#DBDBDB] dark:border-[#262626] text-xs outline-none focus:border-[#0095F6]"
              />
            </div>

            <div className="space-y-2 max-h-72 overflow-y-auto">
              {devUsers
                .filter((u) => u.userId !== personalUserId)
                .map((u) => {
                  const customAmt = Math.max(0, Math.floor(Number(giftAmountInput) || 0));
                  const current = u.walletBalance ?? 0;
                  return (
                    <div
                      key={u.userId}
                      className="flex items-center justify-between gap-2 p-2.5 rounded-xl bg-[#FAFAFA] dark:bg-[#1A1A1A]"
                    >
                      <div className="flex items-center gap-2 min-w-0">
                        <UserAvatar
                          photoUrl={u.photoUrl}
                          displayName={u.displayName}
                          size={34}
                        />
                        <div className="min-w-0">
                          <p className="text-xs font-bold truncate flex items-center gap-1">
                            <span className="truncate">{u.displayName}</span>
                            {u.verified && <VerifiedBadge size={12} colorKey={u.verifiedColor} />}
                          </p>
                          <p className="text-[11px] text-[#737373]" dir="ltr">
                            @{u.username} · ${current.toLocaleString('en-US')}
                          </p>
                        </div>
                      </div>

                      <div className="flex items-center gap-1 shrink-0">
                        <button
                          type="button"
                          onClick={() => void setUserWalletBalance(u.userId, current + 100)}
                          className="px-2 py-1 rounded-lg bg-[#10B981]/15 text-[#10B981] text-[11px] font-bold cursor-pointer"
                        >
                          +100$
                        </button>
                        <button
                          type="button"
                          onClick={() => void setUserWalletBalance(u.userId, current + 1000)}
                          className="px-2 py-1 rounded-lg bg-[#0095F6]/15 text-[#0095F6] text-[11px] font-bold cursor-pointer"
                        >
                          +1000$
                        </button>
                        {customAmt > 0 && (
                          <button
                            type="button"
                            onClick={() => void setUserWalletBalance(u.userId, current + customAmt)}
                            className="px-2 py-1 rounded-lg bg-[#F58529]/15 text-[#F58529] text-[11px] font-bold cursor-pointer"
                          >
                            +{customAmt}$
                          </button>
                        )}
                      </div>
                    </div>
                  );
                })}
            </div>
          </section>
        )}
      </main>
    </div>
  );
};
