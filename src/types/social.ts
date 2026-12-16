import { Timestamp } from 'firebase/firestore';

export type PostMediaType = 'PHOTO' | 'VIDEO_REEL' | 'PHOTO_AUDIO' | 'TEXT';

export type CreateContentMode = 'PHOTO_POST' | 'VIDEO_REEL' | 'STORY' | 'LIVE';

export type VerifiedBadgeColorKey =
  | 'BLUE'
  | 'GOLD'
  | 'PURPLE'
  | 'PINK'
  | 'GREEN'
  | 'RED'
  | 'CYAN'
  | 'ORANGE'
  | 'SILVER'
  | 'RAINBOW';

export interface VerifiedBadgeStyle {
  key: VerifiedBadgeColorKey;
  arabicLabel: string;
  colors: string[];
}

export const VERIFIED_BADGE_STYLES: VerifiedBadgeStyle[] = [
  { key: 'BLUE', arabicLabel: 'أزرق رسمي', colors: ['#0095F6', '#0095F6'] },
  { key: 'GOLD', arabicLabel: 'ذهبي ملكي', colors: ['#FBBF24', '#D97706'] },
  { key: 'PURPLE', arabicLabel: 'أرجواني', colors: ['#A855F7', '#6D28D9'] },
  { key: 'PINK', arabicLabel: 'وردي نيون', colors: ['#EC4899', '#DD2A7B'] },
  { key: 'GREEN', arabicLabel: 'زمردي', colors: ['#10B981', '#059669'] },
  { key: 'RED', arabicLabel: 'ياقوتي', colors: ['#EF4444', '#DC2626'] },
  { key: 'CYAN', arabicLabel: 'فيروزي', colors: ['#06B6D4', '#0284C7'] },
  { key: 'ORANGE', arabicLabel: 'برتقالي', colors: ['#F97316', '#EA580C'] },
  { key: 'SILVER', arabicLabel: 'بلاتيني', colors: ['#94A3B8', '#475569'] },
  {
    key: 'RAINBOW',
    arabicLabel: 'قوس قزح',
    colors: ['#F58529', '#DD2A7B', '#8134AF', '#0095F6', '#10B981'],
  },
];

export function resolveBadgeStyle(key?: string | null): VerifiedBadgeStyle {
  if (!key) return VERIFIED_BADGE_STYLES[0];
  const upper = key.trim().toUpperCase();
  return VERIFIED_BADGE_STYLES.find((s) => s.key === upper) || VERIFIED_BADGE_STYLES[0];
}

export const MOOD_GRADIENT_HEXES = [
  '#DD2A7B',
  '#0095F6',
  '#8134AF',
  '#F58529',
  '#10B981',
  '#1C1C1E',
];

export const QUICK_NOTE_MOODS = [
  '☕ قهوة الآن',
  '🎧 أستمع للموسيقى',
  '✨ في مزاج رائع',
  '🌙 سهران',
  '🚀 أعمل على مشروع',
  '💬 متاح للدردشة',
];

export const OFFICIAL_MANAGED_ACCOUNT_IDS = [
  'official_midogram',
  'official_midogram_support',
] as const;

export const OFFICIAL_ACCOUNTS_TEMPLATES = [
  {
    userId: 'official_midogram',
    username: 'midogram',
    displayName: 'midogram',
    bio: 'الحساب الرسمي لإدارة مجتمع midogram ✨',
    verifiedColor: 'BLUE' as VerifiedBadgeColorKey,
  },
  {
    userId: 'official_midogram_support',
    username: 'midogram_support',
    displayName: 'دعم midogram',
    bio: 'فريق الدعم الفني ومساعدة أعضاء midogram 🛠️',
    verifiedColor: 'CYAN' as VerifiedBadgeColorKey,
  },
];

export interface UserProfile {
  id: string;
  userId: string;
  username: string;
  displayName: string;
  bio?: string | null;
  photoUrl?: string | null;
  discoverable: boolean;
  verified: boolean;
  verifiedColor?: string | null;
  /** اشتراك Plus — يمنحه المطور فقط أو يُشترى من المحفظة (انظر firestore.rules). */
  plus?: boolean;
  plusActive?: boolean;
  plusExpiresAt?: number | null;
  /** رصيد المحفظة بالدولار (يبدأ من 0 لجميع المستخدمين، وللمطور غير محدود). */
  walletBalance?: number;
  /** آخر وقت تم فيه تصفير/حفظ أرباح المحفظة التلقائية ($1/ثانية). */
  walletClaimedAt?: Timestamp | null;
  /** مفتاح أيقونة التطبيق المختارة (ميزة Plus) — انظر services/appIcon.ts. */
  appIcon?: string | null;
  banned: boolean;
  online: boolean;
  preventChatScreenshots: boolean;
  lastActiveAt?: Timestamp | null;
  lastLoginAt?: Timestamp | null;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export function isUserPlusActive(
  profile: UserProfile | null | undefined,
  isDev = false,
  nowMs = Date.now()
): boolean {
  if (isDev) return true;
  if (!profile) return false;
  if (profile.plus) return true;
  if (profile.plusActive) {
    if (!profile.plusExpiresAt || profile.plusExpiresAt === 0) return true;
    return profile.plusExpiresAt > nowMs;
  }
  return false;
}

export interface Post {
  id: string;
  authorId: string;
  authorName: string;
  authorUsername: string;
  authorPhotoUrl?: string | null;
  caption: string;
  imageData?: string | null;
  videoData?: string | null;
  audioData?: string | null;
  mediaType?: PostMediaType | string;
  accentHex?: string | null;
  likesCount: number;
  commentsCount: number;
  visibility: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface Comment {
  id: string;
  postId: string;
  authorId: string;
  authorName: string;
  authorUsername: string;
  authorPhotoUrl?: string | null;
  text: string;
  createdAt?: Timestamp | null;
}

export interface Story {
  id: string;
  authorId: string;
  authorName: string;
  authorUsername: string;
  authorPhotoUrl?: string | null;
  caption: string;
  imageData?: string | null;
  likesCount: number;
  accentHex: string;
  visibility: string;
  createdAt?: Timestamp | null;
}

export interface DirectChat {
  id: string;
  participantIds: string[];
  participantNames: Record<string, string>;
  participantPhotos: Record<string, string>;
  lastMessage: string;
  lastSenderId: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface ChatMessage {
  id: string;
  chatId: string;
  participantIds: string[];
  senderId: string;
  senderName: string;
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
  replyToMessageId?: string | null;
  replyToSenderName?: string | null;
  replyToPreview?: string | null;
  reactions: Record<string, string>;
  createdAt?: Timestamp | null;
}

export interface GroupChat {
  id: string;
  name: string;
  photoUrl?: string | null;
  adminId: string;
  memberIds: string[];
  lastMessage: string;
  lastSenderId: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface GroupMessage {
  id: string;
  groupId: string;
  memberIds: string[];
  senderId: string;
  senderName: string;
  senderPhotoUrl?: string | null;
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
  replyToMessageId?: string | null;
  replyToSenderName?: string | null;
  replyToPreview?: string | null;
  reactions: Record<string, string>;
  createdAt?: Timestamp | null;
}

export interface CommunityRoom {
  id: string;
  title: string;
  description: string;
  creatorId: string;
  accentHex: string;
  lastMessage?: string | null;
  visibility: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface RoomMessage {
  id: string;
  roomId: string;
  senderId: string;
  senderName: string;
  senderUsername: string;
  senderPhotoUrl?: string | null;
  text: string;
  createdAt?: Timestamp | null;
}

export interface LoginEvent {
  id: string;
  userId: string;
  username: string;
  displayName: string;
  photoUrl?: string | null;
  createdAt?: Timestamp | null;
}

export interface UserNote {
  id: string;
  userId: string;
  username: string;
  displayName: string;
  photoUrl?: string | null;
  text: string;
  mood?: string | null;
  visibility: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface LiveStream {
  id: string;
  hostId: string;
  hostName: string;
  hostUsername: string;
  hostPhotoUrl?: string | null;
  hostVerified: boolean;
  hostVerifiedColor?: string | null;
  title: string;
  previewFrame?: string | null;
  liveActive: boolean;
  viewerCount: number;
  heartsCount: number;
  startedAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
  /** آخر نبض حضور من جهاز المضيف أثناء البث (heartbeat). */
  lastSeenAt?: Timestamp | null;
  endedAt?: Timestamp | null;
}

export interface LiveComment {
  id: string;
  streamId: string;
  authorId: string;
  authorName: string;
  authorUsername: string;
  authorPhotoUrl?: string | null;
  text: string;
  createdAt?: Timestamp | null;
}

export interface UiState<T> {
  status: 'loading' | 'success' | 'error';
  data?: T;
  message?: string;
}
