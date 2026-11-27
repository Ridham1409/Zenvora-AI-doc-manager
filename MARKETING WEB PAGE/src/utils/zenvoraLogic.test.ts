import test from 'node:test';
import assert from 'node:assert/strict';
import { SITE_CONTENT } from '../data/content';
import {
  calculateGovtFormResize,
  filterTools,
  matchZenAiDemo,
  parseRoute,
  validateDeleteAccountRequest,
} from './zenvoraLogic';

test('parseRoute resolves root and Play Store legal pages cleanly', () => {
  assert.equal(parseRoute('/'), '/');
  assert.equal(parseRoute('/zenvora'), '/');
  assert.equal(parseRoute('/zenvora/'), '/');
  assert.equal(parseRoute('/privacy-policy'), '/privacy-policy');
  assert.equal(parseRoute('/zenvora/privacy-policy'), '/privacy-policy');
  assert.equal(parseRoute('/zenvora/terms'), '/terms');
  assert.equal(parseRoute('/zenvora/delete-account'), '/delete-account');
  assert.equal(parseRoute('/unknown-path'), '/');
});

test('calculateGovtFormResize stays within KB limit and never inflates smaller files', () => {
  const photo = calculateGovtFormResize('photo', 1420, 50);
  assert.equal(photo.withinLimit, true);
  assert.equal(photo.outputKb, 48);
  assert.equal(photo.widthPx, 413);
  assert.equal(photo.heightPx, 531);

  const sign = calculateGovtFormResize('signature', 320, 20);
  assert.equal(sign.withinLimit, true);
  assert.equal(sign.outputKb, 19);

  const smallAlready = calculateGovtFormResize('photo', 34, 50);
  assert.equal(smallAlready.outputKb, 34);
  assert.equal(smallAlready.reductionPercent, 0);
});

test('filterTools exposes 30+ tools and filters by category and search query', () => {
  assert.ok(SITE_CONTENT.tools.length >= 30, 'Expected at least 30 tools in SITE_CONTENT');
  const signatureTools = filterTools(SITE_CONTENT.tools, 'signature', 'All');
  assert.ok(signatureTools.some((t) => t.id === 'signature-resize'));

  const imageCategory = filterTools(SITE_CONTENT.tools, '', 'Image & Forms');
  assert.ok(imageCategory.length >= 5);
  assert.ok(imageCategory.every((t) => t.category === 'Image & Forms'));
});

test('matchZenAiDemo matches Gujarati, Hindi, and English requests accurately', () => {
  const guj = matchZenAiDemo(SITE_CONTENT.zenAi.demos, 'Ridham nu license batav');
  assert.equal(guj.id, 'gujarati');

  const hin = matchZenAiDemo(SITE_CONTENT.zenAi.demos, 'मेरा 10th ka marksheet dikhao');
  assert.equal(hin.id, 'hindi');

  const eng = matchZenAiDemo(SITE_CONTENT.zenAi.demos, "Give me Ridham's license");
  assert.equal(eng.id, 'english');
});

test('validateDeleteAccountRequest validates email/phone and builds mailto fallback', () => {
  const empty = validateDeleteAccountRequest('', '', 'support@example.com');
  assert.equal(empty.valid, false);

  const badContact = validateDeleteAccountRequest('not-valid', 'Please delete', 'support@example.com');
  assert.equal(badContact.valid, false);

  const shortReason = validateDeleteAccountRequest('user@example.com', 'del', 'support@example.com');
  assert.equal(shortReason.valid, false);

  const validEmail = validateDeleteAccountRequest(
    'user@example.com',
    'Remove my Google sign-in record.',
    'support@example.com'
  );
  assert.equal(validEmail.valid, true);
  assert.ok(validEmail.mailtoHref?.startsWith('mailto:support@example.com'));

  const validPhone = validateDeleteAccountRequest(
    '+91 9876543210',
    'Remove my OTP account record.',
    'support@example.com'
  );
  assert.equal(validPhone.valid, true);
});
