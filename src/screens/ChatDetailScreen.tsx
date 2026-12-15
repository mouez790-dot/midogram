import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowRight,
  Bell,
  BellOff,
  Camera,
  Check,
  Copy,
  Film,
  Flame,
  Image as ImageIcon,
  Info,
  Loader2,
  Lock,
  Mic,
  MoreVertical,
  Reply,
  Send,
  ShieldAlert,
  ShieldCheck,
  Square,
  Trash2,
  UserPlus,
  Users,
  X,
} from 'lucide-react';
import { useSocial } from '../context/SocialContext';
import { useAppPreferences } from '../services/preferences';
import * as repo from '../services/socialRepository';
import type { ChatMessage, GroupMessage, RoomMessage, UserProfile } from '../types/social';
import {
  encodeAvatarFileToBase64,
  encodePhotoFileToBase64,
  formatExactArabicTimestamp,
  WebVoiceRecorder,
} from '../utils/media';
import {
  AudioMessagePlayerPill,
  EncodedPhotoImage,
  ErrorStateView,
  FullscreenZoomableImageDialog,
  UserAvatar,
  VerifiedBadge,
} from '../components/CommonComponents';

const REACTION_EMOJIS = ['❤️', '😂', '😮', '😢', '😡', '👍'];

interface ReplyDraft {
  messageId: string;
  senderName: string;
  preview: string;
}

/* ===========================
 * 1. DIRECT CHAT DETAIL
 * =========================== */
export const DirectChatDetailScreen: React.FC<{
  chatId: string;
  onBack: () => void;
  onOpenUserProfile: (userId: string) => void;
  onOpenReel: (postId: string) => void;
}> = ({ chatId, onBack, onOpenUserProfile, onOpenReel }) => {
  const {
    activeAccountId,
    directChatsState,
    usersState,
    blockedByMeIds,
    blockedMeIds,
    verifiedUserIds,
    verifiedBadgeColors,
    isSubmitting,
    showToast,
    sendDirectMessage,
    markFlameViewed,
    toggleDirectMessageReaction,
    deleteDirectMessage,
    unblockUser,
  } = useSocial();
  const { settings, setChatMuted } = useAppPreferences();

  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [loading, setLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [otherProfileFallback, setOtherProfileFallback] = useState<UserProfile | null>(null);

  const [menuOpen, setMenuOpen] = useState(false);
  const [replyDraft, setReplyDraft] = useState<ReplyDraft | null>(null);
  const [selectedMessage, setSelectedMessage] = useState<ChatMessage | null>(null);
  const [pendingPhotoBase64, setPendingPhotoBase64] = useState<string | null>(null);
  const [zoomedImage, setZoomedImage] = useState<string | null>(null);
  const [activeFlameMsg, setActiveFlameMsg] = useState<ChatMessage | null>(null);

  const listEndRef = useRef<HTMLDivElement | null>(null);

  const chat = useMemo(
    () => directChatsState.data?.find((c) => c.id === chatId) || null,
    [directChatsState.data, chatId]
  );

  const otherId = useMemo(() => {
    if (chat) return chat.participantIds.find((id) => id !== activeAccountId) || '';
    const parts = chatId.split('_');
    return parts.find((p) => p !== activeAccountId) || '';
  }, [chat, chatId, activeAccountId]);

  const otherUserFromCache = useMemo(
    () => usersState.data?.find((u) => u.userId === otherId) || null,
    [usersState.data, otherId]
  );
  const otherUser = otherUserFromCache || otherProfileFallback;

  useEffect(() => {
    if (!otherId) return;
    return repo.observeProfileById(otherId, setOtherProfileFallback);
  }, [otherId]);

  useEffect(() => {
    if (!chatId || !activeAccountId) return;
    setLoading(true);
    setErrorMsg(null);
    const unsub = repo.observeChatMessages(
      chatId,
      activeAccountId,
      (list) => {
        setMessages(list);
        setLoading(false);
      },
      (msg) => {
        setErrorMsg(msg);
        setLoading(false);
      }
    );
    return () => unsub();
  }, [chatId, activeAccountId]);

  useEffect(() => {
    listEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages.length]);

  const otherName =
    otherUser?.displayName || (otherId ? chat?.participantNames[otherId] : undefined) || 'محادثة';
  const otherPhoto = otherUser?.photoUrl || (otherId ? chat?.participantPhotos[otherId] : undefined);
  const isVerified = otherId
    ? verifiedUserIds.has(otherId) || Boolean(otherUser?.verified)
    : false;
  const badgeColor = otherId ? verifiedBadgeColors[otherId] || otherUser?.verifiedColor : null;
  const isMuted = settings.mutedChatIds.includes(chatId);
  const iBlockedThem = otherId ? blockedByMeIds.has(otherId) : false;
  const theyBlockedMe = otherId ? blockedMeIds.has(otherId) : false;
  const isBlocked = iBlockedThem || theyBlockedMe;
  const participantIds = useMemo(
    () => (chat?.participantIds.length ? chat.participantIds : [activeAccountId, otherId].filter(Boolean).sort()),
    [chat, activeAccountId, otherId]
  );

  const privacyActive = settings.preventChatScreenshots || Boolean(otherUser?.preventChatScreenshots);

  return (
    <div className="h-[100dvh] flex flex-col bg-white dark:bg-black">
      {/* Header */}
      <header className="shrink-0 bg-white dark:bg-black border-b border-[#EFEFEF] dark:border-[#1F1F1F] px-2 py-2 flex items-center gap-2 z-20">
        <button
          type="button"
          onClick={onBack}
          aria-label="رجوع"
          className="w-11 h-11 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
        >
          <ArrowRight className="w-5 h-5" />
        </button>

        <button
          type="button"
          onClick={() => otherId && onOpenUserProfile(otherId)}
          className="flex-1 flex items-center gap-2.5 min-w-0 text-right cursor-pointer"
        >
          <UserAvatar
            photoUrl={otherPhoto}
            displayName={otherName}
            size={40}
            isOnline={Boolean(otherUser?.online) && !isBlocked}
          />
          <div className="min-w-0">
            <p className="text-sm font-bold truncate flex items-center gap-1">
              <span className="truncate">{otherName}</span>
              {isVerified && <VerifiedBadge size={14} colorKey={badgeColor} />}
              {isMuted && <BellOff className="w-3.5 h-3.5 text-[#737373] shrink-0" />}
            </p>
            <p className="text-[11px] text-[#737373] dark:text-[#A8A8A8] truncate">
              {otherUser?.online && !isBlocked
                ? 'نشط الآن'
                : otherUser?.username
                  ? `@${otherUser.username}`
                  : 'محادثة مباشرة'}
            </p>
          </div>
        </button>

        <div className="relative">
          <button
            type="button"
            onClick={() => setMenuOpen((v) => !v)}
            aria-label="خيارات المحادثة"
            className="w-11 h-11 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
          >
            <MoreVertical className="w-5 h-5" />
          </button>
          {menuOpen && (
            <div className="absolute left-0 top-11 z-30 w-52 rounded-xl border border-[#DBDBDB] dark:border-[#262626] bg-white dark:bg-[#121212] shadow-lg overflow-hidden">
              <button
                type="button"
                onClick={() => {
                  setMenuOpen(false);
                  setChatMuted(chatId, !isMuted);
                  showToast(!isMuted ? 'تم كتم إشعارات المحادثة' : 'تم تفعيل إشعارات المحادثة');
                }}
                className="w-full px-3.5 py-3 text-sm font-semibold flex items-center gap-2.5 hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
              >
                {isMuted ? <Bell className="w-4 h-4" /> : <BellOff className="w-4 h-4" />}
                <span>{isMuted ? 'إلغاء كتم الإشعارات' : 'كتم الإشعارات'}</span>
              </button>
              {otherId && (
                <button
                  type="button"
                  onClick={() => {
                    setMenuOpen(false);
                    onOpenUserProfile(otherId);
                  }}
                  className="w-full px-3.5 py-3 text-sm font-semibold flex items-center gap-2.5 hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
                >
                  <Info className="w-4 h-4" />
                  <span>عرض الملف الشخصي</span>
                </button>
              )}
            </div>
          )}
        </div>
      </header>

      {/* Privacy Notice */}
      {privacyActive && (
        <div className="px-4 py-1.5 bg-[#0095F6]/10 border-b border-[#0095F6]/15 flex items-center justify-center gap-1.5 text-[11px] font-semibold text-[#0095F6]">
          <ShieldCheck className="w-3.5 h-3.5" />
          <span>وضع حماية الخصوصية مفعّل في هذه المحادثة</span>
        </div>
      )}

      {/* Messages */}
      <div className="flex-1 overflow-y-auto px-3 py-3 space-y-2.5">
        {loading ? (
          <div className="py-16 flex justify-center">
            <Loader2 className="w-7 h-7 animate-spin text-[#0095F6]" />
          </div>
        ) : errorMsg ? (
          <ErrorStateView message={errorMsg} />
        ) : messages.length === 0 ? (
          <div className="py-16 text-center text-sm text-[#737373] dark:text-[#A8A8A8]">
            ابدأ المحادثة بإرسال رسالة أو صورة أو رسالة صوتية 👋
          </div>
        ) : (
          messages.map((msg) => {
            const isMine = msg.senderId === activeAccountId;
            return (
              <MessageBubbleRow
                key={msg.id}
                id={msg.id}
                isMine={isMine}
                senderName={msg.senderName}
                text={msg.text}
                imageData={msg.imageData}
                audioData={msg.audioData}
                audioDurationSec={msg.audioDurationSec}
                sharedPostId={msg.sharedPostId}
                sharedPostAuthor={msg.sharedPostAuthor}
                sharedPostCaption={msg.sharedPostCaption}
                sharedPostMediaType={msg.sharedPostMediaType}
                flameOnce={msg.flameOnce}
                flameViewed={msg.flameViewed}
                replyToSenderName={msg.replyToSenderName}
                replyToPreview={msg.replyToPreview}
                reactions={msg.reactions}
                createdAt={msg.createdAt}
                onOpenMenu={() => setSelectedMessage(msg)}
                onOpenZoomImage={() => msg.imageData && setZoomedImage(msg.imageData)}
                onOpenFlame={() => {
                  setActiveFlameMsg(msg);
                  if (!isMine && !msg.flameViewed) {
                    markFlameViewed(chatId, msg.id);
                  }
                }}
                onOpenSharedReel={() => msg.sharedPostId && onOpenReel(msg.sharedPostId)}
              />
            );
          })
        )}
        <div ref={listEndRef} />
      </div>

      {/* Blocked or Composer */}
      {isBlocked ? (
        <div className="shrink-0 p-4 border-t border-[#EFEFEF] dark:border-[#1F1F1F] bg-[#FAFAFA] dark:bg-[#111111] text-center space-y-2">
          <div className="flex items-center justify-center gap-1.5 text-sm font-bold text-[#FF3040]">
            <ShieldAlert className="w-4 h-4" />
            <span>
              {iBlockedThem ? 'لقد قمت بحظر هذا المستخدم' : 'لا يمكنك إرسال رسائل في هذه المحادثة'}
            </span>
          </div>
          {iBlockedThem && otherId && (
            <button
              type="button"
              onClick={() => unblockUser(otherId)}
              className="px-5 py-2 rounded-xl bg-[#0095F6] text-white text-xs font-bold cursor-pointer"
            >
              إلغاء الحظر
            </button>
          )}
        </div>
      ) : (
        <RichChatPillComposer
          isSubmitting={isSubmitting}
          replyDraft={replyDraft}
          onClearReply={() => setReplyDraft(null)}
          onPhotoPicked={(base64) => setPendingPhotoBase64(base64)}
          onSendText={async (text) => {
            const ok = await sendDirectMessage({
              chatId,
              participantIds,
              text,
              replyToMessageId: replyDraft?.messageId,
              replyToSenderName: replyDraft?.senderName,
              replyToPreview: replyDraft?.preview,
            });
            if (ok) setReplyDraft(null);
            return ok;
          }}
          onSendVoice={async (audioBase64, durationSec) => {
            const ok = await sendDirectMessage({
              chatId,
              participantIds,
              text: '',
              audioData: audioBase64,
              audioDurationSec: durationSec,
              replyToMessageId: replyDraft?.messageId,
              replyToSenderName: replyDraft?.senderName,
              replyToPreview: replyDraft?.preview,
            });
            if (ok) setReplyDraft(null);
            return ok;
          }}
        />
      )}

      {/* Photo or Flame confirmation modal */}
      {pendingPhotoBase64 && (
        <SendPhotoOrFlameDialog
          imageData={pendingPhotoBase64}
          isSubmitting={isSubmitting}
          onSendNormal={async () => {
            const img = pendingPhotoBase64;
            setPendingPhotoBase64(null);
            await sendDirectMessage({
              chatId,
              participantIds,
              text: '',
              imageData: img,
              flameOnce: false,
            });
          }}
          onSendFlame={async () => {
            const img = pendingPhotoBase64;
            setPendingPhotoBase64(null);
            await sendDirectMessage({
              chatId,
              participantIds,
              text: '',
              imageData: img,
              flameOnce: true,
            });
          }}
          onDismiss={() => setPendingPhotoBase64(null)}
        />
      )}

      {/* Message Context Overlay */}
      {selectedMessage && (
        <MessageOverlayModal
          canDelete={selectedMessage.senderId === activeAccountId}
          messageText={selectedMessage.text}
          onReact={(emoji) => {
            toggleDirectMessageReaction(
              chatId,
              selectedMessage.id,
              selectedMessage.reactions,
              emoji
            );
            setSelectedMessage(null);
          }}
          onReply={() => {
            setReplyDraft({
              messageId: selectedMessage.id,
              senderName: selectedMessage.senderName,
              preview:
                selectedMessage.text ||
                (selectedMessage.flameOnce
                  ? '🔥 صورة فلام'
                  : selectedMessage.audioData
                    ? '🎤 رسالة صوتية'
                    : '📷 صورة'),
            });
            setSelectedMessage(null);
          }}
          onCopy={() => {
            if (selectedMessage.text) {
              navigator.clipboard?.writeText(selectedMessage.text).catch(() => {});
              showToast('تم نسخ الرسالة');
            }
            setSelectedMessage(null);
          }}
          onDelete={() => {
            deleteDirectMessage(chatId, selectedMessage.id);
            setSelectedMessage(null);
          }}
          onDismiss={() => setSelectedMessage(null)}
        />
      )}

      {activeFlameMsg?.imageData && (
        <FlameOnceViewerDialog
          imageData={activeFlameMsg.imageData}
          senderName={activeFlameMsg.senderName}
          onDismiss={() => setActiveFlameMsg(null)}
        />
      )}

      {zoomedImage && (
        <FullscreenZoomableImageDialog
          imageData={zoomedImage}
          title={otherName}
          onDismiss={() => setZoomedImage(null)}
        />
      )}
    </div>
  );
};

/* ===========================
 * 2. GROUP CHAT DETAIL
 * =========================== */
export const GroupChatDetailScreen: React.FC<{
  groupId: string;
  onBack: () => void;
  onOpenUserProfile: (userId: string) => void;
  onOpenReel: (postId: string) => void;
}> = ({ groupId, onBack, onOpenUserProfile, onOpenReel }) => {
  const {
    activeAccountId,
    groupChatsState,
    usersState,
    verifiedUserIds,
    verifiedBadgeColors,
    isSubmitting,
    showToast,
    sendGroupMessage,
    markGroupFlameViewed,
    toggleGroupMessageReaction,
    deleteGroupMessage,
    updateGroupInfo,
    updateGroupMembers,
  } = useSocial();

  const [messages, setMessages] = useState<GroupMessage[]>([]);
  const [loading, setLoading] = useState(true);
  const [replyDraft, setReplyDraft] = useState<ReplyDraft | null>(null);
  const [selectedMessage, setSelectedMessage] = useState<GroupMessage | null>(null);
  const [pendingPhotoBase64, setPendingPhotoBase64] = useState<string | null>(null);
  const [zoomedImage, setZoomedImage] = useState<string | null>(null);
  const [activeFlameMsg, setActiveFlameMsg] = useState<GroupMessage | null>(null);
  const [showInfoModal, setShowInfoModal] = useState(false);

  const listEndRef = useRef<HTMLDivElement | null>(null);

  const group = useMemo(
    () => groupChatsState.data?.find((g) => g.id === groupId) || null,
    [groupChatsState.data, groupId]
  );

  const usersMap = useMemo(() => {
    const map: Record<string, UserProfile> = {};
    usersState.data?.forEach((u) => {
      map[u.userId] = u;
    });
    return map;
  }, [usersState.data]);

  useEffect(() => {
    if (!groupId || !activeAccountId) return;
    setLoading(true);
    const unsub = repo.observeGroupMessages(
      groupId,
      activeAccountId,
      (list) => {
        setMessages(list);
        setLoading(false);
      },
      () => setLoading(false)
    );
    return () => unsub();
  }, [groupId, activeAccountId]);

  useEffect(() => {
    listEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages.length]);

  if (!group) {
    return (
      <div className="min-h-screen flex flex-col items-center justify-center p-6 text-center bg-white dark:bg-black">
        <Lock className="w-12 h-12 text-[#737373] mb-3" />
        <p className="text-sm font-bold mb-4">هذه المجموعة غير متاحة أو تم استبعادك منها.</p>
        <button
          type="button"
          onClick={onBack}
          className="px-6 py-2.5 rounded-xl bg-[#0095F6] text-white text-sm font-bold cursor-pointer"
        >
          العودة
        </button>
      </div>
    );
  }

  const isAdmin = group.adminId === activeAccountId;

  return (
    <div className="h-[100dvh] flex flex-col bg-white dark:bg-black">
      <header className="shrink-0 bg-white dark:bg-black border-b border-[#EFEFEF] dark:border-[#1F1F1F] px-2 py-2 flex items-center gap-2 z-20">
        <button
          type="button"
          onClick={onBack}
          aria-label="رجوع"
          className="w-11 h-11 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
        >
          <ArrowRight className="w-5 h-5" />
        </button>

        <button
          type="button"
          onClick={() => setShowInfoModal(true)}
          className="flex-1 flex items-center gap-2.5 min-w-0 text-right cursor-pointer"
        >
          <UserAvatar photoUrl={group.photoUrl} displayName={group.name} size={40} />
          <div className="min-w-0">
            <p className="text-sm font-bold truncate">{group.name}</p>
            <p className="text-[11px] text-[#737373] dark:text-[#A8A8A8]">
              {group.memberIds.length} أعضاء · مجموعة خاصة
            </p>
          </div>
        </button>

        <button
          type="button"
          onClick={() => setShowInfoModal(true)}
          aria-label="معلومات المجموعة"
          className="w-11 h-11 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
        >
          <Users className="w-5 h-5" />
        </button>
      </header>

      <div className="flex-1 overflow-y-auto px-3 py-3 space-y-2.5">
        {loading ? (
          <div className="py-16 flex justify-center">
            <Loader2 className="w-7 h-7 animate-spin text-[#0095F6]" />
          </div>
        ) : messages.length === 0 ? (
          <div className="py-16 text-center text-sm text-[#737373] dark:text-[#A8A8A8]">
            ابدأ الحوار في هذه المجموعة الخاصة!
          </div>
        ) : (
          messages.map((msg) => {
            const isMine = msg.senderId === activeAccountId;
            return (
              <MessageBubbleRow
                key={msg.id}
                id={msg.id}
                isMine={isMine}
                showSenderHeader={!isMine}
                senderName={msg.senderName}
                senderPhotoUrl={usersMap[msg.senderId]?.photoUrl || msg.senderPhotoUrl}
                onClickSender={() => onOpenUserProfile(msg.senderId)}
                text={msg.text}
                imageData={msg.imageData}
                audioData={msg.audioData}
                audioDurationSec={msg.audioDurationSec}
                sharedPostId={msg.sharedPostId}
                sharedPostAuthor={msg.sharedPostAuthor}
                sharedPostCaption={msg.sharedPostCaption}
                sharedPostMediaType={msg.sharedPostMediaType}
                flameOnce={msg.flameOnce}
                flameViewed={msg.flameViewed}
                replyToSenderName={msg.replyToSenderName}
                replyToPreview={msg.replyToPreview}
                reactions={msg.reactions}
                createdAt={msg.createdAt}
                onOpenMenu={() => setSelectedMessage(msg)}
                onOpenZoomImage={() => msg.imageData && setZoomedImage(msg.imageData)}
                onOpenFlame={() => {
                  setActiveFlameMsg(msg);
                  if (!isMine && !msg.flameViewed) {
                    markGroupFlameViewed(groupId, msg.id);
                  }
                }}
                onOpenSharedReel={() => msg.sharedPostId && onOpenReel(msg.sharedPostId)}
              />
            );
          })
        )}
        <div ref={listEndRef} />
      </div>

      <RichChatPillComposer
        isSubmitting={isSubmitting}
        replyDraft={replyDraft}
        onClearReply={() => setReplyDraft(null)}
        onPhotoPicked={(base64) => setPendingPhotoBase64(base64)}
        onSendText={async (text) => {
          const ok = await sendGroupMessage({
            groupId,
            memberIds: group.memberIds,
            text,
            replyToMessageId: replyDraft?.messageId,
            replyToSenderName: replyDraft?.senderName,
            replyToPreview: replyDraft?.preview,
          });
          if (ok) setReplyDraft(null);
          return ok;
        }}
        onSendVoice={async (audioBase64, durationSec) => {
          const ok = await sendGroupMessage({
            groupId,
            memberIds: group.memberIds,
            text: '',
            audioData: audioBase64,
            audioDurationSec: durationSec,
            replyToMessageId: replyDraft?.messageId,
            replyToSenderName: replyDraft?.senderName,
            replyToPreview: replyDraft?.preview,
          });
          if (ok) setReplyDraft(null);
          return ok;
        }}
      />

      {pendingPhotoBase64 && (
        <SendPhotoOrFlameDialog
          imageData={pendingPhotoBase64}
          isSubmitting={isSubmitting}
          onSendNormal={async () => {
            const img = pendingPhotoBase64;
            setPendingPhotoBase64(null);
            await sendGroupMessage({
              groupId,
              memberIds: group.memberIds,
              text: '',
              imageData: img,
              flameOnce: false,
            });
          }}
          onSendFlame={async () => {
            const img = pendingPhotoBase64;
            setPendingPhotoBase64(null);
            await sendGroupMessage({
              groupId,
              memberIds: group.memberIds,
              text: '',
              imageData: img,
              flameOnce: true,
            });
          }}
          onDismiss={() => setPendingPhotoBase64(null)}
        />
      )}

      {selectedMessage && (
        <MessageOverlayModal
          canDelete={selectedMessage.senderId === activeAccountId || isAdmin}
          messageText={selectedMessage.text}
          onReact={(emoji) => {
            toggleGroupMessageReaction(
              groupId,
              selectedMessage.id,
              selectedMessage.reactions,
              emoji
            );
            setSelectedMessage(null);
          }}
          onReply={() => {
            setReplyDraft({
              messageId: selectedMessage.id,
              senderName: selectedMessage.senderName,
              preview:
                selectedMessage.text ||
                (selectedMessage.flameOnce
                  ? '🔥 صورة فلام'
                  : selectedMessage.audioData
                    ? '🎤 رسالة صوتية'
                    : '📷 صورة'),
            });
            setSelectedMessage(null);
          }}
          onCopy={() => {
            if (selectedMessage.text) {
              navigator.clipboard?.writeText(selectedMessage.text).catch(() => {});
              showToast('تم نسخ الرسالة');
            }
            setSelectedMessage(null);
          }}
          onDelete={() => {
            deleteGroupMessage(groupId, selectedMessage.id);
            setSelectedMessage(null);
          }}
          onDismiss={() => setSelectedMessage(null)}
        />
      )}

      {activeFlameMsg?.imageData && (
        <FlameOnceViewerDialog
          imageData={activeFlameMsg.imageData}
          senderName={activeFlameMsg.senderName}
          onDismiss={() => setActiveFlameMsg(null)}
        />
      )}

      {zoomedImage && (
        <FullscreenZoomableImageDialog
          imageData={zoomedImage}
          title={group.name}
          onDismiss={() => setZoomedImage(null)}
        />
      )}

      {showInfoModal && (
        <GroupInfoModal
          group={group}
          isAdmin={isAdmin}
          allUsers={usersState.data || []}
          usersMap={usersMap}
          verifiedUserIds={verifiedUserIds}
          verifiedBadgeColors={verifiedBadgeColors}
          isSubmitting={isSubmitting}
          onUpdateInfo={updateGroupInfo}
          onUpdateMembers={(nextMemberIds) => updateGroupMembers(group.id, nextMemberIds)}
          onOpenProfile={(uid) => {
            setShowInfoModal(false);
            onOpenUserProfile(uid);
          }}
          onDismiss={() => setShowInfoModal(false)}
        />
      )}
    </div>
  );
};

/* ===========================
 * 3. ROOM CHAT DETAIL
 * =========================== */
export const RoomChatDetailScreen: React.FC<{
  roomId: string;
  onBack: () => void;
  onOpenUserProfile: (userId: string) => void;
}> = ({ roomId, onBack, onOpenUserProfile }) => {
  const { roomsState, activeAccountId, usersState, verifiedUserIds, verifiedBadgeColors, sendRoomMessage, isSubmitting } =
    useSocial();
  const [messages, setMessages] = useState<RoomMessage[]>([]);
  const [loading, setLoading] = useState(true);
  const [draft, setDraft] = useState('');
  const listEndRef = useRef<HTMLDivElement | null>(null);

  const room = useMemo(
    () => roomsState.data?.find((r) => r.id === roomId) || null,
    [roomsState.data, roomId]
  );

  const usersMap = useMemo(() => {
    const map: Record<string, UserProfile> = {};
    usersState.data?.forEach((u) => {
      map[u.userId] = u;
    });
    return map;
  }, [usersState.data]);

  useEffect(() => {
    setLoading(true);
    const unsub = repo.observeRoomMessages(
      roomId,
      (list) => {
        setMessages(list);
        setLoading(false);
      },
      () => setLoading(false)
    );
    return () => unsub();
  }, [roomId]);

  useEffect(() => {
    listEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages.length]);

  const handleSend = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!draft.trim() || isSubmitting) return;
    const text = draft;
    setDraft('');
    await sendRoomMessage(roomId, text);
  };

  return (
    <div className="h-[100dvh] flex flex-col bg-white dark:bg-black">
      <header className="shrink-0 bg-white dark:bg-black border-b border-[#EFEFEF] dark:border-[#1F1F1F] px-2 py-2 flex items-center gap-2 z-20">
        <button
          type="button"
          onClick={onBack}
          aria-label="رجوع"
          className="w-11 h-11 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
        >
          <ArrowRight className="w-5 h-5" />
        </button>
        <div
          className="w-10 h-10 rounded-xl flex items-center justify-center text-white font-bold shrink-0"
          style={{ backgroundColor: room?.accentHex || '#0095F6' }}
        >
          #
        </div>
        <div className="flex-1 min-w-0">
          <p className="text-sm font-bold truncate">{room?.title || 'غرفة النقاش'}</p>
          <p className="text-[11px] text-[#737373] dark:text-[#A8A8A8] truncate">
            {room?.description || 'غرفة نقاش عامة'}
          </p>
        </div>
      </header>

      <div className="flex-1 overflow-y-auto px-3 py-3 space-y-2.5">
        {loading ? (
          <div className="py-16 flex justify-center">
            <Loader2 className="w-7 h-7 animate-spin text-[#0095F6]" />
          </div>
        ) : messages.length === 0 ? (
          <div className="py-16 text-center text-sm text-[#737373] dark:text-[#A8A8A8]">
            كن أول من يفتح النقاش في هذه الغرفة!
          </div>
        ) : (
          messages.map((msg) => {
            const isMine = msg.senderId === activeAccountId;
            const user = usersMap[msg.senderId];
            const isVer = verifiedUserIds.has(msg.senderId) || Boolean(user?.verified);
            const badgeColor = verifiedBadgeColors[msg.senderId] || user?.verifiedColor;
            return (
              <div
                key={msg.id}
                className={`flex items-end gap-2 ${isMine ? 'justify-end' : 'justify-start'}`}
              >
                {!isMine && (
                  <UserAvatar
                    photoUrl={user?.photoUrl || msg.senderPhotoUrl}
                    displayName={msg.senderName}
                    size={30}
                    onClick={() => onOpenUserProfile(msg.senderId)}
                  />
                )}
                <div
                  className={`max-w-[78%] rounded-2xl px-3.5 py-2.5 ${
                    isMine
                      ? 'ig-outgoing-bubble text-white rounded-bl-sm'
                      : 'bg-[#F3F4F6] dark:bg-[#1E1E1E] rounded-br-sm'
                  }`}
                >
                  {!isMine && (
                    <button
                      type="button"
                      onClick={() => onOpenUserProfile(msg.senderId)}
                      className="text-[11px] font-bold text-[#0095F6] flex items-center gap-1 mb-0.5 cursor-pointer"
                    >
                      <span>{msg.senderName}</span>
                      {isVer && <VerifiedBadge size={12} colorKey={badgeColor} />}
                    </button>
                  )}
                  <p className="text-sm whitespace-pre-wrap break-words">{msg.text}</p>
                  <p
                    className={`text-[10px] mt-1 ${
                      isMine ? 'text-white/75' : 'text-[#737373] dark:text-[#A8A8A8]'
                    }`}
                  >
                    {formatExactArabicTimestamp(msg.createdAt)}
                  </p>
                </div>
              </div>
            );
          })
        )}
        <div ref={listEndRef} />
      </div>

      <form
        onSubmit={handleSend}
        className="shrink-0 p-3 border-t border-[#EFEFEF] dark:border-[#1F1F1F] flex items-center gap-2 bg-white dark:bg-black"
      >
        <input
          type="text"
          value={draft}
          maxLength={1000}
          onChange={(e) => setDraft(e.target.value)}
          placeholder="شارك برأيك في الغرفة..."
          className="flex-1 h-11 px-4 rounded-full bg-[#F5F5F5] dark:bg-[#1E1E1E] text-sm outline-none"
        />
        <button
          type="submit"
          disabled={!draft.trim() || isSubmitting}
          aria-label="إرسال"
          className="w-11 h-11 rounded-full bg-[#0095F6] text-white flex items-center justify-center disabled:opacity-50 cursor-pointer"
        >
          <Send className="w-4 h-4" />
        </button>
      </form>
    </div>
  );
};

/* ===========================
 * SHARED CHAT BUILDING BLOCKS
 * =========================== */

const MessageBubbleRow: React.FC<{
  id: string;
  isMine: boolean;
  showSenderHeader?: boolean;
  senderName: string;
  senderPhotoUrl?: string | null;
  onClickSender?: () => void;
  text: string;
  imageData?: string | null;
  audioData?: string | null;
  audioDurationSec?: number | null;
  sharedPostId?: string | null;
  sharedPostAuthor?: string | null;
  sharedPostCaption?: string | null;
  sharedPostMediaType?: string | null;
  flameOnce: boolean;
  flameViewed: boolean;
  replyToSenderName?: string | null;
  replyToPreview?: string | null;
  reactions: Record<string, string>;
  createdAt?: ChatMessage['createdAt'];
  onOpenMenu: () => void;
  onOpenZoomImage: () => void;
  onOpenFlame: () => void;
  onOpenSharedReel: () => void;
}> = ({
  id,
  isMine,
  showSenderHeader = false,
  senderName,
  senderPhotoUrl,
  onClickSender,
  text,
  imageData,
  audioData,
  audioDurationSec,
  sharedPostId,
  sharedPostAuthor,
  sharedPostCaption,
  flameOnce,
  flameViewed,
  replyToSenderName,
  replyToPreview,
  reactions,
  createdAt,
  onOpenMenu,
  onOpenZoomImage,
  onOpenFlame,
  onOpenSharedReel,
}) => {
  const reactionValues = Object.values(reactions || {});

  return (
    <div className={`flex items-end gap-2 group ${isMine ? 'justify-end' : 'justify-start'}`}>
      {showSenderHeader && !isMine && (
        <UserAvatar
          photoUrl={senderPhotoUrl}
          displayName={senderName}
          size={28}
          onClick={onClickSender}
        />
      )}

      <div className={`max-w-[78%] flex flex-col ${isMine ? 'items-end' : 'items-start'}`}>
        <div
          onClick={onOpenMenu}
          className={`rounded-2xl px-3.5 py-2.5 cursor-pointer transition ${
            isMine
              ? 'ig-outgoing-bubble text-white rounded-bl-sm'
              : 'bg-[#F3F4F6] dark:bg-[#1E1E1E] text-[#111111] dark:text-[#F5F5F5] rounded-br-sm'
          }`}
        >
          {showSenderHeader && !isMine && (
            <button
              type="button"
              onClick={(e) => {
                e.stopPropagation();
                onClickSender?.();
              }}
              className="text-[11px] font-bold text-[#0095F6] mb-1 block cursor-pointer"
            >
              {senderName}
            </button>
          )}

          {replyToPreview && (
            <div
              className={`mb-2 px-2.5 py-1.5 rounded-xl border-r-2 text-xs ${
                isMine
                  ? 'bg-white/15 border-white/80 text-white/95'
                  : 'bg-black/5 dark:bg-white/10 border-[#0095F6]'
              }`}
            >
              <p className="font-bold text-[10px] opacity-85">{replyToSenderName || 'رد'}</p>
              <p className="truncate opacity-80">{replyToPreview}</p>
            </div>
          )}

          {sharedPostId && (
            <button
              type="button"
              onClick={(e) => {
                e.stopPropagation();
                onOpenSharedReel();
              }}
              className={`mb-1.5 w-full p-2.5 rounded-xl flex items-center gap-2.5 text-right cursor-pointer ${
                isMine ? 'bg-black/20' : 'bg-white dark:bg-black/40'
              }`}
            >
              <div className="w-10 h-10 rounded-lg bg-gradient-to-tr from-[#F58529] to-[#8134AF] text-white flex items-center justify-center shrink-0">
                <Film className="w-5 h-5" />
              </div>
              <div className="min-w-0 flex-1">
                <p className="text-xs font-bold truncate">
                  منشور / ريلز من {sharedPostAuthor || 'midogram'}
                </p>
                {sharedPostCaption && (
                  <p className="text-[11px] opacity-80 truncate">{sharedPostCaption}</p>
                )}
              </div>
            </button>
          )}

          {flameOnce ? (
            flameViewed || !imageData ? (
              <div className="flex items-center gap-2 py-1 text-xs font-bold opacity-80">
                <Flame className="w-4 h-4 text-[#F58529]" />
                <span>تمت مشاهدة صورة فلام</span>
              </div>
            ) : isMine ? (
              <div className="flex items-center gap-2 py-1 text-xs font-bold">
                <Flame className="w-4 h-4" />
                <span>صورة فلام مرسلة (لم تُفتح بعد)</span>
              </div>
            ) : (
              <button
                type="button"
                onClick={(e) => {
                  e.stopPropagation();
                  onOpenFlame();
                }}
                className="flex items-center gap-2 px-3 py-2 rounded-xl bg-gradient-to-r from-[#F58529] to-[#DD2A7B] text-white text-xs font-bold cursor-pointer"
              >
                <Flame className="w-4 h-4" />
                <span>اضغط لفتح صورة فلام (مرة واحدة)</span>
              </button>
            )
          ) : (
            imageData && (
              <button
                type="button"
                onClick={(e) => {
                  e.stopPropagation();
                  onOpenZoomImage();
                }}
                className="block rounded-xl overflow-hidden mb-1 cursor-pointer"
              >
                <EncodedPhotoImage
                  imageData={imageData}
                  alt="صورة مرسلة"
                  className="max-w-[240px] max-h-[260px] object-cover rounded-xl"
                />
              </button>
            )
          )}

          {audioData && (
            <AudioMessagePlayerPill
              messageId={id}
              audioBase64={audioData}
              durationSec={audioDurationSec || 5}
              isMine={isMine}
            />
          )}

          {text && <p className="text-sm whitespace-pre-wrap break-words">{text}</p>}

          <p
            className={`text-[10px] mt-1 ${
              isMine ? 'text-white/75' : 'text-[#737373] dark:text-[#A8A8A8]'
            }`}
          >
            {formatExactArabicTimestamp(createdAt)}
          </p>
        </div>

        {reactionValues.length > 0 && (
          <div className="-mt-2 px-2 py-0.5 rounded-full bg-white dark:bg-[#1A1A1A] border border-[#EFEFEF] dark:border-[#2A2A2A] shadow-xs text-xs flex items-center gap-0.5">
            {reactionValues.slice(0, 6).map((emoji, idx) => (
              <span key={idx}>{emoji}</span>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};

const RichChatPillComposer: React.FC<{
  isSubmitting: boolean;
  replyDraft: ReplyDraft | null;
  onClearReply: () => void;
  onPhotoPicked: (base64: string) => void;
  onSendText: (text: string) => Promise<boolean>;
  onSendVoice: (audioBase64: string, durationSec: number) => Promise<boolean>;
}> = ({
  isSubmitting,
  replyDraft,
  onClearReply,
  onPhotoPicked,
  onSendText,
  onSendVoice,
}) => {
  const { showToast } = useSocial();
  const { settings } = useAppPreferences();
  const [text, setText] = useState('');
  const [showMediaSheet, setShowMediaSheet] = useState(false);
  const [isRecording, setIsRecording] = useState(false);
  const [recordingSeconds, setRecordingSeconds] = useState(0);

  const galleryInputRef = useRef<HTMLInputElement | null>(null);
  const cameraInputRef = useRef<HTMLInputElement | null>(null);
  const recorderRef = useRef<WebVoiceRecorder | null>(null);
  const timerRef = useRef<number | null>(null);

  useEffect(() => {
    return () => {
      if (timerRef.current) window.clearInterval(timerRef.current);
      recorderRef.current?.stopAndDiscard();
    };
  }, []);

  const handleImageFile = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    setShowMediaSheet(false);
    if (!file) return;
    try {
      const encoded = await encodePhotoFileToBase64(file, settings.highQualityUploads);
      onPhotoPicked(encoded);
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'تعذر معالجة الصورة');
    }
  };

  const startVoiceRecording = async () => {
    try {
      const rec = new WebVoiceRecorder();
      await rec.start();
      recorderRef.current = rec;
      setIsRecording(true);
      setRecordingSeconds(0);
      timerRef.current = window.setInterval(() => {
        setRecordingSeconds((s) => {
          if (s >= 44) {
            finishVoiceRecording();
            return 45;
          }
          return s + 1;
        });
      }, 1000);
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'تعذر تشغيل الميكروفون');
    }
  };

  const cancelVoiceRecording = () => {
    if (timerRef.current) window.clearInterval(timerRef.current);
    timerRef.current = null;
    recorderRef.current?.stopAndDiscard();
    recorderRef.current = null;
    setIsRecording(false);
    setRecordingSeconds(0);
  };

  const finishVoiceRecording = async () => {
    if (timerRef.current) window.clearInterval(timerRef.current);
    timerRef.current = null;
    const rec = recorderRef.current;
    recorderRef.current = null;
    setIsRecording(false);
    if (!rec) return;
    try {
      const { audioBase64, durationSec } = await rec.stopAndEncode();
      await onSendVoice(audioBase64, durationSec);
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'تعذر إرسال الرسالة الصوتية');
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!text.trim() || isSubmitting) return;
    const msg = text;
    setText('');
    await onSendText(msg);
  };

  return (
    <div className="shrink-0 border-t border-[#EFEFEF] dark:border-[#1F1F1F] bg-white dark:bg-black px-3 py-2.5">
      <input
        ref={galleryInputRef}
        type="file"
        accept="image/*"
        className="hidden"
        onChange={handleImageFile}
      />
      <input
        ref={cameraInputRef}
        type="file"
        accept="image/*"
        capture="environment"
        className="hidden"
        onChange={handleImageFile}
      />

      {replyDraft && (
        <div className="mb-2 px-3 py-1.5 rounded-xl bg-[#F5F5F5] dark:bg-[#1E1E1E] border-r-2 border-[#0095F6] flex items-center justify-between gap-2">
          <div className="min-w-0">
            <p className="text-[11px] font-bold text-[#0095F6]">
              الرد على {replyDraft.senderName}
            </p>
            <p className="text-xs text-[#737373] truncate">{replyDraft.preview}</p>
          </div>
          <button
            type="button"
            onClick={onClearReply}
            className="w-7 h-7 rounded-full flex items-center justify-center hover:bg-black/5 cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        </div>
      )}

      {isRecording ? (
        <div className="h-11 px-3 rounded-full bg-[#FF3040]/10 border border-[#FF3040]/30 flex items-center justify-between gap-3">
          <button
            type="button"
            onClick={cancelVoiceRecording}
            className="text-xs font-bold text-[#FF3040] cursor-pointer px-2"
          >
            إلغاء
          </button>
          <div className="flex items-center gap-2 text-xs font-bold text-[#FF3040]">
            <span className="w-2.5 h-2.5 rounded-full bg-[#FF3040] animate-pulse" />
            <span>جاري التسجيل... {recordingSeconds}ث / 45ث</span>
          </div>
          <button
            type="button"
            onClick={finishVoiceRecording}
            className="px-3.5 h-8 rounded-full bg-[#0095F6] text-white text-xs font-bold flex items-center gap-1 cursor-pointer"
          >
            <Square className="w-3 h-3 fill-white" />
            <span>إرسال</span>
          </button>
        </div>
      ) : (
        <form
          onSubmit={handleSubmit}
          className="h-11 px-2 rounded-full bg-[#F5F5F5] dark:bg-[#1E1E1E] flex items-center gap-1.5"
        >
          <button
            type="button"
            onClick={() => setShowMediaSheet(true)}
            aria-label="إرسال صورة"
            className="w-9 h-9 rounded-full bg-[#0095F6] text-white flex items-center justify-center shrink-0 cursor-pointer"
          >
            <Camera className="w-4 h-4" />
          </button>

          <input
            type="text"
            value={text}
            maxLength={1000}
            onChange={(e) => setText(e.target.value)}
            placeholder="رسالة..."
            className="flex-1 bg-transparent px-2 text-sm outline-none"
          />

          {text.trim() ? (
            <button
              type="submit"
              disabled={isSubmitting}
              className="px-4 h-9 rounded-full bg-[#0095F6] text-white text-xs font-bold disabled:opacity-50 cursor-pointer"
            >
              إرسال
            </button>
          ) : (
            <button
              type="button"
              onClick={startVoiceRecording}
              aria-label="تسجيل رسالة صوتية"
              className="w-9 h-9 rounded-full flex items-center justify-center text-[#737373] hover:text-[#111111] dark:hover:text-white cursor-pointer"
            >
              <Mic className="w-5 h-5" />
            </button>
          )}
        </form>
      )}

      {showMediaSheet && (
        <div
          className="fixed inset-0 z-50 bg-black/60 flex items-end sm:items-center justify-center p-0 sm:p-4"
          onClick={() => setShowMediaSheet(false)}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="w-full sm:max-w-sm rounded-t-3xl sm:rounded-2xl bg-white dark:bg-[#121212] border border-[#DBDBDB] dark:border-[#262626] p-5 space-y-2.5"
          >
            <h3 className="text-base font-bold mb-2">إرسال صورة</h3>
            <button
              type="button"
              onClick={() => cameraInputRef.current?.click()}
              className="w-full h-12 px-4 rounded-xl bg-[#F5F5F5] dark:bg-[#1E1E1E] flex items-center gap-3 text-sm font-bold cursor-pointer"
            >
              <Camera className="w-5 h-5 text-[#0095F6]" />
              <span>التقاط صورة بالكاميرا</span>
            </button>
            <button
              type="button"
              onClick={() => galleryInputRef.current?.click()}
              className="w-full h-12 px-4 rounded-xl bg-[#F5F5F5] dark:bg-[#1E1E1E] flex items-center gap-3 text-sm font-bold cursor-pointer"
            >
              <ImageIcon className="w-5 h-5 text-[#DD2A7B]" />
              <span>اختيار صورة من الجهاز</span>
            </button>
          </div>
        </div>
      )}
    </div>
  );
};

const SendPhotoOrFlameDialog: React.FC<{
  imageData: string;
  isSubmitting: boolean;
  onSendNormal: () => Promise<void>;
  onSendFlame: () => Promise<void>;
  onDismiss: () => void;
}> = ({ imageData, isSubmitting, onSendNormal, onSendFlame, onDismiss }) => (
  <div
    className="fixed inset-0 z-50 bg-black/70 flex items-center justify-center p-4"
    onClick={onDismiss}
  >
    <div
      onClick={(e) => e.stopPropagation()}
      className="w-full max-w-sm rounded-2xl bg-white dark:bg-[#121212] border border-[#DBDBDB] dark:border-[#262626] p-5 space-y-4"
    >
      <div className="flex items-center justify-between">
        <h3 className="text-base font-bold">خيارات إرسال الصورة</h3>
        <button
          type="button"
          onClick={onDismiss}
          className="w-8 h-8 rounded-full flex items-center justify-center cursor-pointer"
        >
          <X className="w-4 h-4" />
        </button>
      </div>
      <div className="rounded-xl overflow-hidden bg-black max-h-64 flex items-center justify-center">
        <EncodedPhotoImage
          imageData={imageData}
          alt="معاينة"
          className="max-h-64 object-contain"
        />
      </div>
      <div className="space-y-2">
        <button
          type="button"
          disabled={isSubmitting}
          onClick={onSendNormal}
          className="w-full h-11 rounded-xl bg-[#0095F6] text-white text-sm font-bold cursor-pointer"
        >
          إرسال عادي (تبقى في المحادثة)
        </button>
        <button
          type="button"
          disabled={isSubmitting}
          onClick={onSendFlame}
          className="w-full h-11 rounded-xl bg-gradient-to-r from-[#F58529] to-[#DD2A7B] text-white text-sm font-bold flex items-center justify-center gap-2 cursor-pointer"
        >
          <Flame className="w-4 h-4" />
          <span>إرسال فلام 🔥 (تُعرض مرة واحدة)</span>
        </button>
      </div>
    </div>
  </div>
);

const FlameOnceViewerDialog: React.FC<{
  imageData: string;
  senderName: string;
  onDismiss: () => void;
}> = ({ imageData, senderName, onDismiss }) => (
  <div
    className="fixed inset-0 z-50 bg-black flex flex-col justify-between p-4"
    onClick={onDismiss}
  >
    <div className="flex items-center justify-between text-white">
      <div className="flex items-center gap-2">
        <Flame className="w-5 h-5 text-[#F58529]" />
        <span className="font-bold text-sm">صورة فلام من {senderName}</span>
      </div>
      <button
        type="button"
        onClick={onDismiss}
        className="w-10 h-10 rounded-full bg-white/15 flex items-center justify-center cursor-pointer"
      >
        <X className="w-5 h-5" />
      </button>
    </div>
    <div className="flex-1 flex items-center justify-center overflow-hidden my-4">
      <EncodedPhotoImage
        imageData={imageData}
        alt="صورة فلام"
        className="max-w-full max-h-full object-contain rounded-2xl"
      />
    </div>
    <p className="text-center text-xs text-white/75">
      ستختفي هذه الصورة بعد إغلاقها مباشرة 🔥
    </p>
  </div>
);

const MessageOverlayModal: React.FC<{
  canDelete: boolean;
  messageText: string;
  onReact: (emoji: string) => void;
  onReply: () => void;
  onCopy: () => void;
  onDelete: () => void;
  onDismiss: () => void;
}> = ({ canDelete, messageText, onReact, onReply, onCopy, onDelete, onDismiss }) => (
  <div
    className="fixed inset-0 z-50 bg-black/60 flex items-end sm:items-center justify-center p-0 sm:p-4"
    onClick={onDismiss}
  >
    <div
      onClick={(e) => e.stopPropagation()}
      className="w-full sm:max-w-sm rounded-t-3xl sm:rounded-2xl bg-white dark:bg-[#121212] border border-[#DBDBDB] dark:border-[#262626] p-5 space-y-4"
    >
      <div className="flex items-center justify-around py-2 rounded-2xl bg-[#F5F5F5] dark:bg-[#1E1E1E]">
        {REACTION_EMOJIS.map((emoji) => (
          <button
            key={emoji}
            type="button"
            onClick={() => onReact(emoji)}
            className="text-2xl hover:scale-125 transition cursor-pointer p-1"
          >
            {emoji}
          </button>
        ))}
      </div>

      <div className="space-y-1">
        <button
          type="button"
          onClick={onReply}
          className="w-full h-11 px-3.5 rounded-xl flex items-center gap-3 text-sm font-bold hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
        >
          <Reply className="w-4 h-4" />
          <span>رد على الرسالة</span>
        </button>

        {messageText && (
          <button
            type="button"
            onClick={onCopy}
            className="w-full h-11 px-3.5 rounded-xl flex items-center gap-3 text-sm font-bold hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
          >
            <Copy className="w-4 h-4" />
            <span>نسخ النص</span>
          </button>
        )}

        {canDelete && (
          <button
            type="button"
            onClick={onDelete}
            className="w-full h-11 px-3.5 rounded-xl flex items-center gap-3 text-sm font-bold text-[#FF3040] hover:bg-[#FF3040]/10 cursor-pointer"
          >
            <Trash2 className="w-4 h-4" />
            <span>إلغاء الإرسال</span>
          </button>
        )}
      </div>
    </div>
  </div>
);

const GroupInfoModal: React.FC<{
  group: NonNullable<ReturnType<typeof useSocial>['groupChatsState']['data']>[number];
  isAdmin: boolean;
  allUsers: UserProfile[];
  usersMap: Record<string, UserProfile>;
  verifiedUserIds: Set<string>;
  verifiedBadgeColors: Record<string, string>;
  isSubmitting: boolean;
  onUpdateInfo: (params: {
    groupId: string;
    name: string;
    photoUrl?: string | null;
    updatePhoto?: boolean;
  }) => Promise<void>;
  onUpdateMembers: (nextMemberIds: string[]) => Promise<boolean>;
  onOpenProfile: (userId: string) => void;
  onDismiss: () => void;
}> = ({
  group,
  isAdmin,
  allUsers,
  usersMap,
  verifiedUserIds,
  verifiedBadgeColors,
  isSubmitting,
  onUpdateInfo,
  onUpdateMembers,
  onOpenProfile,
  onDismiss,
}) => {
  const [name, setName] = useState(group.name);
  const [showAddMember, setShowAddMember] = useState(false);

  const handleGroupPhotoUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    try {
      const encoded = await encodeAvatarFileToBase64(file);
      await onUpdateInfo({
        groupId: group.id,
        name: name.trim() || group.name,
        photoUrl: encoded,
        updatePhoto: true,
      });
    } catch {
      // ignore
    }
  };

  const candidates = allUsers.filter((u) => !group.memberIds.includes(u.userId));

  return (
    <div
      className="fixed inset-0 z-50 bg-black/60 flex items-end sm:items-center justify-center p-0 sm:p-4"
      onClick={onDismiss}
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className="w-full sm:max-w-md rounded-t-3xl sm:rounded-2xl bg-white dark:bg-[#121212] border border-[#DBDBDB] dark:border-[#262626] p-5 space-y-4 max-h-[85vh] flex flex-col"
      >
        <div className="flex items-center justify-between">
          <h3 className="text-lg font-bold">معلومات المجموعة</h3>
          <button
            type="button"
            onClick={onDismiss}
            className="w-9 h-9 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="flex items-center gap-3">
          {isAdmin ? (
            <label className="relative cursor-pointer shrink-0">
              <UserAvatar photoUrl={group.photoUrl} displayName={group.name} size={60} />
              <span className="absolute -bottom-1 -right-1 w-6 h-6 rounded-full bg-[#0095F6] text-white flex items-center justify-center border-2 border-white dark:border-[#121212]">
                <Camera className="w-3 h-3" />
              </span>
              <input
                type="file"
                accept="image/*"
                className="hidden"
                onChange={handleGroupPhotoUpload}
              />
            </label>
          ) : (
            <UserAvatar photoUrl={group.photoUrl} displayName={group.name} size={60} />
          )}

          {isAdmin ? (
            <div className="flex-1 flex items-center gap-2">
              <input
                type="text"
                value={name}
                maxLength={60}
                onChange={(e) => setName(e.target.value)}
                className="flex-1 h-10 px-3 rounded-xl bg-[#F5F5F5] dark:bg-[#1E1E1E] text-sm outline-none"
              />
              <button
                type="button"
                disabled={!name.trim() || isSubmitting}
                onClick={() => onUpdateInfo({ groupId: group.id, name })}
                className="px-3 h-10 rounded-xl bg-[#0095F6] text-white text-xs font-bold cursor-pointer"
              >
                حفظ
              </button>
            </div>
          ) : (
            <div>
              <p className="text-base font-bold">{group.name}</p>
              <p className="text-xs text-[#737373]">{group.memberIds.length} أعضاء</p>
            </div>
          )}
        </div>

        <div className="flex items-center justify-between">
          <span className="text-xs font-bold text-[#737373]">
            الأعضاء ({group.memberIds.length})
          </span>
          {isAdmin && (
            <button
              type="button"
              onClick={() => setShowAddMember((v) => !v)}
              className="inline-flex items-center gap-1 text-xs font-bold text-[#0095F6] cursor-pointer"
            >
              <UserPlus className="w-3.5 h-3.5" />
              <span>{showAddMember ? 'إخفاء' : 'إضافة عضو'}</span>
            </button>
          )}
        </div>

        {showAddMember && isAdmin && (
          <div className="p-2.5 rounded-xl bg-[#F5F5F5] dark:bg-[#1E1E1E] space-y-1 max-h-40 overflow-y-auto">
            {candidates.length === 0 ? (
              <p className="text-xs text-[#737373] text-center py-2">
                جميع الأعضاء المتاحين مضافون بالفعل
              </p>
            ) : (
              candidates.map((u) => (
                <button
                  key={u.userId}
                  type="button"
                  onClick={() => onUpdateMembers([...group.memberIds, u.userId])}
                  className="w-full flex items-center justify-between p-1.5 rounded-lg hover:bg-black/5 dark:hover:bg-white/5 cursor-pointer"
                >
                  <span className="text-xs font-bold">{u.displayName}</span>
                  <span className="text-xs text-[#0095F6] font-bold">+ إضافة</span>
                </button>
              ))
            )}
          </div>
        )}

        <div className="flex-1 overflow-y-auto space-y-1">
          {group.memberIds.map((uid) => {
            const member = usersMap[uid];
            const label = member?.displayName || 'عضو';
            return (
              <div key={uid} className="flex items-center justify-between p-2 rounded-xl">
                <button
                  type="button"
                  onClick={() => onOpenProfile(uid)}
                  className="flex items-center gap-2.5 text-right cursor-pointer min-w-0"
                >
                  <UserAvatar photoUrl={member?.photoUrl} displayName={label} size={38} />
                  <div className="min-w-0">
                    <p className="text-sm font-bold truncate flex items-center gap-1">
                      <span className="truncate">{label}</span>
                      {(member?.verified || verifiedUserIds.has(uid)) && (
                        <VerifiedBadge
                          size={13}
                          colorKey={verifiedBadgeColors[uid] || member?.verifiedColor}
                        />
                      )}
                      {uid === group.adminId && (
                        <span className="px-1.5 py-0.5 rounded bg-[#0095F6]/15 text-[#0095F6] text-[10px]">
                          أدمن
                        </span>
                      )}
                    </p>
                    {member?.username && (
                      <p className="text-[11px] text-[#737373] truncate">@{member.username}</p>
                    )}
                  </div>
                </button>

                {isAdmin && uid !== group.adminId && (
                  <button
                    type="button"
                    onClick={() =>
                      onUpdateMembers(group.memberIds.filter((id) => id !== uid))
                    }
                    className="px-2.5 py-1 rounded-lg text-xs font-bold text-[#FF3040] hover:bg-[#FF3040]/10 cursor-pointer"
                  >
                    إزالة
                  </button>
                )}
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
};
