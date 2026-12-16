import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import {
  isAuthorizedUser,
  isAllowedChat,
  parseCommand,
  detectConversationalIntent,
  formatConversationContext,
  parseCallbackData,
  buildPrKeyboard,
  buildFeedbackKeyboard,
  buildHandoffIssuePayload,
  formatPrListMessage,
  togglePauseFile,
} from './telegram-orchestrator.mjs';

test('isAuthorizedUser enforces strict owner whitelist', () => {
  assert.equal(isAuthorizedUser(123456, '123456'), true);
  assert.equal(isAuthorizedUser('123456', '123456'), true);
  assert.equal(isAuthorizedUser(999999, '123456'), false);
  assert.equal(isAuthorizedUser(null, '123456'), false);
  assert.equal(isAuthorizedUser(123456, ''), false);
});

test('isAllowedChat restricts to configured group when set', () => {
  assert.equal(isAllowedChat(-100123, ''), true);
  assert.equal(isAllowedChat(-100123, '-100123'), true);
  assert.equal(isAllowedChat(-100999, '-100123'), false);
});

test('parseCommand handles bot mention suffix and multi-word args', () => {
  assert.deepEqual(parseCommand('/advisor@YourRefriBot nên merge PR 212 không?'), {
    command: 'advisor',
    args: 'nên merge PR 212 không?',
  });
  assert.deepEqual(parseCommand('/prs'), { command: 'prs', args: '' });
  assert.equal(parseCommand('hello world'), null);
});

test('parseCallbackData parses valid actions and rejects tampered strings', () => {
  assert.deepEqual(parseCallbackData('approve:215'), { action: 'approve', prNumber: 215 });
  assert.deepEqual(parseCallbackData('advisor:42'), { action: 'advisor', prNumber: 42 });
  assert.deepEqual(parseCallbackData('handoff:issue'), { action: 'handoff', mode: 'issue' });
  assert.deepEqual(parseCallbackData('handoff:run'), { action: 'handoff', mode: 'run' });
  assert.deepEqual(parseCallbackData('runfix:99'), { action: 'runfix', issueNumber: 99 });
  assert.equal(parseCallbackData('merge:215'), null);
  assert.equal(parseCallbackData('approve:215;rm -rf'), null);
});

test('buildPrKeyboard creates approve, changes, advisor, expert, and link buttons', () => {
  const kb = buildPrKeyboard(88, 'https://github.com/anhvb702/thuc-tap-sinh/pull/88');
  assert.equal(kb.inline_keyboard.length, 3);
  assert.equal(kb.inline_keyboard[0][0].callback_data, 'approve:88');
  assert.equal(kb.inline_keyboard[1][0].callback_data, 'advisor:88');
  assert.equal(kb.inline_keyboard[2][0].url, 'https://github.com/anhvb702/thuc-tap-sinh/pull/88');
});

test('formatPrListMessage handles empty and populated lists', () => {
  assert.ok(formatPrListMessage([]).includes('không có Pull Request'));
  const msg = formatPrListMessage([
    { number: 10, title: 'Fix pantry', headRefName: 'fix/pantry', baseRefName: 'developer', url: 'https://example.com/10' },
  ]);
  assert.ok(msg.includes('#10 Fix pantry'));
  assert.ok(msg.includes('fix/pantry → developer'));
});

test('togglePauseFile creates and removes kill-switch file in temp sandbox', () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'yourrefri-tg-'));
  const pauseFile = path.join(tmpDir, 'PAUSE_AUTOFIX');
  try {
    assert.equal(togglePauseFile(pauseFile, true), true);
    assert.equal(fs.existsSync(pauseFile), true);
    assert.equal(togglePauseFile(pauseFile, false), false);
    assert.equal(fs.existsSync(pauseFile), false);
  } finally {
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});

test('detectConversationalIntent routes natural Vietnamese messages, replies, and actions', () => {
  assert.deepEqual(
    detectConversationalIntent('tách 2 PR thay vì 5 PR được không?', '[Advisor]\nKhuyến nghị HOLD'),
    { type: 'chat', role: 'advisor', prompt: 'tách 2 PR thay vì 5 PR được không?' }
  );
  assert.deepEqual(
    detectConversationalIntent('phần Cloudflare KV có cần rate limit không?', '[Expert]\nỔn'),
    { type: 'chat', role: 'expert', prompt: 'phần Cloudflare KV có cần rate limit không?' }
  );
  assert.deepEqual(
    detectConversationalIntent('both: nên merge PR 212 luôn hay tách?', ''),
    { type: 'chat', role: 'both', prompt: 'nên merge PR 212 luôn hay tách?' }
  );
  assert.deepEqual(
    detectConversationalIntent('xem có PR nào đang mở không', ''),
    { type: 'action', action: 'prs' }
  );
  assert.deepEqual(
    detectConversationalIntent('tạm dừng autofix giúp tôi', ''),
    { type: 'action', action: 'pause' }
  );
  assert.deepEqual(
    detectConversationalIntent('2 đứa cùng bàn xem nên làm gì trước', ''),
    { type: 'chat', role: 'both', prompt: '2 đứa cùng bàn xem nên làm gì trước' }
  );
  assert.deepEqual(
    detectConversationalIntent('kiểm tra lại lỗi gradle với firebase', ''),
    { type: 'chat', role: 'expert', prompt: 'kiểm tra lại lỗi gradle với firebase' }
  );
});

test('formatConversationContext keeps latest turns', () => {
  const ctx = formatConversationContext([
    { speaker: 'Owner', text: 'Câu 1' },
    { speaker: 'Advisor', text: 'Đáp 1' },
  ]);
  assert.ok(ctx.includes('Owner: Câu 1'));
  assert.ok(ctx.includes('Advisor: Đáp 1'));
});

test('buildFeedbackKeyboard and buildHandoffIssuePayload package council feedback for auto-fix', () => {
  const kb = buildFeedbackKeyboard();
  assert.equal(kb.inline_keyboard[0][0].callback_data, 'handoff:issue');
  assert.equal(kb.inline_keyboard[0][1].callback_data, 'handoff:run');

  const payload = buildHandoffIssuePayload([
    { speaker: 'Owner', text: 'Tách phần Firebase CD ra cho gọn' },
    { speaker: 'Advisor', text: '[Advisor] Nên tách rõ 2 PR.' },
    { speaker: 'Expert', text: '[Expert] Bổ sung test biên cho version_code.' },
  ]);
  assert.ok(payload.title.startsWith('[Council Handoff]'));
  assert.deepEqual(payload.labels, ['auto-fix', 'from-telegram-council']);
  assert.ok(payload.body.includes('<!-- telegram-council-handoff -->'));
  assert.ok(payload.body.includes('[Expert] Bổ sung test biên'));

  assert.deepEqual(
    detectConversationalIntent('gửi nhận xét này cho agent làm tiếp', ''),
    { type: 'action', action: 'handoff' }
  );
});
