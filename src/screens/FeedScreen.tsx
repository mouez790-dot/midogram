import React, { useMemo, useState } from 'react';
import {
  Heart,
  Loader2,
  MessageCircle,
  Plus,
  Radio,
  Send,
  X,
} from 'lucide-react';
import { useSocial } from '../context/SocialContext';
import { useActiveAppIcon } from '../services/appIcon';
import type { Post, Story, UserProfile } from '../types/social';
import {
  CommentsModal,
  ErrorStateView,
  PostCard,
  SharePostModal,
  StoryViewerModal,
  UserAvatar,
  VerifiedBadge,
} from '../components/CommonComponents';

interface FeedScreenProps {
  onNavigateToCreatePost: () => void;
  onNavigateToCreateStory: () => void;
  onNavigateToChats: () => void;
  onOpenUserProfile: (userId: string) => void;
  onOpenDirectChat: (chatId: string) => void;
  onOpenGroupChat: (groupId: string) => void;
  onOpenReel: (postId: string) => void;
  onStartLiveBroadcast: () => void;
  onOpenLiveStream: (streamId: string) => void;
}

export const FeedScreen: React.FC<FeedScreenProps> = ({
  onNavigateToCreatePost,
  onNavigateToCreateStory,
  onNavigateToChats,
  onOpenUserProfile,
  onOpenDirectChat,
  onOpenGroupChat,
  onOpenReel,
  onStartLiveBroadcast,
  onOpenLiveStream,
}) => {
  const {
    postsState,
    storiesState,
    activeLiveStreams,
    usersState,
    likedPostIds,
    savedPostIds,
    followingIds,
    followerIds,
    currentProfile,
    activeAccountId,
    verifiedUserIds,
    verifiedBadgeColors,
    toggleLike,
    toggleSavePost,
    toggleFollow,
    deletePost,
    isDeveloper,
  } = useSocial();

  const [commentPost, setCommentPost] = useState<Post | null>(null);
  const [sharePost, setSharePost] = useState<Post | null>(null);
  const [selectedStory, setSelectedStory] = useState<Story | null>(null);
  const [showActivity, setShowActivity] = useState(false);

  const usersMap = useMemo(() => {
    const map: Record<string, UserProfile> = {};
    usersState.data?.forEach((u) => {
      map[u.userId] = u;
    });
    return map;
  }, [usersState.data]);

  const stories = storiesState.data || [];
  const storyAuthorIds = useMemo(() => new Set(stories.map((s) => s.authorId)), [stories]);
  const liveStreams = useMemo(
    () => activeLiveStreams.filter((l) => l.liveActive),
    [activeLiveStreams]
  );

  const followersList = useMemo(
    () => Array.from(followerIds).map((id) => usersMap[id]).filter(Boolean),
    [followerIds, usersMap]
  );

  const ownEngagedPosts = useMemo(
    () =>
      (postsState.data || []).filter(
        (p) => p.authorId === activeAccountId && (p.likesCount > 0 || p.commentsCount > 0)
      ),
    [postsState.data, activeAccountId]
  );

  return (
    <div className="min-h-full flex flex-col bg-white dark:bg-black">
      {/* Top Instagram-style Header */}
      <header className="sticky top-0 z-20 bg-white/95 dark:bg-black/95 backdrop-blur border-b border-[#EFEFEF] dark:border-[#1F1F1F]">
        <div className="max-w-[640px] mx-auto px-4 py-2.5 flex items-center justify-between">
          <FeedBrandWordmark />

          <div className="flex items-center gap-0.5">
            <button
              type="button"
              onClick={onStartLiveBroadcast}
              aria-label="بدء بث مباشر"
              className="w-11 h-11 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
            >
              <Radio className="w-5 h-5 text-[#FF3040]" />
            </button>
            <button
              type="button"
              onClick={onNavigateToCreatePost}
              aria-label="نشر جديد"
              className="w-11 h-11 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
            >
              <Plus className="w-6 h-6" />
            </button>
            <button
              type="button"
              onClick={() => setShowActivity(true)}
              aria-label="النشاطات"
              className="w-11 h-11 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
            >
              <Heart className="w-5 h-5" />
            </button>
            <button
              type="button"
              onClick={onNavigateToChats}
              aria-label="الرسائل المباشرة"
              className="w-11 h-11 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
            >
              <Send className="w-5 h-5" />
            </button>
          </div>
        </div>
      </header>

      {/* Main Feed Column */}
      <main className="flex-1 w-full max-w-[640px] mx-auto pb-8">
        {/* Stories & Live Broadcasts Strip */}
        <section className="border-b border-[#EFEFEF] dark:border-[#1F1F1F] px-3 py-2.5 overflow-x-auto no-scrollbar">
          <div className="flex items-start gap-3">
            {/* Add Story */}
            <button
              type="button"
              onClick={onNavigateToCreateStory}
              className="flex flex-col items-center w-[76px] shrink-0 py-1 cursor-pointer group"
            >
              <div className="relative">
                <UserAvatar
                  photoUrl={currentProfile.photoUrl}
                  displayName={currentProfile.displayName}
                  size={64}
                />
                <span className="absolute bottom-0 right-0 w-6 h-6 rounded-full bg-[#0095F6] text-white border-2 border-white dark:border-black flex items-center justify-center">
                  <Plus className="w-3.5 h-3.5" />
                </span>
              </div>
              <span className="mt-1.5 text-xs truncate max-w-full">قصتك</span>
            </button>

            {/* Active Live Streams */}
            {liveStreams.map((live) => (
              <button
                key={`live_${live.id}`}
                type="button"
                onClick={() => onOpenLiveStream(live.id)}
                className="flex flex-col items-center w-[76px] shrink-0 py-1 cursor-pointer"
              >
                <div className="relative flex flex-col items-center">
                  <div className="w-[70px] h-[70px] rounded-full p-[3px] border-[2.5px] border-[#FF3040] flex items-center justify-center">
                    <UserAvatar
                      photoUrl={live.hostPhotoUrl}
                      displayName={live.hostName}
                      size={58}
                    />
                  </div>
                  <span className="-mt-2.5 px-1.5 py-0.5 rounded bg-[#FF3040] text-white text-[10px] font-bold border border-white dark:border-black">
                    مباشر
                  </span>
                </div>
                <span className="mt-1 text-xs font-bold text-[#FF3040] truncate max-w-full">
                  {live.hostUsername || live.hostName}
                </span>
              </button>
            ))}

            {/* Stories */}
            {stories.map((story) => {
              const isVer =
                verifiedUserIds.has(story.authorId) ||
                Boolean(usersMap[story.authorId]?.verified) ||
                (story.authorId === currentProfile.userId && currentProfile.verified);
              const badgeColor =
                verifiedBadgeColors[story.authorId] || usersMap[story.authorId]?.verifiedColor;

              return (
                <button
                  key={story.id}
                  type="button"
                  onClick={() => setSelectedStory(story)}
                  className="flex flex-col items-center w-[76px] shrink-0 py-1 cursor-pointer"
                >
                  <UserAvatar
                    photoUrl={story.authorPhotoUrl}
                    displayName={story.authorName}
                    size={64}
                    hasStoryRing
                  />
                  <div className="mt-1.5 flex items-center justify-center gap-0.5 max-w-full">
                    <span className="text-xs truncate">
                      {story.authorUsername || story.authorName}
                    </span>
                    {isVer && <VerifiedBadge size={12} colorKey={badgeColor} />}
                  </div>
                </button>
              );
            })}
          </div>
        </section>

        {/* Posts List */}
        {postsState.status === 'loading' ? (
          <div className="py-16 flex justify-center">
            <Loader2 className="w-7 h-7 animate-spin text-[#0095F6]" />
          </div>
        ) : postsState.status === 'error' ? (
          <ErrorStateView message={postsState.message || 'تعذر تحميل المنشورات'} />
        ) : !postsState.data || postsState.data.length === 0 ? (
          <div className="py-12 px-6 flex flex-col items-center text-center">
            <img
              src="/assets/img_empty_feed_1796752662306.jpg"
              alt="لا توجد منشورات"
              className="w-44 h-44 rounded-3xl object-cover shadow-md mb-5"
            />
            <h2 className="text-xl font-bold mb-1.5">المجتمع بانتظارك</h2>
            <p className="text-sm text-[#737373] dark:text-[#A8A8A8] max-w-xs mb-5">
              ابدأ بمشاركة أول صورة أو لحظة لتظهر في الصفحة الرئيسية
            </p>
            <button
              type="button"
              onClick={onNavigateToCreatePost}
              className="px-6 py-2.5 rounded-xl bg-[#0095F6] text-white text-sm font-bold hover:bg-[#0081D6] cursor-pointer"
            >
              مشاركة أول صورة
            </button>
          </div>
        ) : (
          <div>
            {postsState.data.map((post) => {
              const isOwn = post.authorId === activeAccountId;
              const isVerifiedAuthor =
                verifiedUserIds.has(post.authorId) ||
                Boolean(usersMap[post.authorId]?.verified) ||
                (isOwn && currentProfile.verified);
              const badgeColor =
                verifiedBadgeColors[post.authorId] || usersMap[post.authorId]?.verifiedColor;

              return (
                <PostCard
                  key={post.id}
                  post={post}
                  isLiked={likedPostIds.has(post.id)}
                  isSaved={savedPostIds.has(post.id)}
                  isOwnPost={isOwn}
                  canDeleteAsDeveloper={isDeveloper && !isOwn}
                  isFollowingAuthor={followingIds.has(post.authorId)}
                  authorHasStory={storyAuthorIds.has(post.authorId)}
                  authorVerified={isVerifiedAuthor}
                  authorVerifiedColor={badgeColor}
                  onLikeClick={() => toggleLike(post.id)}
                  onSaveClick={() => toggleSavePost(post.id)}
                  onCommentClick={() => setCommentPost(post)}
                  onAuthorClick={() => onOpenUserProfile(post.authorId)}
                  onFollowClick={() => toggleFollow(post.authorId)}
                  onMessageAuthorClick={() => setSharePost(post)}
                  onDeleteClick={() => deletePost(post.id)}
                  onOpenReel={() => onOpenReel(post.id)}
                />
              );
            })}
          </div>
        )}
      </main>

      {/* Modals */}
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

      {selectedStory && (
        <StoryViewerModal
          story={selectedStory}
          onDismiss={() => setSelectedStory(null)}
          onOpenUserProfile={onOpenUserProfile}
          onOpenDirectChat={onOpenDirectChat}
        />
      )}

      {/* Activity Sheet */}
      {showActivity && (
        <div
          className="fixed inset-0 z-50 bg-black/60 flex items-end sm:items-center justify-center p-0 sm:p-4"
          onClick={() => setShowActivity(false)}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="w-full sm:max-w-md rounded-t-3xl sm:rounded-2xl bg-white dark:bg-[#121212] border border-[#DBDBDB] dark:border-[#262626] p-5 max-h-[80vh] flex flex-col"
          >
            <div className="flex items-center justify-between pb-3 border-b border-[#EFEFEF] dark:border-[#1F1F1F]">
              <h3 className="text-lg font-bold">النشاطات</h3>
              <button
                type="button"
                onClick={() => setShowActivity(false)}
                className="w-9 h-9 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="flex-1 overflow-y-auto py-3 space-y-2.5">
              {followersList.length === 0 && ownEngagedPosts.length === 0 ? (
                <p className="text-center text-sm text-[#737373] dark:text-[#A8A8A8] py-10">
                  ستظهر هنا المتابعات والتفاعلات الجديدة على منشوراتك.
                </p>
              ) : (
                <>
                  {followersList.map((follower) => (
                    <button
                      key={`f_${follower.userId}`}
                      type="button"
                      onClick={() => {
                        setShowActivity(false);
                        onOpenUserProfile(follower.userId);
                      }}
                      className="w-full flex items-center gap-3 p-2 rounded-xl hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] text-right cursor-pointer"
                    >
                      <UserAvatar
                        photoUrl={follower.photoUrl}
                        displayName={follower.displayName}
                        size={42}
                      />
                      <div className="flex-1 text-sm flex items-center gap-1 flex-wrap">
                        <span className="font-bold">بدأ @{follower.username}</span>
                        {(follower.verified || verifiedUserIds.has(follower.userId)) && (
                          <VerifiedBadge
                            size={13}
                            colorKey={
                              verifiedBadgeColors[follower.userId] || follower.verifiedColor
                            }
                          />
                        )}
                        <span>بمتابعتك</span>
                      </div>
                    </button>
                  ))}

                  {ownEngagedPosts.map((post) => (
                    <button
                      key={`p_${post.id}`}
                      type="button"
                      onClick={() => {
                        setShowActivity(false);
                        setCommentPost(post);
                      }}
                      className="w-full flex items-center gap-3 p-2 rounded-xl hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] text-right cursor-pointer"
                    >
                      <div className="w-10 h-10 rounded-xl bg-[#FF3040]/10 text-[#FF3040] flex items-center justify-center shrink-0">
                        <MessageCircle className="w-5 h-5" />
                      </div>
                      <div className="flex-1 min-w-0">
                        <p className="text-sm font-semibold truncate">
                          {post.caption || 'منشورك'}
                        </p>
                        <p className="text-xs text-[#737373] dark:text-[#A8A8A8]">
                          {post.likesCount} إعجاب · {post.commentsCount} تعليق
                        </p>
                      </div>
                    </button>
                  ))}
                </>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

const FeedBrandWordmark: React.FC = () => {
  const activeIcon = useActiveAppIcon();
  return (
    <div className="flex items-center gap-2 select-none">
      <img
        src={activeIcon.src}
        alt="midogram"
        className="w-7 h-7 rounded-lg object-cover shadow-xs"
      />
      <span className="font-hello text-[28px] leading-none tracking-tight">midogram</span>
    </div>
  );
};
