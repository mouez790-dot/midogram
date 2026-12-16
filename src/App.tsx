import React, { useCallback, useState } from 'react';
import {
  Compass,
  Home,
  Loader2,
  LogOut,
  MessageCircle,
  PlusSquare,
  Radio,
  ShieldAlert,
  User,
  Wallet,
  X,
} from 'lucide-react';
import { useSocial } from './context/SocialContext';
import { useAppPreferences } from './services/preferences';
import { useForcedUpdateCheck } from './services/appUpdate';
import { useActiveAppIcon } from './services/appIcon';
import { ForceUpdateScreen } from './components/ForceUpdateScreen';
import { AuthScreen } from './components/AuthScreen';
import { GuestShell } from './components/GuestShell';
import {
  MidogramAnimatedEmblem,
  MidogramHelloSplashOverlay,
} from './components/MidogramEmblem';
import { UserAvatar } from './components/CommonComponents';
import { FeedScreen } from './screens/FeedScreen';
import { ExploreScreen } from './screens/ExploreScreen';
import { ReelsScreen } from './screens/ReelsScreen';
import { CreateScreen } from './screens/CreateScreen';
import { ChatsScreen } from './screens/ChatsScreen';
import {
  DirectChatDetailScreen,
  GroupChatDetailScreen,
  RoomChatDetailScreen,
} from './screens/ChatDetailScreen';
import { ProfileScreen } from './screens/ProfileScreen';
import { SettingsScreen } from './screens/SettingsScreen';
import { WalletScreen } from './screens/WalletScreen';
import {
  LiveBroadcasterScreen,
  LiveViewerScreen,
} from './screens/LiveStreamScreen';

type AppRoute =
  | { name: 'feed' }
  | { name: 'explore' }
  | { name: 'wallet' }
  | { name: 'reels'; postId?: string | null }
  | { name: 'chats' }
  | { name: 'profile'; initialTab?: 0 | 1 }
  | { name: 'create' }
  | { name: 'create_story' }
  | { name: 'settings' }
  | { name: 'user_profile'; userId: string }
  | { name: 'direct_chat'; chatId: string }
  | { name: 'group_chat'; groupId: string }
  | { name: 'room_chat'; roomId: string }
  | { name: 'go_live'; title?: string }
  | { name: 'watch_live'; streamId: string };

type TopTab = 'feed' | 'explore' | 'wallet' | 'chats' | 'profile';

const TOP_TABS: TopTab[] = ['feed', 'explore', 'wallet', 'chats', 'profile'];

export const App: React.FC = () => {
  // Ensures theme mode sync runs immediately at root
  useAppPreferences();

  // Forced-update gate: non-blocking while checking, fail-open on any error
  const forcedUpdate = useForcedUpdateCheck();
  const activeAppIcon = useActiveAppIcon();

  const {
    authReady,
    firebaseUser,
    personalProfile,
    currentProfile,
    activeAccountId,
    actingAccountBanner,
    actionMessage,
    clearActionMessage,
    switchActingAccount,
    openDirectChatWith,
    signOut,
  } = useSocial();

  const [showSplash, setShowSplash] = useState(true);
  const [isGuestMode, setIsGuestMode] = useState(false);
  const [stack, setStack] = useState<AppRoute[]>([{ name: 'feed' }]);

  const currentRoute = stack[stack.length - 1] || { name: 'feed' };

  const pushRoute = useCallback((route: AppRoute) => {
    setStack((prev) => [...prev, route]);
  }, []);

  const switchTopTab = useCallback((tab: TopTab) => {
    setStack([{ name: tab }]);
  }, []);

  const goBack = useCallback(() => {
    setStack((prev) => (prev.length > 1 ? prev.slice(0, -1) : [{ name: 'feed' }]));
  }, []);

  const openUserProfile = useCallback(
    (uid: string) => {
      if (!uid || uid === activeAccountId) {
        switchTopTab('profile');
      } else {
        pushRoute({ name: 'user_profile', userId: uid });
      }
    },
    [activeAccountId, pushRoute, switchTopTab]
  );

  const isTopLevel = (TOP_TABS as string[]).includes(currentRoute.name);
  const isReelsTab = currentRoute.name === 'reels';

  if (forcedUpdate.updateRequired) {
    return (
      <ForceUpdateScreen
        updateUrl={forcedUpdate.updateUrl}
        message={forcedUpdate.message}
        latestVersionName={forcedUpdate.latestVersionName}
        latestVersionCode={forcedUpdate.latestVersionCode}
        minVersionCode={forcedUpdate.minVersionCode}
      />
    );
  }

  return (
    <div className="min-h-screen bg-white dark:bg-black text-[#111111] dark:text-[#F5F5F5]">
      {showSplash && <MidogramHelloSplashOverlay onFinished={() => setShowSplash(false)} />}

      {!authReady ? (
        <div className="min-h-screen flex flex-col items-center justify-center gap-4">
          <MidogramAnimatedEmblem size={88} />
          <Loader2 className="w-6 h-6 animate-spin text-[#0095F6]" />
        </div>
      ) : !firebaseUser ? (
        isGuestMode ? (
          <GuestShell onSignInRequested={() => setIsGuestMode(false)} />
        ) : (
          <AuthScreen onContinueAsGuest={() => setIsGuestMode(true)} />
        )
      ) : personalProfile.banned ? (
        <div className="min-h-screen flex items-center justify-center p-6">
          <div className="max-w-sm w-full rounded-3xl border border-[#DBDBDB] dark:border-[#262626] p-6 text-center space-y-4">
            <ShieldAlert className="w-12 h-12 mx-auto text-[#FF3040]" />
            <h1 className="text-xl font-extrabold">تم حظر حسابك</h1>
            <p className="text-sm text-[#737373] dark:text-[#A8A8A8]">
              تم حظر هذا الحساب من استخدام التطبيق لمخالفة سياسات المجتمع.
            </p>
            <button
              type="button"
              onClick={signOut}
              className="w-full h-11 rounded-xl bg-[#FF3040] text-white text-sm font-bold flex items-center justify-center gap-2 cursor-pointer"
            >
              <LogOut className="w-4 h-4" />
              <span>تسجيل الخروج</span>
            </button>
          </div>
        </div>
      ) : (
        <div className="min-h-[100dvh] flex flex-col md:flex-row">
          {/* Desktop Navigation Rail */}
          {isTopLevel && (
            <aside
              className={`hidden md:flex flex-col justify-between w-60 shrink-0 border-l sticky top-0 h-[100dvh] p-4 ${
                isReelsTab
                  ? 'bg-black text-white border-[#1F1F1F]'
                  : 'bg-white dark:bg-black border-[#EFEFEF] dark:border-[#1F1F1F]'
              }`}
            >
              <div className="space-y-6">
                <button
                  type="button"
                  onClick={() => switchTopTab('feed')}
                  className="px-3 py-2 text-right flex items-center gap-2.5 cursor-pointer"
                >
                  <img
                    src={activeAppIcon.src}
                    alt="midogram"
                    className="w-7 h-7 rounded-lg object-cover shrink-0 shadow-xs"
                  />
                  <span className="font-hello text-3xl tracking-tight">midogram</span>
                </button>

                <nav className="space-y-1">
                  <DesktopNavItem
                    active={currentRoute.name === 'feed'}
                    icon={<Home className="w-5 h-5" />}
                    label="الرئيسية"
                    darkSurface={isReelsTab}
                    onClick={() => switchTopTab('feed')}
                  />
                  <DesktopNavItem
                    active={currentRoute.name === 'explore'}
                    icon={<Compass className="w-5 h-5" />}
                    label="استكشف"
                    darkSurface={isReelsTab}
                    onClick={() => switchTopTab('explore')}
                  />
                  <DesktopNavItem
                    active={currentRoute.name === 'wallet'}
                    icon={<Wallet className="w-5 h-5" />}
                    label="المحفظة"
                    darkSurface={isReelsTab}
                    onClick={() => switchTopTab('wallet')}
                  />
                  <DesktopNavItem
                    active={currentRoute.name === 'chats'}
                    icon={<MessageCircle className="w-5 h-5" />}
                    label="الدردشات"
                    darkSurface={isReelsTab}
                    onClick={() => switchTopTab('chats')}
                  />
                  <DesktopNavItem
                    active={false}
                    icon={<PlusSquare className="w-5 h-5" />}
                    label="إنشاء"
                    darkSurface={isReelsTab}
                    onClick={() => pushRoute({ name: 'create' })}
                  />
                  <DesktopNavItem
                    active={false}
                    icon={<Radio className="w-5 h-5 text-[#FF3040]" />}
                    label="بث مباشر"
                    darkSurface={isReelsTab}
                    onClick={() => pushRoute({ name: 'go_live' })}
                  />
                  <DesktopNavItem
                    active={currentRoute.name === 'profile'}
                    icon={
                      <UserAvatar
                        photoUrl={currentProfile.photoUrl}
                        displayName={currentProfile.displayName}
                        size={24}
                      />
                    }
                    label="حسابي"
                    darkSurface={isReelsTab}
                    onClick={() => switchTopTab('profile')}
                  />
                </nav>
              </div>

              <button
                type="button"
                onClick={() => pushRoute({ name: 'settings' })}
                className={`px-3 py-2.5 rounded-xl flex items-center gap-3 text-sm font-semibold cursor-pointer ${
                  isReelsTab
                    ? 'hover:bg-white/10 text-white'
                    : 'hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E]'
                }`}
              >
                <User className="w-5 h-5" />
                <span>الإعدادات</span>
              </button>
            </aside>
          )}

          {/* Main Content Area */}
          <div className="flex-1 min-w-0 flex flex-col">
            {actingAccountBanner && isTopLevel && (
              <div className="bg-[#0095F6] text-white px-4 py-1.5 text-xs font-bold flex items-center justify-between gap-2 z-30">
                <span>تدير الآن الحساب الرسمي: {actingAccountBanner}</span>
                <button
                  type="button"
                  onClick={() => switchActingAccount(null)}
                  className="px-2.5 py-1 rounded-lg bg-white/20 hover:bg-white/30 cursor-pointer"
                >
                  رجوع لحسابي
                </button>
              </div>
            )}

            <div className={`flex-1 min-w-0 ${isTopLevel ? 'pb-16 md:pb-0' : ''}`}>
              {currentRoute.name === 'feed' && (
                <FeedScreen
                  onNavigateToCreatePost={() => pushRoute({ name: 'create' })}
                  onNavigateToCreateStory={() => pushRoute({ name: 'create_story' })}
                  onNavigateToChats={() => switchTopTab('chats')}
                  onOpenUserProfile={openUserProfile}
                  onOpenDirectChat={(chatId) => pushRoute({ name: 'direct_chat', chatId })}
                  onOpenGroupChat={(groupId) => pushRoute({ name: 'group_chat', groupId })}
                  onOpenReel={(postId) => pushRoute({ name: 'reels', postId })}
                  onStartLiveBroadcast={() => pushRoute({ name: 'go_live' })}
                  onOpenLiveStream={(streamId) => pushRoute({ name: 'watch_live', streamId })}
                />
              )}

              {currentRoute.name === 'explore' && (
                <ExploreScreen
                  onOpenUserProfile={openUserProfile}
                  onOpenDirectChatWithUser={async (u) => {
                    const cid = await openDirectChatWith(u);
                    if (cid) pushRoute({ name: 'direct_chat', chatId: cid });
                  }}
                  onOpenDirectChat={(chatId) => pushRoute({ name: 'direct_chat', chatId })}
                  onOpenGroupChat={(groupId) => pushRoute({ name: 'group_chat', groupId })}
                  onOpenReel={(postId) => pushRoute({ name: 'reels', postId })}
                />
              )}

              {currentRoute.name === 'wallet' && (
                <WalletScreen onOpenSettings={() => pushRoute({ name: 'settings' })} />
              )}

              {currentRoute.name === 'reels' && (
                <ReelsScreen
                  initialPostId={currentRoute.postId}
                  onNavigateToCreatePost={() => pushRoute({ name: 'create' })}
                  onOpenUserProfile={openUserProfile}
                  onOpenDirectChat={(chatId) => pushRoute({ name: 'direct_chat', chatId })}
                  onOpenGroupChat={(groupId) => pushRoute({ name: 'group_chat', groupId })}
                />
              )}

              {currentRoute.name === 'chats' && (
                <ChatsScreen
                  onOpenDirectChat={(chatId) => pushRoute({ name: 'direct_chat', chatId })}
                  onOpenGroupChat={(groupId) => pushRoute({ name: 'group_chat', groupId })}
                  onOpenRoom={(roomId) => pushRoute({ name: 'room_chat', roomId })}
                  onOpenUserProfile={openUserProfile}
                />
              )}

              {currentRoute.name === 'profile' && (
                <ProfileScreen
                  initialTab={currentRoute.initialTab}
                  onOpenSettings={() => pushRoute({ name: 'settings' })}
                  onOpenUserProfile={openUserProfile}
                  onOpenDirectChat={(chatId) => pushRoute({ name: 'direct_chat', chatId })}
                  onOpenGroupChat={(groupId) => pushRoute({ name: 'group_chat', groupId })}
                  onOpenReel={(postId) => pushRoute({ name: 'reels', postId })}
                  onNavigateToCreatePost={() => pushRoute({ name: 'create' })}
                />
              )}

              {currentRoute.name === 'user_profile' && (
                <ProfileScreen
                  targetUserId={currentRoute.userId}
                  onBack={goBack}
                  onOpenSettings={() => pushRoute({ name: 'settings' })}
                  onOpenUserProfile={openUserProfile}
                  onOpenDirectChat={(chatId) => pushRoute({ name: 'direct_chat', chatId })}
                  onOpenGroupChat={(groupId) => pushRoute({ name: 'group_chat', groupId })}
                  onOpenReel={(postId) => pushRoute({ name: 'reels', postId })}
                  onNavigateToCreatePost={() => pushRoute({ name: 'create' })}
                />
              )}

              {currentRoute.name === 'create' && (
                <CreateScreen
                  initialMode="PHOTO_POST"
                  onBack={goBack}
                  onStartLiveBroadcast={(title) => pushRoute({ name: 'go_live', title })}
                  onPublished={() => switchTopTab('feed')}
                />
              )}

              {currentRoute.name === 'create_story' && (
                <CreateScreen
                  initialMode="STORY"
                  onBack={goBack}
                  onStartLiveBroadcast={(title) => pushRoute({ name: 'go_live', title })}
                  onPublished={() => switchTopTab('feed')}
                />
              )}

              {currentRoute.name === 'settings' && (
                <SettingsScreen
                  onBack={goBack}
                  onOpenSavedPosts={() => setStack([{ name: 'profile', initialTab: 1 }])}
                />
              )}

              {currentRoute.name === 'direct_chat' && (
                <DirectChatDetailScreen
                  chatId={currentRoute.chatId}
                  onBack={goBack}
                  onOpenUserProfile={openUserProfile}
                  onOpenReel={(postId) => pushRoute({ name: 'reels', postId })}
                />
              )}

              {currentRoute.name === 'group_chat' && (
                <GroupChatDetailScreen
                  groupId={currentRoute.groupId}
                  onBack={goBack}
                  onOpenUserProfile={openUserProfile}
                  onOpenReel={(postId) => pushRoute({ name: 'reels', postId })}
                />
              )}

              {currentRoute.name === 'room_chat' && (
                <RoomChatDetailScreen
                  roomId={currentRoute.roomId}
                  onBack={goBack}
                  onOpenUserProfile={openUserProfile}
                />
              )}

              {currentRoute.name === 'go_live' && (
                <LiveBroadcasterScreen
                  initialTitle={currentRoute.title}
                  onClose={goBack}
                />
              )}

              {currentRoute.name === 'watch_live' && (
                <LiveViewerScreen
                  streamId={currentRoute.streamId}
                  onClose={goBack}
                  onOpenProfile={openUserProfile}
                />
              )}
            </div>
          </div>

          {/* Mobile Bottom Navigation */}
          {isTopLevel && (
            <nav
              className={`md:hidden fixed bottom-0 inset-x-0 h-16 border-t flex items-center justify-around px-2 z-30 ${
                isReelsTab
                  ? 'bg-black text-white border-[#1F1F1F]'
                  : 'bg-white dark:bg-black border-[#EFEFEF] dark:border-[#1F1F1F]'
              }`}
            >
              <button
                type="button"
                onClick={() => switchTopTab('feed')}
                aria-label="الرئيسية"
                className="w-12 h-12 flex items-center justify-center cursor-pointer"
              >
                <Home
                  className={`w-6 h-6 ${currentRoute.name === 'feed' ? 'stroke-[2.5]' : ''}`}
                />
              </button>
              <button
                type="button"
                onClick={() => switchTopTab('explore')}
                aria-label="استكشف"
                className="w-12 h-12 flex items-center justify-center cursor-pointer"
              >
                <Compass
                  className={`w-6 h-6 ${currentRoute.name === 'explore' ? 'stroke-[2.5]' : ''}`}
                />
              </button>
              <button
                type="button"
                onClick={() => switchTopTab('wallet')}
                aria-label="المحفظة"
                className="w-12 h-12 flex items-center justify-center cursor-pointer"
              >
                <Wallet
                  className={`w-6 h-6 ${currentRoute.name === 'wallet' ? 'stroke-[2.5] text-[#0095F6]' : ''}`}
                />
              </button>
              <button
                type="button"
                onClick={() => switchTopTab('chats')}
                aria-label="الدردشات"
                className="w-12 h-12 flex items-center justify-center cursor-pointer"
              >
                <MessageCircle
                  className={`w-6 h-6 ${currentRoute.name === 'chats' ? 'stroke-[2.5]' : ''}`}
                />
              </button>
              <button
                type="button"
                onClick={() => switchTopTab('profile')}
                aria-label="حسابي"
                className={`w-12 h-12 flex items-center justify-center cursor-pointer ${
                  currentRoute.name === 'profile' ? 'ring-2 ring-[#0095F6] rounded-full' : ''
                }`}
              >
                <UserAvatar
                  photoUrl={currentProfile.photoUrl}
                  displayName={currentProfile.displayName}
                  size={28}
                />
              </button>
            </nav>
          )}
        </div>
      )}

      {/* Global Toast Banner */}
      {actionMessage && (
        <div className="fixed bottom-20 md:bottom-6 left-1/2 -translate-x-1/2 z-50 max-w-sm w-[90%] pointer-events-auto">
          <div className="px-4 py-2.5 rounded-xl bg-[#111111] dark:bg-white text-white dark:text-[#111111] shadow-xl flex items-center justify-between gap-3 text-xs font-bold">
            <span>{actionMessage}</span>
            <button
              type="button"
              onClick={clearActionMessage}
              aria-label="إغلاق التنبيه"
              className="w-6 h-6 rounded-full flex items-center justify-center hover:opacity-75 cursor-pointer shrink-0"
            >
              <X className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>
      )}
    </div>
  );
};

const DesktopNavItem: React.FC<{
  active: boolean;
  icon: React.ReactNode;
  label: string;
  darkSurface?: boolean;
  onClick: () => void;
}> = ({ active, icon, label, darkSurface = false, onClick }) => (
  <button
    type="button"
    onClick={onClick}
    className={`w-full px-3 py-3 rounded-xl flex items-center gap-3 text-sm transition cursor-pointer ${
      active
        ? 'font-extrabold bg-[#F5F5F5] dark:bg-[#1E1E1E] text-[#111111] dark:text-white'
        : darkSurface
          ? 'font-medium hover:bg-white/10 text-white/85'
          : 'font-medium hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E]'
    }`}
  >
    {icon}
    <span>{label}</span>
  </button>
);

export default App;
