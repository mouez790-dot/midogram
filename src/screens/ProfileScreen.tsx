import React, { useEffect, useMemo, useState } from 'react';
import {
  ArrowRight,
  Ban,
  Bookmark,
  Camera,
  Check,
  Film,
  LayoutGrid,
  Loader2,
  MoreVertical,
  Music,
  Plus,
  Settings,
  ShieldAlert,
  ShieldCheck,
  X,
} from 'lucide-react';
import { useSocial } from '../context/SocialContext';
import * as repo from '../services/socialRepository';
import type { Post, UserProfile } from '../types/social';
import { encodeAvatarFileToBase64, parseHexColor } from '../utils/media';
import {
  BadgeColorPickerSheet,
  CommentsModal,
  EncodedPhotoImage,
  FullscreenZoomableImageDialog,
  PostCard,
  SharePostModal,
  UserAvatar,
  VerifiedBadge,
} from '../components/CommonComponents';

interface ProfileScreenProps {
  targetUserId?: string | null;
  initialTab?: 0 | 1;
  onBack?: () => void;
  onOpenSettings: () => void;
  onOpenUserProfile: (userId: string) => void;
  onOpenDirectChat: (chatId: string) => void;
  onOpenGroupChat: (groupId: string) => void;
  onOpenReel: (postId: string) => void;
  onNavigateToCreatePost: () => void;
}

export const ProfileScreen: React.FC<ProfileScreenProps> = ({
  targetUserId,
  initialTab = 0,
  onBack,
  onOpenSettings,
  onOpenUserProfile,
  onOpenDirectChat,
  onOpenGroupChat,
  onOpenReel,
  onNavigateToCreatePost,
}) => {
  const {
    activeAccountId,
    currentProfile,
    usersState,
    postsState,
    likedPostIds,
    savedPostIds,
    followingIds,
    followerIds,
    blockedByMeIds,
    isDeveloper,
    verifiedUserIds,
    verifiedBadgeColors,
    isSubmitting,
    showToast,
    updateProfile,
    updateProfilePhoto,
    toggleFollow,
    blockUser,
    unblockUser,
    openDirectChatWith,
    toggleLike,
    toggleSavePost,
    deletePost,
    setUserVerified,
    setUserBanned,
  } = useSocial();

  const resolvedTargetId = targetUserId || activeAccountId;
  const isOwnProfile = resolvedTargetId === activeAccountId;

  const [fetchedProfile, setFetchedProfile] = useState<UserProfile | null>(null);
  const [otherFollowers, setOtherFollowers] = useState<Set<string>>(new Set());
  const [otherFollowing, setOtherFollowing] = useState<Set<string>>(new Set());

  const [selectedTab, setSelectedTab] = useState<0 | 1>(isOwnProfile ? initialTab : 0);
  const [menuOpen, setMenuOpen] = useState(false);
  const [showEditModal, setShowEditModal] = useState(false);
  const [zoomAvatarData, setZoomAvatarData] = useState<string | null>(null);
  const [previewPost, setPreviewPost] = useState<Post | null>(null);
  const [commentPost, setCommentPost] = useState<Post | null>(null);
  const [sharePost, setSharePost] = useState<Post | null>(null);
  const [connectionsModal, setConnectionsModal] = useState<'followers' | 'following' | null>(null);
  const [showBlockConfirm, setShowBlockConfirm] = useState(false);
  const [showBanConfirm, setShowBanConfirm] = useState(false);
  const [showBadgePicker, setShowBadgePicker] = useState(false);

  useEffect(() => {
    setSelectedTab(isOwnProfile ? initialTab : 0);
  }, [initialTab, isOwnProfile, resolvedTargetId]);

  useEffect(() => {
    if (isOwnProfile || !resolvedTargetId) {
      setFetchedProfile(null);
      return;
    }
    const unsubs = [
      repo.observeProfileById(resolvedTargetId, setFetchedProfile),
      repo.observeFollowerIds(resolvedTargetId, setOtherFollowers),
      repo.observeFollowingIds(resolvedTargetId, setOtherFollowing),
    ];
    return () => unsubs.forEach((u) => u());
  }, [isOwnProfile, resolvedTargetId]);

  const usersMap = useMemo(() => {
    const map: Record<string, UserProfile> = {};
    usersState.data?.forEach((u) => {
      map[u.userId] = u;
    });
    return map;
  }, [usersState.data]);

  const profile: UserProfile = isOwnProfile
    ? currentProfile
    : fetchedProfile ||
      usersMap[resolvedTargetId] || {
        id: resolvedTargetId,
        userId: resolvedTargetId,
        username: 'user',
        displayName: 'مستخدم midogram',
        discoverable: true,
        verified: false,
        banned: false,
        online: false,
        preventChatScreenshots: false,
      };

  const userPosts = useMemo(
    () => (postsState.data || []).filter((p) => p.authorId === resolvedTargetId),
    [postsState.data, resolvedTargetId]
  );

  const savedPosts = useMemo(
    () => (postsState.data || []).filter((p) => savedPostIds.has(p.id)),
    [postsState.data, savedPostIds]
  );

  const activeFollowerSet = isOwnProfile ? followerIds : otherFollowers;
  const activeFollowingSet = isOwnProfile ? followingIds : otherFollowing;
  const isFollowing = followingIds.has(resolvedTargetId);
  const isBlockedByMe = blockedByMeIds.has(resolvedTargetId);
  const isVerified = verifiedUserIds.has(resolvedTargetId) || profile.verified;
  const badgeColor = verifiedBadgeColors[resolvedTargetId] || profile.verifiedColor;

  const handleOwnAvatarFile = async (e: React.ChangeEvent<HTMLInputElement>) => {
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

  const displayedPosts = selectedTab === 1 && isOwnProfile ? savedPosts : userPosts;

  return (
    <div className="min-h-full flex flex-col bg-white dark:bg-black">
      {/* Top Bar */}
      <header className="sticky top-0 z-20 bg-white/95 dark:bg-black/95 backdrop-blur border-b border-[#EFEFEF] dark:border-[#1F1F1F]">
        <div className="max-w-2xl mx-auto px-3 py-2 flex items-center justify-between">
          <div className="flex items-center gap-1.5 min-w-0">
            {onBack && (
              <button
                type="button"
                onClick={onBack}
                aria-label="رجوع"
                className="w-10 h-10 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
              >
                <ArrowRight className="w-5 h-5" />
              </button>
            )}
            <span className="text-lg font-extrabold truncate">@{profile.username}</span>
            {isVerified && <VerifiedBadge size={16} colorKey={badgeColor} />}
          </div>

          <div className="flex items-center gap-1">
            {isOwnProfile ? (
              <>
                <button
                  type="button"
                  onClick={onNavigateToCreatePost}
                  aria-label="إضافة منشور"
                  className="w-10 h-10 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
                >
                  <Plus className="w-5 h-5" />
                </button>
                <button
                  type="button"
                  onClick={onOpenSettings}
                  aria-label="الإعدادات"
                  className="w-10 h-10 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
                >
                  <Settings className="w-5 h-5" />
                </button>
              </>
            ) : (
              <div className="relative">
                <button
                  type="button"
                  onClick={() => setMenuOpen((o) => !o)}
                  aria-label="خيارات الحساب"
                  className="w-10 h-10 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
                >
                  <MoreVertical className="w-5 h-5" />
                </button>
                {menuOpen && (
                  <div className="absolute left-0 top-10 z-30 w-56 rounded-xl border border-[#DBDBDB] dark:border-[#262626] bg-white dark:bg-[#121212] shadow-lg overflow-hidden">
                    <button
                      type="button"
                      onClick={() => {
                        setMenuOpen(false);
                        if (isBlockedByMe) unblockUser(resolvedTargetId);
                        else setShowBlockConfirm(true);
                      }}
                      className="w-full px-3.5 py-3 text-sm font-semibold text-[#FF3040] flex items-center gap-2.5 hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
                    >
                      <Ban className="w-4 h-4" />
                      <span>{isBlockedByMe ? 'إلغاء حظر المستخدم' : 'حظر المستخدم'}</span>
                    </button>

                    {isDeveloper && (
                      <>
                        <button
                          type="button"
                          onClick={() => {
                            setMenuOpen(false);
                            setShowBadgePicker(true);
                          }}
                          className="w-full px-3.5 py-3 text-sm font-semibold text-[#0095F6] flex items-center gap-2.5 hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
                        >
                          <ShieldCheck className="w-4 h-4" />
                          <span>اختيار شارة التوثيق الملونة</span>
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            setMenuOpen(false);
                            if (profile.banned) setUserBanned(resolvedTargetId, false);
                            else setShowBanConfirm(true);
                          }}
                          className="w-full px-3.5 py-3 text-sm font-semibold text-[#FF3040] flex items-center gap-2.5 hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
                        >
                          <ShieldAlert className="w-4 h-4" />
                          <span>{profile.banned ? 'رفع الحظر العام' : 'حظر عام من التطبيق'}</span>
                        </button>
                      </>
                    )}
                  </div>
                )}
              </div>
            )}
          </div>
        </div>
      </header>

      {/* Main Content */}
      <main className="flex-1 w-full max-w-2xl mx-auto pb-8">
        <section className="px-4 py-5 space-y-4">
          <div className="flex items-center gap-5">
            {isOwnProfile ? (
              <div className="relative shrink-0">
                <label className="cursor-pointer block">
                  <UserAvatar
                    photoUrl={profile.photoUrl}
                    displayName={profile.displayName}
                    size={84}
                    onLongClick={() => profile.photoUrl && setZoomAvatarData(profile.photoUrl)}
                  />
                  <span className="absolute bottom-0 right-0 w-7 h-7 rounded-full bg-[#0095F6] text-white border-2 border-white dark:border-black flex items-center justify-center">
                    <Camera className="w-3.5 h-3.5" />
                  </span>
                  <input
                    type="file"
                    accept="image/*"
                    className="hidden"
                    onChange={handleOwnAvatarFile}
                  />
                </label>
              </div>
            ) : (
              <UserAvatar
                photoUrl={profile.photoUrl}
                displayName={profile.displayName}
                size={84}
                isOnline={profile.online}
                onClick={() => profile.photoUrl && setZoomAvatarData(profile.photoUrl)}
              />
            )}

            <div className="flex-1 grid grid-cols-3 text-center gap-2">
              <div className="py-1">
                <p className="text-lg font-extrabold">{userPosts.length}</p>
                <p className="text-xs text-[#737373] dark:text-[#A8A8A8]">منشورات</p>
              </div>
              <button
                type="button"
                onClick={() => setConnectionsModal('followers')}
                className="py-1 rounded-xl hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
              >
                <p className="text-lg font-extrabold">{activeFollowerSet.size}</p>
                <p className="text-xs text-[#737373] dark:text-[#A8A8A8]">متابِعون</p>
              </button>
              <button
                type="button"
                onClick={() => setConnectionsModal('following')}
                className="py-1 rounded-xl hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
              >
                <p className="text-lg font-extrabold">{activeFollowingSet.size}</p>
                <p className="text-xs text-[#737373] dark:text-[#A8A8A8]">أتابعهم</p>
              </button>
            </div>
          </div>

          <div className="space-y-1">
            <div className="flex items-center gap-1.5">
              <h1 className="text-base font-extrabold">{profile.displayName}</h1>
              {isVerified && <VerifiedBadge size={16} colorKey={badgeColor} />}
              {profile.banned && (
                <span className="px-2 py-0.5 rounded bg-[#FF3040]/15 text-[#FF3040] text-[10px] font-bold">
                  حساب محظور
                </span>
              )}
            </div>
            {profile.bio && (
              <p className="text-sm leading-relaxed whitespace-pre-wrap text-[#262626] dark:text-[#E5E5E5]">
                {profile.bio}
              </p>
            )}
          </div>

          {/* Action Buttons */}
          {isOwnProfile ? (
            <div className="grid grid-cols-2 gap-2.5">
              <button
                type="button"
                onClick={() => setShowEditModal(true)}
                className="h-10 rounded-xl bg-[#EFEFEF] dark:bg-[#262626] text-sm font-bold hover:opacity-90 cursor-pointer"
              >
                تعديل الملف الشخصي
              </button>
              <button
                type="button"
                onClick={onOpenSettings}
                className="h-10 rounded-xl bg-[#EFEFEF] dark:bg-[#262626] text-sm font-bold hover:opacity-90 cursor-pointer"
              >
                الإعدادات
              </button>
            </div>
          ) : isBlockedByMe ? (
            <button
              type="button"
              onClick={() => unblockUser(resolvedTargetId)}
              className="w-full h-10 rounded-xl bg-[#FF3040]/15 text-[#FF3040] text-sm font-bold cursor-pointer"
            >
              إلغاء الحظر
            </button>
          ) : (
            <div className="grid grid-cols-2 gap-2.5">
              <button
                type="button"
                onClick={() => toggleFollow(resolvedTargetId)}
                className={`h-10 rounded-xl text-sm font-bold transition cursor-pointer ${
                  isFollowing
                    ? 'bg-[#EFEFEF] dark:bg-[#262626] text-[#111111] dark:text-white'
                    : 'bg-[#0095F6] text-white hover:bg-[#0081D6]'
                }`}
              >
                {isFollowing ? 'يتابَع' : 'متابعة'}
              </button>
              <button
                type="button"
                onClick={async () => {
                  const cid = await openDirectChatWith(profile);
                  if (cid) onOpenDirectChat(cid);
                }}
                className="h-10 rounded-xl bg-[#EFEFEF] dark:bg-[#262626] text-sm font-bold hover:opacity-90 cursor-pointer"
              >
                مراسلة
              </button>
            </div>
          )}
        </section>

        {/* Grid Tabs */}
        <div className="border-t border-b border-[#EFEFEF] dark:border-[#1F1F1F] flex">
          <button
            type="button"
            onClick={() => setSelectedTab(0)}
            className={`flex-1 h-11 flex items-center justify-center gap-1.5 text-xs font-bold border-b-2 cursor-pointer ${
              selectedTab === 0
                ? 'border-[#111111] dark:border-white text-[#111111] dark:text-white'
                : 'border-transparent text-[#737373]'
            }`}
          >
            <LayoutGrid className="w-4 h-4" />
            <span>المنشورات</span>
          </button>

          {isOwnProfile && (
            <button
              type="button"
              onClick={() => setSelectedTab(1)}
              className={`flex-1 h-11 flex items-center justify-center gap-1.5 text-xs font-bold border-b-2 cursor-pointer ${
                selectedTab === 1
                  ? 'border-[#111111] dark:border-white text-[#111111] dark:text-white'
                  : 'border-transparent text-[#737373]'
              }`}
            >
              <Bookmark className="w-4 h-4" />
              <span>المحفوظات</span>
            </button>
          )}
        </div>

        {/* Posts Grid */}
        {displayedPosts.length === 0 ? (
          <div className="py-16 px-6 text-center space-y-3">
            <p className="text-sm text-[#737373] dark:text-[#A8A8A8]">
              {selectedTab === 1
                ? 'لا توجد منشورات محفوظة بعد.'
                : 'لا توجد منشورات بعد.'}
            </p>
            {isOwnProfile && selectedTab === 0 && (
              <button
                type="button"
                onClick={onNavigateToCreatePost}
                className="px-5 py-2.5 rounded-xl bg-[#0095F6] text-white text-sm font-bold cursor-pointer"
              >
                انشر أول لحظة لك
              </button>
            )}
          </div>
        ) : (
          <div className="grid grid-cols-3 gap-[2px] pt-[2px]">
            {displayedPosts.map((post) => (
              <button
                key={post.id}
                type="button"
                onClick={() => setPreviewPost(post)}
                className="relative aspect-square bg-[#F5F5F5] dark:bg-[#121212] overflow-hidden cursor-pointer group"
              >
                {post.imageData ? (
                  <EncodedPhotoImage
                    imageData={post.imageData}
                    alt={post.caption || 'منشور'}
                    className="w-full h-full object-cover group-hover:scale-105 transition-transform"
                  />
                ) : (
                  <div
                    className="w-full h-full p-2.5 flex items-center justify-center text-center"
                    style={{ backgroundColor: parseHexColor(post.accentHex) }}
                  >
                    <span className="text-white text-xs font-bold line-clamp-4">
                      {post.caption}
                    </span>
                  </div>
                )}

                {post.videoData && (
                  <span className="absolute top-2 left-2 w-6 h-6 rounded-full bg-black/60 text-white flex items-center justify-center">
                    <Film className="w-3.5 h-3.5" />
                  </span>
                )}
                {!post.videoData && post.audioData && (
                  <span className="absolute top-2 left-2 w-6 h-6 rounded-full bg-black/60 text-white flex items-center justify-center">
                    <Music className="w-3.5 h-3.5" />
                  </span>
                )}
              </button>
            ))}
          </div>
        )}
      </main>

      {/* Edit Profile Modal */}
      {showEditModal && (
        <EditProfileModal
          profile={currentProfile}
          isSubmitting={isSubmitting}
          onSave={async (displayName, username, bio) => {
            const ok = await updateProfile({ displayName, username, bio });
            if (ok) setShowEditModal(false);
          }}
          onDismiss={() => setShowEditModal(false)}
        />
      )}

      {/* Post Preview Modal */}
      {previewPost && (
        <div
          className="fixed inset-0 z-40 bg-black/70 flex items-center justify-center p-2 sm:p-4"
          onClick={() => setPreviewPost(null)}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-lg max-h-[90vh] overflow-y-auto rounded-2xl bg-white dark:bg-black border border-[#DBDBDB] dark:border-[#262626]"
          >
            <div className="sticky top-0 z-10 px-4 py-2.5 bg-white/95 dark:bg-black/95 border-b border-[#EFEFEF] dark:border-[#1F1F1F] flex items-center justify-between">
              <span className="text-sm font-bold">معاينة المنشور</span>
              <button
                type="button"
                onClick={() => setPreviewPost(null)}
                className="w-8 h-8 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>
            <PostCard
              post={previewPost}
              isLiked={likedPostIds.has(previewPost.id)}
              isSaved={savedPostIds.has(previewPost.id)}
              isOwnPost={previewPost.authorId === activeAccountId}
              canDeleteAsDeveloper={isDeveloper && previewPost.authorId !== activeAccountId}
              isFollowingAuthor={followingIds.has(previewPost.authorId)}
              authorVerified={
                verifiedUserIds.has(previewPost.authorId) ||
                Boolean(usersMap[previewPost.authorId]?.verified)
              }
              authorVerifiedColor={
                verifiedBadgeColors[previewPost.authorId] ||
                usersMap[previewPost.authorId]?.verifiedColor
              }
              onLikeClick={() => toggleLike(previewPost.id)}
              onSaveClick={() => toggleSavePost(previewPost.id)}
              onCommentClick={() => setCommentPost(previewPost)}
              onAuthorClick={() => {
                setPreviewPost(null);
                onOpenUserProfile(previewPost.authorId);
              }}
              onFollowClick={() => toggleFollow(previewPost.authorId)}
              onMessageAuthorClick={() => setSharePost(previewPost)}
              onDeleteClick={() => {
                deletePost(previewPost.id);
                setPreviewPost(null);
              }}
              onOpenReel={() => {
                const pid = previewPost.id;
                setPreviewPost(null);
                onOpenReel(pid);
              }}
            />
          </div>
        </div>
      )}

      {commentPost && (
        <CommentsModal
          post={commentPost}
          onDismiss={() => setCommentPost(null)}
          onOpenUserProfile={onOpenUserProfile}
        />
      )}

      {sharePost && (
        <SharePostModal
          post={sharePost}
          onDismiss={() => setSharePost(null)}
          onOpenDirectChat={onOpenDirectChat}
          onOpenGroupChat={onOpenGroupChat}
        />
      )}

      {connectionsModal && (
        <ConnectionsListModal
          title={connectionsModal === 'followers' ? 'المتابِعون' : 'أتابعهم'}
          userIds={Array.from(connectionsModal === 'followers' ? activeFollowerSet : activeFollowingSet)}
          usersMap={usersMap}
          verifiedUserIds={verifiedUserIds}
          verifiedBadgeColors={verifiedBadgeColors}
          onSelectUser={(uid) => {
            setConnectionsModal(null);
            onOpenUserProfile(uid);
          }}
          onDismiss={() => setConnectionsModal(null)}
        />
      )}

      {zoomAvatarData && (
        <FullscreenZoomableImageDialog
          imageData={zoomAvatarData}
          title={profile.displayName}
          onDismiss={() => setZoomAvatarData(null)}
        />
      )}

      {showBlockConfirm && (
        <ConfirmModal
          title={`حظر @${profile.username}؟`}
          description="لن يتمكن من مراسلتك أو التواصل معك في المحادثات الخاصة."
          confirmLabel="حظر المستخدم"
          onConfirm={async () => {
            setShowBlockConfirm(false);
            await blockUser(resolvedTargetId);
          }}
          onDismiss={() => setShowBlockConfirm(false)}
        />
      )}

      {showBanConfirm && (
        <ConfirmModal
          title={`حظر @${profile.username} من التطبيق؟`}
          description="سيُمنع هذا الحساب من استخدام التطبيق بشكل كامل."
          confirmLabel="تنفيذ الحظر العام"
          onConfirm={async () => {
            setShowBanConfirm(false);
            await setUserBanned(resolvedTargetId, true);
          }}
          onDismiss={() => setShowBanConfirm(false)}
        />
      )}

      {showBadgePicker && (
        <BadgeColorPickerSheet
          targetDisplayName={profile.displayName}
          isCurrentlyVerified={isVerified}
          currentColorKey={badgeColor}
          onSelectBadgeColor={async (style) => {
            await setUserVerified(resolvedTargetId, true, style.key);
            setShowBadgePicker(false);
          }}
          onRemoveVerification={async () => {
            await setUserVerified(resolvedTargetId, false, null);
            setShowBadgePicker(false);
          }}
          onDismiss={() => setShowBadgePicker(false)}
        />
      )}
    </div>
  );
};

const EditProfileModal: React.FC<{
  profile: UserProfile;
  isSubmitting: boolean;
  onSave: (displayName: string, username: string, bio: string) => Promise<void>;
  onDismiss: () => void;
}> = ({ profile, isSubmitting, onSave, onDismiss }) => {
  const [displayName, setDisplayName] = useState(profile.displayName);
  const [username, setUsername] = useState(profile.username);
  const [bio, setBio] = useState(profile.bio || '');

  return (
    <div
      className="fixed inset-0 z-50 bg-black/60 flex items-end sm:items-center justify-center p-0 sm:p-4"
      onClick={onDismiss}
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className="w-full sm:max-w-md rounded-t-3xl sm:rounded-2xl bg-white dark:bg-[#121212] border border-[#DBDBDB] dark:border-[#262626] p-5 space-y-4"
      >
        <div className="flex items-center justify-between">
          <h3 className="text-lg font-bold">تعديل الملف الشخصي</h3>
          <button
            type="button"
            onClick={onDismiss}
            className="w-9 h-9 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="space-y-3">
          <div>
            <label className="text-xs font-bold text-[#737373] block mb-1">الاسم</label>
            <input
              type="text"
              value={displayName}
              maxLength={50}
              onChange={(e) => setDisplayName(e.target.value)}
              className="w-full h-11 px-4 rounded-xl bg-[#F5F5F5] dark:bg-[#1E1E1E] border border-[#DBDBDB] dark:border-[#262626] text-sm outline-none focus:border-[#0095F6]"
            />
          </div>
          <div>
            <label className="text-xs font-bold text-[#737373] block mb-1">اسم المستخدم (بالإنجليزية)</label>
            <input
              type="text"
              dir="ltr"
              value={username}
              maxLength={30}
              onChange={(e) => setUsername(e.target.value)}
              className="w-full h-11 px-4 rounded-xl bg-[#F5F5F5] dark:bg-[#1E1E1E] border border-[#DBDBDB] dark:border-[#262626] text-sm outline-none focus:border-[#0095F6]"
            />
          </div>
          <div>
            <label className="text-xs font-bold text-[#737373] block mb-1">النبذة التعريفية</label>
            <textarea
              value={bio}
              maxLength={200}
              rows={3}
              onChange={(e) => setBio(e.target.value)}
              className="w-full p-3.5 rounded-xl bg-[#F5F5F5] dark:bg-[#1E1E1E] border border-[#DBDBDB] dark:border-[#262626] text-sm outline-none focus:border-[#0095F6] resize-none"
            />
          </div>
        </div>

        <button
          type="button"
          disabled={!displayName.trim() || !username.trim() || isSubmitting}
          onClick={() => onSave(displayName, username, bio)}
          className="w-full h-11 rounded-xl bg-[#0095F6] text-white text-sm font-bold flex items-center justify-center gap-2 disabled:opacity-50 cursor-pointer"
        >
          {isSubmitting ? <Loader2 className="w-4 h-4 animate-spin" /> : <Check className="w-4 h-4" />}
          <span>حفظ التغييرات</span>
        </button>
      </div>
    </div>
  );
};

const ConnectionsListModal: React.FC<{
  title: string;
  userIds: string[];
  usersMap: Record<string, UserProfile>;
  verifiedUserIds: Set<string>;
  verifiedBadgeColors: Record<string, string>;
  onSelectUser: (uid: string) => void;
  onDismiss: () => void;
}> = ({ title, userIds, usersMap, verifiedUserIds, verifiedBadgeColors, onSelectUser, onDismiss }) => (
  <div
    className="fixed inset-0 z-50 bg-black/60 flex items-end sm:items-center justify-center p-0 sm:p-4"
    onClick={onDismiss}
  >
    <div
      onClick={(e) => e.stopPropagation()}
      className="w-full sm:max-w-md rounded-t-3xl sm:rounded-2xl bg-white dark:bg-[#121212] border border-[#DBDBDB] dark:border-[#262626] p-5 space-y-3 max-h-[80vh] flex flex-col"
    >
      <div className="flex items-center justify-between">
        <h3 className="text-lg font-bold">
          {title} ({userIds.length})
        </h3>
        <button
          type="button"
          onClick={onDismiss}
          className="w-9 h-9 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
        >
          <X className="w-5 h-5" />
        </button>
      </div>

      <div className="flex-1 overflow-y-auto space-y-1">
        {userIds.length === 0 ? (
          <p className="text-center text-sm text-[#737373] py-8">القائمة فارغة حالياً</p>
        ) : (
          userIds.map((uid) => {
            const u = usersMap[uid];
            const name = u?.displayName || 'مستخدم midogram';
            return (
              <button
                key={uid}
                type="button"
                onClick={() => onSelectUser(uid)}
                className="w-full flex items-center gap-3 p-2.5 rounded-xl hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] text-right cursor-pointer"
              >
                <UserAvatar photoUrl={u?.photoUrl} displayName={name} size={42} />
                <div className="flex-1 min-w-0">
                  <p className="text-sm font-bold truncate flex items-center gap-1">
                    <span className="truncate">{name}</span>
                    {(u?.verified || verifiedUserIds.has(uid)) && (
                      <VerifiedBadge
                        size={14}
                        colorKey={verifiedBadgeColors[uid] || u?.verifiedColor}
                      />
                    )}
                  </p>
                  {u?.username && <p className="text-xs text-[#737373]">@{u.username}</p>}
                </div>
              </button>
            );
          })
        )}
      </div>
    </div>
  </div>
);

const ConfirmModal: React.FC<{
  title: string;
  description: string;
  confirmLabel: string;
  onConfirm: () => Promise<void>;
  onDismiss: () => void;
}> = ({ title, description, confirmLabel, onConfirm, onDismiss }) => (
  <div
    className="fixed inset-0 z-50 bg-black/60 flex items-center justify-center p-4"
    onClick={onDismiss}
  >
    <div
      onClick={(e) => e.stopPropagation()}
      className="w-full max-w-sm rounded-2xl bg-white dark:bg-[#121212] border border-[#DBDBDB] dark:border-[#262626] p-5 space-y-4"
    >
      <h3 className="text-base font-bold">{title}</h3>
      <p className="text-sm text-[#737373] dark:text-[#A8A8A8]">{description}</p>
      <div className="flex gap-2">
        <button
          type="button"
          onClick={onDismiss}
          className="flex-1 h-10 rounded-xl bg-[#EFEFEF] dark:bg-[#262626] text-sm font-bold cursor-pointer"
        >
          إلغاء
        </button>
        <button
          type="button"
          onClick={onConfirm}
          className="flex-1 h-10 rounded-xl bg-[#FF3040] text-white text-sm font-bold cursor-pointer"
        >
          {confirmLabel}
        </button>
      </div>
    </div>
  </div>
);
