/**
 * 1% Better — Cloud Functions.
 *
 *  - Server-side validation: XP, daily progress, streaks, levels and achievements are derived here
 *    from completion records. Clients can't write any of them (see firestore.rules).
 *  - Subscriptions: purchases are verified with the Google Play Developer API.
 *  - Social: every write (friend requests, groups, blocks, reports) goes through a callable.
 *  - Account deletion removes all of a user's documents.
 *
 * No AI calls, no third-party APIs besides Google Play. No secrets in code: the Play API uses the
 * functions' service account (grant it access in Play Console), the package name is a param.
 */
import { initializeApp } from 'firebase-admin/app';
import { getFirestore, FieldValue, Firestore } from 'firebase-admin/firestore';
import { getMessaging } from 'firebase-admin/messaging';
import { onDocumentWritten } from 'firebase-functions/v2/firestore';
import { onCall, HttpsError, CallableRequest } from 'firebase-functions/v2/https';
import { onSchedule } from 'firebase-functions/v2/scheduler';
import { onMessagePublished } from 'firebase-functions/v2/pubsub';
import { defineString } from 'firebase-functions/params';
import * as functionsV1 from 'firebase-functions/v1';
import { google } from 'googleapis';
import {
  ACHIEVEMENTS, DIFFICULTY_XP, JOURNAL_XP, MILESTONES, MILESTONE_XP, PERFECT_DAY_XP,
  challengeXp, friendshipId, levelFor, localToday, mondayOf, overallStreak, parseShields, shieldedDateSet, DayRecord, Stats,
} from './rules';

initializeApp();
const db: Firestore = getFirestore();

const PACKAGE_NAME = defineString('PLAY_PACKAGE_NAME', { default: 'com.baniantreee.onepercentbetter' });
const PRODUCTS: Record<string, 'MONTHLY' | 'ANNUAL'> = { premium_monthly: 'MONTHLY', premium_annual: 'ANNUAL' };
const MAX_CHALLENGES_PER_DAY = 10;
const MAX_BACKFILL_DAYS = 30;

// ------------------------------------------------------------------ helpers

function requireAuth(req: CallableRequest<unknown>): string {
  const uid = req.auth?.uid;
  if (!uid) throw new HttpsError('unauthenticated', 'Sign in first.');
  return uid;
}

async function userZone(uid: string): Promise<string> {
  const snap = await db.collection('users').doc(uid).get();
  return (snap.get('timezone') as string | undefined) ?? 'UTC';
}

async function setXp(uid: string, key: string, type: string, amount: number, date: string, active: boolean) {
  const ref = db.collection('xp_events').doc(`${uid}_${key}`);
  if (active) await ref.set({ userId: uid, key, type, amount, date, verified: true, createdAt: Date.now() });
  else await ref.delete();
}

function daysBetween(a: string, b: string): number {
  return Math.round((Date.parse(b + 'T00:00:00Z') - Date.parse(a + 'T00:00:00Z')) / 86400000);
}

async function notify(uid: string, title: string, body: string, target: string) {
  await db.collection('notifications').add({ userId: uid, title, message: body, type: 'social', scheduledAt: Date.now(), status: 'sent' });
  const tokens = ((await db.collection('users').doc(uid).get()).get('fcmTokens') as string[] | undefined) ?? [];
  if (tokens.length === 0) return;
  await getMessaging().sendEachForMulticast({ tokens, notification: { title, body }, data: { target } }).catch(() => undefined);
}

// ------------------------------------------------------------------ progress & XP

/** Recomputes one day's progress from the user's habits and completions (real records only). */
async function recomputeDay(uid: string, date: string) {
  const [habits, completions] = await Promise.all([
    db.collection('habits').where('userId', '==', uid).where('deleted', '==', false).get(),
    db.collection('habit_completions').where('userId', '==', uid).where('completionDate', '==', date).where('deleted', '==', false).get(),
  ]);
  const done = new Set(completions.docs.map((d) => d.get('habitId') as string));
  const dow = ((new Date(date + 'T00:00:00Z').getUTCDay() + 6) % 7) + 1; // ISO 1..7
  let total = 0, completed = 0;
  for (const h of habits.docs) {
    const d = h.data();
    if (date < d.startDate) continue;
    if (d.archivedOn && date >= d.archivedOn) continue;
    const paused = String(d.pausedRanges ?? '').split(';').filter((r) => r.includes('..')).some((r) => {
      const [a, b] = r.split('..'); return date >= a && (!b || date <= b);
    });
    if (paused) continue;
    const isDone = done.has(h.id);
    let counts = false;
    switch (d.frequencyType) {
      case 'DAILY': counts = true; break;
      case 'WEEKDAYS': counts = String(d.frequencyValue).split(',').includes(String(dow)); break;
      case 'DATES': counts = String(d.frequencyValue).split(',').includes(date); break;
      case 'TIMES_PER_WEEK': counts = isDone; break;
    }
    if (counts) { total++; if (isDone) completed++; }
  }
  await db.collection('daily_progress').doc(`${uid}_${date}`).set({
    progressId: `${uid}_${date}`, userId: uid, date, completedHabits: completed, totalHabits: total,
    completionPercentage: total === 0 ? 0 : Math.floor((completed * 100) / total), updatedAt: Date.now(),
  });
  await setXp(uid, `perfect:${date}`, 'PERFECT_DAY', PERFECT_DAY_XP, date, total > 0 && completed === total);
}

/** Streak, level, achievements, weekly XP and the opt-in public profile. */
async function recomputeUser(uid: string) {
  const userSnap = await db.collection('users').doc(uid).get();
  const zone = (userSnap.get('timezone') as string | undefined) ?? 'UTC';
  const commitment = (userSnap.get('preferences.commitment') as number | undefined) ?? 3;
  const sharing = (userSnap.get('sharing') as Record<string, boolean> | undefined) ?? {};
  const today = localToday(zone);

  const [progress, challenges, completions, habits, journal] = await Promise.all([
    db.collection('daily_progress').where('userId', '==', uid).get(),
    db.collection('user_challenges').where('userId', '==', uid).where('status', '==', 'COMPLETED').get(),
    db.collection('habit_completions').where('userId', '==', uid).where('deleted', '==', false).get(),
    db.collection('habits').where('userId', '==', uid).get(),
    db.collection('journal_entries').where('userId', '==', uid).where('deleted', '==', false).count().get(),
  ]);
  const challengeDays = new Set(challenges.docs.map((d) => d.get('date') as string));
  const days: DayRecord[] = progress.docs.map((d) => ({
    date: d.get('date'), total: d.get('totalHabits'), completed: d.get('completedHabits'), challenge: challengeDays.has(d.get('date')),
  }));
  for (const c of challengeDays) if (!days.some((d) => d.date === c)) days.push({ date: c, total: 0, completed: 0, challenge: true });
  // Streak shields from the user doc, re-checked against the allowance (never trusted as-is).
  const createdAt = userSnap.get('createdAt') as number | undefined;
  const sinceMonth = createdAt && createdAt > 0 ? localToday(zone, new Date(createdAt)).slice(0, 7) : today.slice(0, 7);
  const shielded = shieldedDateSet(parseShields(userSnap.get('preferences.shields')), sinceMonth < today.slice(0, 7) ? sinceMonth : today.slice(0, 7));
  const streak = overallStreak(days, commitment, today, shielded);

  for (const m of MILESTONES) if (streak.longest >= m) await setXp(uid, `streak:${m}`, 'STREAK_MILESTONE', MILESTONE_XP[m], today, true);

  const category = new Map(habits.docs.map((h) => [h.id, h.get('category') as string]));
  const byCategory: Record<string, number> = {};
  let early = 0;
  for (const c of completions.docs) {
    const cat = category.get(c.get('habitId'));
    if (cat) byCategory[cat] = (byCategory[cat] ?? 0) + 1;
    if (String(c.get('localTime') ?? '12:00') < '07:00') early++;
  }
  const stats: Stats = {
    totalCompletions: completions.size, longestStreak: streak.longest, earlyCompletions: early, byCategory,
    journalEntries: journal.data().count, challengesCompleted: challenges.size,
    perfectDays: progress.docs.filter((d) => d.get('totalHabits') > 0 && d.get('completedHabits') === d.get('totalHabits')).length,
  };
  const unlocked: string[] = [];
  for (const a of ACHIEVEMENTS) {
    if (!a.unlocked(stats)) continue;
    unlocked.push(a.title);
    const ref = db.collection('user_achievements').doc(`${uid}_${a.id}`);
    if (!(await ref.get()).exists) {
      await ref.set({ userId: uid, achievementId: a.id, unlockedAt: Date.now() });
      await setXp(uid, `achievement:${a.id}`, 'ACHIEVEMENT', a.xp, today, true);
    }
  }

  const xp = await db.collection('xp_events').where('userId', '==', uid).get();
  const monday = mondayOf(today);
  const totalXp = xp.docs.reduce((s, d) => s + (d.get('amount') as number), 0);
  const weeklyXp = xp.docs.filter((d) => (d.get('date') as string) >= monday).reduce((s, d) => s + (d.get('amount') as number), 0);
  const level = levelFor(totalXp);

  await db.collection('users').doc(uid).set({ stats: { totalXp, weeklyXp, level, currentStreak: streak.current, longestStreak: streak.longest, updatedAt: Date.now() } }, { merge: true });

  // Public profile: only what the user opted to share. Never journal content.
  const visible = sharing.profileVisible === true;
  const friendCode = (await db.collection('public_profiles').doc(uid).get()).get('friendCode') ?? null;
  await db.collection('public_profiles').doc(uid).set({
    uid, name: userSnap.get('name') ?? '', friendCode, visible,
    level: visible ? level : null,
    streak: visible && sharing.streak ? streak.current : null,
    weeklyXp: visible && sharing.xp ? weeklyXp : null,
    totalXp: visible && sharing.xp ? totalXp : null,
    achievements: visible && sharing.achievements ? unlocked : [],
    weekOf: monday,
  }, { merge: true });
}

export const onCompletionWritten = onDocumentWritten('habit_completions/{docId}', async (event) => {
  const after = event.data?.after.data();
  const before = event.data?.before.data();
  const doc = after ?? before;
  if (!doc) return;
  const uid = doc.userId as string;
  const date = doc.completionDate as string;
  const habitId = doc.habitId as string;
  const key = `habit:${habitId}:${date}`;

  // Validate: id shape, ownership, and a sane date window (offline sync may arrive late).
  const habit = await db.collection('habits').doc(habitId).get();
  const today = localToday(await userZone(uid));
  const valid = event.params.docId === `${uid}_${habitId}_${date}` && habit.exists && habit.get('userId') === uid
    && daysBetween(date, today) >= -1 && daysBetween(date, today) <= MAX_BACKFILL_DAYS;
  const active = !!after && after.deleted !== true && valid;
  await setXp(uid, key, 'HABIT', DIFFICULTY_XP[habit.get('difficulty') ?? 'EASY'] ?? 10, date, active);
  await recomputeDay(uid, date);
  await recomputeUser(uid);
});

export const onChallengeWritten = onDocumentWritten('user_challenges/{docId}', async (event) => {
  const after = event.data?.after.data();
  const doc = after ?? event.data?.before.data();
  if (!doc) return;
  const uid = doc.userId as string;
  const date = doc.date as string;
  const completedToday = await db.collection('user_challenges').where('userId', '==', uid).where('date', '==', date).where('status', '==', 'COMPLETED').count().get();
  const active = after?.status === 'COMPLETED' && completedToday.data().count <= MAX_CHALLENGES_PER_DAY;
  await setXp(uid, `challenge:${doc.challengeId}:${date}`, 'CHALLENGE', challengeXp(doc.challengeId), date, active);
  await recomputeUser(uid);
});

export const onJournalWritten = onDocumentWritten('journal_entries/{entryId}', async (event) => {
  const after = event.data?.after.data();
  const doc = after ?? event.data?.before.data();
  if (!doc) return;
  const hasContent = !!after && after.deleted !== true &&
    (after.mood || ['accomplished', 'learned', 'improve', 'gratitude', 'content'].some((k) => String(after[k] ?? '').trim().length > 0));
  await setXp(doc.userId, `journal:${doc.date}`, 'JOURNAL', JOURNAL_XP, doc.date, hasContent);
  await recomputeUser(doc.userId);
});

/** Sharing settings changed → refresh the public profile. */
export const onUserWritten = onDocumentWritten('users/{uid}', async (event) => {
  const before = event.data?.before.data();
  const after = event.data?.after.data();
  if (!after) return;
  const shieldsChanged = JSON.stringify(before?.preferences?.shields ?? null) !== JSON.stringify(after.preferences?.shields ?? null);
  if (JSON.stringify(before?.sharing) !== JSON.stringify(after.sharing) || before?.name !== after.name || shieldsChanged) await recomputeUser(event.params.uid);
});

// ------------------------------------------------------------------ subscriptions

async function verifyWithPlay(token: string, productId: string) {
  const auth = new google.auth.GoogleAuth({ scopes: ['https://www.googleapis.com/auth/androidpublisher'] });
  const publisher = google.androidpublisher({ version: 'v3', auth });
  const res = await publisher.purchases.subscriptionsv2.get({ packageName: PACKAGE_NAME.value(), token });
  const sub = res.data;
  const line = sub.lineItems?.find((l) => l.productId === productId) ?? sub.lineItems?.[0];
  const expiresAt = line?.expiryTime ? Date.parse(line.expiryTime) : 0;
  const active = ['SUBSCRIPTION_STATE_ACTIVE', 'SUBSCRIPTION_STATE_IN_GRACE_PERIOD'].includes(sub.subscriptionState ?? '') && expiresAt > Date.now();
  if (active && sub.acknowledgementState === 'ACKNOWLEDGEMENT_STATE_PENDING') {
    await publisher.purchases.subscriptions.acknowledge({ packageName: PACKAGE_NAME.value(), subscriptionId: productId, token });
  }
  return { active, expiresAt, productId: line?.productId ?? productId };
}

async function writeEntitlement(uid: string, productId: string, active: boolean, expiresAt: number) {
  await db.collection('entitlements').doc(uid).set({
    userId: uid, plan: active ? (PRODUCTS[productId] ?? 'MONTHLY') : 'FREE', expiresAt: active ? expiresAt : 0, verified: true, updatedAt: Date.now(),
  });
  await db.collection('users').doc(uid).set({ subscriptionStatus: active ? 'premium' : 'free' }, { merge: true });
}

export const verifyPurchase = onCall(async (req) => {
  const uid = requireAuth(req);
  const { purchaseToken, productId } = (req.data ?? {}) as { purchaseToken?: string; productId?: string };
  if (!purchaseToken || !productId || !PRODUCTS[productId]) throw new HttpsError('invalid-argument', 'Unknown product.');
  const tokenRef = db.collection('purchase_tokens').doc(purchaseToken);
  const owner = (await tokenRef.get()).get('uid');
  if (owner && owner !== uid) throw new HttpsError('permission-denied', 'This purchase belongs to another account.');
  const result = await verifyWithPlay(purchaseToken, productId);
  await tokenRef.set({ uid, productId, updatedAt: Date.now() });
  await writeEntitlement(uid, productId, result.active, result.expiresAt);
  return { active: result.active, expiresAt: result.expiresAt };
});

/** Google Play Real-time Developer Notifications (renewals, cancellations, refunds). Topic: play-billing. */
export const playBillingNotifications = onMessagePublished('play-billing', async (event) => {
  const payload = event.data.message.json as { subscriptionNotification?: { purchaseToken: string; subscriptionId: string } };
  const n = payload.subscriptionNotification;
  if (!n) return;
  const uid = (await db.collection('purchase_tokens').doc(n.purchaseToken).get()).get('uid') as string | undefined;
  if (!uid) return;
  const result = await verifyWithPlay(n.purchaseToken, n.subscriptionId);
  await writeEntitlement(uid, n.subscriptionId, result.active, result.expiresAt);
});

// ------------------------------------------------------------------ social

function randomCode(): string {
  const alphabet = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  return Array.from({ length: 8 }, () => alphabet[Math.floor(Math.random() * alphabet.length)]).join('');
}

async function isBlocked(a: string, b: string): Promise<boolean> {
  const [x, y] = await Promise.all([db.collection('blocks').doc(`${a}_${b}`).get(), db.collection('blocks').doc(`${b}_${a}`).get()]);
  return x.exists || y.exists;
}

export const ensureFriendCode = onCall(async (req) => {
  const uid = requireAuth(req);
  const ref = db.collection('public_profiles').doc(uid);
  const existing = (await ref.get()).get('friendCode') as string | undefined;
  if (existing) return { friendCode: existing };
  for (let i = 0; i < 5; i++) {
    const code = randomCode();
    const codeRef = db.collection('friend_codes').doc(code);
    const ok = await db.runTransaction(async (t) => {
      if ((await t.get(codeRef)).exists) return false;
      t.set(codeRef, { uid });
      t.set(ref, { uid, friendCode: code, visible: false }, { merge: true });
      return true;
    });
    if (ok) return { friendCode: code };
  }
  throw new HttpsError('resource-exhausted', 'Try again.');
});

export const sendFriendRequest = onCall(async (req) => {
  const uid = requireAuth(req);
  const code = String((req.data as { friendCode?: string })?.friendCode ?? '').trim().toUpperCase();
  const target = (await db.collection('friend_codes').doc(code).get()).get('uid') as string | undefined;
  if (!target) throw new HttpsError('not-found', 'No one has that code. Check it and try again.');
  if (target === uid) throw new HttpsError('invalid-argument', "That's your own code.");
  if (await isBlocked(uid, target)) throw new HttpsError('permission-denied', "You can't add this person.");
  const id = friendshipId(uid, target);
  const ref = db.collection('friendships').doc(id);
  const snap = await ref.get();
  if (snap.exists && snap.get('status') === 'accepted') throw new HttpsError('already-exists', "You're already friends.");
  // If they already asked us, accept instead of creating a second request.
  if (snap.exists && snap.get('senderId') === target) {
    await ref.update({ status: 'accepted', updatedAt: Date.now() });
  } else {
    await ref.set({ friendshipId: id, senderId: uid, receiverId: target, participants: [uid, target], status: 'pending', createdAt: Date.now() });
    const name = (await db.collection('users').doc(uid).get()).get('name') ?? 'Someone';
    await notify(target, 'New friend request', `${name} wants to grow together on 1% Better.`, 'friends');
  }
  return { ok: true };
});

export const respondFriendRequest = onCall(async (req) => {
  const uid = requireAuth(req);
  const { friendshipId: id, accept } = (req.data ?? {}) as { friendshipId?: string; accept?: boolean };
  const ref = db.collection('friendships').doc(String(id));
  const snap = await ref.get();
  if (!snap.exists || snap.get('receiverId') !== uid) throw new HttpsError('permission-denied', 'Not your request.');
  if (accept) {
    await ref.update({ status: 'accepted', updatedAt: Date.now() });
    const name = (await db.collection('users').doc(uid).get()).get('name') ?? 'Your friend';
    await notify(snap.get('senderId'), 'Friend request accepted', `${name} accepted your request.`, 'friends');
  } else {
    await ref.delete();
  }
  return { ok: true };
});

export const removeFriend = onCall(async (req) => {
  const uid = requireAuth(req);
  const ref = db.collection('friendships').doc(String((req.data as { friendshipId?: string })?.friendshipId));
  const snap = await ref.get();
  if (snap.exists && (snap.get('participants') as string[]).includes(uid)) await ref.delete();
  return { ok: true };
});

export const blockUser = onCall(async (req) => {
  const uid = requireAuth(req);
  const target = String((req.data as { targetUid?: string })?.targetUid);
  await db.collection('blocks').doc(`${uid}_${target}`).set({ blocker: uid, blocked: target, createdAt: Date.now() });
  await db.collection('friendships').doc(friendshipId(uid, target)).delete().catch(() => undefined);
  return { ok: true };
});

export const reportUser = onCall(async (req) => {
  const uid = requireAuth(req);
  const { targetUid, reason } = (req.data ?? {}) as { targetUid?: string; reason?: string };
  if (!targetUid || !reason) throw new HttpsError('invalid-argument', 'Tell us what happened.');
  await db.collection('reports').add({ reporter: uid, target: targetUid, reason: String(reason).slice(0, 1000), createdAt: Date.now(), status: 'open' });
  return { ok: true };
});

export const createGroup = onCall(async (req) => {
  const uid = requireAuth(req);
  const name = String((req.data as { name?: string })?.name ?? '').trim();
  if (name.length < 2 || name.length > 40) throw new HttpsError('invalid-argument', 'Group names are 2–40 characters.');
  const owned = await db.collection('groups').where('createdBy', '==', uid).count().get();
  if (owned.data().count >= 10) throw new HttpsError('resource-exhausted', 'You can create up to 10 groups.');
  const ref = db.collection('groups').doc();
  await ref.set({ groupId: ref.id, name, createdBy: uid, members: [uid], inviteCode: randomCode(), createdAt: Date.now() });
  return { groupId: ref.id };
});

export const joinGroup = onCall(async (req) => {
  const uid = requireAuth(req);
  const code = String((req.data as { inviteCode?: string })?.inviteCode ?? '').trim().toUpperCase();
  const q = await db.collection('groups').where('inviteCode', '==', code).limit(1).get();
  if (q.empty) throw new HttpsError('not-found', 'No group has that code.');
  const g = q.docs[0];
  if ((g.get('members') as string[]).length >= 50) throw new HttpsError('resource-exhausted', 'This group is full.');
  await g.ref.update({ members: FieldValue.arrayUnion(uid) });
  return { groupId: g.id };
});

export const leaveGroup = onCall(async (req) => {
  const uid = requireAuth(req);
  const ref = db.collection('groups').doc(String((req.data as { groupId?: string })?.groupId));
  await ref.update({ members: FieldValue.arrayRemove(uid) }).catch(() => undefined);
  return { ok: true };
});

/** Weekly XP among friends or one group — only people who share XP appear (plus yourself). */
export const getLeaderboard = onCall(async (req) => {
  const uid = requireAuth(req);
  const groupId = (req.data as { groupId?: string | null })?.groupId ?? null;
  let members: string[];
  if (groupId) {
    const g = await db.collection('groups').doc(groupId).get();
    if (!g.exists || !(g.get('members') as string[]).includes(uid)) throw new HttpsError('permission-denied', 'Not a member.');
    members = g.get('members');
  } else {
    const f = await db.collection('friendships').where('participants', 'array-contains', uid).where('status', '==', 'accepted').get();
    members = [uid, ...f.docs.map((d) => (d.get('participants') as string[]).find((p) => p !== uid)!)];
  }
  const monday = mondayOf(localToday(await userZone(uid)));
  const rows = [];
  for (const m of members.slice(0, 100)) {
    const p = await db.collection('public_profiles').doc(m).get();
    if (m !== uid && (p.get('visible') !== true || p.get('weeklyXp') == null)) continue;
    let weekly = p.get('weekOf') === monday ? (p.get('weeklyXp') as number | null) ?? 0 : 0;
    if (m === uid) {
      const xp = await db.collection('xp_events').where('userId', '==', uid).where('date', '>=', monday).get();
      weekly = xp.docs.reduce((s, d) => s + (d.get('amount') as number), 0);
    }
    rows.push({ uid: m, name: p.get('name') ?? '', weeklyXp: weekly });
  }
  rows.sort((a, b) => b.weeklyXp - a.weeklyXp);
  return { rows };
});

/** Monday reset: weekly XP on public profiles goes back to zero until users earn again. */
export const weeklyReset = onSchedule({ schedule: 'every monday 00:10', timeZone: 'UTC' }, async () => {
  const monday = mondayOf(new Date().toISOString().slice(0, 10));
  const stale = await db.collection('public_profiles').where('weekOf', '<', monday).get();
  const batch = db.batch();
  stale.docs.slice(0, 450).forEach((d) => batch.update(d.ref, { weeklyXp: d.get('weeklyXp') == null ? null : 0, weekOf: monday }));
  await batch.commit();
});

// ------------------------------------------------------------------ account deletion

/** When an Auth account is deleted, remove every document that belongs to it. */
export const onAccountDeleted = functionsV1.auth.user().onDelete(async (user) => {
  const uid = user.uid;
  const owned = ['habits', 'habit_completions', 'daily_progress', 'user_challenges', 'custom_challenges', 'journal_entries',
    'user_achievements', 'xp_events', 'notifications'];
  for (const col of owned) {
    let snap = await db.collection(col).where('userId', '==', uid).limit(400).get();
    while (!snap.empty) {
      const batch = db.batch();
      snap.docs.forEach((d) => batch.delete(d.ref));
      await batch.commit();
      snap = await db.collection(col).where('userId', '==', uid).limit(400).get();
    }
  }
  const code = (await db.collection('public_profiles').doc(uid).get()).get('friendCode');
  if (code) await db.collection('friend_codes').doc(code).delete();
  await Promise.all([
    db.collection('users').doc(uid).delete(),
    db.collection('public_profiles').doc(uid).delete(),
    db.collection('entitlements').doc(uid).delete(),
  ]);
  const friendships = await db.collection('friendships').where('participants', 'array-contains', uid).get();
  await Promise.all(friendships.docs.map((d) => d.ref.delete()));
  const groups = await db.collection('groups').where('members', 'array-contains', uid).get();
  await Promise.all(groups.docs.map((g) => g.ref.update({ members: FieldValue.arrayRemove(uid) })));
});
