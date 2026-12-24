import { test } from 'node:test';
import assert from 'node:assert/strict';
import { checkSubmission, decideCorrections, missingFields, normaliseField } from './checks.mjs';

test('accepts and cleans a good submission', () => {
  const r = checkSubmission({ name: '  Oud  Wood ', brand: 'Tom Ford', mainAccords: ['Woody', 'woody', 'oud'], longevity: 'Long Lasting', year: '2007', country: 'united states' });
  assert.equal(r.ok, true);
  assert.equal(r.fragrance.name, 'Oud Wood');
  assert.deepEqual(r.fragrance.mainAccords, ['woody', 'oud']);
  assert.equal(r.fragrance.longevity, 'long lasting');
  assert.equal(r.fragrance.country, 'United States');
});

test('drops invalid optional fields instead of rejecting', () => {
  const r = checkSubmission({ name: 'X', brand: 'Y', mainAccords: ['fresh'], longevity: 'forever', year: '3020', price: -5 });
  assert.equal(r.ok, true);
  assert.equal(r.fragrance.longevity, undefined);
  assert.equal(r.fragrance.year, undefined);
  assert.equal(r.fragrance.price, undefined);
});

test('rejects empty, spammy or bare submissions', () => {
  assert.equal(checkSubmission({ name: '', brand: 'Y', mainAccords: ['a'] }).ok, false);
  assert.equal(checkSubmission({ name: 'buy at www.x.com', brand: 'Y', mainAccords: ['a'] }).ok, false);
  assert.equal(checkSubmission({ name: 'X', brand: 'Y' }).ok, false);
});

test('fills only missing fields', () => {
  assert.deepEqual(missingFields({ longevity: 'weak', year: '' }, { longevity: 'moderate', year: '2001', mainAccords: [] }), { year: '2001' });
});

test('applies a correction only when two users agree', () => {
  const r = decideCorrections([
    { id: '1', fragranceId: 'f', field: 'year', value: '2010', submittedBy: 'a' },
    { id: '2', fragranceId: 'f', field: 'year', value: '2010', submittedBy: 'a' },
    { id: '3', fragranceId: 'f', field: 'sillage', value: 'Strong', submittedBy: 'a' },
    { id: '4', fragranceId: 'f', field: 'sillage', value: 'strong', submittedBy: 'b' },
    { id: '5', fragranceId: 'f', field: 'name', value: 'Hack', submittedBy: 'c' },
    { id: '6', fragranceId: 'f', field: 'price', value: 'free', submittedBy: 'c' },
  ]);
  assert.deepEqual(r.apply, [{ fragranceId: 'f', field: 'sillage', value: 'strong', ids: ['3', '4'] }]);
  assert.deepEqual(r.reject.map((x) => x.id), ['5', '6']);
});

test('normalises gender', () => {
  assert.equal(normaliseField('gender', 'For Men'), 'for men');
  assert.equal(normaliseField('gender', 'unisex'), undefined);
});
