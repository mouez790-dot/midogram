import React, { useEffect, useRef, useState } from 'react';
import {
  ArrowRight,
  Film,
  ImagePlus,
  Loader2,
  Mic,
  Music,
  Radio,
  Square,
  Upload,
  X,
} from 'lucide-react';
import { useSocial } from '../context/SocialContext';
import { sharedAudioPlayer } from '../services/audioPlayer';
import { MOOD_GRADIENT_HEXES, type CreateContentMode } from '../types/social';
import {
  encodeAudioFileToBase64,
  encodePhotoFileToBase64,
  encodeVideoFileWithThumbnail,
  parseHexColor,
  WebVoiceRecorder,
} from '../utils/media';
import {
  AudioMessagePlayerPill,
  EncodedPhotoImage,
  VideoReelSurfacePlayer,
} from '../components/CommonComponents';

interface CreateScreenProps {
  initialMode?: CreateContentMode;
  onBack?: () => void;
  onStartLiveBroadcast?: (title: string) => void;
  onPublished: () => void;
}

export const CreateScreen: React.FC<CreateScreenProps> = ({
  initialMode = 'PHOTO_POST',
  onBack,
  onStartLiveBroadcast,
  onPublished,
}) => {
  const { createPost, createStory, isSubmitting } = useSocial();

  const [mode, setMode] = useState<CreateContentMode>(initialMode);
  const [caption, setCaption] = useState('');
  const [encodedImage, setEncodedImage] = useState<string | null>(null);
  const [encodedVideo, setEncodedVideo] = useState<string | null>(null);
  const [encodedVideoThumb, setEncodedVideoThumb] = useState<string | null>(null);
  const [encodedAudio, setEncodedAudio] = useState<string | null>(null);
  const [audioDurationSec, setAudioDurationSec] = useState(0);
  const [isVideoMuted, setIsVideoMuted] = useState(false);

  const [selectedHex, setSelectedHex] = useState(MOOD_GRADIENT_HEXES[0]);
  const [isProcessingMedia, setIsProcessingMedia] = useState(false);
  const [localError, setLocalError] = useState<string | null>(null);
  const [liveTitle, setLiveTitle] = useState('');

  const recorderRef = useRef<WebVoiceRecorder | null>(null);
  const [isRecordingAudio, setIsRecordingAudio] = useState(false);
  const [recordingSec, setRecordingSec] = useState(0);

  const photoInputRef = useRef<HTMLInputElement | null>(null);
  const videoInputRef = useRef<HTMLInputElement | null>(null);
  const audioInputRef = useRef<HTMLInputElement | null>(null);

  useEffect(() => {
    setMode(initialMode);
  }, [initialMode]);

  useEffect(() => {
    return () => {
      recorderRef.current?.stopAndDiscard();
      sharedAudioPlayer.stop();
    };
  }, []);

  useEffect(() => {
    if (!isRecordingAudio) return;
    setRecordingSec(0);
    const id = window.setInterval(() => {
      setRecordingSec((prev) => {
        const next = prev + 1;
        if (next >= 42) {
          stopRecording();
        }
        return next;
      });
    }, 1000);
    return () => window.clearInterval(id);
  }, [isRecordingAudio]);

  const stopRecording = async () => {
    setIsRecordingAudio(false);
    const rec = recorderRef.current;
    if (!rec) return;
    try {
      const { audioBase64, durationSec } = await rec.stopAndEncode();
      setEncodedAudio(audioBase64);
      setAudioDurationSec(durationSec);
    } catch (err) {
      setLocalError(err instanceof Error ? err.message : 'تعذر حفظ التسجيل الصوتي');
    }
  };

  const toggleRecording = async () => {
    setLocalError(null);
    if (isRecordingAudio) {
      await stopRecording();
      return;
    }
    try {
      const rec = new WebVoiceRecorder();
      recorderRef.current = rec;
      await rec.start();
      setIsRecordingAudio(true);
    } catch (err) {
      setLocalError(err instanceof Error ? err.message : 'يرجى السماح بصلاحية الميكروفون');
    }
  };

  const handlePhotoPick = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    setIsProcessingMedia(true);
    setLocalError(null);
    try {
      const b64 = await encodePhotoFileToBase64(file, true);
      setEncodedImage(b64);
    } catch (err) {
      setLocalError(err instanceof Error ? err.message : 'تعذر تجهيز الصورة');
    } finally {
      setIsProcessingMedia(false);
    }
  };

  const handleVideoPick = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    setIsProcessingMedia(true);
    setLocalError(null);
    try {
      const res = await encodeVideoFileWithThumbnail(file);
      setEncodedVideo(res.videoBase64);
      setEncodedVideoThumb(res.thumbnailBase64);
    } catch (err) {
      setLocalError(err instanceof Error ? err.message : 'تعذر تجهيز الفيديو');
    } finally {
      setIsProcessingMedia(false);
    }
  };

  const handleAudioPick = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    setIsProcessingMedia(true);
    setLocalError(null);
    try {
      const res = await encodeAudioFileToBase64(file);
      setEncodedAudio(res.audioBase64);
      setAudioDurationSec(res.durationSec);
    } catch (err) {
      setLocalError(err instanceof Error ? err.message : 'تعذر إرفاق الصوت');
    } finally {
      setIsProcessingMedia(false);
    }
  };

  const maxChars = mode === 'STORY' ? 150 : 500;
  const canPublish =
    !isSubmitting &&
    !isProcessingMedia &&
    !isRecordingAudio &&
    (mode === 'VIDEO_REEL' ? Boolean(encodedVideo) : Boolean(caption.trim() || encodedImage));

  const handlePublish = async () => {
    setLocalError(null);
    sharedAudioPlayer.stop();
    if (mode === 'STORY') {
      const ok = await createStory({
        caption,
        imageData: encodedImage,
        accentHex: selectedHex,
      });
      if (ok) {
        setCaption('');
        setEncodedImage(null);
        onPublished();
      }
    } else if (mode === 'VIDEO_REEL') {
      const ok = await createPost({
        caption,
        imageData: encodedVideoThumb,
        videoData: encodedVideo,
        mediaType: 'VIDEO_REEL',
      });
      if (ok) {
        setCaption('');
        setEncodedVideo(null);
        setEncodedVideoThumb(null);
        onPublished();
      }
    } else if (mode === 'PHOTO_POST') {
      const mediaType =
        encodedImage && encodedAudio ? 'PHOTO_AUDIO' : encodedImage ? 'PHOTO' : 'TEXT';
      const ok = await createPost({
        caption,
        imageData: encodedImage,
        accentHex: encodedImage ? null : selectedHex,
        audioData: encodedImage ? encodedAudio : null,
        mediaType,
      });
      if (ok) {
        setCaption('');
        setEncodedImage(null);
        setEncodedAudio(null);
        onPublished();
      }
    }
  };

  const headerTitle =
    mode === 'STORY'
      ? 'إضافة قصة جديدة'
      : mode === 'VIDEO_REEL'
        ? 'مشاركة فيديو ريلز'
        : mode === 'LIVE'
          ? 'بث مباشر (لايف)'
          : 'منشور جديد';

  return (
    <div className="min-h-full flex flex-col bg-white dark:bg-black">
      <header className="sticky top-0 z-20 bg-white dark:bg-[#121212] border-b border-[#EFEFEF] dark:border-[#1F1F1F]">
        <div className="max-w-[600px] mx-auto px-3 py-2.5 flex items-center gap-2">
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
          <h1 className="text-lg font-bold">{headerTitle}</h1>
        </div>
      </header>

      <main className="flex-1 w-full max-w-[600px] mx-auto p-4 space-y-4 pb-10">
        {/* Hidden Inputs */}
        <input
          ref={photoInputRef}
          type="file"
          accept="image/*"
          onChange={handlePhotoPick}
          className="hidden"
        />
        <input
          ref={videoInputRef}
          type="file"
          accept="video/*"
          onChange={handleVideoPick}
          className="hidden"
        />
        <input
          ref={audioInputRef}
          type="file"
          accept="audio/*"
          onChange={handleAudioPick}
          className="hidden"
        />

        {/* Mode Switcher */}
        <div className="flex items-center gap-2 overflow-x-auto no-scrollbar pb-1">
          <ModeChip
            active={mode === 'PHOTO_POST'}
            onClick={() => {
              setMode('PHOTO_POST');
              setCaption((c) => c.slice(0, 500));
            }}
            label="منشور صورة"
          />
          <ModeChip
            active={mode === 'VIDEO_REEL'}
            onClick={() => {
              setMode('VIDEO_REEL');
              setCaption((c) => c.slice(0, 500));
            }}
            icon={<Film className="w-4 h-4" />}
            label="فيديو ريلز"
          />
          <ModeChip
            active={mode === 'STORY'}
            onClick={() => {
              setMode('STORY');
              setCaption((c) => c.slice(0, 150));
            }}
            label="قصة سريعة"
          />
          {onStartLiveBroadcast && (
            <ModeChip
              active={mode === 'LIVE'}
              onClick={() => setMode('LIVE')}
              icon={<Radio className="w-4 h-4 text-[#FF3040]" />}
              label="بث مباشر"
            />
          )}
        </div>

        {/* LIVE MODE */}
        {mode === 'LIVE' && onStartLiveBroadcast ? (
          <div className="rounded-2xl bg-[#141418] border border-[#FF3040]/50 p-6 flex flex-col items-center text-center space-y-4 text-white">
            <div className="w-16 h-16 rounded-full bg-[#FF3040]/20 flex items-center justify-center">
              <Radio className="w-9 h-9 text-[#FF3040]" />
            </div>
            <h2 className="text-xl font-bold">ابدأ بثاً مباشراً مع متابعيك</h2>
            <p className="text-xs text-white/75 leading-relaxed max-w-sm">
              سيظهر البث مباشرة في أعلى شريط القصص مع عدد المشاهدين والقلوب والتعليقات الفورية.
            </p>
            <input
              type="text"
              value={liveTitle}
              maxLength={80}
              onChange={(e) => setLiveTitle(e.target.value)}
              placeholder="عنوان البث (مثال: دردشة مباشرة مع الأصدقاء)"
              className="w-full h-11 px-4 rounded-xl bg-white/10 border border-white/20 text-sm text-white placeholder:text-white/50 outline-none focus:border-white"
            />
            <button
              type="button"
              onClick={() =>
                onStartLiveBroadcast(liveTitle.trim() || 'بث مباشر على midogram')
              }
              className="w-full h-12 rounded-xl bg-[#FF3040] text-white font-bold text-sm hover:bg-[#E02433] cursor-pointer"
            >
              فتح اللايف الآن 🔴
            </button>
          </div>
        ) : (
          <>
            {/* VIDEO REEL MODE */}
            {mode === 'VIDEO_REEL' ? (
              <>
                {encodedVideo ? (
                  <div className="relative w-full aspect-[0.85] rounded-2xl overflow-hidden">
                    <VideoReelSurfacePlayer
                      videoKey="create_preview"
                      videoBase64={encodedVideo}
                      isActive
                      isMuted={isVideoMuted}
                      onToggleMute={() => setIsVideoMuted((m) => !m)}
                      className="w-full h-full"
                    />
                    <button
                      type="button"
                      onClick={() => {
                        setEncodedVideo(null);
                        setEncodedVideoThumb(null);
                      }}
                      className="absolute top-3 right-3 w-9 h-9 rounded-full bg-black/60 text-white flex items-center justify-center cursor-pointer"
                    >
                      <X className="w-5 h-5" />
                    </button>
                  </div>
                ) : (
                  <div className="w-full h-52 rounded-2xl bg-[#141418] text-white p-5 flex flex-col items-center justify-center text-center">
                    <Film className="w-12 h-12 text-white/80 mb-3" />
                    <p className="text-base font-bold mb-1">
                      اختر فيديو لمشاركته كـ ريلز مع صوته الأصلي
                    </p>
                    <p className="text-xs text-white/65">
                      الحد الأقصى لحجم الفيديو للمشاركة الفورية هو 670 كيلوبايت تقريباً
                    </p>
                  </div>
                )}

                <button
                  type="button"
                  disabled={isProcessingMedia || isSubmitting}
                  onClick={() => videoInputRef.current?.click()}
                  className="w-full h-12 rounded-xl border border-[#DBDBDB] dark:border-[#262626] flex items-center justify-center gap-2 text-sm font-bold hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
                >
                  {isProcessingMedia ? (
                    <>
                      <Loader2 className="w-5 h-5 animate-spin text-[#0095F6]" />
                      <span>جارٍ تجهيز الفيديو...</span>
                    </>
                  ) : (
                    <>
                      <Film className="w-5 h-5" />
                      <span>
                        {encodedVideo ? 'تغيير الفيديو' : 'اختيار فيديو من جهازك'}
                      </span>
                    </>
                  )}
                </button>
              </>
            ) : (
              <>
                {/* PHOTO_POST or STORY */}
                {encodedImage ? (
                  <div className="relative w-full aspect-square rounded-2xl overflow-hidden bg-[#F5F5F5] dark:bg-[#121212]">
                    <EncodedPhotoImage
                      imageData={encodedImage}
                      alt="الصورة المختارة"
                      className="w-full h-full object-cover"
                    />
                    <button
                      type="button"
                      onClick={() => setEncodedImage(null)}
                      className="absolute top-3 right-3 w-9 h-9 rounded-full bg-black/60 text-white flex items-center justify-center cursor-pointer"
                    >
                      <X className="w-5 h-5" />
                    </button>
                  </div>
                ) : (
                  <div
                    className="w-full h-44 rounded-2xl p-6 flex items-center justify-center text-center"
                    style={{
                      background: `linear-gradient(135deg, ${parseHexColor(
                        selectedHex
                      )}, ${parseHexColor(selectedHex)}B8)`,
                    }}
                  >
                    <p className="text-white text-base font-semibold">
                      {caption.trim() || 'اختر صورة من جهازك أو اكتب فكرة ملهمة لتظهر هنا'}
                    </p>
                  </div>
                )}

                <button
                  type="button"
                  disabled={isProcessingMedia || isSubmitting}
                  onClick={() => photoInputRef.current?.click()}
                  className="w-full h-12 rounded-xl border border-[#DBDBDB] dark:border-[#262626] flex items-center justify-center gap-2 text-sm font-bold hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
                >
                  {isProcessingMedia ? (
                    <Loader2 className="w-5 h-5 animate-spin text-[#0095F6]" />
                  ) : (
                    <>
                      <ImagePlus className="w-5 h-5" />
                      <span>
                        {encodedImage ? 'تغيير الصورة' : 'اختيار صورة من جهازك'}
                      </span>
                    </>
                  )}
                </button>

                {/* Optional Audio Attachment for Photo Post */}
                {mode === 'PHOTO_POST' && encodedImage && (
                  <div className="rounded-2xl border border-[#EFEFEF] dark:border-[#262626] bg-[#F5F5F5]/70 dark:bg-[#121212] p-3.5 space-y-3">
                    <div className="flex items-center gap-2 text-xs font-bold">
                      <Music className="w-4 h-4 text-[#0095F6]" />
                      <span>إضافة صوت مخصص للصورة (اختياري)</span>
                    </div>

                    {encodedAudio ? (
                      <div className="flex items-center gap-2">
                        <div className="flex-1 rounded-xl bg-white dark:bg-black px-3 py-1.5 border border-[#EFEFEF] dark:border-[#262626]">
                          <AudioMessagePlayerPill
                            messageId="create_post_audio"
                            audioBase64={encodedAudio}
                            durationSec={Math.max(1, audioDurationSec)}
                            isMine={false}
                          />
                        </div>
                        <button
                          type="button"
                          onClick={() => {
                            sharedAudioPlayer.stop();
                            setEncodedAudio(null);
                            setAudioDurationSec(0);
                          }}
                          className="w-10 h-10 rounded-full flex items-center justify-center hover:bg-black/5 dark:hover:bg-white/10 cursor-pointer"
                        >
                          <X className="w-4 h-4" />
                        </button>
                      </div>
                    ) : (
                      <div className="grid grid-cols-2 gap-2">
                        <button
                          type="button"
                          onClick={toggleRecording}
                          className={`h-10 rounded-xl border text-xs font-bold flex items-center justify-center gap-1.5 cursor-pointer ${
                            isRecordingAudio
                              ? 'border-[#FF3040] text-[#FF3040] bg-[#FF3040]/10'
                              : 'border-[#DBDBDB] dark:border-[#262626]'
                          }`}
                        >
                          {isRecordingAudio ? (
                            <>
                              <Square className="w-4 h-4 fill-current" />
                              <span>إيقاف ({recordingSec}ث)</span>
                            </>
                          ) : (
                            <>
                              <Mic className="w-4 h-4" />
                              <span>تسجيل صوت</span>
                            </>
                          )}
                        </button>

                        <button
                          type="button"
                          disabled={isRecordingAudio || isProcessingMedia}
                          onClick={() => audioInputRef.current?.click()}
                          className="h-10 rounded-xl border border-[#DBDBDB] dark:border-[#262626] text-xs font-bold flex items-center justify-center gap-1.5 cursor-pointer disabled:opacity-50"
                        >
                          <Upload className="w-4 h-4" />
                          <span>ملف صوتي</span>
                        </button>
                      </div>
                    )}
                  </div>
                )}

                {/* Color Swatches */}
                {(mode === 'STORY' || !encodedImage) && (
                  <div className="space-y-2">
                    <span className="text-xs font-bold text-[#737373] dark:text-[#A8A8A8]">
                      لون الخلفية
                    </span>
                    <div className="flex items-center gap-2.5">
                      {MOOD_GRADIENT_HEXES.map((hex) => (
                        <button
                          key={hex}
                          type="button"
                          onClick={() => setSelectedHex(hex)}
                          aria-label={`لون ${hex}`}
                          className={`w-9 h-9 rounded-full cursor-pointer transition-transform ${
                            selectedHex === hex
                              ? 'ring-2 ring-offset-2 ring-[#111111] dark:ring-white dark:ring-offset-black scale-110'
                              : ''
                          }`}
                          style={{ backgroundColor: hex }}
                        />
                      ))}
                    </div>
                  </div>
                )}
              </>
            )}

            {/* Caption */}
            <div className="space-y-1">
              <textarea
                value={caption}
                maxLength={maxChars}
                rows={3}
                onChange={(e) => setCaption(e.target.value)}
                placeholder={
                  mode === 'STORY'
                    ? 'نص القصة...'
                    : mode === 'VIDEO_REEL'
                      ? 'وصف الريلز...'
                      : 'اكتب تعليقاً أو وصفاً...'
                }
                className="w-full p-3.5 rounded-2xl border border-[#DBDBDB] dark:border-[#262626] bg-white dark:bg-[#121212] text-sm outline-none focus:border-[#0095F6] resize-none"
              />
              <p className="text-[11px] text-[#737373] dark:text-[#A8A8A8] text-left">
                {caption.length} / {maxChars}
              </p>
            </div>

            {localError && <p className="text-sm text-[#FF3040] font-medium">{localError}</p>}

            <button
              type="button"
              disabled={!canPublish}
              onClick={handlePublish}
              className="w-full h-13 rounded-2xl bg-[#E1306C] text-white font-bold text-base flex items-center justify-center gap-2 hover:opacity-95 disabled:opacity-50 cursor-pointer"
            >
              {isSubmitting ? (
                <Loader2 className="w-5 h-5 animate-spin" />
              ) : mode === 'STORY' ? (
                'نشر القصة'
              ) : mode === 'VIDEO_REEL' ? (
                'نشر الريلز 🎬'
              ) : (
                'نشر المشاركة'
              )}
            </button>
          </>
        )}
      </main>
    </div>
  );
};

const ModeChip: React.FC<{
  active: boolean;
  onClick: () => void;
  label: string;
  icon?: React.ReactNode;
}> = ({ active, onClick, label, icon }) => (
  <button
    type="button"
    onClick={onClick}
    className={`h-9 px-3.5 rounded-full text-xs font-bold flex items-center gap-1.5 shrink-0 cursor-pointer transition ${
      active
        ? 'bg-[#111111] dark:bg-white text-white dark:text-black'
        : 'bg-[#F5F5F5] dark:bg-[#1E1E1E] text-[#111111] dark:text-white hover:bg-[#EFEFEF] dark:hover:bg-[#2A2A2A]'
    }`}
  >
    {icon}
    <span>{label}</span>
  </button>
);
