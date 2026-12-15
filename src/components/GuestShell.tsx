import React, { useState } from 'react';
import {
  Bookmark,
  Compass,
  Film,
  Heart,
  Home,
  Lock,
  MessageCircle,
  Search,
  Send,
  Settings,
  User,
  Sun,
  Moon,
  Monitor,
  ArrowRight,
  Bell,
  Wifi,
  History,
  Image as ImageIcon,
} from 'lucide-react';
import { useAppPreferences, type AppThemeMode } from '../services/preferences';

interface GuestSamplePost {
  id: string;
  authorName: string;
  username: string;
  caption: string;
  accentHex: string;
  likes: number;
  comments: number;
  timeAgo: string;
}

const SAMPLE_POSTS: GuestSamplePost[] = [
  {
    id: 'guest_p1',
    authorName: 'سارة العلي',
    username: 'sara.daily',
    caption: 'قهوة الصباح في شرفة هادئة قبل بداية أسبوع مليء بالإلهام ✨',
    accentHex: '#DD2A7B',
    likes: 128,
    comments: 14,
    timeAgo: 'منذ 15 د',
  },
  {
    id: 'guest_p2',
    authorName: 'عمر خالد',
    username: 'omar.lens',
    caption: 'لقطة غروب من الكورنيش بألوان دافئة ومزاج سينمائي 🌅',
    accentHex: '#F58529',
    likes: 245,
    comments: 31,
    timeAgo: 'منذ 2 س',
  },
  {
    id: 'guest_p3',
    authorName: 'ليلى حسن',
    username: 'layla.art',
    caption: 'مساحة العمل الجديدة جاهزة لتصاميم الأسبوع 🎨',
    accentHex: '#0095F6',
    likes: 94,
    comments: 8,
    timeAgo: 'منذ 5 س',
  },
];

const SAMPLE_STORIES = [
  { name: 'سارة', accent: '#DD2A7B' },
  { name: 'عمر', accent: '#F58529' },
  { name: 'ليلى', accent: '#0095F6' },
  { name: 'طارق', accent: '#8134AF' },
  { name: 'نور', accent: '#10B981' },
];

type GuestTab = 'feed' | 'explore' | 'reels' | 'chats' | 'profile';

export const GuestShell: React.FC<{ onSignInRequested: () => void }> = ({
  onSignInRequested,
}) => {
  const {
    settings,
    setThemeMode,
    setShowOnlineStatus,
    setAutoSaveStories,
    setNotifyLikesAndComments,
    setNotifyDirectMessages,
    setHighQualityUploads,
  } = useAppPreferences();

  const [activeTab, setActiveTab] = useState<GuestTab>('feed');
  const [searchQuery, setSearchQuery] = useState('');
  const [likedIds, setLikedIds] = useState<Set<string>>(new Set());
  const [showSettings, setShowSettings] = useState(false);

  const toggleLike = (id: string) => {
    setLikedIds((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  };

  if (showSettings) {
    return (
      <div className="min-h-screen bg-white dark:bg-black text-[#111111] dark:text-[#F5F5F5]">
        <header className="sticky top-0 z-20 bg-white/95 dark:bg-black/95 backdrop-blur border-b border-[#EFEFEF] dark:border-[#1F1F1F]">
          <div className="max-w-2xl mx-auto px-3 py-3 flex items-center gap-2">
            <button
              type="button"
              onClick={() => setShowSettings(false)}
              className="w-11 h-11 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
              aria-label="رجوع"
            >
              <ArrowRight className="w-5 h-5" />
            </button>
            <h1 className="text-lg font-bold">إعدادات الضيف والمظهر</h1>
          </div>
        </header>

        <div className="max-w-2xl mx-auto p-4 space-y-4">
          <div className="rounded-2xl border border-[#DBDBDB] dark:border-[#262626] bg-[#F5F5F5] dark:bg-[#121212] p-4 space-y-3">
            <h2 className="font-bold text-base">حسابك</h2>
            <p className="text-xs text-[#737373] dark:text-[#A8A8A8]">
              أنت تتصفح التطبيق كضيف حالياً. سجّل دخولك لحفظ المنشورات وبدء المحادثات الفورية.
            </p>
            <button
              type="button"
              onClick={onSignInRequested}
              className="w-full h-11 rounded-xl bg-[#0095F6] text-white font-bold text-sm cursor-pointer hover:opacity-90"
            >
              تسجيل الدخول بحساب Google
            </button>
          </div>

          <div className="rounded-2xl border border-[#DBDBDB] dark:border-[#262626] bg-white dark:bg-[#121212] p-4 space-y-3">
            <h2 className="font-bold text-base">سمة التطبيق</h2>
            <div className="grid grid-cols-3 gap-2">
              {(
                [
                  { mode: 'SYSTEM', label: 'تلقائي', Icon: Monitor },
                  { mode: 'LIGHT', label: 'فاتح', Icon: Sun },
                  { mode: 'DARK', label: 'داكن', Icon: Moon },
                ] as { mode: AppThemeMode; label: string; Icon: React.ElementType }[]
              ).map(({ mode, label, Icon }) => {
                const selected = settings.themeMode === mode;
                return (
                  <button
                    key={mode}
                    type="button"
                    onClick={() => setThemeMode(mode)}
                    className={`h-11 rounded-xl border text-xs font-bold flex items-center justify-center gap-1.5 cursor-pointer transition ${
                      selected
                        ? 'bg-[#0095F6]/15 border-[#0095F6] text-[#0095F6]'
                        : 'border-[#DBDBDB] dark:border-[#262626] text-[#111111] dark:text-[#F5F5F5]'
                    }`}
                  >
                    <Icon className="w-4 h-4" />
                    <span>{label}</span>
                  </button>
                );
              })}
            </div>
          </div>

          <div className="rounded-2xl border border-[#DBDBDB] dark:border-[#262626] bg-white dark:bg-[#121212] p-4 space-y-3">
            <h2 className="font-bold text-base">التفضيلات المحفوظة</h2>
            {[
              {
                icon: Wifi,
                title: 'إظهار حالة الاتصال (متصل الآن)',
                checked: settings.showOnlineStatus,
                onChange: setShowOnlineStatus,
              },
              {
                icon: History,
                title: 'حفظ القصص تلقائياً في الأرشيف',
                checked: settings.autoSaveStories,
                onChange: setAutoSaveStories,
              },
              {
                icon: Bell,
                title: 'إشعارات الإعجابات والتعليقات',
                checked: settings.notifyLikesAndComments,
                onChange: setNotifyLikesAndComments,
              },
              {
                icon: MessageCircle,
                title: 'إشعارات الرسائل المباشرة',
                checked: settings.notifyDirectMessages,
                onChange: setNotifyDirectMessages,
              },
              {
                icon: ImageIcon,
                title: 'التحميل بأعلى جودة',
                checked: settings.highQualityUploads,
                onChange: setHighQualityUploads,
              },
            ].map((row) => (
              <label
                key={row.title}
                className="flex items-center justify-between gap-3 py-1.5 cursor-pointer"
              >
                <div className="flex items-center gap-2.5">
                  <row.icon className="w-4 h-4 text-[#737373] dark:text-[#A8A8A8]" />
                  <span className="text-sm font-medium">{row.title}</span>
                </div>
                <input
                  type="checkbox"
                  checked={row.checked}
                  onChange={(e) => row.onChange(e.target.checked)}
                  className="w-4 h-4 accent-[#0095F6]"
                />
              </label>
            ))}
          </div>
        </div>
      </div>
    );
  }

  const navItems: { id: GuestTab; label: string; Icon: React.ElementType }[] = [
    { id: 'feed', label: 'الرئيسية', Icon: Home },
    { id: 'explore', label: 'استكشاف', Icon: Compass },
    { id: 'reels', label: 'ريلز', Icon: Film },
    { id: 'chats', label: 'المحادثات', Icon: MessageCircle },
    { id: 'profile', label: 'حسابي', Icon: User },
  ];

  const filteredPosts = SAMPLE_POSTS.filter((p) => {
    const q = searchQuery.trim().toLowerCase();
    return (
      !q ||
      p.caption.toLowerCase().includes(q) ||
      p.authorName.toLowerCase().includes(q) ||
      p.username.toLowerCase().includes(q)
    );
  });

  return (
    <div className="min-h-screen flex bg-white dark:bg-black text-[#111111] dark:text-[#F5F5F5]">
      {/* Desktop Navigation Rail */}
      <aside className="hidden md:flex flex-col w-60 border-l border-[#EFEFEF] dark:border-[#1F1F1F] p-4 sticky top-0 h-screen justify-between">
        <div>
          <div className="px-3 py-4">
            <span
              dir="ltr"
              className="font-brand text-3xl bg-gradient-to-r from-[#F58529] via-[#DD2A7B] to-[#8134AF] bg-clip-text text-transparent inline-block"
            >
              midogram
            </span>
          </div>
          <nav className="space-y-1.5 mt-4">
            {navItems.map(({ id, label, Icon }) => {
              const active = activeTab === id;
              return (
                <button
                  key={id}
                  type="button"
                  onClick={() => setActiveTab(id)}
                  className={`w-full flex items-center gap-3 px-3.5 py-3 rounded-xl text-sm transition cursor-pointer ${
                    active
                      ? 'font-bold bg-[#F5F5F5] dark:bg-[#1E1E1E] text-[#111111] dark:text-white'
                      : 'text-[#737373] dark:text-[#A8A8A8] hover:bg-[#F5F5F5]/70 dark:hover:bg-[#1E1E1E]/60'
                  }`}
                >
                  <Icon className="w-5 h-5" />
                  <span>{label}</span>
                </button>
              );
            })}
          </nav>
        </div>

        <button
          type="button"
          onClick={onSignInRequested}
          className="w-full h-11 rounded-xl bg-[#0095F6] text-white font-bold text-sm hover:opacity-90 cursor-pointer"
        >
          تسجيل الدخول
        </button>
      </aside>

      {/* Main Content */}
      <main className="flex-1 pb-20 md:pb-6">
        {/* Guest Banner */}
        <div className="bg-[#0095F6]/10 border-b border-[#0095F6]/20 px-4 py-2 flex items-center justify-between gap-3">
          <p className="text-xs sm:text-sm font-semibold text-[#0095F6]">
            أنت تتصفح كضيف — سجّل الدخول للنشر والدردشة
          </p>
          <button
            type="button"
            onClick={onSignInRequested}
            className="text-xs sm:text-sm font-bold text-[#0095F6] hover:underline shrink-0 cursor-pointer"
          >
            تسجيل الدخول
          </button>
        </div>

        {activeTab === 'feed' && (
          <div className="max-w-xl mx-auto">
            <header className="px-4 py-3 flex items-center justify-between border-b border-[#EFEFEF] dark:border-[#1F1F1F]">
              <span
                dir="ltr"
                className="font-brand text-3xl bg-gradient-to-r from-[#F58529] via-[#DD2A7B] to-[#8134AF] bg-clip-text text-transparent"
              >
                midogram
              </span>
              <span className="text-xs px-2.5 py-1 rounded-full bg-[#F5F5F5] dark:bg-[#1E1E1E] text-[#737373] dark:text-[#A8A8A8] font-semibold">
                وضع المعاينة
              </span>
            </header>

            {/* Sample Stories */}
            <div className="flex items-center gap-3.5 overflow-x-auto no-scrollbar px-4 py-3 border-b border-[#EFEFEF] dark:border-[#1F1F1F]">
              {SAMPLE_STORIES.map((st) => (
                <button
                  key={st.name}
                  type="button"
                  onClick={onSignInRequested}
                  className="flex flex-col items-center gap-1.5 shrink-0 cursor-pointer"
                >
                  <div className="ig-gradient-ring p-[2.5px] rounded-full">
                    <div className="p-[2px] rounded-full bg-white dark:bg-black">
                      <div
                        className="w-14 h-14 rounded-full flex items-center justify-center text-white font-bold text-lg"
                        style={{ backgroundColor: st.accent }}
                      >
                        {st.name.charAt(0)}
                      </div>
                    </div>
                  </div>
                  <span className="text-xs text-[#111111] dark:text-[#F5F5F5]">{st.name}</span>
                </button>
              ))}
            </div>

            {/* Sample Posts */}
            <div className="divide-y divide-[#EFEFEF] dark:divide-[#1F1F1F]">
              {SAMPLE_POSTS.map((post) => {
                const isLiked = likedIds.has(post.id);
                return (
                  <article key={post.id} className="py-3">
                    <div className="px-3.5 pb-2.5 flex items-center gap-2.5">
                      <div
                        className="w-9 h-9 rounded-full flex items-center justify-center text-white font-bold text-sm"
                        style={{ backgroundColor: post.accentHex }}
                      >
                        {post.authorName.charAt(0)}
                      </div>
                      <div className="flex-1 min-w-0">
                        <p className="text-sm font-bold truncate">{post.username}</p>
                        <p className="text-[11px] text-[#737373] dark:text-[#A8A8A8]">
                          {post.authorName}
                        </p>
                      </div>
                    </div>

                    <div
                      className="aspect-[1.15] flex items-center justify-center p-8 text-center"
                      style={{
                        background: `linear-gradient(135deg, ${post.accentHex}, ${post.accentHex}B8)`,
                      }}
                    >
                      <p className="text-white text-xl font-bold leading-relaxed">
                        {post.caption}
                      </p>
                    </div>

                    <div className="px-2 py-1 flex items-center justify-between">
                      <div className="flex items-center">
                        <button
                          type="button"
                          onClick={() => toggleLike(post.id)}
                          className="w-11 h-11 flex items-center justify-center cursor-pointer"
                          aria-label="إعجاب"
                        >
                          <Heart
                            className={`w-6 h-6 transition ${
                              isLiked ? 'fill-[#FF3040] text-[#FF3040] scale-110' : ''
                            }`}
                          />
                        </button>
                        <button
                          type="button"
                          onClick={onSignInRequested}
                          className="w-11 h-11 flex items-center justify-center cursor-pointer"
                          aria-label="تعليق"
                        >
                          <MessageCircle className="w-6 h-6" />
                        </button>
                        <button
                          type="button"
                          onClick={onSignInRequested}
                          className="w-11 h-11 flex items-center justify-center cursor-pointer"
                          aria-label="مشاركة"
                        >
                          <Send className="w-6 h-6" />
                        </button>
                      </div>
                      <button
                        type="button"
                        onClick={onSignInRequested}
                        className="w-11 h-11 flex items-center justify-center cursor-pointer"
                        aria-label="حفظ"
                      >
                        <Bookmark className="w-6 h-6" />
                      </button>
                    </div>

                    <div className="px-3.5 text-sm space-y-1">
                      <p className="font-bold">
                        {post.likes + (isLiked ? 1 : 0)} إعجاب · {post.comments} تعليق
                      </p>
                      <p className="text-xs text-[#737373] dark:text-[#A8A8A8]">
                        {post.timeAgo}
                      </p>
                    </div>
                  </article>
                );
              })}
            </div>
          </div>
        )}

        {activeTab === 'explore' && (
          <div className="max-w-3xl mx-auto p-3 space-y-3">
            <div className="relative">
              <Search className="w-4 h-4 text-[#737373] absolute right-3.5 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="ابحث في المعاينة..."
                className="w-full h-11 pr-10 pl-4 rounded-xl bg-[#F5F5F5] dark:bg-[#1E1E1E] text-sm outline-none"
              />
            </div>
            <div className="grid grid-cols-3 gap-1">
              {filteredPosts.map((p) => (
                <button
                  key={p.id}
                  type="button"
                  onClick={onSignInRequested}
                  className="aspect-square p-2 flex items-center justify-center text-center text-white text-xs font-semibold cursor-pointer"
                  style={{
                    background: `linear-gradient(135deg, ${p.accentHex}, ${p.accentHex}BB)`,
                  }}
                >
                  <span className="line-clamp-3">{p.caption}</span>
                </button>
              ))}
            </div>
          </div>
        )}

        {activeTab === 'reels' && (
          <div className="max-w-md mx-auto h-[calc(100vh-110px)] flex flex-col items-center justify-center p-6 text-center space-y-4">
            <div className="w-16 h-16 rounded-full bg-[#DD2A7B]/15 text-[#DD2A7B] flex items-center justify-center">
              <Film className="w-8 h-8" />
            </div>
            <h2 className="text-xl font-bold">مقاطع ريلز المجتمع</h2>
            <p className="text-sm text-[#737373] dark:text-[#A8A8A8]">
              سجّل الدخول لمشاهدة مقاطع الفيديو والصوتيات التفاعلية ومشاركة ريلزك الخاص.
            </p>
            <button
              type="button"
              onClick={onSignInRequested}
              className="px-6 h-11 rounded-xl bg-[#0095F6] text-white font-bold text-sm cursor-pointer"
            >
              تسجيل الدخول الآن
            </button>
          </div>
        )}

        {activeTab === 'chats' && (
          <div className="max-w-md mx-auto h-[calc(100vh-110px)] flex flex-col items-center justify-center p-6 text-center space-y-4">
            <div className="w-16 h-16 rounded-full bg-[#0095F6]/15 text-[#0095F6] flex items-center justify-center">
              <Lock className="w-8 h-8" />
            </div>
            <h2 className="text-xl font-bold">المحادثات الفورية والغرف</h2>
            <p className="text-sm text-[#737373] dark:text-[#A8A8A8]">
              تتطلب المحادثات الخاصة، المجموعات، ورسائل الفلام تسجيل الدخول بحساب Google.
            </p>
            <button
              type="button"
              onClick={onSignInRequested}
              className="px-6 h-11 rounded-xl bg-[#0095F6] text-white font-bold text-sm cursor-pointer"
            >
              تسجيل الدخول للمحادثة
            </button>
          </div>
        )}

        {activeTab === 'profile' && (
          <div className="max-w-md mx-auto p-6 text-center space-y-4">
            <div className="flex justify-end">
              <button
                type="button"
                onClick={() => setShowSettings(true)}
                className="w-11 h-11 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
                aria-label="الإعدادات"
              >
                <Settings className="w-5 h-5" />
              </button>
            </div>
            <div className="mx-auto w-20 h-20 rounded-full bg-[#F5F5F5] dark:bg-[#1E1E1E] flex items-center justify-center text-2xl font-bold">
              ض
            </div>
            <div>
              <h2 className="text-lg font-bold">زائر midogram</h2>
              <p className="text-xs text-[#737373] dark:text-[#A8A8A8]">@guest</p>
            </div>
            <button
              type="button"
              onClick={onSignInRequested}
              className="w-full h-11 rounded-xl bg-[#0095F6] text-white font-bold text-sm cursor-pointer"
            >
              تسجيل الدخول وإنشاء ملفك الشخصي
            </button>
          </div>
        )}
      </main>

      {/* Mobile Bottom Nav */}
      <nav className="md:hidden fixed bottom-0 inset-x-0 z-30 bg-white/95 dark:bg-black/95 backdrop-blur border-t border-[#EFEFEF] dark:border-[#1F1F1F] flex items-center justify-around h-16">
        {navItems.map(({ id, label, Icon }) => {
          const active = activeTab === id;
          return (
            <button
              key={id}
              type="button"
              onClick={() => setActiveTab(id)}
              aria-label={label}
              className={`flex flex-col items-center justify-center w-14 h-12 cursor-pointer ${
                active ? 'text-[#111111] dark:text-white' : 'text-[#737373] dark:text-[#A8A8A8]'
              }`}
            >
              <Icon className="w-6 h-6" strokeWidth={active ? 2.4 : 1.8} />
            </button>
          );
        })}
      </nav>
    </div>
  );
};
