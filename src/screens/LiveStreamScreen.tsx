import React, { useEffect, useRef, useState } from 'react';
import {
  Eye,
  Heart,
  Loader2,
  Mic,
  MicOff,
  Radio,
  RefreshCw,
  Send,
  X,
} from 'lucide-react';
import { useSocial } from '../context/SocialContext';
import * as repo from '../services/socialRepository';
import type { LiveComment, LiveStream } from '../types/social';
import { compressCanvasToJpegBase64 } from '../utils/media';
import {
  EncodedPhotoImage,
  UserAvatar,
  VerifiedBadge,
} from '../components/CommonComponents';

export const LiveBroadcasterScreen: React.FC<{
  initialTitle?: string;
  onClose: () => void;
}> = ({ initialTitle = '', onClose }) => {
  const { currentProfile, startLiveStream, updateLivePreviewFrame, endLiveStream, addLiveComment } =
    useSocial();

  const videoRef = useRef<HTMLVideoElement | null>(null);
  const mediaStreamRef = useRef<MediaStream | null>(null);
  const streamIdRef = useRef<string | null>(null);
  const endedRef = useRef(false);

  const [streamId, setStreamId] = useState<string | null>(null);
  const [liveStream, setLiveStream] = useState<LiveStream | null>(null);
  const [comments, setComments] = useState<LiveComment[]>([]);
  const [facingMode, setFacingMode] = useState<'user' | 'environment'>('user');
  const [isMicMuted, setIsMicMuted] = useState(false);
  const [permError, setPermError] = useState<string | null>(null);
  const [commentDraft, setCommentDraft] = useState('');

  // Initialize live stream record once
  useEffect(() => {
    let active = true;
    const title = initialTitle.trim() || `بث مباشر من ${currentProfile.displayName}`;
    startLiveStream(title).then((id) => {
      if (!active) {
        if (id) endLiveStream(id);
        return;
      }
      if (id) {
        streamIdRef.current = id;
        setStreamId(id);
      } else {
        setPermError('تعذر بدء البث المباشر');
      }
    });

    return () => {
      active = false;
      if (streamIdRef.current && !endedRef.current) {
        endedRef.current = true;
        endLiveStream(streamIdRef.current);
      }
    };
  }, []);

  // Observe live metadata & comments
  useEffect(() => {
    if (!streamId) return;
    const unsub1 = repo.observeLiveStream(streamId, setLiveStream);
    const unsub2 = repo.observeLiveComments(streamId, setComments);
    return () => {
      unsub1();
      unsub2();
    };
  }, [streamId]);

  // نبض الحضور + الإغلاق الفوري عند مغادرة التطبيق:
  // بمجرد أن يخرج المضيف (إخفاء الصفحة/إغلاقها) يُغلق بثه مباشرة
  // بدل أن يبقى شاعلًا. وإذا قُتل التطبيق قبل وصول كتابة الإغلاق،
  // ينقطع النبض فيُعتبر البث منتهيًا بعد مهلة 60 ثانية عند المشاهدين
  // (انظر LIVE_STALE_AFTER_MS في socialRepository).
  useEffect(() => {
    if (!streamId) return;
    repo.heartbeatLiveStream(streamId);
    const heartbeat = window.setInterval(
      () => repo.heartbeatLiveStream(streamId),
      repo.LIVE_HEARTBEAT_INTERVAL_MS
    );

    const endNow = () => {
      if (endedRef.current) return;
      endedRef.current = true;
      mediaStreamRef.current?.getTracks().forEach((t) => t.stop());
      // محاولة أخيرة لكتابة الإغلاق قبل مغادرة الصفحة؛ إن لم تصل،
      // تغطيها مهلة انقطاع النبض عند المشاهدين.
      void endLiveStream(streamId);
      onClose();
    };
    const onVisibilityChange = () => {
      if (document.visibilityState === 'hidden') endNow();
    };
    document.addEventListener('visibilitychange', onVisibilityChange);
    window.addEventListener('pagehide', endNow);
    window.addEventListener('beforeunload', endNow);
    return () => {
      window.clearInterval(heartbeat);
      document.removeEventListener('visibilitychange', onVisibilityChange);
      window.removeEventListener('pagehide', endNow);
      window.removeEventListener('beforeunload', endNow);
    };
  }, [streamId, endLiveStream, onClose]);

  // Camera + Microphone setup & periodic frame snapshots
  useEffect(() => {
    let cancelled = false;
    const startCamera = async () => {
      setPermError(null);
      mediaStreamRef.current?.getTracks().forEach((t) => t.stop());
      try {
        if (!navigator.mediaDevices?.getUserMedia) {
          setPermError('المتصفح لا يدعم الوصول للكاميرا والميكروفون.');
          return;
        }
        const stream = await navigator.mediaDevices.getUserMedia({
          video: { facingMode },
          audio: true,
        });
        if (cancelled) {
          stream.getTracks().forEach((t) => t.stop());
          return;
        }
        mediaStreamRef.current = stream;
        stream.getAudioTracks().forEach((t) => {
          t.enabled = !isMicMuted;
        });
        if (videoRef.current) {
          videoRef.current.srcObject = stream;
          videoRef.current.play().catch(() => {});
        }
      } catch {
        if (!cancelled) {
          setPermError('يتطلب البث المباشر إذن الكاميرا والميكروفون من المتصفح.');
        }
      }
    };
    startCamera();

    return () => {
      cancelled = true;
      mediaStreamRef.current?.getTracks().forEach((t) => t.stop());
      mediaStreamRef.current = null;
    };
  }, [facingMode]);

  useEffect(() => {
    mediaStreamRef.current?.getAudioTracks().forEach((t) => {
      t.enabled = !isMicMuted;
    });
  }, [isMicMuted]);

  // Upload preview frame every 1.5s
  useEffect(() => {
    if (!streamId) return;
    const id = window.setInterval(() => {
      const vid = videoRef.current;
      if (!vid || vid.videoWidth === 0 || vid.videoHeight === 0) return;
      try {
        const b64 = compressCanvasToJpegBase64(vid, vid.videoWidth, vid.videoHeight, {
          maxDimension: 320,
          initialQuality: 0.58,
          maxBase64Length: 120_000,
          wrapDataUri: false,
        });
        updateLivePreviewFrame(streamId, b64);
      } catch {
        // ignore frame capture errors
      }
    }, 1500);
    return () => window.clearInterval(id);
  }, [streamId, updateLivePreviewFrame]);

  const handleEnd = async () => {
    mediaStreamRef.current?.getTracks().forEach((t) => t.stop());
    if (streamId && !endedRef.current) {
      endedRef.current = true;
      await endLiveStream(streamId);
      streamIdRef.current = null;
    }
    onClose();
  };

  const handleSendComment = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!streamId || !commentDraft.trim()) return;
    const ok = await addLiveComment(streamId, commentDraft);
    if (ok) setCommentDraft('');
  };

  return (
    <div className="fixed inset-0 z-50 bg-black text-white flex flex-col">
      {/* Camera View */}
      {permError ? (
        <div className="flex-1 flex flex-col items-center justify-center p-6 text-center space-y-4">
          <Radio className="w-14 h-14 text-[#FF3040]" />
          <p className="text-base font-bold max-w-xs">{permError}</p>
          <div className="flex gap-3">
            <button
              type="button"
              onClick={() => setFacingMode((m) => (m === 'user' ? 'user' : 'environment'))}
              className="px-5 py-2.5 rounded-xl bg-[#0095F6] text-white text-sm font-bold cursor-pointer"
            >
              إعادة المحاولة
            </button>
            <button
              type="button"
              onClick={handleEnd}
              className="px-5 py-2.5 rounded-xl border border-white/40 text-white text-sm font-bold cursor-pointer"
            >
              إلغاء
            </button>
          </div>
        </div>
      ) : (
        <video
          ref={videoRef}
          autoPlay
          muted
          playsInline
          className={`w-full h-full object-cover ${facingMode === 'user' ? 'scale-x-[-1]' : ''}`}
        />
      )}

      {/* Top Scrim & Bar */}
      <div className="absolute top-0 inset-x-0 p-4 bg-gradient-to-b from-black/75 to-transparent flex items-center gap-2 z-10">
        <UserAvatar
          photoUrl={currentProfile.photoUrl}
          displayName={currentProfile.displayName}
          size={38}
        />
        <div className="flex-1 min-w-0">
          <div className="flex items-center gap-1.5">
            <span className="text-sm font-bold truncate">{currentProfile.displayName}</span>
            <span className="px-1.5 py-0.5 rounded bg-[#FF3040] text-white text-[10px] font-bold">
              مباشر LIVE
            </span>
          </div>
          <p className="text-xs text-white/80 truncate">
            {liveStream?.title || initialTitle || 'بث مباشر'}
          </p>
        </div>

        <div className="px-2.5 py-1 rounded-full bg-black/50 flex items-center gap-2 text-xs font-bold">
          <span className="flex items-center gap-1">
            <Eye className="w-3.5 h-3.5" />
            {liveStream?.viewerCount ?? 0}
          </span>
          <span className="flex items-center gap-1">
            <Heart className="w-3.5 h-3.5 text-[#FF3040] fill-[#FF3040]" />
            {liveStream?.heartsCount ?? 0}
          </span>
        </div>

        <button
          type="button"
          onClick={() => setFacingMode((m) => (m === 'user' ? 'environment' : 'user'))}
          aria-label="تبديل الكاميرا"
          className="w-10 h-10 rounded-full bg-black/40 flex items-center justify-center cursor-pointer"
        >
          <RefreshCw className="w-4 h-4" />
        </button>

        <button
          type="button"
          onClick={() => setIsMicMuted((m) => !m)}
          aria-label={isMicMuted ? 'تشغيل المايك' : 'كتم المايك'}
          className="w-10 h-10 rounded-full bg-black/40 flex items-center justify-center cursor-pointer"
        >
          {isMicMuted ? (
            <MicOff className="w-4 h-4 text-[#FF3040]" />
          ) : (
            <Mic className="w-4 h-4" />
          )}
        </button>

        <button
          type="button"
          onClick={handleEnd}
          className="px-3.5 h-9 rounded-full bg-[#FF3040] text-white text-xs font-bold cursor-pointer"
        >
          إنهاء
        </button>
      </div>

      {/* Bottom Comments */}
      <div className="absolute bottom-0 inset-x-0 p-4 bg-gradient-to-t from-black/80 via-black/40 to-transparent space-y-2.5 z-10">
        <LiveCommentsOverlay comments={comments} />
        <form onSubmit={handleSendComment} className="flex items-center gap-2 max-w-lg mx-auto">
          <input
            type="text"
            value={commentDraft}
            maxLength={200}
            onChange={(e) => setCommentDraft(e.target.value)}
            placeholder="أضف تعليقاً في البث..."
            className="flex-1 h-11 px-4 rounded-full bg-white/15 text-white placeholder:text-white/70 text-sm outline-none"
          />
          <button
            type="submit"
            disabled={!commentDraft.trim() || !streamId}
            className="w-11 h-11 rounded-full bg-[#0095F6] flex items-center justify-center disabled:opacity-50 cursor-pointer"
          >
            <Send className="w-4 h-4 text-white" />
          </button>
        </form>
      </div>
    </div>
  );
};

export const LiveViewerScreen: React.FC<{
  streamId: string;
  onClose: () => void;
  onOpenProfile: (userId: string) => void;
}> = ({ streamId, onClose, onOpenProfile }) => {
  const { joinOrLeaveLiveViewer, sendLiveHeart, addLiveComment } = useSocial();
  const [stream, setStream] = useState<LiveStream | null>(null);
  const [comments, setComments] = useState<LiveComment[]>([]);
  const [commentDraft, setCommentDraft] = useState('');
  const [showBurstHeart, setShowBurstHeart] = useState(false);

  useEffect(() => {
    const unsub1 = repo.observeLiveStream(streamId, setStream);
    const unsub2 = repo.observeLiveComments(streamId, setComments);
    joinOrLeaveLiveViewer(streamId, 1);
    return () => {
      joinOrLeaveLiveViewer(streamId, -1);
      unsub1();
      unsub2();
    };
  }, [streamId, joinOrLeaveLiveViewer]);

  const handleSendComment = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!commentDraft.trim()) return;
    const ok = await addLiveComment(streamId, commentDraft);
    if (ok) setCommentDraft('');
  };

  return (
    <div className="fixed inset-0 z-50 bg-black text-white flex flex-col">
      {!stream ? (
        <div className="flex-1 flex items-center justify-center">
          <Loader2 className="w-8 h-8 animate-spin text-white" />
        </div>
      ) : (
        <>
          {stream.previewFrame ? (
            <EncodedPhotoImage
              imageData={stream.previewFrame}
              alt={`بث مباشر من ${stream.hostName}`}
              className="w-full h-full object-cover"
            />
          ) : (
            <div className="w-full h-full bg-gradient-to-b from-[#1F1147] to-[#121212] flex flex-col items-center justify-center text-center p-6">
              <UserAvatar
                photoUrl={stream.hostPhotoUrl}
                displayName={stream.hostName}
                size={96}
                hasStoryRing
              />
              <p className="mt-3 text-base font-bold">
                {stream.liveActive ? 'البث المباشر قيد العرض...' : 'انتهى البث المباشر'}
              </p>
            </div>
          )}

          {/* Header */}
          <div className="absolute top-0 inset-x-0 p-4 bg-gradient-to-b from-black/75 to-transparent flex items-center gap-2 z-10">
            <button
              type="button"
              onClick={() => onOpenProfile(stream.hostId)}
              className="flex-1 flex items-center gap-2.5 min-w-0 text-right cursor-pointer"
            >
              <UserAvatar
                photoUrl={stream.hostPhotoUrl}
                displayName={stream.hostName}
                size={38}
              />
              <div className="min-w-0">
                <div className="flex items-center gap-1.5">
                  <span className="text-sm font-bold truncate">{stream.hostName}</span>
                  {stream.hostVerified && (
                    <VerifiedBadge size={14} colorKey={stream.hostVerifiedColor} />
                  )}
                  <span
                    className={`px-1.5 py-0.5 rounded text-[10px] font-bold ${
                      stream.liveActive ? 'bg-[#FF3040]' : 'bg-neutral-500'
                    }`}
                  >
                    {stream.liveActive ? 'مباشر' : 'منتهي'}
                  </span>
                </div>
                <p className="text-xs text-white/80 truncate">{stream.title}</p>
              </div>
            </button>

            <span className="px-2.5 py-1 rounded-full bg-black/50 flex items-center gap-1 text-xs font-bold">
              <Eye className="w-3.5 h-3.5" />
              {stream.viewerCount}
            </span>

            <button
              type="button"
              onClick={onClose}
              aria-label="إغلاق البث"
              className="w-10 h-10 rounded-full bg-black/40 flex items-center justify-center cursor-pointer"
            >
              <X className="w-5 h-5" />
            </button>
          </div>

          {!stream.liveActive && (
            <div className="absolute inset-0 flex items-center justify-center z-20 pointer-events-none">
              <div className="pointer-events-auto rounded-2xl bg-black/75 p-6 text-center space-y-3">
                <p className="text-base font-bold">تم إنهاء البث المباشر</p>
                <button
                  type="button"
                  onClick={onClose}
                  className="px-5 py-2 rounded-xl bg-[#0095F6] text-white text-sm font-bold cursor-pointer"
                >
                  رجوع
                </button>
              </div>
            </div>
          )}

          {showBurstHeart && (
            <div className="absolute bottom-32 left-8 z-20 pointer-events-none">
              <Heart className="w-14 h-14 text-[#FF3040] fill-[#FF3040] animate-heart-burst" />
            </div>
          )}

          {/* Bottom Comments + Heart */}
          <div className="absolute bottom-0 inset-x-0 p-4 bg-gradient-to-t from-black/80 via-black/40 to-transparent space-y-2.5 z-10">
            <LiveCommentsOverlay comments={comments} />
            <form onSubmit={handleSendComment} className="flex items-center gap-2 max-w-lg mx-auto">
              <input
                type="text"
                value={commentDraft}
                maxLength={200}
                onChange={(e) => setCommentDraft(e.target.value)}
                placeholder="اكتب تعليقاً..."
                className="flex-1 h-11 px-4 rounded-full bg-white/15 text-white placeholder:text-white/70 text-sm outline-none"
              />
              <button
                type="submit"
                disabled={!commentDraft.trim()}
                className="w-11 h-11 rounded-full bg-[#0095F6] flex items-center justify-center disabled:opacity-50 cursor-pointer"
              >
                <Send className="w-4 h-4 text-white" />
              </button>
              <button
                type="button"
                onClick={() => {
                  setShowBurstHeart(true);
                  setTimeout(() => setShowBurstHeart(false), 550);
                  sendLiveHeart(streamId);
                }}
                aria-label="إرسال قلب"
                className="w-11 h-11 rounded-full bg-[#FF3040]/90 border border-white/35 flex items-center justify-center cursor-pointer"
              >
                <Heart className="w-5 h-5 text-white fill-white" />
              </button>
            </form>
          </div>
        </>
      )}
    </div>
  );
};

const LiveCommentsOverlay: React.FC<{ comments: LiveComment[] }> = ({ comments }) => {
  const endRef = useRef<HTMLDivElement | null>(null);
  useEffect(() => {
    endRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [comments.length]);

  return (
    <div className="max-w-lg mx-auto max-h-44 overflow-y-auto space-y-1.5 no-scrollbar">
      {comments.map((c) => (
        <div
          key={c.id}
          className="inline-flex items-center gap-2 px-3 py-1.5 rounded-2xl bg-black/45 max-w-full"
        >
          <UserAvatar photoUrl={c.authorPhotoUrl} displayName={c.authorName} size={22} />
          <span className="text-xs font-bold text-[#93C5FD] shrink-0">
            {c.authorUsername || c.authorName}:
          </span>
          <span className="text-xs text-white break-words">{c.text}</span>
        </div>
      ))}
      <div ref={endRef} />
    </div>
  );
};
