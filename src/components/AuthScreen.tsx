import React from 'react';
import { Loader2, LogIn } from 'lucide-react';
import { MidogramAnimatedEmblem } from './MidogramEmblem';
import { useSocial } from '../context/SocialContext';

interface AuthScreenProps {
  onContinueAsGuest: () => void;
}

export const AuthScreen: React.FC<AuthScreenProps> = ({ onContinueAsGuest }) => {
  const { signInWithGoogle, isSubmitting, actionMessage } = useSocial();

  return (
    <div className="min-h-screen flex items-center justify-center bg-white dark:bg-black text-[#111111] dark:text-[#F5F5F5] px-6 py-10">
      <div className="w-full max-w-md flex flex-col items-center text-center">
        <MidogramAnimatedEmblem size={102} />

        <h1
          dir="ltr"
          className="font-brand text-5xl sm:text-6xl mt-5 mb-2 bg-gradient-to-r from-[#F58529] via-[#DD2A7B] to-[#8134AF] bg-clip-text text-transparent py-1"
        >
          midogram
        </h1>

        <h2 className="text-xl font-bold text-[#111111] dark:text-[#F5F5F5] mt-1">
          مرحباً بك في midogram
        </h2>

        <p className="text-sm text-[#737373] dark:text-[#A8A8A8] mt-2 leading-relaxed max-w-sm">
          انضم إلى الأصدقاء، شارك صورك ولحظاتك عبر القصص، وتحدث فوراً في الرسائل والغرف المباشرة.
        </p>

        {actionMessage && (
          <div className="mt-4 w-full rounded-xl bg-[#FF3040]/12 border border-[#FF3040]/30 text-[#FF3040] text-sm px-4 py-2.5">
            {actionMessage}
          </div>
        )}

        <div className="w-full space-y-3 mt-8">
          <button
            type="button"
            disabled={isSubmitting}
            onClick={signInWithGoogle}
            className="w-full h-12 rounded-xl bg-[#0095F6] hover:bg-[#0084DB] active:scale-[0.99] transition text-white font-bold text-base flex items-center justify-center gap-2.5 shadow-sm disabled:opacity-60 cursor-pointer"
          >
            {isSubmitting ? (
              <Loader2 className="w-5 h-5 animate-spin" />
            ) : (
              <LogIn className="w-5 h-5" />
            )}
            <span>{isSubmitting ? 'جارٍ تسجيل الدخول...' : 'المتابعة باستخدام Google'}</span>
          </button>

          <button
            type="button"
            disabled={isSubmitting}
            onClick={onContinueAsGuest}
            className="w-full h-12 rounded-xl border border-[#DBDBDB] dark:border-[#262626] bg-transparent hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] transition text-[#111111] dark:text-[#F5F5F5] font-semibold text-sm cursor-pointer"
          >
            تصفح كضيف (معاينة)
          </button>
        </div>

        <p className="mt-6 text-xs text-[#737373] dark:text-[#A8A8A8]">
          تسجيل دخول آمن بحساب Google بدون حفظ كلمات مرور
        </p>
      </div>
    </div>
  );
};
