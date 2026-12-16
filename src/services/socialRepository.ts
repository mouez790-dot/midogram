import {
  collection,
  deleteDoc,
  deleteField,
  doc,
  getDoc,
  getDocs,
  increment,
  limit,
  onSnapshot,
  orderBy,
  query,
  runTransaction,
  serverTimestamp,
  setDoc,
  Timestamp,
  updateDoc,
  where,
  writeBatch,
  type Unsubscribe,
} from 'firebase/firestore';
import { signInWithPopup, signOut, type User } from 'firebase/auth';
import {
  auth,
  db,
  googleProvider,
  handleFirestoreError,
  logFirestoreStreamError,
  OperationType,
} from '../firebase';
import {
  OFFICIAL_ACCOUNTS_TEMPLATES,
  OFFICIAL_MANAGED_ACCOUNT_IDS,
  type ChatMessage,
  type Comment,
  type CommunityRoom,
  type DirectChat,
  type GroupChat,
  type GroupMessage,
  type LiveComment,
  type LiveStream,
  type LoginEvent,
  type Post,
  type PostMediaType,
  type RoomMessage,
  type Story,
  type UserNote,
  type UserProfile,
} from '../types/social';

function omitUndefined<T extends Record<string, unknown>>(obj: T): Record<string, unknown> {
  const out: Record<string, unknown> = {};
  for (const [k, v] of Object.entries(obj)) {
    if (v !== undefined && v !== null) {
      out[k] = v;
    }
  }
  return out;
}

function mapUserDoc(id: string, data: Record<string, unknown>): UserProfile {
  return {
    id,
    userId: (data.userId as string) || id,
    username: (data.username as string) || 'user',
    displayName: (data.displayName as string) || 'مستخدم',
    bio: (data.bio as string | undefined) ?? null,
    photoUrl: (data.photoUrl as string | undefined) ?? null,
    discoverable: Boolean(data.discoverable ?? true),
    verified: Boolean(data.verified ?? false),
    verifiedColor: (data.verifiedColor as string | undefined) ?? null,
    plus: Boolean(data.plus ?? false),
    plusActive: Boolean(data.plusActive ?? false),
    plusExpiresAt: typeof data.plusExpiresAt === 'number' ? data.plusExpiresAt : null,
    walletBalance:
      typeof data.walletBalance === 'number' && Number.isFinite(data.walletBalance)
        ? Math.max(0, Math.floor(data.walletBalance))
        : 0,
    walletClaimedAt: (data.walletClaimedAt as Timestamp | undefined) ?? null,
    appIcon: (data.appIcon as string | undefined) ?? null,
    banned: Boolean(data.banned ?? false),
    online: Boolean(data.online ?? false),
    preventChatScreenshots: Boolean(data.preventChatScreenshots ?? false),
    lastActiveAt: (data.lastActiveAt as Timestamp | undefined) ?? null,
    lastLoginAt: (data.lastLoginAt as Timestamp | undefined) ?? null,
    createdAt: (data.createdAt as Timestamp | undefined) ?? null,
    updatedAt: (data.updatedAt as Timestamp | undefined) ?? null,
  };
}

function mapPostDoc(id: string, data: Record<string, unknown>): Post {
  return {
    id,
    authorId: (data.authorId as string) || '',
    authorName: (data.authorName as string) || 'مستخدم',
    authorUsername: (data.authorUsername as string) || 'user',
    authorPhotoUrl: (data.authorPhotoUrl as string | undefined) ?? null,
    caption: (data.caption as string) || '',
    imageData: (data.imageData as string | undefined) ?? null,
    videoData: (data.videoData as string | undefined) ?? null,
    audioData: (data.audioData as string | undefined) ?? null,
    mediaType: (data.mediaType as PostMediaType) || 'PHOTO',
    accentHex: (data.accentHex as string | undefined) ?? null,
    likesCount: Number(data.likesCount ?? 0),
    commentsCount: Number(data.commentsCount ?? 0),
    visibility: (data.visibility as string) || 'PUBLIC',
    createdAt: (data.createdAt as Timestamp | undefined) ?? null,
    updatedAt: (data.updatedAt as Timestamp | undefined) ?? null,
  };
}

function mapCommentDoc(id: string, data: Record<string, unknown>): Comment {
  return {
    id,
    postId: (data.postId as string) || '',
    authorId: (data.authorId as string) || '',
    authorName: (data.authorName as string) || 'مستخدم',
    authorUsername: (data.authorUsername as string) || 'user',
    authorPhotoUrl: (data.authorPhotoUrl as string | undefined) ?? null,
    text: (data.text as string) || '',
    createdAt: (data.createdAt as Timestamp | undefined) ?? null,
  };
}

function mapStoryDoc(id: string, data: Record<string, unknown>): Story {
  return {
    id,
    authorId: (data.authorId as string) || '',
    authorName: (data.authorName as string) || 'مستخدم',
    authorUsername: (data.authorUsername as string) || 'user',
    authorPhotoUrl: (data.authorPhotoUrl as string | undefined) ?? null,
    caption: (data.caption as string) || '',
    imageData: (data.imageData as string | undefined) ?? null,
    likesCount: Number(data.likesCount ?? 0),
    accentHex: (data.accentHex as string) || '#DD2A7B',
    visibility: (data.visibility as string) || 'PUBLIC',
    createdAt: (data.createdAt as Timestamp | undefined) ?? null,
  };
}

function mapDirectChatDoc(id: string, data: Record<string, unknown>): DirectChat {
  return {
    id,
    participantIds: Array.isArray(data.participantIds) ? (data.participantIds as string[]) : [],
    participantNames: (data.participantNames as Record<string, string>) || {},
    participantPhotos: (data.participantPhotos as Record<string, string>) || {},
    lastMessage: (data.lastMessage as string) || '',
    lastSenderId: (data.lastSenderId as string) || '',
    createdAt: (data.createdAt as Timestamp | undefined) ?? null,
    updatedAt: (data.updatedAt as Timestamp | undefined) ?? null,
  };
}

function mapChatMessageDoc(id: string, data: Record<string, unknown>): ChatMessage {
  return {
    id,
    chatId: (data.chatId as string) || '',
    participantIds: Array.isArray(data.participantIds) ? (data.participantIds as string[]) : [],
    senderId: (data.senderId as string) || '',
    senderName: (data.senderName as string) || 'مستخدم',
    text: (data.text as string) || '',
    imageData: (data.imageData as string | undefined) ?? null,
    audioData: (data.audioData as string | undefined) ?? null,
    audioDurationSec: data.audioDurationSec != null ? Number(data.audioDurationSec) : null,
    sharedPostId: (data.sharedPostId as string | undefined) ?? null,
    sharedPostAuthor: (data.sharedPostAuthor as string | undefined) ?? null,
    sharedPostCaption: (data.sharedPostCaption as string | undefined) ?? null,
    sharedPostMediaType: (data.sharedPostMediaType as string | undefined) ?? null,
    flameOnce: Boolean(data.flameOnce ?? false),
    flameViewed: Boolean(data.flameViewed ?? false),
    replyToMessageId: (data.replyToMessageId as string | undefined) ?? null,
    replyToSenderName: (data.replyToSenderName as string | undefined) ?? null,
    replyToPreview: (data.replyToPreview as string | undefined) ?? null,
    reactions: (data.reactions as Record<string, string>) || {},
    createdAt: (data.createdAt as Timestamp | undefined) ?? null,
  };
}

function mapGroupDoc(id: string, data: Record<string, unknown>): GroupChat {
  return {
    id,
    name: (data.name as string) || 'مجموعة',
    photoUrl: (data.photoUrl as string | undefined) ?? null,
    adminId: (data.adminId as string) || '',
    memberIds: Array.isArray(data.memberIds) ? (data.memberIds as string[]) : [],
    lastMessage: (data.lastMessage as string) || '',
    lastSenderId: (data.lastSenderId as string) || '',
    createdAt: (data.createdAt as Timestamp | undefined) ?? null,
    updatedAt: (data.updatedAt as Timestamp | undefined) ?? null,
  };
}

function mapGroupMessageDoc(id: string, data: Record<string, unknown>): GroupMessage {
  return {
    id,
    groupId: (data.groupId as string) || '',
    memberIds: Array.isArray(data.memberIds) ? (data.memberIds as string[]) : [],
    senderId: (data.senderId as string) || '',
    senderName: (data.senderName as string) || 'مستخدم',
    senderPhotoUrl: (data.senderPhotoUrl as string | undefined) ?? null,
    text: (data.text as string) || '',
    imageData: (data.imageData as string | undefined) ?? null,
    audioData: (data.audioData as string | undefined) ?? null,
    audioDurationSec: data.audioDurationSec != null ? Number(data.audioDurationSec) : null,
    sharedPostId: (data.sharedPostId as string | undefined) ?? null,
    sharedPostAuthor: (data.sharedPostAuthor as string | undefined) ?? null,
    sharedPostCaption: (data.sharedPostCaption as string | undefined) ?? null,
    sharedPostMediaType: (data.sharedPostMediaType as string | undefined) ?? null,
    flameOnce: Boolean(data.flameOnce ?? false),
    flameViewed: Boolean(data.flameViewed ?? false),
    replyToMessageId: (data.replyToMessageId as string | undefined) ?? null,
    replyToSenderName: (data.replyToSenderName as string | undefined) ?? null,
    replyToPreview: (data.replyToPreview as string | undefined) ?? null,
    reactions: (data.reactions as Record<string, string>) || {},
    createdAt: (data.createdAt as Timestamp | undefined) ?? null,
  };
}

function mapRoomDoc(id: string, data: Record<string, unknown>): CommunityRoom {
  return {
    id,
    title: (data.title as string) || '',
    description: (data.description as string) || '',
    creatorId: (data.creatorId as string) || '',
    accentHex: (data.accentHex as string) || '#0095F6',
    lastMessage: (data.lastMessage as string | undefined) ?? null,
    visibility: (data.visibility as string) || 'PUBLIC',
    createdAt: (data.createdAt as Timestamp | undefined) ?? null,
    updatedAt: (data.updatedAt as Timestamp | undefined) ?? null,
  };
}

function mapRoomMessageDoc(id: string, data: Record<string, unknown>): RoomMessage {
  return {
    id,
    roomId: (data.roomId as string) || '',
    senderId: (data.senderId as string) || '',
    senderName: (data.senderName as string) || 'مستخدم',
    senderUsername: (data.senderUsername as string) || 'user',
    senderPhotoUrl: (data.senderPhotoUrl as string | undefined) ?? null,
    text: (data.text as string) || '',
    createdAt: (data.createdAt as Timestamp | undefined) ?? null,
  };
}

function mapNoteDoc(id: string, data: Record<string, unknown>): UserNote {
  return {
    id,
    userId: (data.userId as string) || id,
    username: (data.username as string) || 'user',
    displayName: (data.displayName as string) || 'مستخدم',
    photoUrl: (data.photoUrl as string | undefined) ?? null,
    text: (data.text as string) || '',
    mood: (data.mood as string | undefined) ?? null,
    visibility: (data.visibility as string) || 'PUBLIC',
    createdAt: (data.createdAt as Timestamp | undefined) ?? null,
    updatedAt: (data.updatedAt as Timestamp | undefined) ?? null,
  };
}

/**
 * إغلاق البث تلقائيًا إذا غادر المضيف التطبيق دون إنهائه:
 * - المضيف يرسل نبض حضور (heartbeat) كل 15 ثانية أثناء البث.
 * - إذا انقطع النبض أكثر من 60 ثانية يُعتبر البث منتهيًا: يُخفى من
 *   القوائم عند المشاهدين، ويحاول أول عميل يلاحظ إغلاق المستند فعليًا.
 * (الإغلاق الفوري عند مغادرة الصفحة يتم في LiveBroadcasterScreen،
 *  وهذه المهلة هي شبكة الأمان عند قتل التطبيق أو انقطاع الشبكة.)
 */
export const LIVE_HEARTBEAT_INTERVAL_MS = 15_000;
export const LIVE_STALE_AFTER_MS = 60_000;

export function isLiveStreamStale(stream: LiveStream, nowMs: number = Date.now()): boolean {
  if (!stream.liveActive) return false;
  // بثوث قديمة بلا lastSeenAt: نرجع إلى updatedAt ثم startedAt.
  const lastSeenMs =
    stream.lastSeenAt?.toMillis() ??
    stream.updatedAt?.toMillis() ??
    stream.startedAt?.toMillis() ??
    null;
  if (lastSeenMs === null) return false;
  return nowMs - lastSeenMs > LIVE_STALE_AFTER_MS;
}

/** نسخة من البث كما يجب أن يراها المشاهدون (منتهٍ إذا انقطع نبض المضيف). */
function withStaleLiveClosed(stream: LiveStream): LiveStream {
  return isLiveStreamStale(stream) ? { ...stream, liveActive: false } : stream;
}

const staleLiveCloseAttempts = new Set<string>();

/**
 * محاولة إغلاق مستند بث انقطع نبض مضيفه. قواعد Firestore تسمح لأي
 * مستخدم مسجّل بإغلاق بث تجاوزت مهلة النبض فقط. الفشل صامت لأن
 * التصفية عند العرض تخفي البث على أي حال.
 */
function closeStaleLiveStream(stream: LiveStream): void {
  if (!auth.currentUser || staleLiveCloseAttempts.has(stream.id)) return;
  staleLiveCloseAttempts.add(stream.id);
  updateDoc(doc(db, 'liveStreams', stream.id), {
    liveActive: false,
    endedAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  }).catch(() => {
    // قد يكون مضيف/عميل آخر أغلقه قبلنا، أو القواعد لم تُنشر بعد.
  });
}

function mapLiveStreamDoc(id: string, data: Record<string, unknown>): LiveStream {
  return {
    id,
    hostId: (data.hostId as string) || '',
    hostName: (data.hostName as string) || 'مستخدم',
    hostUsername: (data.hostUsername as string) || 'user',
    hostPhotoUrl: (data.hostPhotoUrl as string | undefined) ?? null,
    hostVerified: Boolean(data.hostVerified ?? false),
    hostVerifiedColor: (data.hostVerifiedColor as string | undefined) ?? null,
    title: (data.title as string) || 'بث مباشر',
    previewFrame: (data.previewFrame as string | undefined) ?? null,
    liveActive: Boolean(data.liveActive ?? false),
    viewerCount: Number(data.viewerCount ?? 0),
    heartsCount: Number(data.heartsCount ?? 0),
    startedAt: (data.startedAt as Timestamp | undefined) ?? null,
    updatedAt: (data.updatedAt as Timestamp | undefined) ?? null,
    lastSeenAt: (data.lastSeenAt as Timestamp | undefined) ?? null,
    endedAt: (data.endedAt as Timestamp | undefined) ?? null,
  };
}

function mapLiveCommentDoc(id: string, data: Record<string, unknown>): LiveComment {
  return {
    id,
    streamId: (data.streamId as string) || '',
    authorId: (data.authorId as string) || '',
    authorName: (data.authorName as string) || 'مستخدم',
    authorUsername: (data.authorUsername as string) || 'user',
    authorPhotoUrl: (data.authorPhotoUrl as string | undefined) ?? null,
    text: (data.text as string) || '',
    createdAt: (data.createdAt as Timestamp | undefined) ?? null,
  };
}

function requireUid(): string {
  const uid = auth.currentUser?.uid;
  if (!uid) throw new Error('يجب تسجيل الدخول للمتابعة');
  return uid;
}

export async function signInWithGooglePopup(): Promise<User> {
  const result = await signInWithPopup(auth, googleProvider);
  return result.user;
}

export async function signOutAccount(): Promise<void> {
  await setPresenceOnline(false);
  await signOut(auth);
}

export function directChatIdFor(uidA: string, uidB: string): string {
  return [uidA, uidB].sort().join('_');
}

function sanitizeUsername(raw: string, fallbackUid: string): string {
  const cleaned = raw
    .trim()
    .toLowerCase()
    .replace(/[^a-z0-9_.]/g, '')
    .slice(0, 24);
  if (cleaned.length >= 2) return cleaned;
  return `user_${fallbackUid.slice(0, 6)}`;
}

export async function ensureCurrentUserProfile(user: User): Promise<UserProfile> {
  const path = `users/${user.uid}`;
  try {
    const userRef = doc(db, 'users', user.uid);
    const snap = await getDoc(userRef);

    if (!snap.exists()) {
      const displayName = (user.displayName || user.email?.split('@')[0] || 'مستخدم midogram')
        .trim()
        .slice(0, 50) || 'مستخدم midogram';
      const emailPrefix = user.email?.split('@')[0] || displayName;
      const username = sanitizeUsername(emailPrefix, user.uid);
      const photoUrl = user.photoURL?.slice(0, 120_000) || undefined;

      const payload = omitUndefined({
        userId: user.uid,
        username,
        displayName,
        bio: 'أهلاً بكم في حسابي على midogram ✨',
        photoUrl,
        discoverable: true,
        verified: false,
        banned: false,
        online: true,
        preventChatScreenshots: false,
        lastActiveAt: serverTimestamp(),
        lastLoginAt: serverTimestamp(),
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
      await setDoc(userRef, payload);

      try {
        await setDoc(
          doc(collection(db, 'loginEvents')),
          omitUndefined({
            userId: user.uid,
            username,
            displayName,
            photoUrl,
            createdAt: serverTimestamp(),
          })
        );
      } catch {
        // non-fatal
      }

      const fresh = await getDoc(userRef);
      return mapUserDoc(fresh.id, fresh.data() || {});
    }

    const existing = mapUserDoc(snap.id, snap.data() || {});
    try {
      await updateDoc(userRef, {
        online: true,
        lastActiveAt: serverTimestamp(),
        lastLoginAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
    } catch {
      // ignore non-critical update failure
    }

    try {
      await setDoc(
        doc(collection(db, 'loginEvents')),
        omitUndefined({
          userId: user.uid,
          username: existing.username.slice(0, 30) || 'user',
          displayName: existing.displayName.slice(0, 50) || 'مستخدم',
          photoUrl: existing.photoUrl?.slice(0, 120_000) || undefined,
          createdAt: serverTimestamp(),
        })
      );
    } catch {
      // non-fatal
    }

    return existing;
  } catch (err) {
    handleFirestoreError(err, OperationType.WRITE, path);
  }
}

export async function ensureManagedAccountsExist(): Promise<void> {
  try {
    requireUid();
    for (const template of OFFICIAL_ACCOUNTS_TEMPLATES) {
      const ref = doc(db, 'users', template.userId);
      const snap = await getDoc(ref);
      if (!snap.exists()) {
        await setDoc(ref, {
          userId: template.userId,
          username: template.username,
          displayName: template.displayName,
          bio: template.bio,
          discoverable: true,
          verified: true,
          verifiedColor: template.verifiedColor,
          banned: false,
          online: true,
          preventChatScreenshots: false,
          lastActiveAt: serverTimestamp(),
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
      }
    }
  } catch {
    // non-fatal
  }
}

export async function setPresenceOnline(online: boolean): Promise<void> {
  const uid = auth.currentUser?.uid;
  if (!uid) return;
  try {
    await updateDoc(doc(db, 'users', uid), {
      online,
      lastActiveAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  } catch {
    // ignore background presence errors
  }
}

export function observeProfileById(
  userId: string,
  onData: (profile: UserProfile | null) => void,
  onError?: (err: unknown) => void
): Unsubscribe {
  const path = `users/${userId}`;
  return onSnapshot(
    doc(db, 'users', userId),
    (snap) => {
      onData(snap.exists() ? mapUserDoc(snap.id, snap.data()) : null);
    },
    (err) => {
      logFirestoreStreamError(err, OperationType.GET, path);
      onError?.(err);
    }
  );
}

export function observeDiscoverableUsers(
  onData: (users: UserProfile[]) => void,
  onError?: (msg: string) => void
): Unsubscribe {
  const q = query(collection(db, 'users'), where('discoverable', '==', true), limit(150));
  return onSnapshot(
    q,
    (snap) => {
      const items = snap.docs
        .map((d) => mapUserDoc(d.id, d.data()))
        .sort((a, b) => a.displayName.localeCompare(b.displayName, 'ar'));
      onData(items);
    },
    (err) => {
      logFirestoreStreamError(err, OperationType.LIST, 'users');
      onError?.('تعذر تحميل قائمة المستخدمين');
    }
  );
}

export function observeVerifiedUsers(onData: (users: UserProfile[]) => void): Unsubscribe {
  const q = query(collection(db, 'users'), where('verified', '==', true), limit(150));
  return onSnapshot(
    q,
    (snap) => {
      onData(snap.docs.map((d) => mapUserDoc(d.id, d.data())));
    },
    (err) => {
      logFirestoreStreamError(err, OperationType.LIST, 'users');
    }
  );
}

export function observeDeveloperStatus(
  userId: string,
  onData: (isDev: boolean) => void
): Unsubscribe {
  return onSnapshot(
    doc(db, 'developers', userId),
    (snap) => onData(snap.exists()),
    (err) => logFirestoreStreamError(err, OperationType.GET, `developers/${userId}`)
  );
}

export async function unlockDeveloperMode(passcode: string): Promise<void> {
  const uid = requireUid();
  const path = `developers/${uid}`;
  try {
    await setDoc(doc(db, 'developers', uid), {
      userId: uid,
      passcode: passcode.trim(),
      createdAt: serverTimestamp(),
    });
  } catch (err) {
    handleFirestoreError(err, OperationType.WRITE, path);
  }
}

export function observeAllUsersForDeveloper(
  onData: (users: UserProfile[]) => void,
  onError?: (msg: string) => void
): Unsubscribe {
  const q = query(collection(db, 'users'), limit(200));
  return onSnapshot(
    q,
    (snap) => {
      const list = snap.docs
        .map((d) => mapUserDoc(d.id, d.data()))
        .sort((a, b) => Number(b.online) - Number(a.online) || (b.lastLoginAt?.toMillis() ?? 0) - (a.lastLoginAt?.toMillis() ?? 0));
      onData(list);
    },
    (err) => {
      logFirestoreStreamError(err, OperationType.LIST, 'users');
      onError?.('تعذر تحميل جميع المستخدمين');
    }
  );
}

export function observeLoginEvents(
  onData: (events: LoginEvent[]) => void,
  onError?: (msg: string) => void
): Unsubscribe {
  const q = query(collection(db, 'loginEvents'), orderBy('createdAt', 'desc'), limit(100));
  return onSnapshot(
    q,
    (snap) => {
      const items: LoginEvent[] = snap.docs.map((d) => {
        const data = d.data();
        return {
          id: d.id,
          userId: (data.userId as string) || '',
          username: (data.username as string) || 'user',
          displayName: (data.displayName as string) || 'مستخدم',
          photoUrl: (data.photoUrl as string | undefined) ?? null,
          createdAt: (data.createdAt as Timestamp | undefined) ?? null,
        };
      });
      onData(items);
    },
    (err) => {
      logFirestoreStreamError(err, OperationType.LIST, 'loginEvents');
      onError?.('تعذر تحميل سجل الدخول');
    }
  );
}

export async function setUserVerified(
  targetUserId: string,
  verified: boolean,
  verifiedColor?: string | null
): Promise<void> {
  requireUid();
  const path = `users/${targetUserId}`;
  try {
    const cleanColor = verifiedColor?.trim().toUpperCase();
    await updateDoc(doc(db, 'users', targetUserId), {
      verified,
      verifiedColor: verified && cleanColor ? cleanColor : deleteField(),
      updatedAt: serverTimestamp(),
    });
  } catch (err) {
    handleFirestoreError(err, OperationType.UPDATE, path);
  }
}

export async function setUserPlus(targetUserId: string, plus: boolean): Promise<void> {
  requireUid();
  const path = `users/${targetUserId}`;
  try {
    await updateDoc(doc(db, 'users', targetUserId), {
      plus,
      updatedAt: serverTimestamp(),
    });
  } catch (err) {
    handleFirestoreError(err, OperationType.UPDATE, path);
  }
}

/** حفظ أيقونة التطبيق المختارة — القواعد تسمح بها لأصحاب Plus فقط. */
export async function setAppIcon(iconKey: string): Promise<void> {
  const uid = requireUid();
  const path = `users/${uid}`;
  try {
    await updateDoc(doc(db, 'users', uid), {
      appIcon: iconKey.slice(0, 24),
      updatedAt: serverTimestamp(),
    });
  } catch (err) {
    handleFirestoreError(err, OperationType.UPDATE, path);
  }
}

export async function setUserBanned(targetUserId: string, banned: boolean): Promise<void> {
  requireUid();
  const path = `users/${targetUserId}`;
  try {
    await updateDoc(doc(db, 'users', targetUserId), {
      banned,
      updatedAt: serverTimestamp(),
    });
  } catch (err) {
    handleFirestoreError(err, OperationType.UPDATE, path);
  }
}

/** تعديل رصيد المحفظة لأي مستخدم — مسموح للمطور فقط. */
export async function setUserWalletBalance(targetUserId: string, nextBalance: number): Promise<void> {
  requireUid();
  const path = `users/${targetUserId}`;
  try {
    const cleanBalance = Math.max(0, Math.floor(nextBalance));
    await updateDoc(doc(db, 'users', targetUserId), {
      walletBalance: cleanBalance,
      updatedAt: serverTimestamp(),
    });
  } catch (err) {
    handleFirestoreError(err, OperationType.UPDATE, path);
  }
}

/** تهيئة أو حفظ أرباح عداد المحفظة ($1 في كل ثانية) بشكل متوافق مع قواعد الأمان. */
export async function syncWalletEarnings(gainDollars: number): Promise<number> {
  const uid = requireUid();
  const path = `users/${uid}`;
  try {
    const cleanGain = Math.max(0, Math.min(60, Math.floor(gainDollars)));
    const nextBalance = await runTransaction(db, async (tx) => {
      const userRef = doc(db, 'users', uid);
      const snap = await tx.get(userRef);
      if (!snap.exists()) return 0;
      const data = snap.data() as Record<string, unknown>;
      const currentBalance =
        typeof data.walletBalance === 'number' && Number.isFinite(data.walletBalance)
          ? Math.max(0, Math.floor(data.walletBalance))
          : 0;
      const hasClaimedAt = Boolean(data.walletClaimedAt);
      const added = hasClaimedAt ? cleanGain : 0;
      const updated = currentBalance + added;
      tx.update(userRef, {
        walletBalance: updated,
        walletClaimedAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
      return updated;
    });
    return nextBalance;
  } catch (err) {
    handleFirestoreError(err, OperationType.UPDATE, path);
  }
}

/** شراء اشتراك Plus مؤقت من رصيد المحفظة: 1 ساعة بـ 100$ أو أسبوع بـ 1000$. */
export async function purchasePlusWithWallet(plan: '1h' | '1w'): Promise<number> {
  const uid = requireUid();
  const path = `users/${uid}`;
  const cost = plan === '1h' ? 100 : 1000;
  const durationMs = plan === '1h' ? 3_600_000 : 604_800_000;
  try {
    const expiresAt = await runTransaction(db, async (tx) => {
      const userRef = doc(db, 'users', uid);
      const snap = await tx.get(userRef);
      if (!snap.exists()) {
        throw new Error('لم يتم العثور على الحساب.');
      }
      const data = snap.data() as Record<string, unknown>;
      const currentBalance =
        typeof data.walletBalance === 'number' && Number.isFinite(data.walletBalance)
          ? Math.max(0, Math.floor(data.walletBalance))
          : 0;
      if (currentBalance < cost) {
        throw new Error(`رصيدك غير كافٍ. تحتاج إلى ${cost}$ لشراء هذه الباقة.`);
      }
      const now = Date.now();
      const existingExp =
        data.plusActive === true &&
        typeof data.plusExpiresAt === 'number' &&
        data.plusExpiresAt > now
          ? data.plusExpiresAt
          : now;
      const nextExpiresAt = existingExp + durationMs;
      tx.update(userRef, {
        walletBalance: currentBalance - cost,
        plusActive: true,
        plusExpiresAt: nextExpiresAt,
        updatedAt: serverTimestamp(),
      });
      return nextExpiresAt;
    });
    return expiresAt;
  } catch (err) {
    handleFirestoreError(err, OperationType.UPDATE, path);
  }
}

export async function publishAppVersionConfig(params: {
  minVersionCode: number;
  latestVersionCode: number;
  latestVersionName: string;
  updateUrl?: string;
  message?: string;
}): Promise<void> {
  requireUid();
  const path = 'appConfig/version';
  try {
    const cleanMin = Math.max(1, Math.floor(params.minVersionCode));
    const cleanLatest = Math.max(cleanMin, Math.floor(params.latestVersionCode));
    const cleanName = params.latestVersionName.trim().slice(0, 32);
    const cleanUrl = (params.updateUrl || '').trim().slice(0, 500);
    const cleanMsg = (params.message || '').trim().slice(0, 300);
    await setDoc(doc(db, 'appConfig', 'version'), {
      minVersionCode: cleanMin,
      latestVersionCode: cleanLatest,
      latestVersionName: cleanName,
      updateUrl: cleanUrl,
      ...(cleanMsg ? { message: cleanMsg } : {}),
      updatedAt: serverTimestamp(),
    });
  } catch (err) {
    handleFirestoreError(err, OperationType.WRITE, path);
  }
}

export async function updateProfile(params: {
  displayName: string;
  username: string;
  bio: string;
  discoverable?: boolean;
  photoUrl?: string | null;
  updatePhoto?: boolean;
  preventChatScreenshots?: boolean;
  actingUserId?: string;
}): Promise<void> {
  const signedInUid = requireUid();
  const targetUid = params.actingUserId || signedInUid;
  const path = `users/${targetUid}`;
  try {
    const cleanDisplay = params.displayName.trim().slice(0, 50);
    const cleanUsername = params.username
      .trim()
      .toLowerCase()
      .replace(/[^a-z0-9_.]/g, '')
      .slice(0, 30);
    if (!cleanDisplay) throw new Error('الاسم لا يمكن أن يكون فارغاً');
    if (cleanUsername.length < 2) throw new Error('اسم المستخدم يجب أن يكون حرفين على الأقل (بالإنجليزية)');

    const updates: Record<string, unknown> = {
      displayName: cleanDisplay,
      username: cleanUsername,
      bio: params.bio.trim().slice(0, 200),
      updatedAt: serverTimestamp(),
    };
    if (params.discoverable !== undefined) updates.discoverable = params.discoverable;
    if (params.preventChatScreenshots !== undefined) {
      updates.preventChatScreenshots = params.preventChatScreenshots;
    }
    if (params.updatePhoto) {
      updates.photoUrl =
        params.photoUrl && params.photoUrl.trim().length > 0
          ? params.photoUrl.slice(0, 120_000)
          : deleteField();
    }
    await updateDoc(doc(db, 'users', targetUid), updates);
  } catch (err) {
    handleFirestoreError(err, OperationType.UPDATE, path);
  }
}

export async function updateProfilePhoto(
  photoUrl: string | null,
  actingUserId?: string
): Promise<void> {
  const signedInUid = requireUid();
  const targetUid = actingUserId || signedInUid;
  const path = `users/${targetUid}`;
  try {
    await updateDoc(doc(db, 'users', targetUid), {
      photoUrl:
        photoUrl && photoUrl.trim().length > 0 ? photoUrl.slice(0, 120_000) : deleteField(),
      updatedAt: serverTimestamp(),
    });
  } catch (err) {
    handleFirestoreError(err, OperationType.UPDATE, path);
  }
}

export function observePublicPosts(
  onData: (posts: Post[]) => void,
  onError?: (msg: string) => void
): Unsubscribe {
  const q = query(collection(db, 'posts'), where('visibility', '==', 'PUBLIC'), limit(120));
  return onSnapshot(
    q,
    (snap) => {
      const items = snap.docs
        .map((d) => mapPostDoc(d.id, d.data()))
        .sort((a, b) => (b.createdAt?.toMillis() ?? 0) - (a.createdAt?.toMillis() ?? 0));
      onData(items);
    },
    (err) => {
      logFirestoreStreamError(err, OperationType.LIST, 'posts');
      onError?.('تعذر تحميل المنشورات');
    }
  );
}

export function observeLikedPostIds(onData: (ids: Set<string>) => void): Unsubscribe {
  const uid = auth.currentUser?.uid;
  if (!uid) return () => {};
  return onSnapshot(
    query(collection(db, 'users', uid, 'likedPosts'), limit(300)),
    (snap) => onData(new Set(snap.docs.map((d) => d.id))),
    (err) => logFirestoreStreamError(err, OperationType.LIST, `users/${uid}/likedPosts`)
  );
}

export function observeSavedPostIds(onData: (ids: Set<string>) => void): Unsubscribe {
  const uid = auth.currentUser?.uid;
  if (!uid) return () => {};
  return onSnapshot(
    query(collection(db, 'users', uid, 'savedPosts'), limit(300)),
    (snap) => onData(new Set(snap.docs.map((d) => d.id))),
    (err) => logFirestoreStreamError(err, OperationType.LIST, `users/${uid}/savedPosts`)
  );
}

export async function toggleSavePost(postId: string): Promise<void> {
  const uid = requireUid();
  const path = `users/${uid}/savedPosts/${postId}`;
  try {
    const ref = doc(db, 'users', uid, 'savedPosts', postId);
    const snap = await getDoc(ref);
    if (snap.exists()) {
      await deleteDoc(ref);
    } else {
      await setDoc(ref, { postId, createdAt: serverTimestamp() });
    }
  } catch (err) {
    handleFirestoreError(err, OperationType.WRITE, path);
  }
}

export async function createPost(params: {
  author: UserProfile;
  caption: string;
  imageData?: string | null;
  videoData?: string | null;
  audioData?: string | null;
  mediaType?: PostMediaType;
  accentHex?: string | null;
}): Promise<void> {
  const signedInUid = requireUid();
  const authorId = params.author.userId || signedInUid;
  const cleanCaption = params.caption.trim().slice(0, 500);
  const cleanImage = params.imageData?.trim() ? params.imageData.slice(0, 250_000) : undefined;
  const cleanVideo = params.videoData?.trim() ? params.videoData.slice(0, 920_000) : undefined;
  const cleanAudio = params.audioData?.trim() ? params.audioData.slice(0, 230_000) : undefined;

  if (!cleanCaption && !cleanImage && !cleanVideo) {
    throw new Error('أضف نصاً أو وسائط للمنشور');
  }

  const ref = doc(collection(db, 'posts'));
  const resolvedMediaType: PostMediaType =
    params.mediaType ||
    (cleanVideo ? 'VIDEO_REEL' : cleanImage && cleanAudio ? 'PHOTO_AUDIO' : cleanImage ? 'PHOTO' : 'TEXT');

  try {
    await setDoc(
      ref,
      omitUndefined({
        authorId,
        authorName: params.author.displayName.slice(0, 50) || 'مستخدم',
        authorUsername: params.author.username.slice(0, 30) || 'user',
        authorPhotoUrl: params.author.photoUrl?.slice(0, 120_000) || undefined,
        caption: cleanCaption,
        imageData: cleanImage,
        videoData: cleanVideo,
        audioData: cleanAudio,
        mediaType: resolvedMediaType,
        accentHex: params.accentHex?.slice(0, 12) || undefined,
        likesCount: 0,
        commentsCount: 0,
        visibility: 'PUBLIC',
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      })
    );
  } catch (err) {
    handleFirestoreError(err, OperationType.CREATE, ref.path);
  }
}

export async function deletePost(postId: string): Promise<void> {
  requireUid();
  const path = `posts/${postId}`;
  try {
    await deleteDoc(doc(db, 'posts', postId));
  } catch (err) {
    handleFirestoreError(err, OperationType.DELETE, path);
  }
}

export async function toggleLike(postId: string): Promise<void> {
  const uid = requireUid();
  const path = `posts/${postId}/likes/${uid}`;
  try {
    const postRef = doc(db, 'posts', postId);
    const likeRef = doc(db, 'posts', postId, 'likes', uid);
    const userLikedRef = doc(db, 'users', uid, 'likedPosts', postId);
    const likeSnap = await getDoc(likeRef);

    const batch = writeBatch(db);
    if (likeSnap.exists()) {
      batch.delete(likeRef);
      batch.delete(userLikedRef);
      batch.update(postRef, {
        likesCount: increment(-1),
        updatedAt: serverTimestamp(),
      });
    } else {
      batch.set(likeRef, { userId: uid, postId, createdAt: serverTimestamp() });
      batch.set(userLikedRef, { postId, createdAt: serverTimestamp() });
      batch.update(postRef, {
        likesCount: increment(1),
        updatedAt: serverTimestamp(),
      });
    }
    await batch.commit();
  } catch (err) {
    handleFirestoreError(err, OperationType.WRITE, path);
  }
}

export function observeComments(
  postId: string,
  onData: (comments: Comment[]) => void,
  onError?: (msg: string) => void
): Unsubscribe {
  const q = query(
    collection(db, 'posts', postId, 'comments'),
    where('postId', '==', postId),
    limit(150)
  );
  return onSnapshot(
    q,
    (snap) => {
      const items = snap.docs
        .map((d) => mapCommentDoc(d.id, d.data()))
        .sort((a, b) => (a.createdAt?.toMillis() ?? 0) - (b.createdAt?.toMillis() ?? 0));
      onData(items);
    },
    (err) => {
      logFirestoreStreamError(err, OperationType.LIST, `posts/${postId}/comments`);
      onError?.('تعذر تحميل التعليقات');
    }
  );
}

export async function addComment(postId: string, author: UserProfile, text: string): Promise<void> {
  const signedInUid = requireUid();
  const authorId = author.userId || signedInUid;
  const cleanText = text.trim().slice(0, 300);
  if (!cleanText) throw new Error('أدخل تعليقاً');

  const path = `posts/${postId}/comments`;
  try {
    const postRef = doc(db, 'posts', postId);
    const commentRef = doc(collection(db, 'posts', postId, 'comments'));
    const batch = writeBatch(db);
    batch.set(
      commentRef,
      omitUndefined({
        postId,
        authorId,
        authorName: author.displayName.slice(0, 50) || 'مستخدم',
        authorUsername: author.username.slice(0, 30) || 'user',
        authorPhotoUrl: author.photoUrl?.slice(0, 120_000) || undefined,
        text: cleanText,
        createdAt: serverTimestamp(),
      })
    );
    batch.update(postRef, {
      commentsCount: increment(1),
      updatedAt: serverTimestamp(),
    });
    await batch.commit();
  } catch (err) {
    handleFirestoreError(err, OperationType.CREATE, path);
  }
}

export function observeStories(
  onData: (stories: Story[]) => void,
  onError?: (msg: string) => void
): Unsubscribe {
  const q = query(collection(db, 'stories'), where('visibility', '==', 'PUBLIC'), limit(80));
  return onSnapshot(
    q,
    (snap) => {
      const cutoffMs = Date.now() - 24 * 60 * 60 * 1000;
      const items = snap.docs
        .map((d) => mapStoryDoc(d.id, d.data()))
        .filter((s) => !s.createdAt || s.createdAt.toMillis() >= cutoffMs)
        .sort((a, b) => (b.createdAt?.toMillis() ?? 0) - (a.createdAt?.toMillis() ?? 0));
      onData(items);
    },
    (err) => {
      logFirestoreStreamError(err, OperationType.LIST, 'stories');
      onError?.('تعذر تحميل القصص');
    }
  );
}

export function observeLikedStoryIds(onData: (ids: Set<string>) => void): Unsubscribe {
  const uid = auth.currentUser?.uid;
  if (!uid) return () => {};
  return onSnapshot(
    query(collection(db, 'users', uid, 'likedStories'), limit(200)),
    (snap) => onData(new Set(snap.docs.map((d) => d.id))),
    (err) => logFirestoreStreamError(err, OperationType.LIST, `users/${uid}/likedStories`)
  );
}

export async function createStory(params: {
  author: UserProfile;
  caption: string;
  imageData?: string | null;
  accentHex: string;
}): Promise<void> {
  const signedInUid = requireUid();
  const authorId = params.author.userId || signedInUid;
  const cleanCaption = params.caption.trim().slice(0, 150);
  const cleanImage = params.imageData?.trim() ? params.imageData.slice(0, 250_000) : undefined;
  if (!cleanCaption && !cleanImage) throw new Error('أضف صورة أو نصاً للقصة');

  const ref = doc(collection(db, 'stories'));
  try {
    await setDoc(
      ref,
      omitUndefined({
        authorId,
        authorName: params.author.displayName.slice(0, 50) || 'مستخدم',
        authorUsername: params.author.username.slice(0, 30) || 'user',
        authorPhotoUrl: params.author.photoUrl?.slice(0, 120_000) || undefined,
        caption: cleanCaption,
        imageData: cleanImage,
        accentHex: params.accentHex.slice(0, 12) || '#DD2A7B',
        likesCount: 0,
        visibility: 'PUBLIC',
        createdAt: serverTimestamp(),
      })
    );
  } catch (err) {
    handleFirestoreError(err, OperationType.CREATE, ref.path);
  }
}

export async function toggleStoryLike(storyId: string): Promise<void> {
  const uid = requireUid();
  const path = `stories/${storyId}/likes/${uid}`;
  try {
    const storyRef = doc(db, 'stories', storyId);
    const likeRef = doc(db, 'stories', storyId, 'likes', uid);
    const userLikedRef = doc(db, 'users', uid, 'likedStories', storyId);
    const snap = await getDoc(likeRef);

    const batch = writeBatch(db);
    if (snap.exists()) {
      batch.delete(likeRef);
      batch.delete(userLikedRef);
      batch.update(storyRef, { likesCount: increment(-1) });
    } else {
      batch.set(likeRef, { userId: uid, storyId, createdAt: serverTimestamp() });
      batch.set(userLikedRef, { storyId, createdAt: serverTimestamp() });
      batch.update(storyRef, { likesCount: increment(1) });
    }
    await batch.commit();
  } catch (err) {
    handleFirestoreError(err, OperationType.WRITE, path);
  }
}

export async function deleteStory(storyId: string): Promise<void> {
  requireUid();
  const path = `stories/${storyId}`;
  try {
    await deleteDoc(doc(db, 'stories', storyId));
  } catch (err) {
    handleFirestoreError(err, OperationType.DELETE, path);
  }
}

export function observeDirectChats(
  actingUserId: string,
  onData: (chats: DirectChat[]) => void,
  onError?: (msg: string) => void
): Unsubscribe {
  const q = query(
    collection(db, 'chats'),
    where('participantIds', 'array-contains', actingUserId),
    limit(100)
  );
  return onSnapshot(
    q,
    (snap) => {
      const items = snap.docs
        .map((d) => mapDirectChatDoc(d.id, d.data()))
        .sort((a, b) => (b.updatedAt?.toMillis() ?? 0) - (a.updatedAt?.toMillis() ?? 0));
      onData(items);
    },
    (err) => {
      logFirestoreStreamError(err, OperationType.LIST, 'chats');
      onError?.('تعذر تحميل المحادثات');
    }
  );
}

export async function getOrCreateDirectChat(
  selfProfile: UserProfile,
  otherProfile: UserProfile
): Promise<string> {
  const signedInUid = requireUid();
  const selfUid = selfProfile.userId || signedInUid;
  const chatId = directChatIdFor(selfUid, otherProfile.userId);
  const path = `chats/${chatId}`;
  try {
    const chatRef = doc(db, 'chats', chatId);
    const existing = await getDoc(chatRef);
    if (existing.exists()) return chatId;

    const participantIds = [selfUid, otherProfile.userId].sort();
    const participantNames = {
      [selfUid]: selfProfile.displayName.slice(0, 50) || 'أنت',
      [otherProfile.userId]: otherProfile.displayName.slice(0, 50) || 'صديق',
    };
    const participantPhotos: Record<string, string> = {};
    if (selfProfile.photoUrl) participantPhotos[selfUid] = selfProfile.photoUrl.slice(0, 60_000);
    if (otherProfile.photoUrl) {
      participantPhotos[otherProfile.userId] = otherProfile.photoUrl.slice(0, 60_000);
    }

    await setDoc(
      chatRef,
      omitUndefined({
        participantIds,
        participantNames,
        participantPhotos: Object.keys(participantPhotos).length ? participantPhotos : undefined,
        lastMessage: '',
        lastSenderId: selfUid,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      })
    );
    return chatId;
  } catch (err) {
    handleFirestoreError(err, OperationType.WRITE, path);
  }
}

export function observeChatMessages(
  chatId: string,
  actingUserId: string,
  onData: (msgs: ChatMessage[]) => void,
  onError?: (msg: string) => void
): Unsubscribe {
  const q = query(
    collection(db, 'chats', chatId, 'messages'),
    where('participantIds', 'array-contains', actingUserId),
    limit(200)
  );
  return onSnapshot(
    q,
    (snap) => {
      const items = snap.docs
        .map((d) => mapChatMessageDoc(d.id, d.data()))
        .sort((a, b) => (a.createdAt?.toMillis() ?? 0) - (b.createdAt?.toMillis() ?? 0));
      onData(items);
    },
    (err) => {
      logFirestoreStreamError(err, OperationType.LIST, `chats/${chatId}/messages`);
      onError?.('تعذر تحميل رسائل المحادثة');
    }
  );
}

export async function sendDirectMessage(params: {
  chatId: string;
  participantIds: string[];
  sender: UserProfile;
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
}): Promise<void> {
  const signedInUid = requireUid();
  const senderUid = params.sender.userId || signedInUid;
  const cleanText = params.text.trim().slice(0, 1000);
  const cleanImage = params.imageData?.trim() ? params.imageData.slice(0, 250_000) : undefined;
  const cleanAudio = params.audioData?.trim() ? params.audioData.slice(0, 230_000) : undefined;
  const cleanPostId = params.sharedPostId?.trim() ? params.sharedPostId.slice(0, 128) : undefined;

  if (!cleanText && !cleanImage && !cleanAudio && !cleanPostId) {
    throw new Error('أدخل رسالة أو وسائط');
  }

  const path = `chats/${params.chatId}/messages`;
  try {
    const chatRef = doc(db, 'chats', params.chatId);
    const msgRef = doc(collection(db, 'chats', params.chatId, 'messages'));
    const sortedParticipants = [...params.participantIds].sort();

    const lastPreview = cleanText
      ? cleanText.slice(0, 200)
      : params.flameOnce && cleanImage
        ? '🔥 صورة فلام'
        : cleanAudio
          ? '🎤 رسالة صوتية'
          : cleanPostId
            ? `🎬 ريلز من ${params.sharedPostAuthor || 'midogram'}`
            : '📷 صورة';

    const batch = writeBatch(db);
    batch.set(
      msgRef,
      omitUndefined({
        chatId: params.chatId,
        participantIds: sortedParticipants,
        senderId: senderUid,
        senderName: params.sender.displayName.slice(0, 50) || 'مستخدم',
        text: cleanText,
        imageData: cleanImage,
        audioData: cleanAudio,
        audioDurationSec:
          cleanAudio && params.audioDurationSec != null
            ? Math.min(120, Math.max(0, Math.round(params.audioDurationSec)))
            : undefined,
        sharedPostId: cleanPostId,
        sharedPostAuthor: cleanPostId ? params.sharedPostAuthor?.slice(0, 60) : undefined,
        sharedPostCaption: cleanPostId ? params.sharedPostCaption?.slice(0, 300) : undefined,
        sharedPostMediaType: cleanPostId ? params.sharedPostMediaType?.slice(0, 24) : undefined,
        flameOnce: params.flameOnce && cleanImage ? true : undefined,
        flameViewed: params.flameOnce && cleanImage ? false : undefined,
        replyToMessageId: params.replyToMessageId?.slice(0, 128) || undefined,
        replyToSenderName: params.replyToSenderName?.slice(0, 60) || undefined,
        replyToPreview: params.replyToPreview?.slice(0, 200) || undefined,
        createdAt: serverTimestamp(),
      })
    );
    batch.update(chatRef, {
      lastMessage: lastPreview.slice(0, 500),
      lastSenderId: senderUid,
      updatedAt: serverTimestamp(),
    });
    await batch.commit();
  } catch (err) {
    handleFirestoreError(err, OperationType.CREATE, path);
  }
}

export async function markDirectFlameViewed(chatId: string, messageId: string): Promise<void> {
  requireUid();
  const path = `chats/${chatId}/messages/${messageId}`;
  try {
    await updateDoc(doc(db, 'chats', chatId, 'messages', messageId), {
      flameViewed: true,
      imageData: '',
    });
  } catch (err) {
    handleFirestoreError(err, OperationType.UPDATE, path);
  }
}

export async function toggleDirectMessageReaction(
  chatId: string,
  messageId: string,
  currentReactions: Record<string, string>,
  emoji: string
): Promise<void> {
  const uid = requireUid();
  const path = `chats/${chatId}/messages/${messageId}`;
  try {
    const next = { ...currentReactions };
    if (next[uid] === emoji) {
      delete next[uid];
    } else {
      next[uid] = emoji;
    }
    await updateDoc(doc(db, 'chats', chatId, 'messages', messageId), {
      reactions: next,
    });
  } catch (err) {
    handleFirestoreError(err, OperationType.UPDATE, path);
  }
}

export async function deleteDirectMessage(chatId: string, messageId: string): Promise<void> {
  requireUid();
  const path = `chats/${chatId}/messages/${messageId}`;
  try {
    await deleteDoc(doc(db, 'chats', chatId, 'messages', messageId));
  } catch (err) {
    handleFirestoreError(err, OperationType.DELETE, path);
  }
}

export function observeGroupChats(
  actingUserId: string,
  onData: (groups: GroupChat[]) => void,
  onError?: (msg: string) => void
): Unsubscribe {
  const q = query(
    collection(db, 'groups'),
    where('memberIds', 'array-contains', actingUserId),
    limit(100)
  );
  return onSnapshot(
    q,
    (snap) => {
      const items = snap.docs
        .map((d) => mapGroupDoc(d.id, d.data()))
        .sort((a, b) => (b.updatedAt?.toMillis() ?? 0) - (a.updatedAt?.toMillis() ?? 0));
      onData(items);
    },
    (err) => {
      logFirestoreStreamError(err, OperationType.LIST, 'groups');
      onError?.('تعذر تحميل المجموعات');
    }
  );
}

export async function createGroupChat(params: {
  admin: UserProfile;
  name: string;
  photoUrl?: string | null;
  memberIds: string[];
}): Promise<string> {
  const signedInUid = requireUid();
  const adminUid = params.admin.userId || signedInUid;
  const cleanName = params.name.trim().slice(0, 60);
  if (!cleanName) throw new Error('أدخل اسم المجموعة');

  const uniqueMembers = Array.from(new Set([adminUid, ...params.memberIds])).slice(0, 50);
  const groupRef = doc(collection(db, 'groups'));

  try {
    await setDoc(
      groupRef,
      omitUndefined({
        name: cleanName,
        photoUrl: params.photoUrl?.slice(0, 120_000) || undefined,
        adminId: adminUid,
        memberIds: uniqueMembers,
        lastMessage: 'تم إنشاء المجموعة الخاصة',
        lastSenderId: adminUid,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      })
    );
    return groupRef.id;
  } catch (err) {
    handleFirestoreError(err, OperationType.CREATE, groupRef.path);
  }
}

export async function updateGroupInfo(params: {
  groupId: string;
  name: string;
  photoUrl?: string | null;
  updatePhoto?: boolean;
}): Promise<void> {
  requireUid();
  const path = `groups/${params.groupId}`;
  try {
    const cleanName = params.name.trim().slice(0, 60);
    if (!cleanName) throw new Error('أدخل اسم المجموعة');
    const updates: Record<string, unknown> = {
      name: cleanName,
      updatedAt: serverTimestamp(),
    };
    if (params.updatePhoto) {
      updates.photoUrl =
        params.photoUrl && params.photoUrl.trim().length > 0
          ? params.photoUrl.slice(0, 120_000)
          : deleteField();
    }
    await updateDoc(doc(db, 'groups', params.groupId), updates);
  } catch (err) {
    handleFirestoreError(err, OperationType.UPDATE, path);
  }
}

export async function updateGroupMembers(
  groupId: string,
  adminId: string,
  newMemberIds: string[]
): Promise<void> {
  requireUid();
  const path = `groups/${groupId}`;
  try {
    const sanitized = Array.from(new Set([adminId, ...newMemberIds])).slice(0, 50);
    await updateDoc(doc(db, 'groups', groupId), {
      memberIds: sanitized,
      updatedAt: serverTimestamp(),
    });

    // Propagate updated memberIds to existing group messages so kicked members immediately lose read access
    const msgsSnap = await getDocs(
      query(collection(db, 'groups', groupId, 'messages'), limit(300))
    );
    const docs = msgsSnap.docs;
    for (let i = 0; i < docs.length; i += 400) {
      const batch = writeBatch(db);
      docs.slice(i, i + 400).forEach((d) => {
        batch.update(d.ref, { memberIds: sanitized });
      });
      await batch.commit();
    }
  } catch (err) {
    handleFirestoreError(err, OperationType.UPDATE, path);
  }
}

export function observeGroupMessages(
  groupId: string,
  actingUserId: string,
  onData: (msgs: GroupMessage[]) => void,
  onError?: (msg: string) => void
): Unsubscribe {
  const q = query(
    collection(db, 'groups', groupId, 'messages'),
    where('memberIds', 'array-contains', actingUserId),
    limit(200)
  );
  return onSnapshot(
    q,
    (snap) => {
      const items = snap.docs
        .map((d) => mapGroupMessageDoc(d.id, d.data()))
        .sort((a, b) => (a.createdAt?.toMillis() ?? 0) - (b.createdAt?.toMillis() ?? 0));
      onData(items);
    },
    (err) => {
      logFirestoreStreamError(err, OperationType.LIST, `groups/${groupId}/messages`);
      onError?.('تعذر تحميل رسائل المجموعة');
    }
  );
}

export async function sendGroupMessage(params: {
  groupId: string;
  memberIds: string[];
  sender: UserProfile;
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
}): Promise<void> {
  const signedInUid = requireUid();
  const senderUid = params.sender.userId || signedInUid;
  const cleanText = params.text.trim().slice(0, 1000);
  const cleanImage = params.imageData?.trim() ? params.imageData.slice(0, 250_000) : undefined;
  const cleanAudio = params.audioData?.trim() ? params.audioData.slice(0, 230_000) : undefined;
  const cleanPostId = params.sharedPostId?.trim() ? params.sharedPostId.slice(0, 128) : undefined;

  if (!cleanText && !cleanImage && !cleanAudio && !cleanPostId) {
    throw new Error('أدخل رسالة أو وسائط');
  }

  const path = `groups/${params.groupId}/messages`;
  try {
    const groupRef = doc(db, 'groups', params.groupId);
    const msgRef = doc(collection(db, 'groups', params.groupId, 'messages'));
    const lastPreview = cleanText
      ? `${params.sender.displayName}: ${cleanText}`.slice(0, 200)
      : params.flameOnce && cleanImage
        ? `🔥 ${params.sender.displayName}: صورة فلام`
        : cleanAudio
          ? `🎤 ${params.sender.displayName}: رسالة صوتية`
          : cleanPostId
            ? `🎬 ${params.sender.displayName}: شارك ريلز`
            : `📷 ${params.sender.displayName}: صورة`;

    const batch = writeBatch(db);
    batch.set(
      msgRef,
      omitUndefined({
        groupId: params.groupId,
        memberIds: params.memberIds,
        senderId: senderUid,
        senderName: params.sender.displayName.slice(0, 50) || 'مستخدم',
        senderPhotoUrl: params.sender.photoUrl?.slice(0, 120_000) || undefined,
        text: cleanText,
        imageData: cleanImage,
        audioData: cleanAudio,
        audioDurationSec:
          cleanAudio && params.audioDurationSec != null
            ? Math.min(120, Math.max(0, Math.round(params.audioDurationSec)))
            : undefined,
        sharedPostId: cleanPostId,
        sharedPostAuthor: cleanPostId ? params.sharedPostAuthor?.slice(0, 60) : undefined,
        sharedPostCaption: cleanPostId ? params.sharedPostCaption?.slice(0, 300) : undefined,
        sharedPostMediaType: cleanPostId ? params.sharedPostMediaType?.slice(0, 24) : undefined,
        flameOnce: params.flameOnce && cleanImage ? true : undefined,
        flameViewed: params.flameOnce && cleanImage ? false : undefined,
        replyToMessageId: params.replyToMessageId?.slice(0, 128) || undefined,
        replyToSenderName: params.replyToSenderName?.slice(0, 60) || undefined,
        replyToPreview: params.replyToPreview?.slice(0, 200) || undefined,
        createdAt: serverTimestamp(),
      })
    );
    batch.update(groupRef, {
      lastMessage: lastPreview.slice(0, 500),
      lastSenderId: senderUid,
      updatedAt: serverTimestamp(),
    });
    await batch.commit();
  } catch (err) {
    handleFirestoreError(err, OperationType.CREATE, path);
  }
}

export async function markGroupFlameViewed(groupId: string, messageId: string): Promise<void> {
  requireUid();
  const path = `groups/${groupId}/messages/${messageId}`;
  try {
    await updateDoc(doc(db, 'groups', groupId, 'messages', messageId), {
      flameViewed: true,
      imageData: '',
    });
  } catch (err) {
    handleFirestoreError(err, OperationType.UPDATE, path);
  }
}

export async function toggleGroupMessageReaction(
  groupId: string,
  messageId: string,
  currentReactions: Record<string, string>,
  emoji: string
): Promise<void> {
  const uid = requireUid();
  const path = `groups/${groupId}/messages/${messageId}`;
  try {
    const next = { ...currentReactions };
    if (next[uid] === emoji) {
      delete next[uid];
    } else {
      next[uid] = emoji;
    }
    await updateDoc(doc(db, 'groups', groupId, 'messages', messageId), {
      reactions: next,
    });
  } catch (err) {
    handleFirestoreError(err, OperationType.UPDATE, path);
  }
}

export async function deleteGroupMessage(groupId: string, messageId: string): Promise<void> {
  requireUid();
  const path = `groups/${groupId}/messages/${messageId}`;
  try {
    await deleteDoc(doc(db, 'groups', groupId, 'messages', messageId));
  } catch (err) {
    handleFirestoreError(err, OperationType.DELETE, path);
  }
}

export function observeRooms(
  onData: (rooms: CommunityRoom[]) => void,
  onError?: (msg: string) => void
): Unsubscribe {
  const q = query(collection(db, 'rooms'), where('visibility', '==', 'PUBLIC'), limit(80));
  return onSnapshot(
    q,
    (snap) => {
      const items = snap.docs
        .map((d) => mapRoomDoc(d.id, d.data()))
        .sort((a, b) => (b.updatedAt?.toMillis() ?? 0) - (a.updatedAt?.toMillis() ?? 0));
      onData(items);
    },
    (err) => {
      logFirestoreStreamError(err, OperationType.LIST, 'rooms');
      onError?.('تعذر تحميل غرف النقاش');
    }
  );
}

export async function createRoom(params: {
  title: string;
  description: string;
  accentHex: string;
}): Promise<string> {
  const uid = requireUid();
  const cleanTitle = params.title.trim().slice(0, 60);
  if (!cleanTitle) throw new Error('أدخل عنوان الغرفة');

  const ref = doc(collection(db, 'rooms'));
  try {
    await setDoc(ref, {
      title: cleanTitle,
      description: params.description.trim().slice(0, 200),
      creatorId: uid,
      accentHex: params.accentHex.slice(0, 12) || '#0095F6',
      visibility: 'PUBLIC',
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    return ref.id;
  } catch (err) {
    handleFirestoreError(err, OperationType.CREATE, ref.path);
  }
}

export function observeRoomMessages(
  roomId: string,
  onData: (msgs: RoomMessage[]) => void,
  onError?: (msg: string) => void
): Unsubscribe {
  const q = query(
    collection(db, 'rooms', roomId, 'messages'),
    where('roomId', '==', roomId),
    limit(200)
  );
  return onSnapshot(
    q,
    (snap) => {
      const items = snap.docs
        .map((d) => mapRoomMessageDoc(d.id, d.data()))
        .sort((a, b) => (a.createdAt?.toMillis() ?? 0) - (b.createdAt?.toMillis() ?? 0));
      onData(items);
    },
    (err) => {
      logFirestoreStreamError(err, OperationType.LIST, `rooms/${roomId}/messages`);
      onError?.('تعذر تحميل رسائل الغرفة');
    }
  );
}

export async function sendRoomMessage(
  roomId: string,
  sender: UserProfile,
  text: string
): Promise<void> {
  const signedInUid = requireUid();
  const senderUid = sender.userId || signedInUid;
  const cleanText = text.trim().slice(0, 1000);
  if (!cleanText) throw new Error('أدخل رسالة');

  const path = `rooms/${roomId}/messages`;
  try {
    const roomRef = doc(db, 'rooms', roomId);
    const msgRef = doc(collection(db, 'rooms', roomId, 'messages'));
    const batch = writeBatch(db);
    batch.set(
      msgRef,
      omitUndefined({
        roomId,
        senderId: senderUid,
        senderName: sender.displayName.slice(0, 50) || 'مستخدم',
        senderUsername: sender.username.slice(0, 30) || 'user',
        senderPhotoUrl: sender.photoUrl?.slice(0, 120_000) || undefined,
        text: cleanText,
        createdAt: serverTimestamp(),
      })
    );
    batch.update(roomRef, {
      lastMessage: `${sender.displayName}: ${cleanText}`.slice(0, 500),
      updatedAt: serverTimestamp(),
    });
    await batch.commit();
  } catch (err) {
    handleFirestoreError(err, OperationType.CREATE, path);
  }
}

export function observeFollowingIds(
  userId: string,
  onData: (ids: Set<string>) => void
): Unsubscribe {
  const q = query(collection(db, 'follows'), where('followerId', '==', userId), limit(300));
  return onSnapshot(
    q,
    (snap) => {
      const ids = new Set<string>();
      snap.docs.forEach((d) => {
        const fid = d.data().followingId;
        if (typeof fid === 'string' && fid) ids.add(fid);
      });
      onData(ids);
    },
    (err) => logFirestoreStreamError(err, OperationType.LIST, 'follows')
  );
}

export function observeFollowerIds(
  userId: string,
  onData: (ids: Set<string>) => void
): Unsubscribe {
  const q = query(collection(db, 'follows'), where('followingId', '==', userId), limit(300));
  return onSnapshot(
    q,
    (snap) => {
      const ids = new Set<string>();
      snap.docs.forEach((d) => {
        const fid = d.data().followerId;
        if (typeof fid === 'string' && fid) ids.add(fid);
      });
      onData(ids);
    },
    (err) => logFirestoreStreamError(err, OperationType.LIST, 'follows')
  );
}

export async function toggleFollow(
  targetUserId: string,
  actingUserId?: string
): Promise<boolean> {
  const signedInUid = requireUid();
  const activeUid = actingUserId || signedInUid;
  if (activeUid === targetUserId) throw new Error('لا يمكنك متابعة نفسك');
  const followId = `${activeUid}_${targetUserId}`;
  const ref = doc(db, 'follows', followId);
  try {
    const snap = await getDoc(ref);
    if (snap.exists()) {
      await deleteDoc(ref);
      return false;
    } else {
      await setDoc(ref, {
        followerId: activeUid,
        followingId: targetUserId,
        createdAt: serverTimestamp(),
      });
      return true;
    }
  } catch (err) {
    handleFirestoreError(err, OperationType.WRITE, `follows/${followId}`);
  }
}

export function observePublicNotes(onData: (notes: UserNote[]) => void): Unsubscribe {
  const q = query(collection(db, 'notes'), where('visibility', '==', 'PUBLIC'), limit(120));
  return onSnapshot(
    q,
    (snap) => {
      const cutoffMs = Date.now() - 24 * 60 * 60 * 1000;
      const items = snap.docs
        .map((d) => mapNoteDoc(d.id, d.data()))
        .filter((n) => !n.updatedAt || n.updatedAt.toMillis() >= cutoffMs)
        .sort((a, b) => (b.updatedAt?.toMillis() ?? 0) - (a.updatedAt?.toMillis() ?? 0));
      onData(items);
    },
    (err) => logFirestoreStreamError(err, OperationType.LIST, 'notes')
  );
}

export async function upsertNote(
  author: UserProfile,
  text: string,
  mood?: string | null
): Promise<void> {
  const signedInUid = requireUid();
  const ownerId = author.userId || signedInUid;
  const cleanText = text.trim().slice(0, 60);
  if (!cleanText) throw new Error('أدخل نص الملاحظة');
  const path = `notes/${ownerId}`;
  try {
    await setDoc(
      doc(db, 'notes', ownerId),
      omitUndefined({
        userId: ownerId,
        username: author.username.slice(0, 30) || 'user',
        displayName: author.displayName.slice(0, 50) || 'مستخدم',
        photoUrl: author.photoUrl?.slice(0, 120_000) || undefined,
        text: cleanText,
        mood: mood?.trim() ? mood.trim().slice(0, 40) : undefined,
        visibility: 'PUBLIC',
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      })
    );
  } catch (err) {
    handleFirestoreError(err, OperationType.WRITE, path);
  }
}

export async function deleteNote(userId: string): Promise<void> {
  requireUid();
  const path = `notes/${userId}`;
  try {
    await deleteDoc(doc(db, 'notes', userId));
  } catch (err) {
    handleFirestoreError(err, OperationType.DELETE, path);
  }
}

export function observeBlockedByUserIds(
  actingUserId: string,
  onData: (ids: Set<string>) => void
): Unsubscribe {
  const q = query(collection(db, 'blocks'), where('blockerId', '==', actingUserId), limit(150));
  return onSnapshot(
    q,
    (snap) => {
      const ids = new Set<string>();
      snap.docs.forEach((d) => {
        const bid = d.data().blockedId;
        if (typeof bid === 'string' && bid) ids.add(bid);
      });
      onData(ids);
    },
    (err) => logFirestoreStreamError(err, OperationType.LIST, 'blocks')
  );
}

export function observeBlockedMeIds(
  actingUserId: string,
  onData: (ids: Set<string>) => void
): Unsubscribe {
  const q = query(collection(db, 'blocks'), where('blockedId', '==', actingUserId), limit(150));
  return onSnapshot(
    q,
    (snap) => {
      const ids = new Set<string>();
      snap.docs.forEach((d) => {
        const bid = d.data().blockerId;
        if (typeof bid === 'string' && bid) ids.add(bid);
      });
      onData(ids);
    },
    (err) => logFirestoreStreamError(err, OperationType.LIST, 'blocks')
  );
}

export async function blockUser(targetUserId: string, actingUserId?: string): Promise<void> {
  const signedInUid = requireUid();
  const activeUid = actingUserId || signedInUid;
  if (activeUid === targetUserId) throw new Error('لا يمكنك حظر نفسك');
  const blockId = `${activeUid}_${targetUserId}`;
  try {
    await setDoc(doc(db, 'blocks', blockId), {
      blockerId: activeUid,
      blockedId: targetUserId,
      createdAt: serverTimestamp(),
    });
  } catch (err) {
    handleFirestoreError(err, OperationType.WRITE, `blocks/${blockId}`);
  }
}

export async function unblockUser(targetUserId: string, actingUserId?: string): Promise<void> {
  const signedInUid = requireUid();
  const activeUid = actingUserId || signedInUid;
  const blockId = `${activeUid}_${targetUserId}`;
  try {
    await deleteDoc(doc(db, 'blocks', blockId));
  } catch (err) {
    handleFirestoreError(err, OperationType.DELETE, `blocks/${blockId}`);
  }
}

export function observeActiveLiveStreams(
  onData: (streams: LiveStream[]) => void
): Unsubscribe {
  const q = query(collection(db, 'liveStreams'), where('liveActive', '==', true), limit(50));
  let latest: LiveStream[] = [];
  const emit = () => {
    // إخفاء البثوث التي انقطع نبض مضيفها (خرج من التطبيق دون إغلاق)
    // ومحاولة إغلاق مستنداتها فعليًا.
    const visible: LiveStream[] = [];
    for (const stream of latest) {
      if (isLiveStreamStale(stream)) closeStaleLiveStream(stream);
      else visible.push(stream);
    }
    onData(visible);
  };
  const unsub = onSnapshot(
    q,
    (snap) => {
      latest = snap.docs
        .map((d) => mapLiveStreamDoc(d.id, d.data()))
        .sort((a, b) => (b.startedAt?.toMillis() ?? 0) - (a.startedAt?.toMillis() ?? 0));
      emit();
    },
    (err) => logFirestoreStreamError(err, OperationType.LIST, 'liveStreams')
  );
  // إعادة فحص دورية: إذا مات جهاز المضيف لن يصل أي تحديث جديد من
  // Firestore، فيجب أن تختفي البثوث المنقطعة من القائمة مع الوقت.
  const timer = window.setInterval(emit, LIVE_HEARTBEAT_INTERVAL_MS);
  return () => {
    window.clearInterval(timer);
    unsub();
  };
}

export function observeLiveStream(
  streamId: string,
  onData: (stream: LiveStream | null) => void
): Unsubscribe {
  let latest: LiveStream | null = null;
  const emit = () => {
    if (latest && isLiveStreamStale(latest)) closeStaleLiveStream(latest);
    onData(latest ? withStaleLiveClosed(latest) : null);
  };
  const unsub = onSnapshot(
    doc(db, 'liveStreams', streamId),
    (snap) => {
      latest = snap.exists() ? mapLiveStreamDoc(snap.id, snap.data()) : null;
      emit();
    },
    (err) => logFirestoreStreamError(err, OperationType.GET, `liveStreams/${streamId}`)
  );
  // نفس إعادة الفحص الدورية حتى يظهر "انتهى البث" للمشاهد ولو لم
  // يصل أي تحديث جديد بعد خروج المضيف.
  const timer = window.setInterval(emit, LIVE_HEARTBEAT_INTERVAL_MS);
  return () => {
    window.clearInterval(timer);
    unsub();
  };
}

export function observeLiveComments(
  streamId: string,
  onData: (comments: LiveComment[]) => void
): Unsubscribe {
  const q = query(
    collection(db, 'liveStreams', streamId, 'comments'),
    where('streamId', '==', streamId),
    limit(150)
  );
  return onSnapshot(
    q,
    (snap) => {
      const items = snap.docs
        .map((d) => mapLiveCommentDoc(d.id, d.data()))
        .sort((a, b) => (a.createdAt?.toMillis() ?? 0) - (b.createdAt?.toMillis() ?? 0));
      onData(items);
    },
    (err) => logFirestoreStreamError(err, OperationType.LIST, `liveStreams/${streamId}/comments`)
  );
}

export async function startLiveStream(host: UserProfile, title: string): Promise<string> {
  const signedInUid = requireUid();
  const hostId = host.userId || signedInUid;
  const cleanTitle = title.trim().slice(0, 80) || 'بث مباشر على midogram';
  const ref = doc(collection(db, 'liveStreams'));
  try {
    await setDoc(
      ref,
      omitUndefined({
        hostId,
        hostName: host.displayName.slice(0, 50) || 'مستخدم',
        hostUsername: host.username.slice(0, 30) || 'user',
        hostPhotoUrl: host.photoUrl?.slice(0, 120_000) || undefined,
        hostVerified: host.verified,
        hostVerifiedColor: host.verifiedColor?.slice(0, 24) || undefined,
        title: cleanTitle,
        liveActive: true,
        viewerCount: 0,
        heartsCount: 0,
        startedAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
        lastSeenAt: serverTimestamp(),
      })
    );
    return ref.id;
  } catch (err) {
    handleFirestoreError(err, OperationType.CREATE, ref.path);
  }
}

export async function updateLivePreviewFrame(
  streamId: string,
  previewFrame: string
): Promise<void> {
  if (!auth.currentUser || previewFrame.length > 140_000) return;
  try {
    await updateDoc(doc(db, 'liveStreams', streamId), {
      previewFrame,
      updatedAt: serverTimestamp(),
      lastSeenAt: serverTimestamp(),
    });
  } catch {
    // ignore background preview frame upload error
  }
}

export async function endLiveStream(streamId: string): Promise<void> {
  if (!auth.currentUser) return;
  const path = `liveStreams/${streamId}`;
  try {
    await updateDoc(doc(db, 'liveStreams', streamId), {
      liveActive: false,
      endedAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  } catch (err) {
    handleFirestoreError(err, OperationType.UPDATE, path);
  }
}

/** نبض حضور المضيف أثناء البث (انظر LIVE_STALE_AFTER_MS أعلاه). */
export async function heartbeatLiveStream(streamId: string): Promise<void> {
  if (!auth.currentUser) return;
  try {
    await updateDoc(doc(db, 'liveStreams', streamId), {
      lastSeenAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  } catch {
    // فشل نبضة واحدة لا يهم؛ المهلة 60 ثانية والنبض كل 15 ثانية.
  }
}

export async function joinOrLeaveLiveViewer(streamId: string, delta: 1 | -1): Promise<void> {
  if (!auth.currentUser) return;
  try {
    await updateDoc(doc(db, 'liveStreams', streamId), {
      viewerCount: increment(delta),
      updatedAt: serverTimestamp(),
    });
  } catch {
    // ignore viewer count sync error
  }
}

export async function sendLiveHeart(streamId: string): Promise<void> {
  if (!auth.currentUser) return;
  try {
    await updateDoc(doc(db, 'liveStreams', streamId), {
      heartsCount: increment(1),
      updatedAt: serverTimestamp(),
    });
  } catch {
    // ignore heart increment error
  }
}

export async function addLiveComment(
  streamId: string,
  author: UserProfile,
  text: string
): Promise<void> {
  const signedInUid = requireUid();
  const authorId = author.userId || signedInUid;
  const cleanText = text.trim().slice(0, 200);
  if (!cleanText) throw new Error('أدخل تعليقاً');
  const path = `liveStreams/${streamId}/comments`;
  try {
    const ref = doc(collection(db, 'liveStreams', streamId, 'comments'));
    await setDoc(
      ref,
      omitUndefined({
        streamId,
        authorId,
        authorName: author.displayName.slice(0, 50) || 'مستخدم',
        authorUsername: author.username.slice(0, 30) || 'user',
        authorPhotoUrl: author.photoUrl?.slice(0, 120_000) || undefined,
        text: cleanText,
        createdAt: serverTimestamp(),
      })
    );
  } catch (err) {
    handleFirestoreError(err, OperationType.CREATE, path);
  }
}

export { OFFICIAL_MANAGED_ACCOUNT_IDS };
