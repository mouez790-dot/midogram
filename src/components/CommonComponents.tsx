import React, { useEffect, useId, useRef, useState } from 'react';
import {
  AlertCircle,
  Bookmark,
  Check,
  Film,
  Heart,
  Loader2,
  MessageCircle,
  MoreVertical,
  Music,
  Pause,
  Play,
  Send,
  Trash2,
  Users,
  Volume2,
  VolumeX,
  X,
} from 'lucide-react';
import { sharedAudioPlayer, usePlayingAudioKey } from '../services/audioPlayer';
import * as repo from '../services/socialRepository';
import { useSocial } from '../context/SocialContext';
import {
  resolveBadgeStyle,
  VERIFIED_BADGE_STYLES,
  type Comment,
  type GroupChat,
  type Post,
  type Story,
  type UserProfile,
  type VerifiedBadgeStyle,
} from '../types/social';
import {
  formatRelativeArabicTime,
  getAvatarPaletteColor,
  getInitialLetter,
  parseHexColor,
  resolveMediaSrc,
  resolveVideoSrc,
} from '../utils/media';

export const VerifiedBadge: React.FC<{
  size?: number;
  colorKey?: string | null;
  className?: string;
}> = ({ size = 16, colorKey, className = '' }) => {
  const gradId = useId();
  const style = resolveBadgeStyle(colorKey);
  const distinct = Array.from(new Set(style.colors));
  const fill = distinct.length <= 1 ? distinct[0] || '#0095F6' : `url(#${gradId})`;

  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      aria-label={`حساب موثق (${style.arabicLabel})`}
      className={`inline-block shrink-0 ${className}`}
    >
      {distinct.length > 1 && (
        <defs>
          <linearGradient id={gradId} x1="0%" y1="0%" x2="100%" y2="100%">
            {style.colors.map((c, idx) => (
              <stop
                key={`${c}_${idx}`}
                offset={`${(idx / Math.max(1, style.colors.length - 1)) * 100}%`}
                stopColor={c}
              />
            ))}
          </linearGradient>
        </defs>
      )}
      <path
        d="M22.25 12c0-1.43-.88-2.67-2.19-3.34.46-1.39.2-2.9-.81-3.91s-2.52-1.27-3.91-.81c-.67-1.31-1.91-2.19-3.34-2.19s-2.67.88-3.34 2.19c-1.39-.46-2.9-.2-3.91.81s-1.27 2.52-.81 3.91C2.63 9.33 1.75 10.57 1.75 12s.88 2.67 2.19 3.34c-.46 1.39-.2 2.9.81 3.91s2.52 1.27 3.91.81c.67 1.31 1.91 2.19 3.34 2.19s2.67-.88 3.34-2.19c1.39.46 2.9.2 3.91-.81s1.27-2.52.81-3.91c1.31-.67 2.19-1.91 2.19-3.34Z"
        fill={fill}
      />
      <path
        d="m10.5 15.7-3.2-3.2 1.4-1.4 1.8 1.8 4.8-4.8 1.4 1.4-6.2 6.2Z"
        fill="#FFFFFF"
      />
    </svg>
  );
};

export const UserAvatar: React.FC<{
  photoUrl?: string | null;
  displayName: string;
  size?: number;
  hasStoryRing?: boolean;
  isOnline?: boolean;
  onClick?: () => void;
  onLongClick?: () => void;
  className?: string;
}> = ({
  photoUrl,
  displayName,
  size = 42,
  hasStoryRing = false,
  isOnline = false,
  onClick,
  onLongClick,
  className = '',
}) => {
  const src = resolveMediaSrc(photoUrl);
  const bg = getAvatarPaletteColor(displayName);
  const initial = getInitialLetter(displayName);
  const totalSize = hasStoryRing ? size + 6 : size;
  const dotSize = Math.min(16, Math.max(10, Math.round(size * 0.26)));
  const pressTimer = useRef<number | null>(null);

  const handlePointerDown = () => {
    if (!onLongClick) return;
    pressTimer.current = window.setTimeout(() => {
      pressTimer.current = null;
      onLongClick();
    }, 480);
  };

  const cancelLongPress = () => {
    if (pressTimer.current) {
      window.clearTimeout(pressTimer.current);
      pressTimer.current = null;
    }
  };

  const content = (
    <div
      className="rounded-full overflow-hidden flex items-center justify-center w-full h-full select-none"
      style={{ backgroundColor: src ? undefined : bg }}
    >
      {src ? (
        <img
          src={src}
          alt={displayName}
          className="w-full h-full object-cover"
          loading="lazy"
        />
      ) : (
        <span
          className="text-white font-bold"
          style={{ fontSize: Math.max(12, Math.round(size * 0.4)) }}
        >
          {initial}
        </span>
      )}
    </div>
  );

  return (
    <div
      onClick={onClick}
      onContextMenu={
        onLongClick
          ? (e) => {
              e.preventDefault();
              onLongClick();
            }
          : undefined
      }
      onPointerDown={handlePointerDown}
      onPointerUp={cancelLongPress}
      onPointerLeave={cancelLongPress}
      onPointerCancel={cancelLongPress}
      className={`relative inline-flex items-center justify-center shrink-0 rounded-full ${
        onClick || onLongClick ? 'cursor-pointer' : ''
      } ${className}`}
      style={{ width: totalSize, height: totalSize }}
    >
      {hasStoryRing ? (
        <div className="ig-gradient-ring w-full h-full rounded-full p-[2.5px]">
          <div className="w-full h-full rounded-full bg-white dark:bg-black p-[2px]">
            {content}
          </div>
        </div>
      ) : (
        content
      )}

      {isOnline && (
        <span
          className="absolute bottom-0 right-0 rounded-full bg-[#1CD14F] border-2 border-white dark:border-black"
          style={{ width: dotSize, height: dotSize }}
        />
      )}
    </div>
  );
};

export const EncodedPhotoImage: React.FC<{
  imageData: string;
  alt: string;
  className?: string;
}> = ({ imageData, alt, className = '' }) => {
  const src = resolveMediaSrc(imageData);
  if (!src) return null;
  return <img src={src} alt={alt} className={className} loading="lazy" />;
};

export const VideoReelSurfacePlayer: React.FC<{
  videoKey: string;
  videoBase64: string;
  isActive?: boolean;
  isMuted?: boolean;
  onToggleMute?: () => void;
  showMuteBadge?: boolean;
  className?: string;
}> = ({
  videoBase64,
  isActive = true,
  isMuted = false,
  onToggleMute,
  showMuteBadge = true,
  className = '',
}) => {
  const videoRef = useRef<HTMLVideoElement | null>(null);
  const src = resolveVideoSrc(videoBase64);

  useEffect(() => {
    const el = videoRef.current;
    if (!el) return;
    el.muted = isMuted;
    if (isActive) {
      el.play().catch(() => {
        // Autoplay with audio might be blocked; mute fallback lets video play
        if (!el.muted) {
          el.muted = true;
          el.play().catch(() => {});
        }
      });
    } else {
      el.pause();
    }
  }, [isActive, isMuted, src]);

  return (
    <div className={`relative bg-black overflow-hidden ${className}`}>
      {src && (
        <video
          ref={videoRef}
          src={src}
          loop
          playsInline
          muted={isMuted}
          className="w-full h-full object-cover"
        />
      )}
      {showMuteBadge && onToggleMute && (
        <button
          type="button"
          onClick={(e) => {
            e.stopPropagation();
            onToggleMute();
          }}
          aria-label={isMuted ? 'تشغيل الصوت' : 'كتم الصوت'}
          className="absolute bottom-3 left-3 w-9 h-9 rounded-full bg-black/60 text-white flex items-center justify-center hover:bg-black/80 cursor-pointer z-10"
        >
          {isMuted ? <VolumeX className="w-4 h-4" /> : <Volume2 className="w-4 h-4" />}
        </button>
      )}
    </div>
  );
};

export const AudioPostBadgeBar: React.FC<{
  postId: string;
  audioBase64: string;
  className?: string;
}> = ({ postId, audioBase64, className = '' }) => {
  const playingKey = usePlayingAudioKey();
  const audioKey = `post_${postId}`;
  const isPlaying = playingKey === audioKey;

  useEffect(() => {
    return () => {
      if (sharedAudioPlayer.getPlayingKey() === audioKey) {
        sharedAudioPlayer.stop();
      }
    };
  }, [audioKey]);

  return (
    <button
      type="button"
      onClick={(e) => {
        e.stopPropagation();
        sharedAudioPlayer.togglePlay(audioKey, audioBase64, true);
      }}
      className={`inline-flex items-center gap-1.5 px-3 py-1.5 rounded-full bg-black/65 text-white text-xs font-bold hover:bg-black/80 transition cursor-pointer ${className}`}
    >
      {isPlaying ? <Volume2 className="w-3.5 h-3.5" /> : <Music className="w-3.5 h-3.5" />}
      <span>{isPlaying ? 'يعمل الصوت' : 'تشغيل الصوت'}</span>
    </button>
  );
};

export const AudioMessagePlayerPill: React.FC<{
  messageId: string;
  audioBase64: string;
  durationSec: number;
  isMine: boolean;
}> = ({ messageId, audioBase64, durationSec, isMine }) => {
  const playingKey = usePlayingAudioKey();
  const audioKey = `msg_${messageId}`;
  const isPlaying = playingKey === audioKey;
  const bars = [8, 16, 12, 22, 14, 19, 10, 20, 14, 9, 17, 11];

  return (
    <button
      type="button"
      onClick={(e) => {
        e.stopPropagation();
        sharedAudioPlayer.togglePlay(audioKey, audioBase64, false);
      }}
      className="flex items-center gap-2 py-1 px-0.5 rounded-2xl cursor-pointer"
    >
      <span
        className={`w-8 h-8 rounded-full flex items-center justify-center shrink-0 ${
          isMine ? 'bg-white/25 text-white' : 'bg-[#0095F6]/15 text-[#0095F6]'
        }`}
      >
        {isPlaying ? <Pause className="w-4 h-4" /> : <Play className="w-4 h-4" />}
      </span>

      <span className="flex items-center gap-[2.5px]">
        {bars.map((h, i) => (
          <span
            key={i}
            className={`w-[3px] rounded-full transition-all ${
              isMine
                ? isPlaying && i % 2 === 0
                  ? 'bg-white'
                  : 'bg-white/60'
                : isPlaying && i % 2 === 0
                  ? 'bg-[#111111] dark:bg-white'
                  : 'bg-[#737373]/60 dark:bg-[#A8A8A8]/60'
            }`}
            style={{ height: h }}
          />
        ))}
      </span>

      <span
        className={`text-[11px] font-bold ${
          isMine ? 'text-white/90' : 'text-[#111111]/85 dark:text-[#F5F5F5]/85'
        }`}
      >
        {Math.max(1, durationSec)}ث
      </span>
    </button>
  );
};

export const FullscreenZoomableImageDialog: React.FC<{
  imageData: string;
  title?: string | null;
  onDismiss: () => void;
}> = ({ imageData, title, onDismiss }) => {
  const [scale, setScale] = useState(1);
  const src = resolveMediaSrc(imageData);

  return (
    <div
      className="fixed inset-0 z-50 bg-black flex flex-col"
      onClick={onDismiss}
      onWheel={(e) => {
        e.preventDefault();
        setScale((s) => Math.min(4, Math.max(1, s - e.deltaY * 0.002)));
      }}
    >
      <div
        className="flex items-center justify-between px-4 py-3 bg-black/60 text-white z-10"
        onClick={(e) => e.stopPropagation()}
      >
        <span className="font-bold text-base truncate">{title || 'عرض مكبّر'}</span>
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => setScale((s) => (s > 1 ? 1 : 2))}
            className="px-3 py-1 rounded-full bg-white/15 text-xs font-semibold cursor-pointer"
          >
            {scale > 1 ? 'تصغير' : 'تكبير ×2'}
          </button>
          <button
            type="button"
            onClick={onDismiss}
            className="w-10 h-10 rounded-full flex items-center justify-center hover:bg-white/15 cursor-pointer"
            aria-label="إغلاق"
          >
            <X className="w-5 h-5" />
          </button>
        </div>
      </div>

      <div className="flex-1 flex items-center justify-center overflow-hidden p-2">
        {src && (
          <img
            src={src}
            alt={title || 'صورة'}
            onClick={(e) => {
              e.stopPropagation();
              setScale((s) => (s > 1 ? 1 : 2));
            }}
            className="max-w-full max-h-full object-contain transition-transform duration-150 select-none"
            style={{ transform: `scale(${scale})` }}
          />
        )}
      </div>
    </div>
  );
};

export const ErrorStateView: React.FC<{
  message: string;
  onRetry?: () => void;
}> = ({ message, onRetry }) => (
  <div className="w-full py-10 px-6 flex flex-col items-center justify-center text-center">
    <AlertCircle className="w-12 h-12 text-[#FF3040] mb-3" />
    <p className="text-sm text-[#737373] dark:text-[#A8A8A8] max-w-sm">{message}</p>
    {onRetry && (
      <button
        type="button"
        onClick={onRetry}
        className="mt-4 px-5 py-2 rounded-xl bg-[#0095F6] text-white text-sm font-bold cursor-pointer"
      >
        إعادة المحاولة
      </button>
    )}
  </div>
);

export const PostCard: React.FC<{
  post: Post;
  isLiked: boolean;
  isSaved?: boolean;
  isOwnPost: boolean;
  canDeleteAsDeveloper?: boolean;
  isFollowingAuthor?: boolean;
  authorHasStory?: boolean;
  authorVerified?: boolean;
  authorVerifiedColor?: string | null;
  onLikeClick: () => void;
  onSaveClick?: () => void;
  onCommentClick: () => void;
  onAuthorClick: () => void;
  onFollowClick?: () => void;
  onMessageAuthorClick: () => void;
  onDeleteClick: () => void;
  onOpenReel?: () => void;
}> = ({
  post,
  isLiked,
  isSaved = false,
  isOwnPost,
  canDeleteAsDeveloper = false,
  isFollowingAuthor = true,
  authorHasStory = false,
  authorVerified = false,
  authorVerifiedColor,
  onLikeClick,
  onSaveClick,
  onCommentClick,
  onAuthorClick,
  onFollowClick,
  onMessageAuthorClick,
  onDeleteClick,
  onOpenReel,
}) => {
  const [menuOpen, setMenuOpen] = useState(false);
  const [showDoubleTapHeart, setShowDoubleTapHeart] = useState(false);
  const [isVideoMuted, setIsVideoMuted] = useState(false);
  const [isVideoActive, setIsVideoActive] = useState(true);
  const lastTapRef = useRef(0);

  const handleMediaClick = () => {
    const now = Date.now();
    if (now - lastTapRef.current < 280) {
      setShowDoubleTapHeart(true);
      setTimeout(() => setShowDoubleTapHeart(false), 680);
      if (!isLiked) onLikeClick();
      lastTapRef.current = 0;
    } else {
      lastTapRef.current = now;
      if (post.videoData) {
        setIsVideoActive((v) => !v);
      }
    }
  };

  return (
    <article className="w-full bg-white dark:bg-black border-b border-[#EFEFEF] dark:border-[#1F1F1F]">
      {/* Header */}
      <div className="px-3 py-2.5 flex items-center gap-2.5">
        <UserAvatar
          photoUrl={post.authorPhotoUrl}
          displayName={post.authorName}
          size={36}
          hasStoryRing={authorHasStory}
          onClick={onAuthorClick}
        />

        <button
          type="button"
          onClick={onAuthorClick}
          className="flex-1 min-w-0 text-right cursor-pointer"
        >
          <div className="flex items-center gap-1">
            <span className="text-sm font-bold truncate">
              {post.authorUsername || post.authorName}
            </span>
            {authorVerified && (
              <VerifiedBadge size={15} colorKey={authorVerifiedColor} />
            )}
          </div>
          {post.authorName && post.authorName !== post.authorUsername && (
            <p className="text-[11px] text-[#737373] dark:text-[#A8A8A8] truncate">
              {post.authorName}
            </p>
          )}
        </button>

        {!isOwnPost && !isFollowingAuthor && onFollowClick && (
          <button
            type="button"
            onClick={onFollowClick}
            className="px-3 py-1.5 text-xs font-bold text-[#0095F6] hover:bg-[#0095F6]/10 rounded-lg cursor-pointer"
          >
            متابعة
          </button>
        )}

        {(isOwnPost || canDeleteAsDeveloper) && (
          <div className="relative">
            <button
              type="button"
              onClick={() => setMenuOpen((o) => !o)}
              aria-label="خيارات المنشور"
              className="w-10 h-10 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
            >
              <MoreVertical className="w-5 h-5" />
            </button>
            {menuOpen && (
              <div className="absolute left-0 top-10 z-20 min-w-36 rounded-xl border border-[#DBDBDB] dark:border-[#262626] bg-white dark:bg-[#121212] shadow-lg overflow-hidden">
                <button
                  type="button"
                  onClick={() => {
                    setMenuOpen(false);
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
                  className="w-full px-3.5 py-2.5 text-sm text-[#FF3040] font-semibold flex items-center gap-2 hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
                >
                  <Trash2 className="w-4 h-4" />
                  <span>{isOwnPost ? 'حذف المنشور' : 'حذف المنشور (مطور)'}</span>
                </button>
              </div>
            )}
          </div>
        )}
      </div>

      {/* Media Area */}
      <div
        onClick={handleMediaClick}
        className="relative w-full overflow-hidden select-none cursor-pointer"
      >
        {post.videoData ? (
          <div className="relative w-full aspect-[0.88]">
            <VideoReelSurfacePlayer
              videoKey={`feed_${post.id}`}
              videoBase64={post.videoData}
              isActive={isVideoActive}
              isMuted={isVideoMuted}
              onToggleMute={() => setIsVideoMuted((m) => !m)}
              className="w-full h-full"
            />
            {onOpenReel && (
              <button
                type="button"
                onClick={(e) => {
                  e.stopPropagation();
                  onOpenReel();
                }}
                className="absolute top-3 left-3 inline-flex items-center gap-1 px-2.5 py-1 rounded-full bg-black/65 text-white text-xs font-bold cursor-pointer z-10"
              >
                <Film className="w-3.5 h-3.5" />
                <span>ريلز</span>
              </button>
            )}
            {!isVideoActive && (
              <div className="absolute inset-0 flex items-center justify-center pointer-events-none">
                <div className="w-16 h-16 rounded-full bg-black/45 flex items-center justify-center text-white">
                  <Play className="w-8 h-8 fill-white" />
                </div>
              </div>
            )}
          </div>
        ) : post.imageData ? (
          <div className="relative w-full aspect-square bg-[#F5F5F5] dark:bg-[#121212]">
            <EncodedPhotoImage
              imageData={post.imageData}
              alt={post.caption || `صورة من ${post.authorName}`}
              className="w-full h-full object-cover"
            />
            {post.audioData && (
              <AudioPostBadgeBar
                postId={post.id}
                audioBase64={post.audioData}
                className="absolute bottom-3 left-3 z-10"
              />
            )}
          </div>
        ) : (
          <div
            className="w-full aspect-[1.15] flex items-center justify-center p-7 text-center"
            style={{
              background: `linear-gradient(135deg, ${parseHexColor(post.accentHex)}, ${parseHexColor(
                post.accentHex
              )}B8)`,
            }}
          >
            <p className="text-white text-xl font-bold leading-relaxed whitespace-pre-wrap">
              {post.caption}
            </p>
          </div>
        )}

        {showDoubleTapHeart && (
          <div className="absolute inset-0 flex items-center justify-center pointer-events-none z-20">
            <Heart className="w-24 h-24 fill-white text-white animate-heart-burst drop-shadow-xl" />
          </div>
        )}
      </div>

      {/* Action Bar */}
      <div className="px-1.5 py-1 flex items-center justify-between">
        <div className="flex items-center">
          <button
            type="button"
            onClick={onLikeClick}
            aria-label={isLiked ? 'إلغاء الإعجاب' : 'إعجاب'}
            className="w-11 h-11 flex items-center justify-center cursor-pointer"
          >
            <Heart
              className={`w-6 h-6 transition-transform ${
                isLiked ? 'fill-[#FF3040] text-[#FF3040] scale-110' : ''
              }`}
            />
          </button>

          <button
            type="button"
            onClick={onCommentClick}
            aria-label="التعليقات"
            className="w-11 h-11 flex items-center justify-center cursor-pointer"
          >
            <MessageCircle className="w-6 h-6" />
          </button>

          <button
            type="button"
            onClick={onMessageAuthorClick}
            aria-label="إرسال في محادثة"
            className="w-11 h-11 flex items-center justify-center cursor-pointer"
          >
            <Send className="w-6 h-6" />
          </button>
        </div>

        {onSaveClick && (
          <button
            type="button"
            onClick={onSaveClick}
            aria-label={isSaved ? 'إلغاء الحفظ' : 'حفظ المنشور'}
            className="w-11 h-11 flex items-center justify-center cursor-pointer"
          >
            <Bookmark
              className={`w-6 h-6 ${isSaved ? 'fill-current' : ''}`}
            />
          </button>
        )}
      </div>

      {/* Footer Info */}
      <div className="px-3.5 pb-3 space-y-1">
        <p className="text-sm font-bold">{post.likesCount} إعجاب</p>

        {(post.imageData || post.videoData) && post.caption && (
          <p className="text-sm leading-relaxed">
            <button
              type="button"
              onClick={onAuthorClick}
              className="font-bold hover:underline inline-flex items-center gap-1 ml-1.5 cursor-pointer"
            >
              <span>{post.authorUsername || post.authorName}</span>
              {authorVerified && (
                <VerifiedBadge size={14} colorKey={authorVerifiedColor} />
              )}
            </button>
            <span>{post.caption}</span>
          </p>
        )}

        {post.commentsCount > 0 && (
          <button
            type="button"
            onClick={onCommentClick}
            className="block text-xs text-[#737373] dark:text-[#A8A8A8] hover:underline cursor-pointer"
          >
            عرض كل الـ {post.commentsCount} تعليقات
          </button>
        )}

        <p className="text-[11px] text-[#737373] dark:text-[#A8A8A8]">
          {formatRelativeArabicTime(post.createdAt)}
        </p>
      </div>
    </article>
  );
};

export const BadgeColorPickerSheet: React.FC<{
  targetDisplayName: string;
  isCurrentlyVerified: boolean;
  currentColorKey?: string | null;
  onSelectBadgeColor: (style: VerifiedBadgeStyle) => void;
  onRemoveVerification: () => void;
  onDismiss: () => void;
}> = ({
  targetDisplayName,
  isCurrentlyVerified,
  currentColorKey,
  onSelectBadgeColor,
  onRemoveVerification,
  onDismiss,
}) => {
  const currentKey = resolveBadgeStyle(currentColorKey).key;

  return (
    <div
      className="fixed inset-0 z-50 bg-black/60 flex items-end sm:items-center justify-center p-0 sm:p-4"
      onClick={onDismiss}
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className="w-full sm:max-w-md rounded-t-3xl sm:rounded-2xl bg-white dark:bg-[#121212] border border-[#DBDBDB] dark:border-[#262626] p-5 space-y-4 max-h-[85vh] overflow-y-auto"
      >
        <div className="flex items-center justify-between">
          <div>
            <h3 className="text-lg font-bold">شارات التوثيق الملونة</h3>
            <p className="text-xs text-[#737373] dark:text-[#A8A8A8]">
              اختر لون شارة التوثيق لحساب {targetDisplayName}
            </p>
          </div>
          <button
            type="button"
            onClick={onDismiss}
            className="w-9 h-9 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="grid grid-cols-2 gap-2.5">
          {VERIFIED_BADGE_STYLES.map((style) => {
            const selected = isCurrentlyVerified && currentKey === style.key;
            return (
              <button
                key={style.key}
                type="button"
                onClick={() => onSelectBadgeColor(style)}
                className={`flex items-center gap-2.5 px-3 py-2.5 rounded-xl border text-right cursor-pointer transition ${
                  selected
                    ? 'border-[#0095F6] bg-[#0095F6]/10'
                    : 'border-[#DBDBDB] dark:border-[#262626] hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E]'
                }`}
              >
                <VerifiedBadge size={20} colorKey={style.key} />
                <span className="text-xs font-bold flex-1">{style.arabicLabel}</span>
                {selected && <Check className="w-4 h-4 text-[#0095F6]" />}
              </button>
            );
          })}
        </div>

        {isCurrentlyVerified && (
          <button
            type="button"
            onClick={onRemoveVerification}
            className="w-full h-11 rounded-xl border border-[#FF3040]/40 text-[#FF3040] text-sm font-bold hover:bg-[#FF3040]/10 cursor-pointer"
          >
            إزالة شارة التوثيق
          </button>
        )}
      </div>
    </div>
  );
};

export const CommentsModal: React.FC<{
  post: Post;
  onDismiss: () => void;
  onOpenUserProfile: (userId: string) => void;
}> = ({ post, onDismiss, onOpenUserProfile }) => {
  const { addComment, isSubmitting, verifiedUserIds, verifiedBadgeColors, usersState } =
    useSocial();
  const [comments, setComments] = useState<Comment[]>([]);
  const [loading, setLoading] = useState(true);
  const [draft, setDraft] = useState('');

  const usersMap = React.useMemo(() => {
    const map: Record<string, UserProfile> = {};
    usersState.data?.forEach((u) => {
      map[u.userId] = u;
    });
    return map;
  }, [usersState.data]);

  useEffect(() => {
    setLoading(true);
    const unsub = repo.observeComments(
      post.id,
      (list) => {
        setComments(list);
        setLoading(false);
      },
      () => setLoading(false)
    );
    return () => unsub();
  }, [post.id]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!draft.trim() || isSubmitting) return;
    const ok = await addComment(post.id, draft);
    if (ok) setDraft('');
  };

  return (
    <div
      className="fixed inset-0 z-50 bg-black/60 flex items-end sm:items-center justify-center p-0 sm:p-4"
      onClick={onDismiss}
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className="w-full sm:max-w-lg rounded-t-3xl sm:rounded-2xl bg-white dark:bg-[#121212] border border-[#DBDBDB] dark:border-[#262626] flex flex-col max-h-[82vh]"
      >
        <div className="px-4 py-3 border-b border-[#EFEFEF] dark:border-[#1F1F1F] flex items-center justify-between">
          <h3 className="text-base font-bold">التعليقات ({comments.length})</h3>
          <button
            type="button"
            onClick={onDismiss}
            className="w-9 h-9 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="flex-1 overflow-y-auto p-4 space-y-3">
          {loading ? (
            <div className="py-10 flex justify-center">
              <Loader2 className="w-6 h-6 animate-spin text-[#0095F6]" />
            </div>
          ) : comments.length === 0 ? (
            <p className="text-center text-sm text-[#737373] dark:text-[#A8A8A8] py-10">
              لا توجد تعليقات بعد. كن أول من يعلّق!
            </p>
          ) : (
            comments.map((c) => {
              const user = usersMap[c.authorId];
              const isVer = verifiedUserIds.has(c.authorId) || Boolean(user?.verified);
              const badgeColor = verifiedBadgeColors[c.authorId] || user?.verifiedColor;
              return (
                <div key={c.id} className="flex items-start gap-2.5">
                  <UserAvatar
                    photoUrl={user?.photoUrl || c.authorPhotoUrl}
                    displayName={c.authorName}
                    size={34}
                    onClick={() => {
                      onDismiss();
                      onOpenUserProfile(c.authorId);
                    }}
                  />
                  <div className="flex-1 min-w-0">
                    <div className="flex items-center gap-1.5 flex-wrap">
                      <button
                        type="button"
                        onClick={() => {
                          onDismiss();
                          onOpenUserProfile(c.authorId);
                        }}
                        className="text-xs font-bold hover:underline cursor-pointer"
                      >
                        {c.authorUsername || c.authorName}
                      </button>
                      {isVer && <VerifiedBadge size={13} colorKey={badgeColor} />}
                      <span className="text-[11px] text-[#737373] dark:text-[#A8A8A8]">
                        {formatRelativeArabicTime(c.createdAt)}
                      </span>
                    </div>
                    <p className="text-sm mt-0.5 break-words">{c.text}</p>
                  </div>
                </div>
              );
            })
          )}
        </div>

        <form
          onSubmit={handleSubmit}
          className="p-3 border-t border-[#EFEFEF] dark:border-[#1F1F1F] flex items-center gap-2"
        >
          <input
            type="text"
            value={draft}
            maxLength={300}
            onChange={(e) => setDraft(e.target.value)}
            placeholder="أضف تعليقاً..."
            className="flex-1 h-10 px-4 rounded-full bg-[#F5F5F5] dark:bg-[#1E1E1E] text-sm outline-none"
          />
          <button
            type="submit"
            disabled={!draft.trim() || isSubmitting}
            className="px-4 h-10 rounded-full bg-[#0095F6] text-white text-sm font-bold disabled:opacity-50 cursor-pointer"
          >
            نشر
          </button>
        </form>
      </div>
    </div>
  );
};

export const SharePostModal: React.FC<{
  post: Post;
  onDismiss: () => void;
  onOpenDirectChat: (chatId: string) => void;
  onOpenGroupChat: (groupId: string) => void;
}> = ({ post, onDismiss, onOpenDirectChat, onOpenGroupChat }) => {
  const {
    usersState,
    activeAccountId,
    followingIds,
    followerIds,
    blockedByMeIds,
    blockedMeIds,
    groupChatsState,
    verifiedUserIds,
    verifiedBadgeColors,
    sharePostToDirectChat,
    sharePostToGroup,
  } = useSocial();

  const mutualIds = React.useMemo(() => {
    const out = new Set<string>();
    followingIds.forEach((id) => {
      if (followerIds.has(id)) out.add(id);
    });
    return out;
  }, [followingIds, followerIds]);

  const shareTargets = (usersState.data || []).filter(
    (u) =>
      u.userId !== activeAccountId &&
      mutualIds.has(u.userId) &&
      !blockedByMeIds.has(u.userId) &&
      !blockedMeIds.has(u.userId)
  );
  const myGroups: GroupChat[] = groupChatsState.data || [];

  return (
    <div
      className="fixed inset-0 z-50 bg-black/60 flex items-end sm:items-center justify-center p-0 sm:p-4"
      onClick={onDismiss}
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className="w-full sm:max-w-md rounded-t-3xl sm:rounded-2xl bg-white dark:bg-[#121212] border border-[#DBDBDB] dark:border-[#262626] p-5 space-y-4 max-h-[82vh] flex flex-col"
      >
        <div className="flex items-center justify-between">
          <div>
            <h3 className="text-lg font-bold">مشاركة في المحادثات</h3>
            <p className="text-xs text-[#737373] dark:text-[#A8A8A8]">
              أرسل المنشور أو الريلز إلى متابعيك المتبادلين أو مجموعاتك
            </p>
          </div>
          <button
            type="button"
            onClick={onDismiss}
            className="w-9 h-9 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="flex-1 overflow-y-auto space-y-3">
          {myGroups.length > 0 && (
            <div className="space-y-1.5">
              <p className="text-xs font-bold text-[#0095F6]">المجموعات الخاصة</p>
              {myGroups.map((group) => (
                <div
                  key={group.id}
                  className="flex items-center justify-between gap-2.5 p-2 rounded-xl hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E]"
                >
                  <div className="flex items-center gap-2.5 min-w-0">
                    <UserAvatar photoUrl={group.photoUrl} displayName={group.name} size={42} />
                    <div className="min-w-0">
                      <p className="text-sm font-bold truncate flex items-center gap-1">
                        <Users className="w-3.5 h-3.5 text-[#0095F6] shrink-0" />
                        <span className="truncate">{group.name}</span>
                      </p>
                      <p className="text-xs text-[#737373] dark:text-[#A8A8A8]">
                        {group.memberIds.length} أعضاء
                      </p>
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={async () => {
                      onDismiss();
                      const ok = await sharePostToGroup(group, post);
                      if (ok) onOpenGroupChat(group.id);
                    }}
                    className="px-3.5 py-1.5 rounded-lg bg-[#0095F6] text-white text-xs font-bold cursor-pointer"
                  >
                    إرسال
                  </button>
                </div>
              ))}
            </div>
          )}

          {shareTargets.length > 0 && (
            <div className="space-y-1.5">
              <p className="text-xs font-bold text-[#737373] dark:text-[#A8A8A8]">
                المتابعون المتبادلون
              </p>
              {shareTargets.map((user) => (
                <div
                  key={user.userId}
                  className="flex items-center justify-between gap-2.5 p-2 rounded-xl hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E]"
                >
                  <div className="flex items-center gap-2.5 min-w-0">
                    <UserAvatar
                      photoUrl={user.photoUrl}
                      displayName={user.displayName}
                      size={42}
                    />
                    <div className="min-w-0">
                      <p className="text-sm font-bold truncate flex items-center gap-1">
                        <span className="truncate">{user.displayName}</span>
                        {(user.verified || verifiedUserIds.has(user.userId)) && (
                          <VerifiedBadge
                            size={14}
                            colorKey={verifiedBadgeColors[user.userId] || user.verifiedColor}
                          />
                        )}
                      </p>
                      <p className="text-xs text-[#737373] dark:text-[#A8A8A8] truncate">
                        @{user.username}
                      </p>
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={async () => {
                      onDismiss();
                      const chatId = await sharePostToDirectChat(user, post);
                      if (chatId) onOpenDirectChat(chatId);
                    }}
                    className="px-3.5 py-1.5 rounded-lg bg-[#0095F6] text-white text-xs font-bold cursor-pointer"
                  >
                    إرسال
                  </button>
                </div>
              ))}
            </div>
          )}

          {myGroups.length === 0 && shareTargets.length === 0 && (
            <p className="text-center text-sm text-[#737373] dark:text-[#A8A8A8] py-8">
              تظهر هنا حسابات الأصدقاء الذين تتابعهم ويتابعونك ومجموعاتك الخاصة للمشاركة الفورية.
            </p>
          )}
        </div>
      </div>
    </div>
  );
};

export const StoryViewerModal: React.FC<{
  story: Story;
  onDismiss: () => void;
  onOpenUserProfile: (userId: string) => void;
  onOpenDirectChat: (chatId: string) => void;
}> = ({ story, onDismiss, onOpenUserProfile, onOpenDirectChat }) => {
  const {
    activeAccountId,
    likedStoryIds,
    verifiedUserIds,
    verifiedBadgeColors,
    usersState,
    currentProfile,
    toggleStoryLike,
    deleteStory,
    openDirectChatWith,
    sendDirectMessage,
  } = useSocial();
  const [reply, setReply] = useState('');
  const isLiked = likedStoryIds.has(story.id);
  const bg = parseHexColor(story.accentHex, '#DD2A7B');
  const authorProfile = usersState.data?.find((u) => u.userId === story.authorId);
  const isVerified =
    verifiedUserIds.has(story.authorId) ||
    Boolean(authorProfile?.verified) ||
    (story.authorId === currentProfile.userId && currentProfile.verified);
  const badgeColor = verifiedBadgeColors[story.authorId] || authorProfile?.verifiedColor;

  const handleSendReply = async (e: React.FormEvent) => {
    e.preventDefault();
    const target: UserProfile = authorProfile || {
      id: story.authorId,
      userId: story.authorId,
      username: story.authorUsername,
      displayName: story.authorName,
      photoUrl: story.authorPhotoUrl,
      discoverable: true,
      verified: false,
      banned: false,
      online: false,
      preventChatScreenshots: false,
    };
    const msg = reply.trim() || 'رد على قصتك ❤️';
    onDismiss();
    const chatId = await openDirectChatWith(target);
    if (chatId) {
      await sendDirectMessage({
        chatId,
        participantIds: [activeAccountId, target.userId].sort(),
        text: msg,
      });
      onOpenDirectChat(chatId);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex flex-col justify-between p-4"
      style={{
        background: `linear-gradient(180deg, ${bg} 0%, #141414 55%, #000000 100%)`,
      }}
    >
      {/* Top Progress + Author */}
      <div className="max-w-lg w-full mx-auto space-y-2.5 z-10">
        <div className="w-full h-[3px] rounded-full bg-white/30 overflow-hidden">
          <div className="w-full h-full bg-white" />
        </div>
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => {
              onDismiss();
              onOpenUserProfile(story.authorId);
            }}
            className="flex-1 flex items-center gap-2.5 text-right cursor-pointer min-w-0"
          >
            <UserAvatar
              photoUrl={story.authorPhotoUrl}
              displayName={story.authorName}
              size={38}
            />
            <div className="min-w-0">
              <div className="flex items-center gap-1">
                <span className="text-white font-bold text-sm truncate">
                  {story.authorUsername || story.authorName}
                </span>
                {isVerified && <VerifiedBadge size={14} colorKey={badgeColor} />}
              </div>
              <p className="text-white/75 text-[11px]">
                {formatRelativeArabicTime(story.createdAt)}
              </p>
            </div>
          </button>

          {story.authorId === activeAccountId && (
            <button
              type="button"
              onClick={() => {
                deleteStory(story.id);
                onDismiss();
              }}
              aria-label="حذف القصة"
              className="w-10 h-10 rounded-full flex items-center justify-center text-white hover:bg-white/15 cursor-pointer"
            >
              <Trash2 className="w-5 h-5" />
            </button>
          )}
          <button
            type="button"
            onClick={onDismiss}
            aria-label="إغلاق"
            className="w-10 h-10 rounded-full flex items-center justify-center text-white hover:bg-white/15 cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>
      </div>

      {/* Story Image */}
      <div className="flex-1 flex items-center justify-center my-4 overflow-hidden">
        {story.imageData && (
          <EncodedPhotoImage
            imageData={story.imageData}
            alt={story.caption || story.authorName}
            className="max-w-full max-h-full object-contain rounded-2xl shadow-2xl"
          />
        )}
      </div>

      {/* Caption + Reply + Like */}
      <div className="max-w-lg w-full mx-auto space-y-3 z-10">
        {story.caption && (
          <div className="mx-auto w-fit max-w-full px-4 py-2.5 rounded-2xl bg-black/55 text-white text-center text-base font-semibold">
            {story.caption}
          </div>
        )}

        <div className="flex items-center gap-2">
          {story.authorId !== activeAccountId ? (
            <form onSubmit={handleSendReply} className="flex-1 flex items-center gap-2">
              <input
                type="text"
                value={reply}
                maxLength={300}
                onChange={(e) => setReply(e.target.value)}
                placeholder="أرسل رسالة..."
                className="flex-1 h-11 px-4 rounded-full border border-white/55 bg-black/25 text-white placeholder:text-white/70 text-sm outline-none focus:border-white"
              />
              <button
                type="submit"
                aria-label="إرسال رد"
                className="w-11 h-11 rounded-full bg-white/15 text-white flex items-center justify-center hover:bg-white/25 cursor-pointer"
              >
                <Send className="w-5 h-5" />
              </button>
            </form>
          ) : (
            <div className="flex-1" />
          )}

          <button
            type="button"
            onClick={() => toggleStoryLike(story.id)}
            className={`h-11 px-4 rounded-full flex items-center gap-1.5 text-white font-bold text-sm cursor-pointer transition ${
              isLiked ? 'bg-white/25' : 'bg-white/15 hover:bg-white/20'
            }`}
          >
            <Heart
              className={`w-5 h-5 ${isLiked ? 'fill-[#FF3040] text-[#FF3040]' : ''}`}
            />
            <span>{story.likesCount}</span>
          </button>
        </div>
      </div>
    </div>
  );
};
