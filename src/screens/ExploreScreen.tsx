import React, { useMemo, useState } from 'react';
import { Film, Loader2, Music, Search, Send, X } from 'lucide-react';
import { useSocial } from '../context/SocialContext';
import type { Post, UserProfile } from '../types/social';
import { parseHexColor, resolveMediaSrc } from '../utils/media';
import {
  CommentsModal,
  ErrorStateView,
  PostCard,
  SharePostModal,
  UserAvatar,
  VerifiedBadge,
} from '../components/CommonComponents';

interface ExploreScreenProps {
  onOpenUserProfile: (userId: string) => void;
  onOpenDirectChatWithUser: (user: UserProfile) => void;
  onOpenDirectChat: (chatId: string) => void;
  onOpenGroupChat: (groupId: string) => void;
  onOpenReel: (postId: string) => void;
}

export const ExploreScreen: React.FC<ExploreScreenProps> = ({
  onOpenUserProfile,
  onOpenDirectChatWithUser,
  onOpenDirectChat,
  onOpenGroupChat,
  onOpenReel,
}) => {
  const {
    currentProfile,
    activeAccountId,
    verifiedUserIds,
    verifiedBadgeColors,
    usersState,
    postsState,
    storiesState,
    followingIds,
    likedPostIds,
    savedPostIds,
    toggleFollow,
    toggleLike,
    toggleSavePost,
    deletePost,
    isDeveloper,
  } = useSocial();

  const [searchQuery, setSearchQuery] = useState('');
  const [previewPost, setPreviewPost] = useState<Post | null>(null);
  const [commentPost, setCommentPost] = useState<Post | null>(null);
  const [sharePost, setSharePost] = useState<Post | null>(null);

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

  const query = searchQuery.trim().toLowerCase();

  const filteredUsers = useMemo(() => {
    return (usersState.data || [])
      .filter((u) => u.userId !== activeAccountId)
      .filter(
        (u) =>
          !query ||
          u.displayName.toLowerCase().includes(query) ||
          u.username.toLowerCase().includes(query)
      );
  }, [usersState.data, activeAccountId, query]);

  const filteredPosts = useMemo(() => {
    return (postsState.data || []).filter(
      (p) =>
        !query ||
        p.caption.toLowerCase().includes(query) ||
        p.authorName.toLowerCase().includes(query) ||
        p.authorUsername.toLowerCase().includes(query)
    );
  }, [postsState.data, query]);

  return (
    <div className="min-h-full flex flex-col bg-white dark:bg-black">
      {/* Search Pill Header */}
      <header className="sticky top-0 z-20 bg-white/95 dark:bg-black/95 backdrop-blur border-b border-[#EFEFEF] dark:border-[#1F1F1F]">
        <div className="max-w-[640px] mx-auto px-3.5 py-2.5">
          <div className="h-10 rounded-xl bg-[#F5F5F5] dark:bg-[#1E1E1E] px-3 flex items-center gap-2">
            <Search className="w-4 h-4 text-[#737373] dark:text-[#A8A8A8] shrink-0" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="بحث..."
              className="flex-1 bg-transparent text-sm outline-none"
            />
            {searchQuery && (
              <button
                type="button"
                onClick={() => setSearchQuery('')}
                aria-label="مسح البحث"
                className="w-7 h-7 rounded-full flex items-center justify-center hover:bg-black/5 dark:hover:bg-white/10 cursor-pointer"
              >
                <X className="w-4 h-4 text-[#737373]" />
              </button>
            )}
          </div>
        </div>
      </header>

      <main className="flex-1 w-full max-w-[640px] mx-auto pb-8">
        {/* Discover People */}
        <section className="py-3 border-b border-[#EFEFEF] dark:border-[#1F1F1F]">
          <h2 className="px-3.5 mb-2.5 text-sm font-bold">اكتشف أشخاصاً</h2>

          {usersState.status === 'loading' ? (
            <div className="py-6 flex justify-center">
              <Loader2 className="w-6 h-6 animate-spin text-[#0095F6]" />
            </div>
          ) : usersState.status === 'error' ? (
            <ErrorStateView message={usersState.message || 'تعذر تحميل المستخدمين'} />
          ) : filteredUsers.length === 0 ? (
            <p className="px-3.5 py-3 text-xs text-[#737373] dark:text-[#A8A8A8]">
              سيظهر الأعضاء الآخرون هنا فور انضمامهم لتطبيق midogram
            </p>
          ) : (
            <div className="px-3.5 flex gap-2.5 overflow-x-auto no-scrollbar pb-1">
              {filteredUsers.map((user) => {
                const isFollowing = followingIds.has(user.userId);
                return (
                  <div
                    key={user.userId}
                    onClick={() => onOpenUserProfile(user.userId)}
                    className="w-[152px] shrink-0 rounded-xl border border-[#DBDBDB] dark:border-[#262626] bg-white dark:bg-[#121212] p-3 flex flex-col items-center cursor-pointer hover:border-[#0095F6]/40 transition"
                  >
                    <div className="w-full relative flex justify-center pt-1">
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          onOpenDirectChatWithUser(user);
                        }}
                        aria-label={`مراسلة ${user.displayName}`}
                        className="absolute top-0 left-0 w-8 h-8 rounded-full flex items-center justify-center text-[#737373] dark:text-[#A8A8A8] hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
                      >
                        <Send className="w-4 h-4" />
                      </button>

                      <UserAvatar
                        photoUrl={user.photoUrl}
                        displayName={user.displayName}
                        size={56}
                        hasStoryRing={storyAuthorIds.has(user.userId)}
                      />
                    </div>

                    <div className="mt-2.5 flex items-center justify-center gap-1 max-w-full">
                      <span className="text-xs font-bold truncate">{user.displayName}</span>
                      {(user.verified || verifiedUserIds.has(user.userId)) && (
                        <VerifiedBadge
                          size={13}
                          colorKey={verifiedBadgeColors[user.userId] || user.verifiedColor}
                        />
                      )}
                    </div>
                    <span className="text-[11px] text-[#737373] dark:text-[#A8A8A8] truncate max-w-full">
                      @{user.username}
                    </span>

                    <button
                      type="button"
                      onClick={(e) => {
                        e.stopPropagation();
                        toggleFollow(user.userId);
                      }}
                      className={`mt-2.5 w-full h-9 rounded-lg text-xs font-bold cursor-pointer transition ${
                        isFollowing
                          ? 'bg-[#F5F5F5] dark:bg-[#1E1E1E] text-[#111111] dark:text-white'
                          : 'bg-[#0095F6] text-white hover:bg-[#0081D6]'
                      }`}
                    >
                      {isFollowing ? 'تتابعه' : 'متابعة'}
                    </button>
                  </div>
                );
              })}
            </div>
          )}
        </section>

        {/* 3-Column Post Grid */}
        <section className="grid grid-cols-3 gap-[2px] pt-[2px]">
          {filteredPosts.map((post) => {
            const thumbSrc = resolveMediaSrc(post.imageData);
            const accent = parseHexColor(post.accentHex, '#DD2A7B');
            return (
              <button
                key={post.id}
                type="button"
                onClick={() => setPreviewPost(post)}
                className="relative aspect-square overflow-hidden bg-[#F5F5F5] dark:bg-[#121212] cursor-pointer group"
              >
                {thumbSrc ? (
                  <img
                    src={thumbSrc}
                    alt={post.caption || post.authorName}
                    className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-200"
                    loading="lazy"
                  />
                ) : (
                  <div
                    className="w-full h-full p-2.5 flex items-center justify-center text-center"
                    style={{
                      background: `linear-gradient(135deg, ${accent}, ${accent}B8)`,
                    }}
                  >
                    <span className="text-white text-xs font-semibold line-clamp-3">
                      {post.caption}
                    </span>
                  </div>
                )}

                {(post.videoData || post.audioData) && (
                  <span className="absolute top-1.5 left-1.5 w-6 h-6 rounded-full bg-black/60 text-white flex items-center justify-center">
                    {post.videoData ? (
                      <Film className="w-3.5 h-3.5" />
                    ) : (
                      <Music className="w-3.5 h-3.5" />
                    )}
                  </span>
                )}
              </button>
            );
          })}
        </section>
      </main>

      {/* Preview Post Dialog */}
      {previewPost && (
        <div
          className="fixed inset-0 z-50 bg-black/70 flex items-center justify-center p-3"
          onClick={() => setPreviewPost(null)}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-md rounded-2xl overflow-hidden bg-white dark:bg-black border border-[#DBDBDB] dark:border-[#262626] max-h-[90vh] overflow-y-auto"
          >
            <div className="px-3 py-2 flex justify-end border-b border-[#EFEFEF] dark:border-[#1F1F1F]">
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
              authorHasStory={storyAuthorIds.has(previewPost.authorId)}
              authorVerified={
                verifiedUserIds.has(previewPost.authorId) ||
                Boolean(usersMap[previewPost.authorId]?.verified) ||
                (previewPost.authorId === currentProfile.userId && currentProfile.verified)
              }
              authorVerifiedColor={
                verifiedBadgeColors[previewPost.authorId] ||
                usersMap[previewPost.authorId]?.verifiedColor
              }
              onLikeClick={() => toggleLike(previewPost.id)}
              onSaveClick={() => toggleSavePost(previewPost.id)}
              onCommentClick={() => {
                const target = previewPost;
                setPreviewPost(null);
                setCommentPost(target);
              }}
              onAuthorClick={() => {
                const authorId = previewPost.authorId;
                setPreviewPost(null);
                onOpenUserProfile(authorId);
              }}
              onFollowClick={() => toggleFollow(previewPost.authorId)}
              onMessageAuthorClick={() => {
                const target = previewPost;
                setPreviewPost(null);
                setSharePost(target);
              }}
              onDeleteClick={() => {
                deletePost(previewPost.id);
                setPreviewPost(null);
              }}
              onOpenReel={() => {
                const id = previewPost.id;
                setPreviewPost(null);
                onOpenReel(id);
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
    </div>
  );
};
