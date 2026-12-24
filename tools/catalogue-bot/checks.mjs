// Pure checks used by the catalogue bot. No Firebase here, so they can be unit tested.

export const LONGEVITY = ['very weak', 'weak', 'moderate', 'long lasting', 'very long lasting'];
export const SILLAGE = ['intimate', 'soft', 'moderate', 'strong', 'enormous'];
export const GENDERS = ['for men', 'for women', 'for women and men'];
export const CORRECTABLE = ['longevity', 'sillage', 'year', 'country', 'price', 'oilType', 'gender', 'perfumers'];
export const CORRECTION_AGREEMENT = 2;

const clean = (s) => (typeof s === 'string' ? s.replace(/\s+/g, ' ').trim() : '');
const titleCase = (s) => s.replace(/\b([a-z])/g, (m) => m.toUpperCase());

export const dedupeKey = (f) => `${clean(f.brand)}_${clean(f.name)}`.toLowerCase();

/** Normalises one field value, or returns undefined when it is not acceptable. */
export function normaliseField(field, raw) {
  const v = clean(String(raw ?? ''));
  if (!v) return undefined;
  switch (field) {
    case 'longevity': return LONGEVITY.includes(v.toLowerCase()) ? v.toLowerCase() : undefined;
    case 'sillage': return SILLAGE.includes(v.toLowerCase()) ? v.toLowerCase() : undefined;
    case 'gender': return GENDERS.includes(v.toLowerCase()) ? v.toLowerCase() : undefined;
    case 'year': {
      const y = Number(v);
      return Number.isInteger(y) && y >= 1700 && y <= new Date().getFullYear() + 1 ? String(y) : undefined;
    }
    case 'price': {
      const p = Number(v);
      return Number.isFinite(p) && p > 0 && p <= 10000 ? Math.round(p * 100) / 100 : undefined;
    }
    case 'country': return v.length <= 40 && /^[\p{L} .'-]+$/u.test(v) ? titleCase(v.toLowerCase()) : undefined;
    case 'oilType': return v.length <= 40 ? v : undefined;
    case 'perfumers': return v.length <= 120 ? v : undefined;
    default: return undefined;
  }
}

const looksLikeSpam = (s) => /https?:|www\.|<|>|@/i.test(s);
const noteNames = (layer) => (Array.isArray(layer) ? layer.map((n) => clean(n?.name ?? n)).filter(Boolean) : []);

/**
 * Checks a community submission. Returns { ok: true, fragrance } with cleaned
 * fields, or { ok: false, reason } explaining what was wrong.
 */
export function checkSubmission(doc) {
  const name = clean(doc.name);
  const brand = clean(doc.brand);
  if (!name || !brand) return { ok: false, reason: 'Missing name or house.' };
  if (name.length > 80 || brand.length > 60) return { ok: false, reason: 'Name or house is too long.' };
  if (looksLikeSpam(name) || looksLikeSpam(brand)) return { ok: false, reason: 'Name or house contains a link or symbols.' };

  const accords = (Array.isArray(doc.mainAccords) ? doc.mainAccords : [])
    .map((a) => clean(a).toLowerCase()).filter((a) => a && a.length <= 30 && !looksLikeSpam(a));
  const notes = {
    Top: noteNames(doc.notes?.Top).slice(0, 20),
    Middle: noteNames(doc.notes?.Middle).slice(0, 20),
    Base: noteNames(doc.notes?.Base).slice(0, 20),
  };
  const noteCount = notes.Top.length + notes.Middle.length + notes.Base.length;
  if (accords.length === 0 && noteCount === 0) return { ok: false, reason: 'Add at least one accord or note.' };

  const fragrance = {
    name,
    brand,
    mainAccords: [...new Set(accords)].slice(0, 10),
    notes: {
      Top: notes.Top.map((n) => ({ name: n })),
      Middle: notes.Middle.map((n) => ({ name: n })),
      Base: notes.Base.map((n) => ({ name: n })),
    },
  };
  for (const field of CORRECTABLE) {
    const v = normaliseField(field, doc[field]);
    if (v !== undefined) fragrance[field] = v;
  }
  return { ok: true, fragrance };
}

/** Fields the existing entry lacks that the submission can fill in. */
export function missingFields(existing, incoming) {
  const out = {};
  for (const field of CORRECTABLE) {
    if ((existing[field] === undefined || existing[field] === null || existing[field] === '') && incoming[field] !== undefined) {
      out[field] = incoming[field];
    }
  }
  if ((!existing.mainAccords || existing.mainAccords.length === 0) && incoming.mainAccords?.length) {
    out.mainAccords = incoming.mainAccords;
  }
  return out;
}

/**
 * Groups open corrections and decides which to apply: a value is applied once
 * CORRECTION_AGREEMENT different users suggested it for the same field.
 * Returns { apply: [{ fragranceId, field, value, ids }], reject: [{ id, reason }] }.
 */
export function decideCorrections(corrections) {
  const reject = [];
  const groups = new Map();
  for (const c of corrections) {
    if (!CORRECTABLE.includes(c.field)) { reject.push({ id: c.id, reason: 'That field cannot be corrected.' }); continue; }
    const value = normaliseField(c.field, c.value);
    if (value === undefined) { reject.push({ id: c.id, reason: 'That value is not valid for this field.' }); continue; }
    const key = `${c.fragranceId}|${c.field}|${String(value).toLowerCase()}`;
    const g = groups.get(key) ?? { fragranceId: c.fragranceId, field: c.field, value, users: new Set(), ids: [] };
    g.users.add(c.submittedBy);
    g.ids.push(c.id);
    groups.set(key, g);
  }
  const apply = [...groups.values()]
    .filter((g) => g.users.size >= CORRECTION_AGREEMENT)
    .map(({ fragranceId, field, value, ids }) => ({ fragranceId, field, value, ids }));
  return { apply, reject };
}
