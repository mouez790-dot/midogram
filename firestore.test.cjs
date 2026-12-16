const { after, before, beforeEach, describe, it } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} = require('@firebase/rules-unit-testing');

const PROJECT_ID = 'demo-no-project';
const DATABASE_ID = 'ai-studio-midogram-acfd1373-036a-4659-9c10-22ef67e42de6';
const ALICE_UID = 'alice_uid';
const BOB_UID = 'bob_uid';
const DEV_UID = 'dev_uid';

let testEnv;

function pastTimestamp(msAgo = 1500) {
  return new Date(Date.now() - msAgo);
}

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      databaseId: DATABASE_ID,
      rules: fs.readFileSync('firestore.rules', 'utf8'),
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

describe('midogram Firestore Security Rules', () => {
  it('allows public get on appConfig/version, blocks normal writes, and allows developer updates', async () => {
    const now = pastTimestamp(2000);
    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      const db = ctx.firestore();
      await db.doc('appConfig/version').set({
        minVersionCode: 2,
        latestVersionCode: 2,
        updateUrl: 'https://example.com/update',
      });
      await db.doc(`developers/${DEV_UID}`).set({
        userId: DEV_UID,
        passcode: 'hash',
        createdAt: now,
      });
    });

    const unauthDb = testEnv.unauthenticatedContext().firestore();
    const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
    const devDb = testEnv.authenticatedContext(DEV_UID).firestore();

    await assertSucceeds(unauthDb.doc('appConfig/version').get());
    await assertFails(unauthDb.collection('appConfig').get());
    await assertFails(
      aliceDb.doc('appConfig/version').set({ minVersionCode: 1, latestVersionCode: 1 })
    );
    await assertSucceeds(
      devDb.doc('appConfig/version').set({
        minVersionCode: 3,
        latestVersionCode: 3,
        latestVersionName: '1.1.1',
        updateUrl: 'https://example.com/v3',
      })
    );
  });

  it('enforces zero-trust wallet balance rules: blocks forging money, lets developer grant, and allows buying Plus', async () => {
    const now = pastTimestamp(2000);
    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      const db = ctx.firestore();
      await db.doc(`users/${ALICE_UID}`).set({
        userId: ALICE_UID,
        username: 'alice',
        displayName: 'Alice',
        discoverable: true,
        walletBalance: 0,
        banned: false,
        createdAt: now,
        updatedAt: now,
      });
      await db.doc(`developers/${DEV_UID}`).set({
        userId: DEV_UID,
        passcode: 'hash',
        createdAt: now,
      });
    });

    const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
    const devDb = testEnv.authenticatedContext(DEV_UID).firestore();

    // Alice cannot forge money or buy Plus with 0 balance
    await assertFails(
      aliceDb.doc(`users/${ALICE_UID}`).update({
        walletBalance: 9999,
        updatedAt: pastTimestamp(500),
      })
    );
    await assertFails(
      aliceDb.doc(`users/${ALICE_UID}`).update({
        walletBalance: 0,
        plusActive: true,
        plusExpiresAt: Date.now() + 3600000,
        updatedAt: pastTimestamp(500),
      })
    );

    // Developer can grant Alice 100$
    await assertSucceeds(
      devDb.doc(`users/${ALICE_UID}`).update({
        walletBalance: 100,
        updatedAt: pastTimestamp(400),
      })
    );

    // Alice can buy 1-hour Plus for 100$
    await assertSucceeds(
      aliceDb.doc(`users/${ALICE_UID}`).update({
        walletBalance: 0,
        plusActive: true,
        plusExpiresAt: Date.now() + 3600000,
        updatedAt: pastTimestamp(200),
      })
    );
  });

  it('prevents normal users from granting themselves Plus or changing appIcon without Plus, and lets developer grant Plus', async () => {
    const now = pastTimestamp(2000);
    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      const db = ctx.firestore();
      await db.doc(`users/${ALICE_UID}`).set({
        userId: ALICE_UID,
        username: 'alice',
        displayName: 'Alice',
        discoverable: true,
        plus: false,
        banned: false,
        createdAt: now,
        updatedAt: now,
      });
      await db.doc(`developers/${DEV_UID}`).set({
        userId: DEV_UID,
        passcode: 'hash_checked_on_create',
        createdAt: now,
      });
    });

    const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
    const devDb = testEnv.authenticatedContext(DEV_UID).firestore();

    await assertFails(
      aliceDb.doc(`users/${ALICE_UID}`).update({
        plus: true,
        updatedAt: pastTimestamp(500),
      })
    );
    await assertFails(
      aliceDb.doc(`users/${ALICE_UID}`).update({
        appIcon: 'gold',
        updatedAt: pastTimestamp(500),
      })
    );

    await assertSucceeds(
      devDb.doc(`users/${ALICE_UID}`).update({
        plus: true,
        updatedAt: pastTimestamp(400),
      })
    );

    await assertSucceeds(
      aliceDb.doc(`users/${ALICE_UID}`).update({
        appIcon: 'gold',
        updatedAt: pastTimestamp(200),
      })
    );
  });

  it('prevents banned users from updating or deleting their profile', async () => {
    const now = pastTimestamp(3000);
    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      await ctx.firestore().doc(`users/${BOB_UID}`).set({
        userId: BOB_UID,
        username: 'bob',
        displayName: 'Bob',
        discoverable: true,
        banned: true,
        createdAt: now,
        updatedAt: now,
      });
    });

    const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
    await assertFails(
      bobDb.doc(`users/${BOB_UID}`).update({
        bio: 'trying to bypass',
        updatedAt: pastTimestamp(500),
      })
    );
    await assertFails(bobDb.doc(`users/${BOB_UID}`).delete());
  });

  it('allows developer to delete any post while blocking unrelated users', async () => {
    const now = pastTimestamp(3000);
    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      const db = ctx.firestore();
      await db.doc(`developers/${DEV_UID}`).set({
        userId: DEV_UID,
        passcode: 'dev',
        createdAt: now,
      });
      await db.doc('posts/post_alice').set({
        authorId: ALICE_UID,
        authorName: 'Alice',
        authorUsername: 'alice',
        caption: 'Hello world',
        likesCount: 0,
        commentsCount: 0,
        visibility: 'PUBLIC',
        createdAt: now,
        updatedAt: now,
      });
    });

    const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
    const devDb = testEnv.authenticatedContext(DEV_UID).firestore();

    await assertFails(bobDb.doc('posts/post_alice').delete());
    await assertSucceeds(devDb.doc('posts/post_alice').delete());
  });

  it('allows host liveStream heartbeat/end and allows viewers to close only stale streams (>60s)', async () => {
    const recent = pastTimestamp(5000);
    const stale = pastTimestamp(90_000);

    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      const db = ctx.firestore();
      await db.doc('liveStreams/stream_fresh').set({
        hostId: ALICE_UID,
        hostName: 'Alice',
        hostUsername: 'alice',
        title: 'Fresh Live',
        liveActive: true,
        viewerCount: 1,
        heartsCount: 0,
        startedAt: recent,
        updatedAt: recent,
        lastSeenAt: recent,
      });
      await db.doc('liveStreams/stream_stale').set({
        hostId: ALICE_UID,
        hostName: 'Alice',
        hostUsername: 'alice',
        title: 'Stale Live',
        liveActive: true,
        viewerCount: 1,
        heartsCount: 0,
        startedAt: stale,
        updatedAt: stale,
        lastSeenAt: stale,
      });
    });

    const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
    const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

    // Bob cannot close a fresh stream
    await assertFails(
      bobDb.doc('liveStreams/stream_fresh').update({
        liveActive: false,
        endedAt: pastTimestamp(500),
        updatedAt: pastTimestamp(500),
      })
    );

    // Bob can close a stale (>60s) stream
    await assertSucceeds(
      bobDb.doc('liveStreams/stream_stale').update({
        liveActive: false,
        endedAt: pastTimestamp(500),
        updatedAt: pastTimestamp(500),
      })
    );

    // Alice can heartbeat and end her own fresh stream
    await assertSucceeds(
      aliceDb.doc('liveStreams/stream_fresh').update({
        lastSeenAt: pastTimestamp(400),
        updatedAt: pastTimestamp(400),
      })
    );
    await assertSucceeds(
      aliceDb.doc('liveStreams/stream_fresh').update({
        liveActive: false,
        endedAt: pastTimestamp(200),
        updatedAt: pastTimestamp(200),
      })
    );
  });

  it('unlocks developer mode with the updated passcode only for non-banned users', async () => {
    const now = pastTimestamp(2000);
    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      const db = ctx.firestore();
      await db.doc(`users/${ALICE_UID}`).set({
        userId: ALICE_UID,
        username: 'alice',
        displayName: 'Alice',
        discoverable: true,
        banned: false,
        createdAt: now,
        updatedAt: now,
      });
      await db.doc(`users/${BOB_UID}`).set({
        userId: BOB_UID,
        username: 'bob',
        displayName: 'Bob',
        discoverable: true,
        banned: true,
        createdAt: now,
        updatedAt: now,
      });
    });

    const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
    const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

    await assertFails(
      aliceDb.doc(`developers/${ALICE_UID}`).set({
        userId: ALICE_UID,
        passcode: 'wrong_code',
        createdAt: pastTimestamp(500),
      })
    );

    await assertFails(
      bobDb.doc(`developers/${BOB_UID}`).set({
        userId: BOB_UID,
        passcode: '0561666045',
        createdAt: pastTimestamp(500),
      })
    );

    await assertSucceeds(
      aliceDb.doc(`developers/${ALICE_UID}`).set({
        userId: ALICE_UID,
        passcode: '0561666045',
        createdAt: pastTimestamp(500),
      })
    );
  });
});
