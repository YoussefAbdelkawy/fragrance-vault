// Catalogue bot: keeps the shared fragrance catalogue up to date without a
// person moderating it. Run by .github/workflows/catalogue-bot.yml.
//
// Each run:
//  0. Publishes firestore.rules.
//  1. Adds any starter-catalogue fragrance the database is missing.
//  2. Checks every pending community submission. Good ones are published,
//     duplicates fill in missing details on the existing entry, and the rest
//     are rejected with a reason the submitter can read.
//  3. Applies corrections that enough different users agree on.
//  4. Writes a summary to meta/bot, shown in the app's Catalogue screen.
import { readFileSync } from 'node:fs';
import { initializeApp, cert } from 'firebase-admin/app';
import { getFirestore, FieldValue } from 'firebase-admin/firestore';
import { getSecurityRules } from 'firebase-admin/security-rules';
import { checkSubmission, decideCorrections, dedupeKey, missingFields } from './checks.mjs';

const DRY_RUN = process.env.DRY_RUN === 'true';
const MAX_PER_USER = 10;

initializeApp({ credential: cert(JSON.parse(process.env.FIREBASE_SERVICE_ACCOUNT)) });
const db = getFirestore();

function starterToDoc(o) {
  const layer = (xs) => (xs ?? []).map((name) => ({ name }));
  const doc = {
    name: o.name, brand: o.brand, mainAccords: o.mainAccords ?? [],
    notes: { Top: layer(o.notes?.top), Middle: layer(o.notes?.middle), Base: layer(o.notes?.base) },
    source: 'starter',
  };
  for (const k of ['gender', 'oilType', 'longevity', 'sillage', 'price', 'year', 'country', 'seasonRanking', 'blindBuyScore']) {
    if (o[k] !== undefined && o[k] !== null && o[k] !== '') doc[k] = o[k];
  }
  return doc;
}

async function commitAll(writes) {
  if (DRY_RUN) return;
  for (let i = 0; i < writes.length; i += 400) {
    const batch = db.batch();
    writes.slice(i, i + 400).forEach((w) => w(batch));
    await batch.commit();
  }
}

// Publishes firestore.rules through the Rules API. Uses the same service
// account as the rest of the bot, so no extra Google Cloud roles are needed.
async function publishRules() {
  if (DRY_RUN) return 'skipped (dry run)';
  const source = readFileSync(new URL('../../firestore.rules', import.meta.url), 'utf8');
  const current = await getSecurityRules().getFirestoreRuleset().catch(() => null);
  if (current?.source?.[0]?.content === source) return 'unchanged';
  await getSecurityRules().releaseFirestoreRulesetFromSource(source);
  return 'published';
}

async function main() {
  const rules = await publishRules();
  console.log(`Firestore rules: ${rules}`);
  const summary = { seeded: 0, published: 0, merged: 0, rejected: 0, corrected: 0, correctionsRejected: 0 };
  const writes = [];

  const catalogue = await db.collection('fragrances').get();
  const byKey = new Map(catalogue.docs.map((d) => [dedupeKey(d.data()), d]));

  // 1. Starter catalogue.
  const starter = JSON.parse(readFileSync(new URL('../../app/src/main/assets/catalogue/starter.json', import.meta.url))).fragrances;
  for (const o of starter) {
    if (byKey.has(dedupeKey(o))) continue;
    const ref = db.collection('fragrances').doc(o.id);
    writes.push((b) => b.set(ref, starterToDoc(o)));
    byKey.set(dedupeKey(o), { id: o.id, ref, data: () => starterToDoc(o) });
    summary.seeded++;
  }

  // 2. Community submissions.
  const pending = await db.collection('fragrances_pending').where('status', '==', 'pending').get();
  const perUser = new Map();
  for (const doc of pending.docs) {
    const data = doc.data();
    const user = data.submittedBy ?? 'unknown';
    perUser.set(user, (perUser.get(user) ?? 0) + 1);
    const reject = (reason) => {
      writes.push((b) => {
        b.set(db.collection('fragrances_rejected').doc(), { ...data, status: 'rejected', reason, reviewedBy: 'bot', reviewedAt: Date.now() });
        b.delete(doc.ref);
      });
      summary.rejected++;
    };
    if (perUser.get(user) > MAX_PER_USER) { reject('Too many submissions at once. Try again tomorrow.'); continue; }
    const result = checkSubmission(data);
    if (!result.ok) { reject(result.reason); continue; }

    const existing = byKey.get(dedupeKey(result.fragrance));
    if (existing) {
      const fill = missingFields(existing.data(), result.fragrance);
      writes.push((b) => {
        if (Object.keys(fill).length) b.set(existing.ref, fill, { merge: true });
        b.delete(doc.ref);
      });
      summary.merged++;
      continue;
    }
    const ref = db.collection('fragrances').doc();
    const published = { ...result.fragrance, source: 'community', submittedBy: user, approvedBy: 'bot', approvedAt: Date.now() };
    writes.push((b) => { b.set(ref, published); b.delete(doc.ref); });
    byKey.set(dedupeKey(published), { id: ref.id, ref, data: () => published });
    summary.published++;
  }

  // 3. Corrections.
  const open = await db.collection('corrections').where('status', '==', 'open').get();
  const decision = decideCorrections(open.docs.map((d) => ({ id: d.id, ...d.data() })));
  const ids = new Set(catalogue.docs.map((d) => d.id));
  for (const a of decision.apply) {
    if (!ids.has(a.fragranceId)) continue;
    writes.push((b) => {
      b.set(db.collection('fragrances').doc(a.fragranceId), { [a.field]: a.value }, { merge: true });
      a.ids.forEach((id) => b.update(db.collection('corrections').doc(id), { status: 'applied', appliedAt: Date.now() }));
    });
    summary.corrected++;
  }
  for (const r of decision.reject) {
    writes.push((b) => b.update(db.collection('corrections').doc(r.id), { status: 'rejected', reason: r.reason }));
    summary.correctionsRejected++;
  }

  writes.push((b) => b.set(db.collection('meta').doc('bot'), { ...summary, lastRun: FieldValue.serverTimestamp(), catalogueSize: byKey.size }));
  await commitAll(writes);
  console.log(`${DRY_RUN ? '[dry run] ' : ''}Catalogue bot finished:`, JSON.stringify({ ...summary, catalogueSize: byKey.size }));
}

main().catch((e) => { console.error(e); process.exit(1); });
