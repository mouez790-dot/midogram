import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  Bookmark,
  Film,
  Heart,
  Loader2,
  MessageCircle,
  Play,
  Plus,
  Send,
  Trash2,
  Volume2,
  VolumeX,
} from 'lucide-react';
import { useSocial } from '../context/SocialContext';
import { sharedAudioPlayer } from '../services/audioPlayer';
import type { Post, UserProfile } from '../types/social';
import { formatRelativeArabicTime, parseHexColor } from '../utils/media';
import {
  CommentsModal,
  EncodedPhotoImage,
  ErrorStateView,
  SharePostModal,
  UserAvatar,
  VerifiedBadge,
  VideoReelSurfacePlayer,
} from '../components/CommonComponents';

interface ReelsScreenProps {
  initialPostId?: string | null;
  onNavigateToCreatePost: () => void;
  onOpenUserProfile: (userId: string) => void;
  onOpenDirectChat: (chatId: string) => void;
  onOpenGroupChat: (groupId: string) => void;
}

export const ReelsScreen: React.FC<ReelsScreenProps> = ({
  initialPostId,
  onNavigateToCreatePost,
  onOpenUserProfile,
  onOpenDirectChat,
  onOpenGroupChat,
}) => {
  const {
    postsState,
    usersState,
    storiesState,
    verifiedUserIds,
    verifiedBadgeColors,
    likedPostIds,
    savedPostIds,
    followingIds,
    currentProfile,
    activeAccountId,
    toggleLike,
    toggleSavePost,
    toggleFollow,
    deletePost,
    isDeveloper,
  } = useSocial();

  const [commentPost, setCommentPost] = useState<Post | null>(null);
  const [sharePost, setSharePost] = useState<Post | null>(null);
  const [activeIndex, setActiveIndex] = useState(0);
  const containerRef = useRef<HTMLDivElement | null>(null);

  const usersMap = useMemo(() => {
    const map: Record<string, UserProfile> = {};
    usersState.data?.forEach((u) => {
      map[u.userId] = u;
    });
    return map;
  }, [usersState.data]);

  const storyAuthorIds = useMemo(
    () => new Set((storiesState.data || []).map((s) => s.authorId)),
    [storiesState.data]
  );

  const reels = postsState.data || [];

  useEffect(() => {
    return () => {
      sharedAudioPlayer.stop();
    };
  }, []);

  // Scroll to initialPostId if requested
  useEffect(() => {
    if (!initialPostId || reels.length === 0 || !containerRef.current) return;
    const idx = reels.findIndex((p) => p.id === initialPostId);
    if (idx >= 0) {
      setActiveIndex(idx);
      const child = containerRef.current.children[idx] as HTMLElement | undefined;
      child?.scrollIntoView({ behavior: 'auto' });
    }
  }, [initialPostId, reels.length]);

  // Auto-play audio track when active reel is PHOTO_AUDIO
  const activeReel = reels[activeIndex];
  useEffect(() => {
    sharedAudioPlayer.stop();
    if (activeReel && !activeReel.videoData && activeReel.audioData) {
      sharedAudioPlayer.togglePlay(`reel_aud_${activeReel.id}`, activeReel.audioData, true);
    }
  }, [activeReel?.id]);

  const handleScroll = () => {
    const el = containerRef.current;
    if (!el || el.clientHeight === 0) return;
    const idx = Math.round(el.scrollTop / el.clientHeight);
    if (idx !== activeIndex && idx >= 0 && idx < reels.length) {
      setActiveIndex(idx);
    }
  };

  return (
    <div className="relative w-full h-[calc(100dvh-64px)] md:h-dvh bg-black text-white overflow-hidden">
      {/* Top Overlay Header */}
      <div className="absolute top-0 inset-x-0 z-20 px-4 py-3 bg-gradient-to-b from-black/70 to-transparent flex items-center justify-between pointer-events-none">
        <h1 className="text-xl font-bold pointer-events-auto">ريلز</h1>
        <button
          type="button"
          onClick={onNavigateToCreatePost}
          aria-label="نشر جديد"
          className="w-10 h-10 rounded-full flex items-center justify-center hover:bg-white/15 cursor-pointer pointer-events-auto"
        >
          <Plus className="w-6 h-6 text-white" />
        </button>
      </div>

      {postsState.status === 'loading' ? (
        <div className="w-full h-full flex items-center justify-center">
          <Loader2 className="w-8 h-8 animate-spin text-white" />
        </div>
      ) : postsState.status === 'error' ? (
        <div className="w-full h-full flex items-center justify-center">
          <ErrorStateView message={postsState.message || 'تعذر تحميل الريلز'} />
        </div>
      ) : reels.length === 0 ? (
        <div className="w-full h-full px-8 flex flex-col items-center justify-center text-center">
          <Film className="w-16 h-16 text-white/75 mb-4" />
          <h2 className="text-xl font-bold mb-1.5">لا توجد مقاطع ريلز بعد</h2>
          <p className="text-sm text-white/75 mb-5">
            كن أول من يشارك لحظة مميزة لتظهر في الريلز
          </p>
          <button
            type="button"
            onClick={onNavigateToCreatePost}
            className="px-5 py-2.5 rounded-xl bg-[#0095F6] text-white text-sm font-bold flex items-center gap-1.5 cursor-pointer"
          >
            <Plus className="w-4 h-4" />
            <span>إضافة ريلز / منشور</span>
          </button>
        </div>
      ) : (
        <div
          ref={containerRef}
          onScroll={handleScroll}
          className="w-full h-full overflow-y-auto snap-y snap-mandatory no-scrollbar"
        >
          {reels.map((post, idx) => {
            const isOwn = post.authorId === activeAccountId;
            const authorVerified =
              verifiedUserIds.has(post.authorId) ||
              Boolean(usersMap[post.authorId]?.verified) ||
              (isOwn && currentProfile.verified);
            const badgeColor =
              verifiedBadgeColors[post.authorId] || usersMap[post.authorId]?.verifiedColor;

            return (
              <ReelPageItem
                key={post.id}
                post={post}
                isCurrentPage={idx === activeIndex}
                isLiked={likedPostIds.has(post.id)}
                isSaved={savedPostIds.has(post.id)}
                isOwnPost={isOwn}
                canDeleteAsDeveloper={isDeveloper && !isOwn}
                isFollowingAuthor={followingIds.has(post.authorId)}
                authorHasStory={storyAuthorIds.has(post.authorId)}
                authorVerified={authorVerified}
                authorVerifiedColor={badgeColor}
                onLikeClick={() => toggleLike(post.id)}
                onSaveClick={() => toggleSavePost(post.id)}
                onCommentClick={() => setCommentPost(post)}
                onShareClick={() => setSharePost(post)}
                onAuthorClick={() => onOpenUserProfile(post.authorId)}
                onFollowClick={() => toggleFollow(post.authorId)}
                onDeleteClick={() => deletePost(post.id)}
              />
            );
          })}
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
    </div>
  );
};

const ReelPageItem: React.FC<{
  post: Post;
  isCurrentPage: boolean;
  isLiked: boolean;
  isSaved: boolean;
  isOwnPost: boolean;
  canDeleteAsDeveloper?: boolean;
  isFollowingAuthor: boolean;
  authorHasStory: boolean;
  authorVerified: boolean;
  authorVerifiedColor?: string | null;
  onLikeClick: () => void;
  onSaveClick: () => void;
  onCommentClick: () => void;
  onShareClick: () => void;
  onAuthorClick: () => void;
  onFollowClick: () => void;
  onDeleteClick: () => void;
}> = ({
  post,
  isCurrentPage,
  isLiked,
  isSaved,
  isOwnPost,
  canDeleteAsDeveloper = false,
  isFollowingAuthor,
  authorHasStory,
  authorVerified,
  authorVerifiedColor,
  onLikeClick,
  onSaveClick,
  onCommentClick,
  onShareClick,
  onAuthorClick,
  onFollowClick,
  onDeleteClick,
}) => {
  const [showDoubleTapHeart, setShowDoubleTapHeart] = useState(false);
  const [isMuted, setIsMuted] = useState(false);
  const [isPaused, setIsPaused] = useState(false);
  const lastTapRef = useRef(0);

  const handleSurfaceClick = () => {
    const now = Date.now();
    if (now - lastTapRef.current < 280) {
      setShowDoubleTapHeart(true);
      setTimeout(() => setShowDoubleTapHeart(false), 680);
      if (!isLiked) onLikeClick();
      lastTapRef.current = 0;
    } else {
      lastTapRef.current = now;
      if (post.videoData) {
        setIsPaused((p) => !p);
      }
    }
  };

  return (
    <div className="relative w-full h-full snap-start shrink-0 flex items-center justify-center bg-black overflow-hidden">
      {/* Media Container */}
      <div
        onClick={handleSurfaceClick}
        className="w-full h-full max-w-[480px] mx-auto relative cursor-pointer select-none"
      >
        {post.videoData ? (
          <>
            <VideoReelSurfacePlayer
              videoKey={`reel_${post.id}`}
              videoBase64={post.videoData}
              isActive={isCurrentPage && !isPaused}
              isMuted={isMuted}
              showMuteBadge={false}
              className="w-full h-full"
            />
            {isPaused && (
              <div className="absolute inset-0 flex items-center justify-center pointer-events-none">
                <div className="w-16 h-16 rounded-full bg-black/50 flex items-center justify-center">
                  <Play className="w-8 h-8 text-white fill-white" />
                </div>
              </div>
            )}
          </>
        ) : post.imageData ? (
          <EncodedPhotoImage
            imageData={post.imageData}
            alt={post.caption || `ريلز من ${post.authorName}`}
            className="w-full h-full object-cover"
          />
        ) : (
          <div
            className="w-full h-full px-8 flex items-center justify-center text-center"
            style={{
              background: `linear-gradient(180deg, ${parseHexColor(
                post.accentHex
              )}, ${parseHexColor(post.accentHex)}A6, #0E0E10)`,
            }}
          >
            <p className="text-2xl font-bold leading-relaxed text-white">{post.caption}</p>
          </div>
        )}

        {/* Bottom Scrim */}
        <div className="absolute inset-x-0 bottom-0 h-60 bg-gradient-to-t from-black/80 via-black/30 to-transparent pointer-events-none" />

        {showDoubleTapHeart && (
          <div className="absolute inset-0 flex items-center justify-center pointer-events-none z-20">
            <Heart className="w-24 h-24 fill-white text-white animate-heart-burst drop-shadow-xl" />
          </div>
        )}

        {/* Bottom Metadata & Action Rail */}
        <div
          onClick={(e) => e.stopPropagation()}
          className="absolute inset-x-0 bottom-0 p-4 flex items-end justify-between gap-3 z-10"
        >
          {/* Author & Caption */}
          <div className="flex-1 min-w-0 space-y-2">
            <div className="flex items-center gap-2.5 flex-wrap">
              <button
                type="button"
                onClick={onAuthorClick}
                className="flex items-center gap-2 text-right cursor-pointer min-w-0"
              >
                <UserAvatar
                  photoUrl={post.authorPhotoUrl}
                  displayName={post.authorName}
                  size={40}
                  hasStoryRing={authorHasStory}
                />
                <div className="min-w-0">
                  <div className="flex items-center gap-1">
                    <span className="text-sm font-bold text-white truncate">
                      {post.authorUsername || post.authorName}
                    </span>
                    {authorVerified && (
                      <VerifiedBadge size={14} colorKey={authorVerifiedColor} />
                    )}
                  </div>
                  {post.authorName && post.authorName !== post.authorUsername && (
                    <p className="text-[11px] text-white/80 truncate">{post.authorName}</p>
                  )}
                </div>
              </button>

              {!isOwnPost && (
                <button
                  type="button"
                  onClick={onFollowClick}
                  className="px-3 h-7 rounded-lg border border-white/80 text-white text-xs font-bold hover:bg-white/15 cursor-pointer"
                >
                  {isFollowingAuthor ? 'تتابعه' : 'متابعة'}
                </button>
              )}
            </div>

            {(post.imageData || post.videoData) && post.caption && (
              <p className="text-sm text-white line-clamp-3">{post.caption}</p>
            )}

            <p className="text-[11px] text-white/70">
              {formatRelativeArabicTime(post.createdAt)}
            </p>
          </div>

          {/* Right/End Action Rail */}
          <div className="flex flex-col items-center gap-3 shrink-0">
            {post.videoData && (
              <ReelRailButton
                icon={isMuted ? <VolumeX className="w-6 h-6" /> : <Volume2 className="w-6 h-6" />}
                label={isMuted ? 'صامت' : 'صوت'}
                onClick={() => setIsMuted((m) => !m)}
              />
            )}

            <ReelRailButton
              icon={
                <Heart
                  className={`w-6 h-6 ${isLiked ? 'fill-[#FF3040] text-[#FF3040]' : 'text-white'}`}
                />
              }
              label={String(post.likesCount)}
              onClick={onLikeClick}
            />

            <ReelRailButton
              icon={<MessageCircle className="w-6 h-6 text-white" />}
              label={String(post.commentsCount)}
              onClick={onCommentClick}
            />

            <ReelRailButton
              icon={<Send className="w-6 h-6 text-white" />}
              label="مشاركة"
              onClick={onShareClick}
            />

            <ReelRailButton
              icon={
                <Bookmark
                  className={`w-6 h-6 ${isSaved ? 'fill-white text-white' : 'text-white'}`}
                />
              }
              label={isSaved ? 'محفوظ' : 'حفظ'}
              onClick={onSaveClick}
            />

            {(isOwnPost || canDeleteAsDeveloper) && (
              <ReelRailButton
                icon={<Trash2 className="w-5 h-5 text-[#FF3040]" />}
                label="حذف"
                onClick={() => {
                  if (
                    !isOwnPost &&
                    canDeleteAsDeveloper &&
                    !window.confirm(
                      `حذف منشور ${post.authorUsername || post.authorName} نهائيًا؟`
                    )
                  ) {
                    return;
                  }
                  onDeleteClick();
                }}
              />
            )}
          </div>
        </div>
      </div>
    </div>
  );
};

const ReelRailButton: React.FC<{
  icon: React.ReactNode;
  label: string;
  onClick: () => void;
}> = ({ icon, label, onClick }) => (
  <button
    type="button"
    onClick={onClick}
    className="flex flex-col items-center gap-0.5 min-w-[44px] cursor-pointer"
  >
    <span className="w-10 h-10 rounded-full flex items-center justify-center hover:bg-white/10">
      {icon}
    </span>
    <span className="text-[11px] font-bold text-white">{label}</span>
  </button>
);
