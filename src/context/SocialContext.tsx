import React, { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import { onAuthStateChanged, type User } from 'firebase/auth';
import { auth, testConnection } from '../firebase';
import { useAppPreferences } from '../services/preferences';
import * as repo from '../services/socialRepository';
import { applyAppIcon } from '../services/appIcon';
import {
  isUserPlusActive,
  OFFICIAL_MANAGED_ACCOUNT_IDS,
  type CommunityRoom,
  type DirectChat,
  type GroupChat,
  type LiveStream,
  type LoginEvent,
  type Post,
  type PostMediaType,
  type Story,
  type UiState,
  type UserNote,
  type UserProfile,
} from '../types/social';

interface SocialContextValue {
  authReady: boolean;
  firebaseUser: User | null;
  personalUserId: string;
  activeAccountId: string;
  personalProfile: UserProfile;
  currentProfile: UserProfile;
  isDeveloper: boolean;
  hasPlusAccess: boolean;
  managedAccounts: UserProfile[];
  actingAccountBanner: string | null;
  verifiedUserIds: Set<string>;
  verifiedBadgeColors: Record<string, string>;
  usersState: UiState<UserProfile[]>;
  postsState: UiState<Post[]>;
  storiesState: UiState<Story[]>;
  likedPostIds: Set<string>;
  likedStoryIds: Set<string>;
  savedPostIds: Set<string>;
  followingIds: Set<string>;
  followerIds: Set<string>;
  notes: UserNote[];
  blockedByMeIds: Set<string>;
  blockedMeIds: Set<string>;
  activeLiveStreams: LiveStream[];
  directChatsState: UiState<DirectChat[]>;
  groupChatsState: UiState<GroupChat[]>;
  roomsState: UiState<CommunityRoom[]>;
  developerUsersState: UiState<UserProfile[]>;
  loginEventsState: UiState<LoginEvent[]>;
  isSubmitting: boolean;
  actionMessage: string | null;
  clearActionMessage: () => void;
  showToast: (msg: string) => void;
  signInWithGoogle: () => Promise<void>;
  signOut: () => Promise<void>;
  switchActingAccount: (targetUserId: string | null, label?: string) => void;
  setPresenceOnline: (online: boolean) => Promise<void>;
  updateProfile: (params: {
    displayName: string;
    username: string;
    bio: string;
    discoverable?: boolean;
    photoUrl?: string | null;
    updatePhoto?: boolean;
    preventChatScreenshots?: boolean;
  }) => Promise<boolean>;
  updateProfilePhoto: (photoUrl: string | null) => Promise<void>;
  createPost: (params: {
    caption: string;
    imageData?: string | null;
    videoData?: string | null;
    audioData?: string | null;
    mediaType?: PostMediaType;
    accentHex?: string | null;
  }) => Promise<boolean>;
  deletePost: (postId: string) => Promise<void>;
  toggleLike: (postId: string) => Promise<void>;
  toggleSavePost: (postId: string) => Promise<void>;
  addComment: (postId: string, text: string) => Promise<boolean>;
  createStory: (params: {
    caption: string;
    imageData?: string | null;
    accentHex: string;
  }) => Promise<boolean>;
  toggleStoryLike: (storyId: string) => Promise<void>;
  deleteStory: (storyId: string) => Promise<void>;
  toggleFollow: (targetUserId: string) => Promise<void>;
  saveNote: (text: string, mood?: string | null) => Promise<boolean>;
  deleteNote: () => Promise<void>;
  blockUser: (targetUserId: string) => Promise<boolean>;
  unblockUser: (targetUserId: string) => Promise<void>;
  openDirectChatWith: (otherUser: UserProfile) => Promise<string | null>;
  sendDirectMessage: (params: {
    chatId: string;
    participantIds: string[];
    text: string;
    imageData?: string | null;
    audioData?: string | null;
    audioDurationSec?: number | null;
    sharedPostId?: string | null;
    sharedPostAuthor?: string | null;
    sharedPostCaption?: string | null;
    sharedPostMediaType?: string | null;
    flameOnce?: boolean;
    replyToMessageId?: string | null;
    replyToSenderName?: string | null;
    replyToPreview?: string | null;
  }) => Promise<boolean>;
  sharePostToDirectChat: (targetUser: UserProfile, post: Post) => Promise<string | null>;
  markFlameViewed: (chatId: string, messageId: string) => Promise<void>;
  toggleDirectMessageReaction: (
    chatId: string,
    messageId: string,
    currentReactions: Record<string, string>,
    emoji: string
  ) => Promise<void>;
  deleteDirectMessage: (chatId: string, messageId: string) => Promise<void>;
  createGroup: (params: {
    name: string;
    photoUrl?: string | null;
    memberIds: string[];
  }) => Promise<string | null>;
  updateGroupInfo: (params: {
    groupId: string;
    name: string;
    photoUrl?: string | null;
    updatePhoto?: boolean;
  }) => Promise<void>;
  updateGroupMembers: (groupId: string, memberIds: string[]) => Promise<boolean>;
  sendGroupMessage: (params: {
    groupId: string;
    memberIds: string[];
    text: string;
    imageData?: string | null;
    audioData?: string | null;
    audioDurationSec?: number | null;
    sharedPostId?: string | null;
    sharedPostAuthor?: string | null;
    sharedPostCaption?: string | null;
    sharedPostMediaType?: string | null;
    flameOnce?: boolean;
    replyToMessageId?: string | null;
    replyToSenderName?: string | null;
    replyToPreview?: string | null;
  }) => Promise<boolean>;
  sharePostToGroup: (group: GroupChat, post: Post) => Promise<boolean>;
  markGroupFlameViewed: (groupId: string, messageId: string) => Promise<void>;
  toggleGroupMessageReaction: (
    groupId: string,
    messageId: string,
    currentReactions: Record<string, string>,
    emoji: string
  ) => Promise<void>;
  deleteGroupMessage: (groupId: string, messageId: string) => Promise<void>;
  createRoom: (title: string, description: string, accentHex: string) => Promise<string | null>;
  sendRoomMessage: (roomId: string, text: string) => Promise<boolean>;
  startLiveStream: (title: string) => Promise<string | null>;
  updateLivePreviewFrame: (streamId: string, previewFrame: string) => Promise<void>;
  endLiveStream: (streamId: string) => Promise<void>;
  joinOrLeaveLiveViewer: (streamId: string, delta: 1 | -1) => Promise<void>;
  sendLiveHeart: (streamId: string) => Promise<void>;
  addLiveComment: (streamId: string, text: string) => Promise<boolean>;
  unlockDeveloperMode: (passcode: string) => Promise<{ ok: boolean; error?: string }>;
  setUserVerified: (
    targetUserId: string,
    verified: boolean,
    verifiedColor?: string | null
  ) => Promise<void>;
  setUserBanned: (targetUserId: string, banned: boolean) => Promise<void>;
  setUserPlus: (targetUserId: string, plus: boolean) => Promise<void>;
  setUserWalletBalance: (targetUserId: string, nextBalance: number) => Promise<void>;
  syncWalletEarnings: (gainDollars: number) => Promise<number>;
  purchasePlusWithWallet: (plan: '1h' | '1w') => Promise<boolean>;
  setAppIcon: (iconKey: string) => Promise<boolean>;
  publishAppVersionConfig: (params: {
    minVersionCode: number;
    latestVersionCode: number;
    latestVersionName: string;
    updateUrl?: string;
    message?: string;
  }) => Promise<boolean>;
}

const SocialContext = createContext<SocialContextValue | null>(null);

const EMPTY_PROFILE: UserProfile = {
  id: '',
  userId: '',
  username: 'user',
  displayName: 'مستخدم midogram',
  bio: null,
  photoUrl: null,
  discoverable: true,
  verified: false,
  verifiedColor: null,
  plus: false,
  plusActive: false,
  plusExpiresAt: null,
  walletBalance: 0,
  walletClaimedAt: null,
  appIcon: null,
  banned: false,
  online: true,
  preventChatScreenshots: false,
};

function friendlyError(err: unknown): string {
  const raw = err instanceof Error ? err.message : String(err);
  try {
    const parsed = JSON.parse(raw);
    if (parsed?.error) {
      const msg = String(parsed.error);
      if (msg.toLowerCase().includes('permission')) {
        return 'ليس لديك صلاحية تنفيذ هذا الإجراء.';
      }
      return msg;
    }
  } catch {
    // plain error message
  }
  if (raw.toLowerCase().includes('permission')) {
    return 'ليس لديك صلاحية تنفيذ هذا الإجراء.';
  }
  return raw || 'حدث خطأ غير متوقع';
}

export const SocialProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { settings } = useAppPreferences();
  const [authReady, setAuthReady] = useState(false);
  const [firebaseUser, setFirebaseUser] = useState<User | null>(null);

  const [personalProfile, setPersonalProfile] = useState<UserProfile>(EMPTY_PROFILE);
  const [activeActingAccountId, setActiveActingAccountId] = useState<string | null>(null);
  const [actingProfile, setActingProfile] = useState<UserProfile | null>(null);
  const [managedAccounts, setManagedAccounts] = useState<UserProfile[]>([]);
  const [isDeveloper, setIsDeveloper] = useState(false);

  const [usersState, setUsersState] = useState<UiState<UserProfile[]>>({ status: 'loading' });
  const [verifiedUsers, setVerifiedUsers] = useState<UserProfile[]>([]);
  const [postsState, setPostsState] = useState<UiState<Post[]>>({ status: 'loading' });
  const [storiesState, setStoriesState] = useState<UiState<Story[]>>({ status: 'loading' });
  const [likedPostIds, setLikedPostIds] = useState<Set<string>>(new Set());
  const [likedStoryIds, setLikedStoryIds] = useState<Set<string>>(new Set());
  const [savedPostIds, setSavedPostIds] = useState<Set<string>>(new Set());
  const [followingIds, setFollowingIds] = useState<Set<string>>(new Set());
  const [followerIds, setFollowerIds] = useState<Set<string>>(new Set());
  const [notes, setNotes] = useState<UserNote[]>([]);
  const [blockedByMeIds, setBlockedByMeIds] = useState<Set<string>>(new Set());
  const [blockedMeIds, setBlockedMeIds] = useState<Set<string>>(new Set());
  const [activeLiveStreams, setActiveLiveStreams] = useState<LiveStream[]>([]);
  const [directChatsState, setDirectChatsState] = useState<UiState<DirectChat[]>>({
    status: 'loading',
  });
  const [groupChatsState, setGroupChatsState] = useState<UiState<GroupChat[]>>({
    status: 'loading',
  });
  const [roomsState, setRoomsState] = useState<UiState<CommunityRoom[]>>({ status: 'loading' });
  const [developerUsersState, setDeveloperUsersState] = useState<UiState<UserProfile[]>>({
    status: 'loading',
  });
  const [loginEventsState, setLoginEventsState] = useState<UiState<LoginEvent[]>>({
    status: 'loading',
  });

  const [isSubmitting, setIsSubmitting] = useState(false);
  const [actionMessage, setActionMessage] = useState<string | null>(null);
  const toastTimerRef = useRef<number | null>(null);

  const showToast = useCallback((msg: string) => {
    setActionMessage(msg);
    if (toastTimerRef.current) window.clearTimeout(toastTimerRef.current);
    toastTimerRef.current = window.setTimeout(() => setActionMessage(null), 3200);
  }, []);

  const clearActionMessage = useCallback(() => {
    if (toastTimerRef.current) window.clearTimeout(toastTimerRef.current);
    setActionMessage(null);
  }, []);

  useEffect(() => {
    testConnection();
  }, []);

  // Auth listener
  useEffect(() => {
    const unsub = onAuthStateChanged(auth, async (user) => {
      setFirebaseUser(user);
      setAuthReady(true);
      if (user) {
        try {
          const ensured = await repo.ensureCurrentUserProfile(user);
          setPersonalProfile(ensured);
        } catch (err) {
          console.error('Failed ensuring profile:', err);
        }
      } else {
        setPersonalProfile(EMPTY_PROFILE);
        setActiveActingAccountId(null);
        setActingProfile(null);
        setIsDeveloper(false);
      }
    });
    return () => unsub();
  }, []);

  const personalUserId = firebaseUser?.uid || '';
  const activeAccountId =
    isDeveloper &&
    activeActingAccountId &&
    (OFFICIAL_MANAGED_ACCOUNT_IDS as readonly string[]).includes(activeActingAccountId)
      ? activeActingAccountId
      : personalUserId;

  const currentProfile = useMemo(() => {
    if (activeAccountId !== personalUserId && actingProfile) {
      return actingProfile;
    }
    return personalProfile.userId ? personalProfile : { ...EMPTY_PROFILE, userId: personalUserId };
  }, [activeAccountId, personalUserId, actingProfile, personalProfile]);

  const actingAccountBanner = useMemo(() => {
    if (activeAccountId !== personalUserId && activeAccountId) {
      return `@${currentProfile.username}`;
    }
    return null;
  }, [activeAccountId, personalUserId, currentProfile.username]);

  // Presence sync when showOnlineStatus or tab visibility changes
  useEffect(() => {
    if (!personalUserId) return;
    repo.setPresenceOnline(settings.showOnlineStatus);
    const onVis = () => {
      if (document.visibilityState === 'visible') {
        repo.setPresenceOnline(settings.showOnlineStatus);
      }
    };
    const onUnload = () => {
      repo.setPresenceOnline(false);
    };
    document.addEventListener('visibilitychange', onVis);
    window.addEventListener('beforeunload', onUnload);
    return () => {
      document.removeEventListener('visibilitychange', onVis);
      window.removeEventListener('beforeunload', onUnload);
    };
  }, [personalUserId, settings.showOnlineStatus]);

  // Global public/signed-in streams keyed to personalUserId
  useEffect(() => {
    if (!personalUserId) return;

    const unsubs = [
      repo.observeProfileById(personalUserId, (p) => {
        if (p) setPersonalProfile(p);
      }),
      repo.observeDeveloperStatus(personalUserId, (dev) => {
        setIsDeveloper(dev);
        if (!dev) setActiveActingAccountId(null);
      }),
      repo.observeDiscoverableUsers(
        (users) => setUsersState({ status: 'success', data: users }),
        (msg) => setUsersState({ status: 'error', message: msg })
      ),
      repo.observeVerifiedUsers(setVerifiedUsers),
      repo.observePublicPosts(
        (posts) => setPostsState({ status: 'success', data: posts }),
        (msg) => setPostsState({ status: 'error', message: msg })
      ),
      repo.observeStories(
        (stories) => setStoriesState({ status: 'success', data: stories }),
        (msg) => setStoriesState({ status: 'error', message: msg })
      ),
      repo.observeLikedPostIds(setLikedPostIds),
      repo.observeLikedStoryIds(setLikedStoryIds),
      repo.observeSavedPostIds(setSavedPostIds),
      repo.observePublicNotes(setNotes),
      repo.observeActiveLiveStreams(setActiveLiveStreams),
      repo.observeRooms(
        (rooms) => setRoomsState({ status: 'success', data: rooms }),
        (msg) => setRoomsState({ status: 'error', message: msg })
      ),
    ];

    return () => unsubs.forEach((u) => u());
  }, [personalUserId]);

  // Acting-account scoped streams (follows, blocks, DMs, groups, acting profile)
  useEffect(() => {
    if (!activeAccountId) return;

    const unsubs = [
      repo.observeFollowingIds(activeAccountId, setFollowingIds),
      repo.observeFollowerIds(activeAccountId, setFollowerIds),
      repo.observeBlockedByUserIds(activeAccountId, setBlockedByMeIds),
      repo.observeBlockedMeIds(activeAccountId, setBlockedMeIds),
      repo.observeDirectChats(
        activeAccountId,
        (chats) => setDirectChatsState({ status: 'success', data: chats }),
        (msg) => setDirectChatsState({ status: 'error', message: msg })
      ),
      repo.observeGroupChats(
        activeAccountId,
        (groups) => setGroupChatsState({ status: 'success', data: groups }),
        (msg) => setGroupChatsState({ status: 'error', message: msg })
      ),
    ];

    if (activeAccountId !== personalUserId) {
      unsubs.push(repo.observeProfileById(activeAccountId, setActingProfile));
    } else {
      setActingProfile(null);
    }

    return () => unsubs.forEach((u) => u());
  }, [activeAccountId, personalUserId]);

  // Developer-only streams and official managed accounts initialization
  useEffect(() => {
    if (!personalUserId || !isDeveloper) {
      setManagedAccounts([]);
      return;
    }

    repo.ensureManagedAccountsExist();

    const officialMap: Record<string, UserProfile> = {};
    const syncOfficial = () => {
      setManagedAccounts(
        OFFICIAL_MANAGED_ACCOUNT_IDS.map((id) => officialMap[id]).filter(Boolean)
      );
    };

    const unsubs = [
      ...OFFICIAL_MANAGED_ACCOUNT_IDS.map((id) =>
        repo.observeProfileById(id, (p) => {
          if (p) {
            officialMap[id] = p;
            syncOfficial();
          }
        })
      ),
      repo.observeAllUsersForDeveloper(
        (users) => setDeveloperUsersState({ status: 'success', data: users }),
        (msg) => setDeveloperUsersState({ status: 'error', message: msg })
      ),
      repo.observeLoginEvents(
        (events) => setLoginEventsState({ status: 'success', data: events }),
        (msg) => setLoginEventsState({ status: 'error', message: msg })
      ),
    ];

    return () => unsubs.forEach((u) => u());
  }, [personalUserId, isDeveloper]);

  const verifiedUserIds = useMemo(() => {
    const ids = new Set<string>();
    verifiedUsers.forEach((u) => {
      if (u.verified) ids.add(u.userId);
    });
    if (usersState.data) {
      usersState.data.forEach((u) => {
        if (u.verified) ids.add(u.userId);
      });
    }
    if (personalProfile.verified && personalProfile.userId) ids.add(personalProfile.userId);
    if (actingProfile?.verified && actingProfile.userId) ids.add(actingProfile.userId);
    return ids;
  }, [verifiedUsers, usersState.data, personalProfile, actingProfile]);

  const verifiedBadgeColors = useMemo(() => {
    const map: Record<string, string> = {};
    verifiedUsers.forEach((u) => {
      if (u.verified && u.verifiedColor) map[u.userId] = u.verifiedColor;
    });
    if (usersState.data) {
      usersState.data.forEach((u) => {
        if (u.verified && u.verifiedColor) map[u.userId] = u.verifiedColor;
      });
    }
    if (personalProfile.verified && personalProfile.verifiedColor) {
      map[personalProfile.userId] = personalProfile.verifiedColor;
    }
    if (actingProfile?.verified && actingProfile.verifiedColor) {
      map[actingProfile.userId] = actingProfile.verifiedColor;
    }
    return map;
  }, [verifiedUsers, usersState.data, personalProfile, actingProfile]);

  const signInWithGoogle = useCallback(async () => {
    setIsSubmitting(true);
    try {
      await repo.signInWithGooglePopup();
    } catch (err) {
      showToast(friendlyError(err));
    } finally {
      setIsSubmitting(false);
    }
  }, [showToast]);

  const signOut = useCallback(async () => {
    await repo.signOutAccount();
  }, []);

  const switchActingAccount = useCallback(
    (targetUserId: string | null, label?: string) => {
      if (!targetUserId || targetUserId === personalUserId) {
        setActiveActingAccountId(null);
        showToast('تمت العودة إلى حسابك الشخصي');
      } else if (
        isDeveloper &&
        (OFFICIAL_MANAGED_ACCOUNT_IDS as readonly string[]).includes(targetUserId)
      ) {
        setActiveActingAccountId(targetUserId);
        showToast(`أنت تدير الآن: ${label || targetUserId}`);
      }
    },
    [personalUserId, isDeveloper, showToast]
  );

  const updateProfile = useCallback(
    async (params: {
      displayName: string;
      username: string;
      bio: string;
      discoverable?: boolean;
      photoUrl?: string | null;
      updatePhoto?: boolean;
      preventChatScreenshots?: boolean;
    }) => {
      setIsSubmitting(true);
      try {
        await repo.updateProfile({ ...params, actingUserId: activeAccountId });
        showToast('تم تحديث الملف الشخصي');
        return true;
      } catch (err) {
        showToast(friendlyError(err));
        return false;
      } finally {
        setIsSubmitting(false);
      }
    },
    [activeAccountId, showToast]
  );

  const updateProfilePhoto = useCallback(
    async (photoUrl: string | null) => {
      setIsSubmitting(true);
      try {
        await repo.updateProfilePhoto(photoUrl, activeAccountId);
        showToast('تم تحديث الصورة الشخصية');
      } catch (err) {
        showToast(friendlyError(err));
      } finally {
        setIsSubmitting(false);
      }
    },
    [activeAccountId, showToast]
  );

  const createPost = useCallback(
    async (params: {
      caption: string;
      imageData?: string | null;
      videoData?: string | null;
      audioData?: string | null;
      mediaType?: PostMediaType;
      accentHex?: string | null;
    }) => {
      setIsSubmitting(true);
      try {
        await repo.createPost({ author: currentProfile, ...params });
        showToast('تم نشر مشاركتك بنجاح');
        return true;
      } catch (err) {
        showToast(friendlyError(err));
        return false;
      } finally {
        setIsSubmitting(false);
      }
    },
    [currentProfile, showToast]
  );

  const deletePost = useCallback(
    async (postId: string) => {
      try {
        await repo.deletePost(postId);
        showToast('تم حذف المنشور');
      } catch (err) {
        showToast(friendlyError(err));
      }
    },
    [showToast]
  );

  const toggleLike = useCallback(
    async (postId: string) => {
      try {
        await repo.toggleLike(postId);
      } catch (err) {
        showToast(friendlyError(err));
      }
    },
    [showToast]
  );

  const toggleSavePost = useCallback(
    async (postId: string) => {
      const wasSaved = savedPostIds.has(postId);
      try {
        await repo.toggleSavePost(postId);
        showToast(wasSaved ? 'تمت الإزالة من المحفوظات' : 'تم حفظ المنشور في حسابك');
      } catch (err) {
        showToast(friendlyError(err));
      }
    },
    [savedPostIds, showToast]
  );

  const addComment = useCallback(
    async (postId: string, text: string) => {
      setIsSubmitting(true);
      try {
        await repo.addComment(postId, currentProfile, text);
        return true;
      } catch (err) {
        showToast(friendlyError(err));
        return false;
      } finally {
        setIsSubmitting(false);
      }
    },
    [currentProfile, showToast]
  );

  const createStory = useCallback(
    async (params: { caption: string; imageData?: string | null; accentHex: string }) => {
      setIsSubmitting(true);
      try {
        await repo.createStory({ author: currentProfile, ...params });
        showToast('تم نشر قصتك');
        return true;
      } catch (err) {
        showToast(friendlyError(err));
        return false;
      } finally {
        setIsSubmitting(false);
      }
    },
    [currentProfile, showToast]
  );

  const toggleStoryLike = useCallback(
    async (storyId: string) => {
      try {
        await repo.toggleStoryLike(storyId);
      } catch (err) {
        showToast(friendlyError(err));
      }
    },
    [showToast]
  );

  const deleteStory = useCallback(
    async (storyId: string) => {
      try {
        await repo.deleteStory(storyId);
        showToast('تم حذف القصة');
      } catch (err) {
        showToast(friendlyError(err));
      }
    },
    [showToast]
  );

  const toggleFollow = useCallback(
    async (targetUserId: string) => {
      try {
        await repo.toggleFollow(targetUserId, activeAccountId);
      } catch (err) {
        showToast(friendlyError(err));
      }
    },
    [activeAccountId, showToast]
  );

  const saveNote = useCallback(
    async (text: string, mood?: string | null) => {
      setIsSubmitting(true);
      try {
        await repo.upsertNote(currentProfile, text, mood);
        showToast('تمت مشاركة ملاحظتك مع متابعيك المتبادلين');
        return true;
      } catch (err) {
        showToast(friendlyError(err));
        return false;
      } finally {
        setIsSubmitting(false);
      }
    },
    [currentProfile, showToast]
  );

  const deleteNote = useCallback(async () => {
    setIsSubmitting(true);
    try {
      await repo.deleteNote(activeAccountId);
      showToast('تم حذف الملاحظة');
    } catch (err) {
      showToast(friendlyError(err));
    } finally {
      setIsSubmitting(false);
    }
  }, [activeAccountId, showToast]);

  const blockUser = useCallback(
    async (targetUserId: string) => {
      setIsSubmitting(true);
      try {
        await repo.blockUser(targetUserId, activeAccountId);
        showToast('تم حظر المستخدم بنجاح');
        return true;
      } catch (err) {
        showToast(friendlyError(err));
        return false;
      } finally {
        setIsSubmitting(false);
      }
    },
    [activeAccountId, showToast]
  );

  const unblockUser = useCallback(
    async (targetUserId: string) => {
      setIsSubmitting(true);
      try {
        await repo.unblockUser(targetUserId, activeAccountId);
        showToast('تم إلغاء حظر المستخدم');
      } catch (err) {
        showToast(friendlyError(err));
      } finally {
        setIsSubmitting(false);
      }
    },
    [activeAccountId, showToast]
  );

  const openDirectChatWith = useCallback(
    async (otherUser: UserProfile) => {
      setIsSubmitting(true);
      try {
        return await repo.getOrCreateDirectChat(currentProfile, otherUser);
      } catch (err) {
        showToast(friendlyError(err));
        return null;
      } finally {
        setIsSubmitting(false);
      }
    },
    [currentProfile, showToast]
  );

  const sendDirectMessage = useCallback(
    async (params: Parameters<SocialContextValue['sendDirectMessage']>[0]) => {
      setIsSubmitting(true);
      try {
        await repo.sendDirectMessage({ ...params, sender: currentProfile });
        return true;
      } catch (err) {
        showToast(friendlyError(err));
        return false;
      } finally {
        setIsSubmitting(false);
      }
    },
    [currentProfile, showToast]
  );

  const sharePostToDirectChat = useCallback(
    async (targetUser: UserProfile, post: Post) => {
      const chatId = await openDirectChatWith(targetUser);
      if (!chatId) return null;
      const participants = [activeAccountId, targetUser.userId].sort();
      const ok = await sendDirectMessage({
        chatId,
        participantIds: participants,
        text: '',
        imageData: post.imageData || undefined,
        sharedPostId: post.id,
        sharedPostAuthor: post.authorName || post.authorUsername,
        sharedPostCaption: post.caption,
        sharedPostMediaType: post.mediaType || 'PHOTO',
      });
      if (ok) {
        showToast(`تمت المشاركة مع ${targetUser.displayName}`);
        return chatId;
      }
      return null;
    },
    [openDirectChatWith, activeAccountId, sendDirectMessage, showToast]
  );

  const markFlameViewed = useCallback(async (chatId: string, messageId: string) => {
    try {
      await repo.markDirectFlameViewed(chatId, messageId);
    } catch (err) {
      console.error(err);
    }
  }, []);

  const toggleDirectMessageReaction = useCallback(
    async (
      chatId: string,
      messageId: string,
      currentReactions: Record<string, string>,
      emoji: string
    ) => {
      try {
        await repo.toggleDirectMessageReaction(chatId, messageId, currentReactions, emoji);
      } catch (err) {
        showToast(friendlyError(err));
      }
    },
    [showToast]
  );

  const deleteDirectMessage = useCallback(
    async (chatId: string, messageId: string) => {
      try {
        await repo.deleteDirectMessage(chatId, messageId);
        showToast('تم إلغاء إرسال الرسالة');
      } catch (err) {
        showToast(friendlyError(err));
      }
    },
    [showToast]
  );

  const createGroup = useCallback(
    async (params: { name: string; photoUrl?: string | null; memberIds: string[] }) => {
      setIsSubmitting(true);
      try {
        const id = await repo.createGroupChat({ admin: currentProfile, ...params });
        showToast('تم إنشاء المجموعة الخاصة');
        return id;
      } catch (err) {
        showToast(friendlyError(err));
        return null;
      } finally {
        setIsSubmitting(false);
      }
    },
    [currentProfile, showToast]
  );

  const updateGroupInfo = useCallback(
    async (params: {
      groupId: string;
      name: string;
      photoUrl?: string | null;
      updatePhoto?: boolean;
    }) => {
      setIsSubmitting(true);
      try {
        await repo.updateGroupInfo(params);
        showToast('تم تحديث بيانات المجموعة');
      } catch (err) {
        showToast(friendlyError(err));
      } finally {
        setIsSubmitting(false);
      }
    },
    [showToast]
  );

  const updateGroupMembers = useCallback(
    async (groupId: string, memberIds: string[]) => {
      setIsSubmitting(true);
      try {
        await repo.updateGroupMembers(groupId, activeAccountId, memberIds);
        showToast('تم تحديث أعضاء المجموعة');
        return true;
      } catch (err) {
        showToast(friendlyError(err));
        return false;
      } finally {
        setIsSubmitting(false);
      }
    },
    [activeAccountId, showToast]
  );

  const sendGroupMessage = useCallback(
    async (params: Parameters<SocialContextValue['sendGroupMessage']>[0]) => {
      setIsSubmitting(true);
      try {
        await repo.sendGroupMessage({ ...params, sender: currentProfile });
        return true;
      } catch (err) {
        showToast(friendlyError(err));
        return false;
      } finally {
        setIsSubmitting(false);
      }
    },
    [currentProfile, showToast]
  );

  const sharePostToGroup = useCallback(
    async (group: GroupChat, post: Post) => {
      const ok = await sendGroupMessage({
        groupId: group.id,
        memberIds: group.memberIds,
        text: '',
        imageData: post.imageData || undefined,
        sharedPostId: post.id,
        sharedPostAuthor: post.authorName || post.authorUsername,
        sharedPostCaption: post.caption,
        sharedPostMediaType: post.mediaType || 'PHOTO',
      });
      if (ok) showToast(`تمت المشاركة في مجموعة ${group.name}`);
      return ok;
    },
    [sendGroupMessage, showToast]
  );

  const markGroupFlameViewed = useCallback(async (groupId: string, messageId: string) => {
    try {
      await repo.markGroupFlameViewed(groupId, messageId);
    } catch (err) {
      console.error(err);
    }
  }, []);

  const toggleGroupMessageReaction = useCallback(
    async (
      groupId: string,
      messageId: string,
      currentReactions: Record<string, string>,
      emoji: string
    ) => {
      try {
        await repo.toggleGroupMessageReaction(groupId, messageId, currentReactions, emoji);
      } catch (err) {
        showToast(friendlyError(err));
      }
    },
    [showToast]
  );

  const deleteGroupMessage = useCallback(
    async (groupId: string, messageId: string) => {
      try {
        await repo.deleteGroupMessage(groupId, messageId);
        showToast('تم إلغاء إرسال الرسالة');
      } catch (err) {
        showToast(friendlyError(err));
      }
    },
    [showToast]
  );

  const createRoom = useCallback(
    async (title: string, description: string, accentHex: string) => {
      setIsSubmitting(true);
      try {
        const id = await repo.createRoom({ title, description, accentHex });
        showToast('تم إنشاء غرفة النقاش');
        return id;
      } catch (err) {
        showToast(friendlyError(err));
        return null;
      } finally {
        setIsSubmitting(false);
      }
    },
    [showToast]
  );

  const sendRoomMessage = useCallback(
    async (roomId: string, text: string) => {
      setIsSubmitting(true);
      try {
        await repo.sendRoomMessage(roomId, currentProfile, text);
        return true;
      } catch (err) {
        showToast(friendlyError(err));
        return false;
      } finally {
        setIsSubmitting(false);
      }
    },
    [currentProfile, showToast]
  );

  const startLiveStream = useCallback(
    async (title: string) => {
      setIsSubmitting(true);
      try {
        return await repo.startLiveStream(currentProfile, title);
      } catch (err) {
        showToast(friendlyError(err));
        return null;
      } finally {
        setIsSubmitting(false);
      }
    },
    [currentProfile, showToast]
  );

  const addLiveComment = useCallback(
    async (streamId: string, text: string) => {
      try {
        await repo.addLiveComment(streamId, currentProfile, text);
        return true;
      } catch (err) {
        showToast(friendlyError(err));
        return false;
      }
    },
    [currentProfile, showToast]
  );

  const unlockDeveloperMode = useCallback(
    async (passcode: string) => {
      setIsSubmitting(true);
      try {
        await repo.unlockDeveloperMode(passcode);
        showToast('تم فتح قسم المطور بنجاح');
        return { ok: true };
      } catch {
        return { ok: false, error: 'كلمة مرور قسم المطور غير صحيحة' };
      } finally {
        setIsSubmitting(false);
      }
    },
    [showToast]
  );

  const setUserVerified = useCallback(
    async (targetUserId: string, verified: boolean, verifiedColor?: string | null) => {
      try {
        await repo.setUserVerified(targetUserId, verified, verifiedColor);
        showToast(verified ? 'تم توثيق الحساب' : 'تم إلغاء التوثيق');
      } catch (err) {
        showToast(friendlyError(err));
      }
    },
    [showToast]
  );

  const setUserBanned = useCallback(
    async (targetUserId: string, banned: boolean) => {
      try {
        await repo.setUserBanned(targetUserId, banned);
        showToast(banned ? 'تم حظر الحساب من التطبيق' : 'تم رفع الحظر عن الحساب');
      } catch (err) {
        showToast(friendlyError(err));
      }
    },
    [showToast]
  );

  const setUserPlus = useCallback(
    async (targetUserId: string, plus: boolean) => {
      try {
        await repo.setUserPlus(targetUserId, plus);
        showToast(plus ? 'تم تفعيل Plus للحساب' : 'تم إلغاء Plus عن الحساب');
      } catch (err) {
        showToast(friendlyError(err));
      }
    },
    [showToast]
  );

  const setAppIcon = useCallback(
    async (iconKey: string): Promise<boolean> => {
      try {
        await repo.setAppIcon(iconKey);
        applyAppIcon(iconKey);
        showToast('تم تغيير أيقونة التطبيق');
        return true;
      } catch (err) {
        showToast(friendlyError(err));
        return false;
      }
    },
    [showToast]
  );

  const publishAppVersionConfig = useCallback(
    async (params: {
      minVersionCode: number;
      latestVersionCode: number;
      latestVersionName: string;
      updateUrl?: string;
      message?: string;
    }): Promise<boolean> => {
      try {
        await repo.publishAppVersionConfig(params);
        showToast('تم إطلاق التحديث وإلزام الإصدارات القديمة بالتحديث');
        return true;
      } catch (err) {
        showToast(friendlyError(err));
        return false;
      }
    },
    [showToast]
  );

  const setUserWalletBalance = useCallback(
    async (targetUserId: string, nextBalance: number) => {
      try {
        await repo.setUserWalletBalance(targetUserId, nextBalance);
        showToast('تم تحديث رصيد المحفظة بنجاح');
      } catch (err) {
        showToast(friendlyError(err));
      }
    },
    [showToast]
  );

  const syncWalletEarnings = useCallback(async (gainDollars: number): Promise<number> => {
    try {
      return await repo.syncWalletEarnings(gainDollars);
    } catch {
      return 0;
    }
  }, []);

  const purchasePlusWithWallet = useCallback(
    async (plan: '1h' | '1w'): Promise<boolean> => {
      try {
        await repo.purchasePlusWithWallet(plan);
        showToast(
          plan === '1h'
            ? 'تم تفعيل ميزات Plus لمدة ساعة بنجاح!'
            : 'تم تفعيل ميزات Plus لمدة أسبوع بنجاح!'
        );
        return true;
      } catch (err) {
        showToast(friendlyError(err));
        return false;
      }
    },
    [showToast]
  );

  const hasPlusAccess = isUserPlusActive(personalProfile, isDeveloper);

  // تطبيق أيقونة Plus المحفوظة في البروفايل عند تسجيل الدخول،
  // والرجوع للأصلية إذا لم يكن عند المستخدم Plus (المطور يملك صلاحية Plus تلقائياً).
  useEffect(() => {
    if (!personalProfile.userId) return;
    applyAppIcon(hasPlusAccess ? personalProfile.appIcon : 'default');
  }, [personalProfile.userId, hasPlusAccess, personalProfile.appIcon]);

  const value: SocialContextValue = {
    authReady,
    firebaseUser,
    personalUserId,
    activeAccountId,
    personalProfile,
    currentProfile,
    isDeveloper,
    hasPlusAccess,
    managedAccounts,
    actingAccountBanner,
    verifiedUserIds,
    verifiedBadgeColors,
    usersState,
    postsState,
    storiesState,
    likedPostIds,
    likedStoryIds,
    savedPostIds,
    followingIds,
    followerIds,
    notes,
    blockedByMeIds,
    blockedMeIds,
    activeLiveStreams,
    directChatsState,
    groupChatsState,
    roomsState,
    developerUsersState,
    loginEventsState,
    isSubmitting,
    actionMessage,
    clearActionMessage,
    showToast,
    signInWithGoogle,
    signOut,
    switchActingAccount,
    setPresenceOnline: repo.setPresenceOnline,
    updateProfile,
    updateProfilePhoto,
    createPost,
    deletePost,
    toggleLike,
    toggleSavePost,
    addComment,
    createStory,
    toggleStoryLike,
    deleteStory,
    toggleFollow,
    saveNote,
    deleteNote,
    blockUser,
    unblockUser,
    openDirectChatWith,
    sendDirectMessage,
    sharePostToDirectChat,
    markFlameViewed,
    toggleDirectMessageReaction,
    deleteDirectMessage,
    createGroup,
    updateGroupInfo,
    updateGroupMembers,
    sendGroupMessage,
    sharePostToGroup,
    markGroupFlameViewed,
    toggleGroupMessageReaction,
    deleteGroupMessage,
    createRoom,
    sendRoomMessage,
    startLiveStream,
    updateLivePreviewFrame: repo.updateLivePreviewFrame,
    endLiveStream: repo.endLiveStream,
    joinOrLeaveLiveViewer: repo.joinOrLeaveLiveViewer,
    sendLiveHeart: repo.sendLiveHeart,
    addLiveComment,
    unlockDeveloperMode,
    setUserVerified,
    setUserBanned,
    setUserPlus,
    setUserWalletBalance,
    syncWalletEarnings,
    purchasePlusWithWallet,
    setAppIcon,
    publishAppVersionConfig,
  };

  return <SocialContext.Provider value={value}>{children}</SocialContext.Provider>;
};

export function useSocial(): SocialContextValue {
  const ctx = useContext(SocialContext);
  if (!ctx) throw new Error('useSocial must be used within SocialProvider');
  return ctx;
}
