import React, { useMemo, useRef, useState } from 'react';
import {
  BellOff,
  Camera,
  Check,
  ChevronDown,
  Loader2,
  MessageSquarePlus,
  Plus,
  Search,
  Send,
  ShieldCheck,
  Users,
  X,
} from 'lucide-react';
import { useSocial } from '../context/SocialContext';
import { useAppPreferences } from '../services/preferences';
import {
  MOOD_GRADIENT_HEXES,
  QUICK_NOTE_MOODS,
  type CommunityRoom,
  type DirectChat,
  type GroupChat,
  type UserNote,
  type UserProfile,
} from '../types/social';
import { encodeAvatarFileToBase64, encodePhotoFileToBase64, formatRelativeArabicTime } from '../utils/media';
import { ErrorStateView, UserAvatar, VerifiedBadge } from '../components/CommonComponents';

interface ChatsScreenProps {
  onOpenDirectChat: (chatId: string) => void;
  onOpenGroupChat: (groupId: string) => void;
  onOpenRoom: (roomId: string) => void;
  onOpenUserProfile: (userId: string) => void;
}

export const ChatsScreen: React.FC<ChatsScreenProps> = ({
  onOpenDirectChat,
  onOpenGroupChat,
  onOpenRoom,
  onOpenUserProfile,
}) => {
  const {
    usersState,
    directChatsState,
    groupChatsState,
    roomsState,
    storiesState,
    notes,
    followingIds,
    followerIds,
    blockedByMeIds,
    blockedMeIds,
    personalProfile,
    currentProfile,
    activeAccountId,
    isDeveloper,
    managedAccounts,
    verifiedUserIds,
    verifiedBadgeColors,
    isSubmitting,
    showToast,
    switchActingAccount,
    openDirectChatWith,
    sendDirectMessage,
    saveNote,
    deleteNote,
    createGroup,
    createRoom,
  } = useSocial();
  const { settings } = useAppPreferences();

  const [selectedTab, setSelectedTab] = useState<0 | 1 | 2>(0);
  const [searchQuery, setSearchQuery] = useState('');

  const [showNewChatModal, setShowNewChatModal] = useState(false);
  const [showCreateGroupModal, setShowCreateGroupModal] = useState(false);
  const [showCreateRoomModal, setShowCreateRoomModal] = useState(false);
  const [showAccountSwitcher, setShowAccountSwitcher] = useState(false);
  const [showOwnNoteModal, setShowOwnNoteModal] = useState(false);
  const [peerNoteUser, setPeerNoteUser] = useState<{ user: UserProfile; note: UserNote } | null>(null);

  // Quick camera photo into direct chat
  const quickCameraTargetRef = useRef<{ chatId: string; participants: string[] } | null>(null);
  const quickCameraInputRef = useRef<HTMLInputElement | null>(null);

  const usersMap = useMemo(() => {
    const map: Record<string, UserProfile> = {};
    usersState.data?.forEach((u) => {
      map[u.userId] = u;
    });
    return map;
  }, [usersState.data]);

  const otherUsers = useMemo(
    () => (usersState.data || []).filter((u) => u.userId !== activeAccountId),
    [usersState.data, activeAccountId]
  );

  const storyAuthorIds = useMemo(
    () => new Set((storiesState.data || []).map((s) => s.authorId)),
    [storiesState.data]
  );

  const mutualIds = useMemo(() => {
    const set = new Set<string>();
    followingIds.forEach((id) => {
      if (followerIds.has(id)) set.add(id);
    });
    return set;
  }, [followingIds, followerIds]);

  const notesByUser = useMemo(() => {
    const map: Record<string, UserNote> = {};
    notes.forEach((n) => {
      map[n.userId] = n;
    });
    return map;
  }, [notes]);

  const myNote = notesByUser[activeAccountId] || null;

  const stripPeers = useMemo(() => {
    const available = otherUsers.filter(
      (u) => !blockedByMeIds.has(u.userId) && !blockedMeIds.has(u.userId)
    );
    const mutualPeers = available.filter(
      (u) => mutualIds.has(u.userId) && (notesByUser[u.userId] || u.online)
    );
    const onlineFallback = available.filter((u) => u.online && !mutualPeers.some((m) => m.userId === u.userId));
    return [...mutualPeers, ...onlineFallback].slice(0, 15);
  }, [otherUsers, blockedByMeIds, blockedMeIds, mutualIds, notesByUser]);

  const filteredDirectChats = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    const list = directChatsState.data || [];
    if (!q) return list;
    return list.filter((chat) => {
      const otherId = chat.participantIds.find((id) => id !== activeAccountId) || '';
      const otherUser = usersMap[otherId];
      const name = (otherUser?.displayName || chat.participantNames[otherId] || '').toLowerCase();
      const uname = (otherUser?.username || '').toLowerCase();
      return name.includes(q) || uname.includes(q) || chat.lastMessage.toLowerCase().includes(q);
    });
  }, [directChatsState.data, searchQuery, activeAccountId, usersMap]);

  const filteredGroups = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    const list = groupChatsState.data || [];
    if (!q) return list;
    return list.filter(
      (g) => g.name.toLowerCase().includes(q) || g.lastMessage.toLowerCase().includes(q)
    );
  }, [groupChatsState.data, searchQuery]);

  const filteredRooms = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    const list = roomsState.data || [];
    if (!q) return list;
    return list.filter(
      (r) =>
        r.title.toLowerCase().includes(q) ||
        r.description.toLowerCase().includes(q) ||
        (r.lastMessage || '').toLowerCase().includes(q)
    );
  }, [roomsState.data, searchQuery]);

  const handleQuickCameraFile = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    const target = quickCameraTargetRef.current;
    quickCameraTargetRef.current = null;
    if (!file || !target) return;

    try {
      const encoded = await encodePhotoFileToBase64(file, settings.highQualityUploads);
      const ok = await sendDirectMessage({
        chatId: target.chatId,
        participantIds: target.participants,
        text: '',
        imageData: encoded,
      });
      if (ok) {
        onOpenDirectChat(target.chatId);
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'تعذر إرسال الصورة');
    }
  };

  return (
    <div className="min-h-full flex flex-col bg-white dark:bg-black">
      <input
        ref={quickCameraInputRef}
        type="file"
        accept="image/*"
        capture="environment"
        className="hidden"
        onChange={handleQuickCameraFile}
      />

      {/* Header */}
      <header className="sticky top-0 z-20 bg-white/95 dark:bg-black/95 backdrop-blur border-b border-[#EFEFEF] dark:border-[#1F1F1F]">
        <div className="max-w-2xl mx-auto px-4 py-2.5 flex items-center justify-between gap-2">
          <div className="flex items-center gap-1.5 min-w-0">
            <button
              type="button"
              onClick={() => {
                if (isDeveloper && managedAccounts.length > 0) setShowAccountSwitcher(true);
              }}
              className={`flex items-center gap-1.5 min-w-0 ${
                isDeveloper && managedAccounts.length > 0 ? 'cursor-pointer' : 'cursor-default'
              }`}
            >
              <span className="text-xl font-extrabold truncate">@{currentProfile.username}</span>
              {currentProfile.verified && (
                <VerifiedBadge size={17} colorKey={currentProfile.verifiedColor} />
              )}
              {isDeveloper && managedAccounts.length > 0 && (
                <ChevronDown className="w-4 h-4 text-[#737373] shrink-0" />
              )}
            </button>
          </div>

          <div className="flex items-center gap-1">
            <button
              type="button"
              onClick={() => setShowCreateGroupModal(true)}
              aria-label="إنشاء مجموعة خاصة"
              className="w-11 h-11 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
            >
              <Users className="w-5 h-5" />
            </button>
            <button
              type="button"
              onClick={() => {
                if (selectedTab === 0) setShowNewChatModal(true);
                else if (selectedTab === 1) setShowCreateGroupModal(true);
                else setShowCreateRoomModal(true);
              }}
              aria-label="إضافة جديدة"
              className="w-11 h-11 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
            >
              <MessageSquarePlus className="w-5 h-5" />
            </button>
          </div>
        </div>

        {/* Search + Tabs */}
        <div className="max-w-2xl mx-auto px-4 pb-2.5 space-y-2.5">
          <div className="relative flex items-center">
            <Search className="w-4 h-4 text-[#737373] absolute right-3.5 pointer-events-none" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="بحث في الرسائل والمجموعات..."
              className="w-full h-10 pr-10 pl-9 rounded-xl bg-[#F5F5F5] dark:bg-[#1E1E1E] text-sm outline-none placeholder:text-[#737373]"
            />
            {searchQuery && (
              <button
                type="button"
                onClick={() => setSearchQuery('')}
                className="absolute left-2 w-7 h-7 rounded-full flex items-center justify-center text-[#737373] cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            )}
          </div>

          <div className="grid grid-cols-3 gap-1 p-1 rounded-xl bg-[#F5F5F5] dark:bg-[#141414]">
            {[
              { idx: 0 as const, label: 'الرسائل الخاصة' },
              { idx: 1 as const, label: 'المجموعات' },
              { idx: 2 as const, label: 'غرف النقاش' },
            ].map((tab) => {
              const active = selectedTab === tab.idx;
              return (
                <button
                  key={tab.idx}
                  type="button"
                  onClick={() => setSelectedTab(tab.idx)}
                  className={`h-9 rounded-lg text-xs font-bold transition cursor-pointer ${
                    active
                      ? 'bg-white dark:bg-[#262626] text-[#111111] dark:text-white shadow-xs'
                      : 'text-[#737373] dark:text-[#A8A8A8]'
                  }`}
                >
                  {tab.label}
                </button>
              );
            })}
          </div>
        </div>
      </header>

      {/* Main Content */}
      <main className="flex-1 w-full max-w-2xl mx-auto pb-8">
        {selectedTab === 0 && (
          <div>
            {/* Notes & Online Strip */}
            <section className="border-b border-[#EFEFEF] dark:border-[#1F1F1F] px-3 py-3 overflow-x-auto no-scrollbar">
              <div className="flex items-end gap-3.5">
                {/* Own Note */}
                <button
                  type="button"
                  onClick={() => setShowOwnNoteModal(true)}
                  className="flex flex-col items-center w-[78px] shrink-0 cursor-pointer"
                >
                  <div className="mb-1 px-2.5 py-1 rounded-2xl bg-[#EFEFEF] dark:bg-[#262626] border border-[#DBDBDB] dark:border-[#333333] max-w-[78px] shadow-xs">
                    <p className="text-[10px] font-semibold truncate text-center">
                      {myNote
                        ? myNote.mood
                          ? `${myNote.mood} • ${myNote.text}`
                          : myNote.text
                        : 'أضف ملاحظة...'}
                    </p>
                  </div>
                  <div className="relative">
                    <UserAvatar
                      photoUrl={currentProfile.photoUrl}
                      displayName={currentProfile.displayName}
                      size={58}
                    />
                    <span className="absolute bottom-0 right-0 w-5 h-5 rounded-full bg-[#0095F6] text-white border-2 border-white dark:border-black flex items-center justify-center">
                      <Plus className="w-3 h-3" />
                    </span>
                  </div>
                  <span className="mt-1 text-[11px] font-semibold truncate max-w-full">
                    ملاحظتك
                  </span>
                </button>

                {/* Mutual Notes & Online Friends */}
                {stripPeers.map((peer) => {
                  const note = notesByUser[peer.userId];
                  return (
                    <button
                      key={`note_${peer.userId}`}
                      type="button"
                      onClick={async () => {
                        if (note) {
                          setPeerNoteUser({ user: peer, note });
                        } else {
                          const cid = await openDirectChatWith(peer);
                          if (cid) onOpenDirectChat(cid);
                        }
                      }}
                      className="flex flex-col items-center w-[78px] shrink-0 cursor-pointer"
                    >
                      {note ? (
                        <div className="mb-1 px-2.5 py-1 rounded-2xl bg-[#EFEFEF] dark:bg-[#262626] border border-[#DBDBDB] dark:border-[#333333] max-w-[78px] shadow-xs">
                          <p className="text-[10px] font-semibold truncate text-center">
                            {note.mood ? `${note.mood} • ${note.text}` : note.text}
                          </p>
                        </div>
                      ) : (
                        <div className="h-[24px] mb-1" />
                      )}
                      <UserAvatar
                        photoUrl={peer.photoUrl}
                        displayName={peer.displayName}
                        size={58}
                        hasStoryRing={storyAuthorIds.has(peer.userId)}
                        isOnline={peer.online}
                      />
                      <span className="mt-1 text-[11px] truncate max-w-full">
                        {peer.displayName}
                      </span>
                    </button>
                  );
                })}
              </div>
            </section>

            {/* Direct Chats List */}
            {directChatsState.status === 'loading' ? (
              <div className="py-16 flex justify-center">
                <Loader2 className="w-7 h-7 animate-spin text-[#0095F6]" />
              </div>
            ) : directChatsState.status === 'error' ? (
              <ErrorStateView message={directChatsState.message || 'تعذر تحميل المحادثات'} />
            ) : filteredDirectChats.length === 0 ? (
              <div className="py-12 px-6 flex flex-col items-center text-center">
                <img
                  src="/assets/img_empty_chat_1796752662783.jpg"
                  alt="لا توجد محادثات"
                  className="w-40 h-40 rounded-3xl object-cover shadow-md mb-5"
                />
                <h2 className="text-lg font-bold mb-1">رسائلك المباشرة</h2>
                <p className="text-sm text-[#737373] dark:text-[#A8A8A8] max-w-xs mb-5">
                  أرسل صوراً ورسائل خاصة وسريعة للأصدقاء
                </p>
                <button
                  type="button"
                  onClick={() => setShowNewChatModal(true)}
                  className="px-6 py-2.5 rounded-xl bg-[#0095F6] text-white text-sm font-bold hover:bg-[#0081D6] cursor-pointer"
                >
                  بدء محادثة جديدة
                </button>
              </div>
            ) : (
              <div className="divide-y divide-[#EFEFEF] dark:divide-[#181818]">
                {filteredDirectChats.map((chat: DirectChat) => {
                  const otherId = chat.participantIds.find((id) => id !== activeAccountId) || '';
                  const otherUser = usersMap[otherId];
                  const displayName =
                    otherUser?.displayName || chat.participantNames[otherId] || 'مستخدم midogram';
                  const photoUrl = otherUser?.photoUrl || chat.participantPhotos[otherId];
                  const isVerified =
                    verifiedUserIds.has(otherId) || Boolean(otherUser?.verified);
                  const badgeColor =
                    verifiedBadgeColors[otherId] || otherUser?.verifiedColor;
                  const isMuted = settings.mutedChatIds.includes(chat.id);
                  const isBlocked = blockedByMeIds.has(otherId) || blockedMeIds.has(otherId);

                  return (
                    <div
                      key={chat.id}
                      className="px-4 py-3 flex items-center gap-3 hover:bg-[#FAFAFA] dark:hover:bg-[#111111] transition"
                    >
                      <UserAvatar
                        photoUrl={photoUrl}
                        displayName={displayName}
                        size={52}
                        hasStoryRing={storyAuthorIds.has(otherId)}
                        isOnline={Boolean(otherUser?.online) && !isBlocked}
                        onClick={() => onOpenDirectChat(chat.id)}
                      />

                      <button
                        type="button"
                        onClick={() => onOpenDirectChat(chat.id)}
                        className="flex-1 min-w-0 text-right cursor-pointer"
                      >
                        <div className="flex items-center gap-1">
                          <span className="text-sm font-bold truncate">{displayName}</span>
                          {isVerified && <VerifiedBadge size={14} colorKey={badgeColor} />}
                          {isMuted && <BellOff className="w-3.5 h-3.5 text-[#737373] shrink-0" />}
                        </div>
                        <p className="text-xs text-[#737373] dark:text-[#A8A8A8] truncate mt-0.5">
                          {isBlocked
                            ? 'تم حظر هذه المحادثة'
                            : chat.lastMessage || 'ابدأ المحادثة الآن...'}
                        </p>
                      </button>

                      <div className="flex items-center gap-1.5 shrink-0">
                        <span className="text-[11px] text-[#737373] dark:text-[#A8A8A8]">
                          {formatRelativeArabicTime(chat.updatedAt)}
                        </span>
                        {!isBlocked && (
                          <button
                            type="button"
                            onClick={() => {
                              quickCameraTargetRef.current = {
                                chatId: chat.id,
                                participants: chat.participantIds,
                              };
                              quickCameraInputRef.current?.click();
                            }}
                            aria-label="إرسال صورة سريعة"
                            className="w-10 h-10 rounded-full flex items-center justify-center text-[#737373] hover:bg-[#EFEFEF] dark:hover:bg-[#262626] cursor-pointer"
                          >
                            <Camera className="w-5 h-5" />
                          </button>
                        )}
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        )}

        {selectedTab === 1 && (
          <div>
            <div className="mx-4 mt-3 mb-2 px-3.5 py-2.5 rounded-xl bg-[#0095F6]/10 border border-[#0095F6]/20 flex items-center justify-between gap-2">
              <div className="flex items-center gap-2 text-xs font-semibold text-[#0095F6]">
                <ShieldCheck className="w-4 h-4 shrink-0" />
                <span>مجموعات خاصة لأعضاء محددين ومحمية</span>
              </div>
              <button
                type="button"
                onClick={() => setShowCreateGroupModal(true)}
                className="px-3 py-1 rounded-lg bg-[#0095F6] text-white text-xs font-bold cursor-pointer shrink-0"
              >
                + مجموعة
              </button>
            </div>

            {groupChatsState.status === 'loading' ? (
              <div className="py-16 flex justify-center">
                <Loader2 className="w-7 h-7 animate-spin text-[#0095F6]" />
              </div>
            ) : groupChatsState.status === 'error' ? (
              <ErrorStateView message={groupChatsState.message || 'تعذر تحميل المجموعات'} />
            ) : filteredGroups.length === 0 ? (
              <div className="py-14 px-6 text-center space-y-3">
                <Users className="w-12 h-12 mx-auto text-[#737373]" />
                <p className="text-sm text-[#737373] dark:text-[#A8A8A8]">
                  لا توجد مجموعات خاصة بعد. أنشئ مجموعة واختر الأعضاء.
                </p>
                <button
                  type="button"
                  onClick={() => setShowCreateGroupModal(true)}
                  className="px-5 py-2.5 rounded-xl bg-[#0095F6] text-white text-sm font-bold cursor-pointer"
                >
                  إنشاء مجموعة خاصة
                </button>
              </div>
            ) : (
              <div className="divide-y divide-[#EFEFEF] dark:divide-[#181818]">
                {filteredGroups.map((group: GroupChat) => (
                  <button
                    key={group.id}
                    type="button"
                    onClick={() => onOpenGroupChat(group.id)}
                    className="w-full px-4 py-3 flex items-center gap-3 hover:bg-[#FAFAFA] dark:hover:bg-[#111111] text-right cursor-pointer"
                  >
                    <UserAvatar photoUrl={group.photoUrl} displayName={group.name} size={50} />
                    <div className="flex-1 min-w-0">
                      <div className="flex items-center gap-1.5">
                        <span className="text-sm font-bold truncate">{group.name}</span>
                        {group.adminId === activeAccountId && (
                          <span className="px-1.5 py-0.5 rounded bg-[#0095F6]/15 text-[#0095F6] text-[10px] font-bold">
                            أدمن
                          </span>
                        )}
                      </div>
                      <p className="text-xs text-[#737373] dark:text-[#A8A8A8] truncate mt-0.5">
                        {group.lastMessage || `${group.memberIds.length} أعضاء`}
                      </p>
                    </div>
                    <div className="text-left shrink-0">
                      <p className="text-[11px] text-[#737373] dark:text-[#A8A8A8]">
                        {formatRelativeArabicTime(group.updatedAt)}
                      </p>
                      <p className="text-[11px] text-[#0095F6] font-semibold">
                        {group.memberIds.length} أعضاء
                      </p>
                    </div>
                  </button>
                ))}
              </div>
            )}
          </div>
        )}

        {selectedTab === 2 && (
          <div>
            <div className="mx-4 mt-3 mb-2 px-3.5 py-2.5 rounded-xl bg-[#8134AF]/10 border border-[#8134AF]/20 flex items-center justify-between gap-2">
              <span className="text-xs font-semibold text-[#8134AF] dark:text-[#C084FC]">
                غرف نقاش عامة مفتوحة لجميع أعضاء midogram
              </span>
              <button
                type="button"
                onClick={() => setShowCreateRoomModal(true)}
                className="px-3 py-1 rounded-lg bg-[#8134AF] text-white text-xs font-bold cursor-pointer shrink-0"
              >
                + غرفة
              </button>
            </div>

            {roomsState.status === 'loading' ? (
              <div className="py-16 flex justify-center">
                <Loader2 className="w-7 h-7 animate-spin text-[#0095F6]" />
              </div>
            ) : roomsState.status === 'error' ? (
              <ErrorStateView message={roomsState.message || 'تعذر تحميل الغرف'} />
            ) : filteredRooms.length === 0 ? (
              <div className="py-14 px-6 text-center space-y-3">
                <p className="text-sm text-[#737373] dark:text-[#A8A8A8]">
                  لا توجد غرف نقاش حالياً. كن أول من ينشئ غرفة عامة!
                </p>
                <button
                  type="button"
                  onClick={() => setShowCreateRoomModal(true)}
                  className="px-5 py-2.5 rounded-xl bg-[#0095F6] text-white text-sm font-bold cursor-pointer"
                >
                  إنشاء غرفة نقاش
                </button>
              </div>
            ) : (
              <div className="divide-y divide-[#EFEFEF] dark:divide-[#181818]">
                {filteredRooms.map((room: CommunityRoom) => (
                  <button
                    key={room.id}
                    type="button"
                    onClick={() => onOpenRoom(room.id)}
                    className="w-full px-4 py-3 flex items-center gap-3 hover:bg-[#FAFAFA] dark:hover:bg-[#111111] text-right cursor-pointer"
                  >
                    <div
                      className="w-12 h-12 rounded-2xl flex items-center justify-center text-white font-extrabold text-lg shrink-0"
                      style={{ backgroundColor: room.accentHex || '#0095F6' }}
                    >
                      #
                    </div>
                    <div className="flex-1 min-w-0">
                      <p className="text-sm font-bold truncate">{room.title}</p>
                      <p className="text-xs text-[#737373] dark:text-[#A8A8A8] truncate mt-0.5">
                        {room.lastMessage || room.description || 'غرفة نقاش عامة'}
                      </p>
                    </div>
                    <span className="text-[11px] text-[#737373] dark:text-[#A8A8A8] shrink-0">
                      {formatRelativeArabicTime(room.updatedAt)}
                    </span>
                  </button>
                ))}
              </div>
            )}
          </div>
        )}
      </main>

      {/* Own Note Modal */}
      {showOwnNoteModal && (
        <OwnNoteModal
          initialText={myNote?.text || ''}
          initialMood={myNote?.mood || ''}
          hasExistingNote={Boolean(myNote)}
          isSubmitting={isSubmitting}
          onSave={async (text, mood) => {
            const ok = await saveNote(text, mood || null);
            if (ok) setShowOwnNoteModal(false);
          }}
          onDelete={async () => {
            await deleteNote();
            setShowOwnNoteModal(false);
          }}
          onDismiss={() => setShowOwnNoteModal(false)}
        />
      )}

      {/* Peer Note Modal */}
      {peerNoteUser && (
        <PeerNoteReplyModal
          user={peerNoteUser.user}
          note={peerNoteUser.note}
          isVerified={
            verifiedUserIds.has(peerNoteUser.user.userId) || peerNoteUser.user.verified
          }
          badgeColor={
            verifiedBadgeColors[peerNoteUser.user.userId] || peerNoteUser.user.verifiedColor
          }
          onOpenProfile={() => {
            const uid = peerNoteUser.user.userId;
            setPeerNoteUser(null);
            onOpenUserProfile(uid);
          }}
          onSendReply={async (text) => {
            const target = peerNoteUser.user;
            setPeerNoteUser(null);
            const chatId = await openDirectChatWith(target);
            if (chatId) {
              await sendDirectMessage({
                chatId,
                participantIds: [activeAccountId, target.userId].sort(),
                text: `رداً على ملاحظتك "${peerNoteUser.note.text}": ${text}`,
              });
              onOpenDirectChat(chatId);
            }
          }}
          onDismiss={() => setPeerNoteUser(null)}
        />
      )}

      {/* New Chat Picker Modal */}
      {showNewChatModal && (
        <NewDirectChatModal
          users={otherUsers.filter(
            (u) => !blockedByMeIds.has(u.userId) && !blockedMeIds.has(u.userId)
          )}
          verifiedUserIds={verifiedUserIds}
          verifiedBadgeColors={verifiedBadgeColors}
          onSelectUser={async (u) => {
            setShowNewChatModal(false);
            const chatId = await openDirectChatWith(u);
            if (chatId) onOpenDirectChat(chatId);
          }}
          onDismiss={() => setShowNewChatModal(false)}
        />
      )}

      {/* Create Private Group Modal */}
      {showCreateGroupModal && (
        <CreateGroupModal
          users={otherUsers.filter(
            (u) => !blockedByMeIds.has(u.userId) && !blockedMeIds.has(u.userId)
          )}
          verifiedUserIds={verifiedUserIds}
          verifiedBadgeColors={verifiedBadgeColors}
          isSubmitting={isSubmitting}
          onCreate={async (name, photoUrl, memberIds) => {
            const gid = await createGroup({ name, photoUrl, memberIds });
            if (gid) {
              setShowCreateGroupModal(false);
              setSelectedTab(1);
              onOpenGroupChat(gid);
            }
          }}
          onDismiss={() => setShowCreateGroupModal(false)}
        />
      )}

      {/* Create Room Modal */}
      {showCreateRoomModal && (
        <CreateRoomModal
          isSubmitting={isSubmitting}
          onCreate={async (title, description, accentHex) => {
            const rid = await createRoom(title, description, accentHex);
            if (rid) {
              setShowCreateRoomModal(false);
              setSelectedTab(2);
              onOpenRoom(rid);
            }
          }}
          onDismiss={() => setShowCreateRoomModal(false)}
        />
      )}

      {/* Managed Account Switcher Modal */}
      {showAccountSwitcher && (
        <div
          className="fixed inset-0 z-50 bg-black/60 flex items-end sm:items-center justify-center p-0 sm:p-4"
          onClick={() => setShowAccountSwitcher(false)}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="w-full sm:max-w-md rounded-t-3xl sm:rounded-2xl bg-white dark:bg-[#121212] border border-[#DBDBDB] dark:border-[#262626] p-5 space-y-3"
          >
            <h3 className="text-lg font-bold">التبديل بين الحسابات</h3>
            {[personalProfile, ...managedAccounts].map((acc) => {
              const selected = acc.userId === activeAccountId;
              return (
                <button
                  key={acc.userId}
                  type="button"
                  onClick={() => {
                    switchActingAccount(
                      acc.userId === personalProfile.userId ? null : acc.userId,
                      `@${acc.username}`
                    );
                    setShowAccountSwitcher(false);
                  }}
                  className={`w-full flex items-center gap-3 p-2.5 rounded-xl border cursor-pointer ${
                    selected
                      ? 'border-[#0095F6] bg-[#0095F6]/10'
                      : 'border-[#DBDBDB] dark:border-[#262626]'
                  }`}
                >
                  <UserAvatar photoUrl={acc.photoUrl} displayName={acc.displayName} size={42} />
                  <div className="flex-1 text-right min-w-0">
                    <p className="text-sm font-bold truncate flex items-center gap-1">
                      <span>{acc.displayName}</span>
                      {acc.verified && <VerifiedBadge size={14} colorKey={acc.verifiedColor} />}
                    </p>
                    <p className="text-xs text-[#737373] truncate">@{acc.username}</p>
                  </div>
                  {selected && <Check className="w-5 h-5 text-[#0095F6]" />}
                </button>
              );
            })}
          </div>
        </div>
      )}
    </div>
  );
};

const OwnNoteModal: React.FC<{
  initialText: string;
  initialMood: string;
  hasExistingNote: boolean;
  isSubmitting: boolean;
  onSave: (text: string, mood: string) => Promise<void>;
  onDelete: () => Promise<void>;
  onDismiss: () => void;
}> = ({ initialText, initialMood, hasExistingNote, isSubmitting, onSave, onDelete, onDismiss }) => {
  const [text, setText] = useState(initialText);
  const [mood, setMood] = useState(initialMood);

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
          <h3 className="text-lg font-bold">ملاحظتك السريعة</h3>
          <button
            type="button"
            onClick={onDismiss}
            className="w-9 h-9 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>
        <p className="text-xs text-[#737373] dark:text-[#A8A8A8]">
          تظهر الملاحظة لمتابعيك المتبادلين لمدة 24 ساعة (بحد أقصى 60 حرفاً)
        </p>
        <input
          type="text"
          value={text}
          maxLength={60}
          onChange={(e) => setText(e.target.value)}
          placeholder="بماذا تفكر الآن؟"
          className="w-full h-11 px-4 rounded-xl bg-[#F5F5F5] dark:bg-[#1E1E1E] border border-[#DBDBDB] dark:border-[#262626] text-sm outline-none focus:border-[#0095F6]"
        />
        <div className="flex flex-wrap gap-1.5">
          {QUICK_NOTE_MOODS.map((m) => {
            const active = mood === m;
            return (
              <button
                key={m}
                type="button"
                onClick={() => setMood(active ? '' : m)}
                className={`px-3 py-1.5 rounded-full text-xs font-semibold border cursor-pointer ${
                  active
                    ? 'border-[#0095F6] bg-[#0095F6]/15 text-[#0095F6]'
                    : 'border-[#DBDBDB] dark:border-[#262626]'
                }`}
              >
                {m}
              </button>
            );
          })}
        </div>
        <div className="flex gap-2">
          {hasExistingNote && (
            <button
              type="button"
              onClick={onDelete}
              disabled={isSubmitting}
              className="px-4 h-11 rounded-xl border border-[#FF3040]/40 text-[#FF3040] text-sm font-bold cursor-pointer"
            >
              حذف
            </button>
          )}
          <button
            type="button"
            onClick={() => text.trim() && onSave(text, mood)}
            disabled={!text.trim() || isSubmitting}
            className="flex-1 h-11 rounded-xl bg-[#0095F6] text-white text-sm font-bold disabled:opacity-50 cursor-pointer"
          >
            مشاركة الملاحظة
          </button>
        </div>
      </div>
    </div>
  );
};

const PeerNoteReplyModal: React.FC<{
  user: UserProfile;
  note: UserNote;
  isVerified: boolean;
  badgeColor?: string | null;
  onOpenProfile: () => void;
  onSendReply: (text: string) => Promise<void>;
  onDismiss: () => void;
}> = ({ user, note, isVerified, badgeColor, onOpenProfile, onSendReply, onDismiss }) => {
  const [reply, setReply] = useState('');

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
          <button
            type="button"
            onClick={onOpenProfile}
            className="flex items-center gap-2.5 text-right cursor-pointer"
          >
            <UserAvatar photoUrl={user.photoUrl} displayName={user.displayName} size={44} />
            <div>
              <p className="text-sm font-bold flex items-center gap-1">
                <span>{user.displayName}</span>
                {isVerified && <VerifiedBadge size={14} colorKey={badgeColor} />}
              </p>
              <p className="text-xs text-[#737373]">@{user.username}</p>
            </div>
          </button>
          <button
            type="button"
            onClick={onDismiss}
            className="w-9 h-9 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="p-4 rounded-2xl bg-[#F5F5F5] dark:bg-[#1E1E1E] text-center space-y-1">
          {note.mood && <p className="text-xs font-bold text-[#0095F6]">{note.mood}</p>}
          <p className="text-base font-bold">{note.text}</p>
        </div>

        <div className="flex items-center justify-center gap-2">
          {['❤️', '🔥', '😂', '👏'].map((emoji) => (
            <button
              key={emoji}
              type="button"
              onClick={() => onSendReply(emoji)}
              className="w-11 h-11 rounded-full bg-[#F5F5F5] dark:bg-[#1E1E1E] text-xl flex items-center justify-center hover:scale-110 transition cursor-pointer"
            >
              {emoji}
            </button>
          ))}
        </div>

        <form
          onSubmit={(e) => {
            e.preventDefault();
            if (reply.trim()) onSendReply(reply);
          }}
          className="flex items-center gap-2"
        >
          <input
            type="text"
            value={reply}
            onChange={(e) => setReply(e.target.value)}
            placeholder="أرسل رداً سريعاً..."
            className="flex-1 h-11 px-4 rounded-full bg-[#F5F5F5] dark:bg-[#1E1E1E] text-sm outline-none"
          />
          <button
            type="submit"
            disabled={!reply.trim()}
            className="w-11 h-11 rounded-full bg-[#0095F6] text-white flex items-center justify-center disabled:opacity-50 cursor-pointer"
          >
            <Send className="w-4 h-4" />
          </button>
        </form>
      </div>
    </div>
  );
};

const NewDirectChatModal: React.FC<{
  users: UserProfile[];
  verifiedUserIds: Set<string>;
  verifiedBadgeColors: Record<string, string>;
  onSelectUser: (user: UserProfile) => void;
  onDismiss: () => void;
}> = ({ users, verifiedUserIds, verifiedBadgeColors, onSelectUser, onDismiss }) => {
  const [filter, setFilter] = useState('');
  const filtered = users.filter((u) => {
    const q = filter.trim().toLowerCase();
    if (!q) return true;
    return u.displayName.toLowerCase().includes(q) || u.username.toLowerCase().includes(q);
  });

  return (
    <div
      className="fixed inset-0 z-50 bg-black/60 flex items-end sm:items-center justify-center p-0 sm:p-4"
      onClick={onDismiss}
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className="w-full sm:max-w-md rounded-t-3xl sm:rounded-2xl bg-white dark:bg-[#121212] border border-[#DBDBDB] dark:border-[#262626] p-5 space-y-3 max-h-[82vh] flex flex-col"
      >
        <div className="flex items-center justify-between">
          <h3 className="text-lg font-bold">رسالة جديدة</h3>
          <button
            type="button"
            onClick={onDismiss}
            className="w-9 h-9 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <input
          type="text"
          value={filter}
          onChange={(e) => setFilter(e.target.value)}
          placeholder="ابحث عن صديق..."
          className="w-full h-10 px-4 rounded-xl bg-[#F5F5F5] dark:bg-[#1E1E1E] text-sm outline-none"
        />

        <div className="flex-1 overflow-y-auto space-y-1">
          {filtered.length === 0 ? (
            <p className="text-center text-sm text-[#737373] py-8">لا يوجد مستخدمون مطابقون</p>
          ) : (
            filtered.map((user) => (
              <button
                key={user.userId}
                type="button"
                onClick={() => onSelectUser(user)}
                className="w-full flex items-center gap-3 p-2.5 rounded-xl hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] text-right cursor-pointer"
              >
                <UserAvatar
                  photoUrl={user.photoUrl}
                  displayName={user.displayName}
                  size={44}
                  isOnline={user.online}
                />
                <div className="flex-1 min-w-0">
                  <p className="text-sm font-bold truncate flex items-center gap-1">
                    <span className="truncate">{user.displayName}</span>
                    {(user.verified || verifiedUserIds.has(user.userId)) && (
                      <VerifiedBadge
                        size={14}
                        colorKey={verifiedBadgeColors[user.userId] || user.verifiedColor}
                      />
                    )}
                  </p>
                  <p className="text-xs text-[#737373] truncate">@{user.username}</p>
                </div>
              </button>
            ))
          )}
        </div>
      </div>
    </div>
  );
};

const CreateGroupModal: React.FC<{
  users: UserProfile[];
  verifiedUserIds: Set<string>;
  verifiedBadgeColors: Record<string, string>;
  isSubmitting: boolean;
  onCreate: (name: string, photoUrl: string | null, memberIds: string[]) => Promise<void>;
  onDismiss: () => void;
}> = ({ users, verifiedUserIds, verifiedBadgeColors, isSubmitting, onCreate, onDismiss }) => {
  const [name, setName] = useState('');
  const [photoUrl, setPhotoUrl] = useState<string | null>(null);
  const [selectedIds, setSelectedIds] = useState<Set<string>>(new Set());

  const handleAvatarChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    try {
      const encoded = await encodeAvatarFileToBase64(file);
      setPhotoUrl(encoded);
    } catch {
      // ignore
    }
  };

  const toggleMember = (uid: string) => {
    setSelectedIds((prev) => {
      const next = new Set(prev);
      if (next.has(uid)) next.delete(uid);
      else next.add(uid);
      return next;
    });
  };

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
          <h3 className="text-lg font-bold">مجموعة خاصة جديدة</h3>
          <button
            type="button"
            onClick={onDismiss}
            className="w-9 h-9 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="flex items-center gap-3">
          <label className="relative cursor-pointer shrink-0">
            <UserAvatar photoUrl={photoUrl} displayName={name || 'مجموعة'} size={56} />
            <span className="absolute -bottom-1 -right-1 w-6 h-6 rounded-full bg-[#0095F6] text-white flex items-center justify-center border-2 border-white dark:border-[#121212]">
              <Camera className="w-3 h-3" />
            </span>
            <input type="file" accept="image/*" className="hidden" onChange={handleAvatarChange} />
          </label>
          <input
            type="text"
            value={name}
            maxLength={60}
            onChange={(e) => setName(e.target.value)}
            placeholder="اسم المجموعة..."
            className="flex-1 h-11 px-4 rounded-xl bg-[#F5F5F5] dark:bg-[#1E1E1E] border border-[#DBDBDB] dark:border-[#262626] text-sm outline-none focus:border-[#0095F6]"
          />
        </div>

        <p className="text-xs font-bold text-[#737373]">
          اختر الأعضاء ({selectedIds.size} محدد)
        </p>

        <div className="flex-1 overflow-y-auto space-y-1">
          {users.map((u) => {
            const checked = selectedIds.has(u.userId);
            return (
              <button
                key={u.userId}
                type="button"
                onClick={() => toggleMember(u.userId)}
                className="w-full flex items-center gap-3 p-2 rounded-xl hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] text-right cursor-pointer"
              >
                <UserAvatar photoUrl={u.photoUrl} displayName={u.displayName} size={40} />
                <div className="flex-1 min-w-0">
                  <p className="text-sm font-bold truncate flex items-center gap-1">
                    <span className="truncate">{u.displayName}</span>
                    {(u.verified || verifiedUserIds.has(u.userId)) && (
                      <VerifiedBadge
                        size={13}
                        colorKey={verifiedBadgeColors[u.userId] || u.verifiedColor}
                      />
                    )}
                  </p>
                  <p className="text-xs text-[#737373] truncate">@{u.username}</p>
                </div>
                <div
                  className={`w-6 h-6 rounded-full border flex items-center justify-center ${
                    checked
                      ? 'bg-[#0095F6] border-[#0095F6] text-white'
                      : 'border-[#DBDBDB] dark:border-[#444]'
                  }`}
                >
                  {checked && <Check className="w-3.5 h-3.5" />}
                </div>
              </button>
            );
          })}
        </div>

        <button
          type="button"
          disabled={!name.trim() || isSubmitting}
          onClick={() => onCreate(name, photoUrl, Array.from(selectedIds))}
          className="w-full h-11 rounded-xl bg-[#0095F6] text-white text-sm font-bold disabled:opacity-50 cursor-pointer"
        >
          إنشاء المجموعة
        </button>
      </div>
    </div>
  );
};

const CreateRoomModal: React.FC<{
  isSubmitting: boolean;
  onCreate: (title: string, description: string, accentHex: string) => Promise<void>;
  onDismiss: () => void;
}> = ({ isSubmitting, onCreate, onDismiss }) => {
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [accentHex, setAccentHex] = useState(MOOD_GRADIENT_HEXES[1]);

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
          <h3 className="text-lg font-bold">إنشاء غرفة نقاش عامة</h3>
          <button
            type="button"
            onClick={onDismiss}
            className="w-9 h-9 rounded-full flex items-center justify-center hover:bg-[#F5F5F5] dark:hover:bg-[#1E1E1E] cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <input
          type="text"
          value={title}
          maxLength={60}
          onChange={(e) => setTitle(e.target.value)}
          placeholder="عنوان الغرفة..."
          className="w-full h-11 px-4 rounded-xl bg-[#F5F5F5] dark:bg-[#1E1E1E] border border-[#DBDBDB] dark:border-[#262626] text-sm outline-none focus:border-[#0095F6]"
        />

        <textarea
          value={description}
          maxLength={200}
          onChange={(e) => setDescription(e.target.value)}
          placeholder="وصف مختصر لموضوع الغرفة..."
          rows={3}
          className="w-full p-3.5 rounded-xl bg-[#F5F5F5] dark:bg-[#1E1E1E] border border-[#DBDBDB] dark:border-[#262626] text-sm outline-none focus:border-[#0095F6] resize-none"
        />

        <div className="flex items-center gap-2.5">
          {MOOD_GRADIENT_HEXES.map((hex) => (
            <button
              key={hex}
              type="button"
              onClick={() => setAccentHex(hex)}
              className={`w-8 h-8 rounded-full cursor-pointer transition ${
                accentHex === hex ? 'ring-2 ring-offset-2 ring-[#0095F6] scale-110' : ''
              }`}
              style={{ backgroundColor: hex }}
              aria-label={`اختيار لون ${hex}`}
            />
          ))}
        </div>

        <button
          type="button"
          disabled={!title.trim() || isSubmitting}
          onClick={() => onCreate(title, description, accentHex)}
          className="w-full h-11 rounded-xl bg-[#0095F6] text-white text-sm font-bold disabled:opacity-50 cursor-pointer"
        >
          إنشاء الغرفة
        </button>
      </div>
    </div>
  );
};
