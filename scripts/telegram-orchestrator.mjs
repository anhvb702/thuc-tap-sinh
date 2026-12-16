#!/usr/bin/env node
/**
 * Telegram Orchestrator Bot (Long Polling, zero external dependencies, Node 18+ ESM).
 * Runs on the owner's home machine without opening any router ports.
 *
 * Security invariants:
 * - Every command and inline-button callback is strictly checked against OWNER_TELEGRAM_ID.
 * - Optional TELEGRAM_CHAT_ID restricts interaction to the designated group/chat.
 * - Never prints secrets or tokens.
 * - GitHub remains the single Source of Truth (PR reviews, issues, labels via `gh` CLI).
 */

import fs from 'node:fs';
import path from 'node:path';
import { execFileSync, spawn, spawnSync } from 'node:child_process';
import { pathToFileURL } from 'node:url';

export function isAuthorizedUser(fromId, ownerId) {
  if (!ownerId || fromId == null) return false;
  return String(fromId).trim() === String(ownerId).trim();
}

export function isAllowedChat(chatId, allowedChatId) {
  if (!allowedChatId) return true;
  if (chatId == null) return false;
  return String(chatId).trim() === String(allowedChatId).trim();
}

export function parseCommand(text) {
  const trimmed = String(text || '').trim();
  if (!trimmed.startsWith('/')) return null;
  const match = trimmed.match(/^\/([a-zA-Z0-9_]+)(?:@[a-zA-Z0-9_]+)?(?:\s+([\s\S]*))?$/);
  if (!match) return null;
  return {
    command: match[1].toLowerCase(),
    args: (match[2] || '').trim(),
  };
}

export function detectConversationalIntent(text, replyToText = '') {
  const trimmed = String(text || '').trim();
  if (!trimmed || trimmed.startsWith('/')) return null;

  // 1. Explicit role mention (optional)
  const prefixMatch = trimmed.match(/^(?:@?(advisor|expert|both|discuss))[\s,:;-]+([\s\S]+)$/i);
  if (prefixMatch) {
    const rawRole = prefixMatch[1].toLowerCase();
    const role = rawRole === 'both' || rawRole === 'discuss' ? 'both' : rawRole;
    return { type: 'chat', role, prompt: prefixMatch[2].trim() };
  }

  // 2. Natural Vietnamese action intents (instant, no LLM latency)
  const lower = trimmed.toLowerCase();
  if (/(tạm dừng|dừng|pause|tắt)\s*(auto[- ]?fix|bot sửa)/i.test(lower)) {
    return { type: 'action', action: 'pause' };
  }
  if (/(bật lại|tiếp tục|resume|chạy lại)\s*(auto[- ]?fix|bot sửa)/i.test(lower)) {
    return { type: 'action', action: 'resume' };
  }
  if (/(xem|có|liệt kê|danh sách).*(pr|pull request)/i.test(lower) && lower.length < 70) {
    return { type: 'action', action: 'prs' };
  }
  if (/(trạng thái|status|máy nhà|tình hình)/i.test(lower) && lower.length < 55) {
    return { type: 'action', action: 'status' };
  }
  if (/(xóa lịch sử|quên đi|chủ đề mới|reset chat)/i.test(lower) && lower.length < 55) {
    return { type: 'action', action: 'clear' };
  }
  if (/(gửi|đẩy|chuyển|giao|tạo issue).*(agent|auto[- ]?fix|làm tiếp|sửa tiếp|xử lý)/i.test(lower)) {
    return { type: 'action', action: 'handoff' };
  }

  // 3. Direct reply to a specific persona keeps talking with that persona
  const replied = String(replyToText || '').trim();
  if (replied.startsWith('[Advisor]')) {
    return { type: 'chat', role: 'advisor', prompt: trimmed };
  }
  if (replied.startsWith('[Expert]')) {
    return { type: 'chat', role: 'expert', prompt: trimmed };
  }

  // 4. Natural auto-routing for any free-form message from the owner
  if (/(2 đứa|hai đứa|cả hai|cùng bàn|thảo luận|tranh luận|phản biện|so sánh)/i.test(lower)) {
    return { type: 'chat', role: 'both', prompt: trimmed };
  }
  if (/(rủi ro|nên hay không|có nên|trade[- ]?off|quyết định|merge luôn|tách pr|chiến lược|kế hoạch|ưu tiên)/i.test(lower)) {
    return { type: 'chat', role: 'advisor', prompt: trimmed };
  }
  if (/(code|lỗi|bug|test|ci|cd|firebase|play store|google play|app store|worker|secret|quyền|permission|gradle|compliance)/i.test(lower)) {
    return { type: 'chat', role: 'expert', prompt: trimmed };
  }

  // Default: Advisor replies naturally like a teammate
  return { type: 'chat', role: 'advisor', prompt: trimmed };
}

export function formatConversationContext(history, maxTurns = 8) {
  if (!Array.isArray(history) || history.length === 0) return '';
  const recent = history.slice(-maxTurns);
  return recent.map((h) => `${h.speaker}: ${h.text}`).join('\n\n');
}

export function parseCallbackData(data) {
  const raw = String(data || '').trim();
  const prMatch = raw.match(/^(approve|changes|advisor|expert):(\d+)$/);
  if (prMatch) {
    return {
      action: prMatch[1],
      prNumber: Number.parseInt(prMatch[2], 10),
    };
  }
  const handoffMatch = raw.match(/^handoff:(issue|run)$/);
  if (handoffMatch) {
    return {
      action: 'handoff',
      mode: handoffMatch[1],
    };
  }
  const runFixMatch = raw.match(/^runfix:(\d+)$/);
  if (runFixMatch) {
    return {
      action: 'runfix',
      issueNumber: Number.parseInt(runFixMatch[1], 10),
    };
  }
  return null;
}

export function buildFeedbackKeyboard() {
  return {
    inline_keyboard: [
      [
        { text: '📤 Tạo Issue cho Agent (auto-fix)', callback_data: 'handoff:issue' },
        { text: '🛠️ Tạo Issue & chạy ngay', callback_data: 'handoff:run' },
      ],
    ],
  };
}

export function buildHandoffIssuePayload(history, { maxTurns = 8 } = {}) {
  const recent = Array.isArray(history) ? history.slice(-maxTurns) : [];
  if (recent.length === 0) {
    throw new Error('Chưa có nhận xét nào của Advisor/Expert trong cuộc hội thoại để bàn giao.');
  }
  const latestOwner = [...recent].reverse().find((h) => h.speaker === 'Owner')?.text || recent[0].text;
  const cleanSummary = String(latestOwner).replace(/\s+/g, ' ').trim();
  const shortTitle = cleanSummary.length > 85 ? cleanSummary.slice(0, 84) + '…' : cleanSummary;
  const title = `[Council Handoff] ${shortTitle}`;
  const body = [
    '<!-- telegram-council-handoff -->',
    '## Bàn giao nhận xét từ Telegram Council (Owner · Advisor · Expert)',
    '',
    `- **Thời điểm tạo:** \`${new Date().toISOString()}\``,
    '- **Nguồn:** Bot Group (đã xác thực `OWNER_TELEGRAM_ID`)',
    '',
    '### Nội dung trao đổi & yêu cầu thực hiện',
    '',
    ...recent.map((h) => `#### ${h.speaker}\n${h.text}\n`),
    '---',
    '_Hệ thống Auto-Fix / Agent đọc trực tiếp nội dung trên để lập kế hoạch sửa và mở PR theo đúng quy trình 4 cổng._',
    '',
  ].join('\n');

  return {
    title,
    body,
    labels: ['auto-fix', 'from-telegram-council'],
  };
}

export function writeHandoffFile(filePath, content) {
  const resolved = path.resolve(filePath);
  fs.mkdirSync(path.dirname(resolved), { recursive: true });
  fs.writeFileSync(resolved, content, 'utf8');
  return resolved;
}

export function buildPrKeyboard(prNumber, prUrl) {
  const row1 = [
    { text: `✅ Approve #${prNumber}`, callback_data: `approve:${prNumber}` },
    { text: `💬 Yêu cầu sửa #${prNumber}`, callback_data: `changes:${prNumber}` },
  ];
  const row2 = [
    { text: `🧠 Hỏi Advisor #${prNumber}`, callback_data: `advisor:${prNumber}` },
    { text: `🛡️ Hỏi Expert #${prNumber}`, callback_data: `expert:${prNumber}` },
  ];
  const rows = [row1, row2];
  if (prUrl) {
    rows.push([{ text: '🔗 Mở PR trên GitHub', url: prUrl }]);
  }
  return { inline_keyboard: rows };
}

export function formatPrListMessage(prs) {
  if (!Array.isArray(prs) || prs.length === 0) {
    return 'Hiện không có Pull Request nào đang mở.';
  }
  const lines = [`Danh sách PR đang mở (${prs.length}):`, ''];
  for (const pr of prs) {
    const branch = pr.headRefName ? ` (${pr.headRefName} → ${pr.baseRefName || 'main'})` : '';
    lines.push(`• #${pr.number} ${pr.title}${branch}`);
    if (pr.url) lines.push(`  ${pr.url}`);
  }
  return lines.join('\n');
}

export function togglePauseFile(pauseFilePath, pause) {
  const resolved = path.resolve(pauseFilePath);
  if (pause) {
    fs.mkdirSync(path.dirname(resolved), { recursive: true });
    fs.writeFileSync(resolved, `Paused via Telegram at ${new Date().toISOString()}\n`, 'utf8');
    return true;
  }
  if (fs.existsSync(resolved)) {
    fs.unlinkSync(resolved);
  }
  return false;
}

function ghExec(args) {
  return execFileSync('gh', args, { encoding: 'utf8', timeout: 30_000 }).trim();
}

function listOpenPrs(repo) {
  const args = ['pr', 'list', '--state', 'open', '--limit', '10', '--json', 'number,title,url,headRefName,baseRefName'];
  if (repo) args.push('--repo', repo);
  return JSON.parse(ghExec(args));
}

function getPrSummary(repo, prNumber) {
  const args = ['pr', 'view', String(prNumber), '--json', 'number,title,body,headRefName,baseRefName,additions,deletions,changedFiles,url'];
  if (repo) args.push('--repo', repo);
  return JSON.parse(ghExec(args));
}

function ensureLabel(repo, label) {
  try {
    const args = ['label', 'create', label, '--color', '0e8a16', '--description', 'Telegram Council handoff'];
    if (repo) args.push('--repo', repo);
    execFileSync('gh', args, { stdio: 'ignore', timeout: 15_000 });
  } catch {
    // Label already exists
  }
}

function createHandoffIssue(repo, payload) {
  for (const lbl of payload.labels) ensureLabel(repo, lbl);
  const args = ['issue', 'create', '--title', payload.title, '--body', payload.body];
  for (const lbl of payload.labels) args.push('--label', lbl);
  if (repo) args.push('--repo', repo);
  const url = ghExec(args);
  const numMatch = url.match(/\/issues\/(\d+)$/);
  return {
    url,
    issueNumber: numMatch ? Number.parseInt(numMatch[1], 10) : null,
  };
}

function triggerLocalAutoFix(issueNumber) {
  const scriptPath = path.resolve('scripts/local-agent-fix.ps1');
  if (!fs.existsSync(scriptPath)) {
    throw new Error('Không tìm thấy scripts/local-agent-fix.ps1 trên máy nhà.');
  }
  const child = spawn(
    'powershell.exe',
    ['-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', scriptPath, '-IssueNumber', String(issueNumber), '-Agent', 'auto'],
    {
      detached: true,
      stdio: 'ignore',
      windowsHide: true,
    }
  );
  child.unref();
}

function runRoleCli(role, promptText, history = []) {
  const customCmd = role === 'advisor' ? process.env.ADVISOR_CMD : process.env.EXPERT_CMD;
  const tag = role === 'advisor' ? '[Advisor]' : '[Expert]';
  const systemPrefix =
    role === 'advisor'
      ? 'Bạn là Advisor của YourRefri đang trao đổi trực tiếp với chủ dự án trong nhóm Telegram. Trả lời ngắn gọn (<= 8 dòng tiếng Việt), rõ ràng, có quan điểm về rủi ro, trade-off và khuyến nghị cụ thể.'
      : 'Bạn là Expert (Kỹ thuật & Store Compliance) của YourRefri đang trao đổi trực tiếp với chủ dự án trong nhóm Telegram. Trả lời ngắn gọn (<= 8 dòng tiếng Việt), tập trung vào kiến trúc, test, bảo mật, Android/Play Store và cách làm gọn nhất.';
  const ctx = formatConversationContext(history, 8);
  const fullPrompt = ctx
    ? `${systemPrefix}\n\nNgữ cảnh hội thoại gần nhất:\n${ctx}\n\nTin nhắn mới nhất:\n${promptText}`
    : `${systemPrefix}\n\nYêu cầu:\n${promptText}`;

  if (customCmd) {
    const res = spawnSync(customCmd, {
      shell: true,
      input: fullPrompt,
      encoding: 'utf8',
      timeout: 120_000,
    });
    const out = (res.stdout || res.stderr || '').trim();
    return `${tag}\n${out.slice(0, 3200) || '(Không có phản hồi từ CLI)'}`;
  }

  // Primary: Claude CLI (read-only) with prompt piped via stdin (avoids Windows cmd.exe quoting issues)
  const claudeRes = spawnSync('claude', ['-p', '--allowedTools', 'Read,Grep,Glob'], {
    shell: false,
    input: fullPrompt,
    encoding: 'utf8',
    timeout: 120_000,
  });
  if (claudeRes.status === 0 && claudeRes.stdout && claudeRes.stdout.trim()) {
    return `${tag}\n${claudeRes.stdout.trim().slice(0, 3200)}`;
  }

  // Fallback: Codex CLI (read-only) with prompt piped via stdin
  const codexRes = spawnSync('codex', ['exec', '-s', 'read-only', '-'], {
    shell: false,
    input: fullPrompt,
    encoding: 'utf8',
    timeout: 120_000,
  });
  if (codexRes.status === 0 && codexRes.stdout && codexRes.stdout.trim()) {
    return `${tag}\n${codexRes.stdout.trim().slice(0, 3200)}`;
  }

  return `${tag} Không gọi được Claude/Codex CLI (status=${claudeRes.status ?? 'err'}/${codexRes.status ?? 'err'}).`;
}

async function tgApi(token, method, payload) {
  const res = await fetch(`https://api.telegram.org/bot${token}/${method}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  });
  const data = await res.json();
  if (!data.ok) {
    throw new Error(`Telegram API ${method} failed: ${data.description || res.status}`);
  }
  return data.result;
}

async function sendMessage(token, chatId, text, { threadId, replyMarkup } = {}) {
  const payload = {
    chat_id: chatId,
    text: String(text).slice(0, 4000),
    disable_web_page_preview: true,
  };
  if (threadId) payload.message_thread_id = threadId;
  if (replyMarkup) payload.reply_markup = replyMarkup;
  return tgApi(token, 'sendMessage', payload);
}

async function handleUpdate(update, cfg) {
  const { token, ownerId, allowedChatId, repo, pauseFile, historyMap } = cfg;
  const getHistory = (chatId, threadId) => {
    const key = `${chatId}:${threadId || 0}`;
    if (!historyMap.has(key)) historyMap.set(key, []);
    return historyMap.get(key);
  };
  const pushHistory = (chatId, threadId, speaker, text) => {
    const list = getHistory(chatId, threadId);
    list.push({ speaker, text: String(text || '').slice(0, 1200) });
    if (list.length > 12) list.splice(0, list.length - 12);
  };

  if (update.callback_query) {
    const cb = update.callback_query;
    const fromId = cb.from?.id;
    const chatId = cb.message?.chat?.id;
    const threadId = cb.message?.message_thread_id;

    if (!isAuthorizedUser(fromId, ownerId) || !isAllowedChat(chatId, allowedChatId)) {
      await tgApi(token, 'answerCallbackQuery', {
        callback_query_id: cb.id,
        text: 'Chỉ chủ repo mới có quyền thao tác nút này.',
        show_alert: true,
      });
      return;
    }

    const parsed = parseCallbackData(cb.data);
    if (!parsed) {
      await tgApi(token, 'answerCallbackQuery', { callback_query_id: cb.id, text: 'Lệnh không hợp lệ.' });
      return;
    }

    await tgApi(token, 'answerCallbackQuery', {
      callback_query_id: cb.id,
      text: parsed.prNumber
        ? `Đang xử lý ${parsed.action} #${parsed.prNumber}...`
        : parsed.issueNumber
          ? `Đang chạy Auto-Fix #${parsed.issueNumber}...`
          : 'Đang đóng gói nhận xét bàn giao cho Agent...',
    });

    try {
      if (parsed.action === 'handoff') {
        const hist = getHistory(chatId, threadId);
        const payload = buildHandoffIssuePayload(hist);
        writeHandoffFile('.agents/pipeline/latest_telegram_handoff.md', `# ${payload.title}\n\n${payload.body}`);
        const created = createHandoffIssue(repo, payload);
        if (parsed.mode === 'run' && created.issueNumber) {
          if (fs.existsSync(path.resolve(pauseFile))) {
            await sendMessage(
              token,
              chatId,
              `📤 Đã tạo Issue #${created.issueNumber} (${created.url}) & lưu handoff, nhưng Auto-Fix đang tạm dừng (PAUSE_AUTOFIX). Gõ "bật lại autofix" rồi bấm chạy sau nhé.`,
              { threadId }
            );
          } else {
            triggerLocalAutoFix(created.issueNumber);
            await sendMessage(
              token,
              chatId,
              `🛠️ Đã tạo Issue #${created.issueNumber} (${created.url}) và kích hoạt Auto-Fix chạy nền trên máy nhà! Khi xong PR sẽ tự báo vào nhóm.`,
              { threadId }
            );
          }
        } else {
          const kb = created.issueNumber
            ? { inline_keyboard: [[{ text: `🛠️ Chạy Auto-Fix #${created.issueNumber} ngay`, callback_data: `runfix:${created.issueNumber}` }]] }
            : undefined;
          await sendMessage(
            token,
            chatId,
            `📤 Đã gửi nhận xét Advisor/Expert sang GitHub Issue ${created.issueNumber ? `#${created.issueNumber}` : ''} (nhãn \`auto-fix\`):\n${created.url}\n• Đã lưu bản nội bộ tại \`.agents/pipeline/latest_telegram_handoff.md\`.`,
            { threadId, replyMarkup: kb }
          );
        }
      } else if (parsed.action === 'runfix') {
        if (fs.existsSync(path.resolve(pauseFile))) {
          await sendMessage(token, chatId, '⏸️ Auto-Fix đang tạm dừng (.agents/PAUSE_AUTOFIX). Gõ "bật lại autofix" trước nhé.', { threadId });
        } else {
          triggerLocalAutoFix(parsed.issueNumber);
          await sendMessage(token, chatId, `🛠️ Đã kích hoạt Auto-Fix trên máy nhà cho Issue #${parsed.issueNumber}!`, { threadId });
        }
      } else if (parsed.action === 'approve') {
        const args = ['pr', 'review', String(parsed.prNumber), '--approve', '--body', 'Approved by owner via Telegram Orchestrator.'];
        if (repo) args.push('--repo', repo);
        ghExec(args);
        await sendMessage(token, chatId, `✅ Đã Approve PR #${parsed.prNumber} trên GitHub.`, { threadId });
      } else if (parsed.action === 'changes') {
        const args = ['pr', 'review', String(parsed.prNumber), '--comment', '--body', 'Owner requested changes via Telegram Orchestrator.'];
        if (repo) args.push('--repo', repo);
        ghExec(args);
        await sendMessage(token, chatId, `💬 Đã gửi yêu cầu chỉnh sửa vào PR #${parsed.prNumber}.`, { threadId });
      } else if (parsed.action === 'advisor' || parsed.action === 'expert') {
        const pr = getPrSummary(repo, parsed.prNumber);
        const prompt = `PR #${pr.number}: ${pr.title}\nBranch: ${pr.headRefName} -> ${pr.baseRefName}\nFiles: ${pr.changedFiles} (+${pr.additions}/-${pr.deletions})\nMô tả: ${(pr.body || '').slice(0, 1200)}`;
        const hist = getHistory(chatId, threadId);
        pushHistory(chatId, threadId, 'Owner', `Xem xét PR #${pr.number}: ${pr.title}`);
        const reply = runRoleCli(parsed.action, prompt, hist);
        pushHistory(chatId, threadId, parsed.action === 'advisor' ? 'Advisor' : 'Expert', reply);
        await sendMessage(token, chatId, reply, { threadId, replyMarkup: buildFeedbackKeyboard() });
      }
    } catch (err) {
      await sendMessage(token, chatId, `❌ Lỗi xử lý: ${err.message}`, { threadId });
    }
    return;
  }

  const msg = update.message;
  if (!msg || !msg.text) return;
  const chatId = msg.chat?.id;
  const threadId = msg.message_thread_id;

  if (!isAuthorizedUser(msg.from?.id, ownerId) || !isAllowedChat(chatId, allowedChatId)) {
    return;
  }

  const cmd = parseCommand(msg.text);
  if (!cmd) {
    const intent = detectConversationalIntent(msg.text, msg.reply_to_message?.text || '');
    if (!intent) return;
    try {
      if (intent.type === 'action') {
        if (intent.action === 'pause') {
          togglePauseFile(pauseFile, true);
          await sendMessage(token, chatId, '⏸️ Đã bật Kill-Switch (.agents/PAUSE_AUTOFIX). Auto-Fix tạm dừng.', { threadId });
        } else if (intent.action === 'resume') {
          togglePauseFile(pauseFile, false);
          await sendMessage(token, chatId, '▶️ Đã tắt Kill-Switch. Auto-Fix sẵn sàng chạy tiếp.', { threadId });
        } else if (intent.action === 'clear') {
          historyMap.delete(`${chatId}:${threadId || 0}`);
          await sendMessage(token, chatId, '🧹 Đã xóa lịch sử hội thoại — bắt đầu chủ đề mới nhé!', { threadId });
        } else if (intent.action === 'handoff') {
          const hist = getHistory(chatId, threadId);
          const payload = buildHandoffIssuePayload(hist);
          writeHandoffFile('.agents/pipeline/latest_telegram_handoff.md', `# ${payload.title}\n\n${payload.body}`);
          const created = createHandoffIssue(repo, payload);
          const kb = created.issueNumber
            ? { inline_keyboard: [[{ text: `🛠️ Chạy Auto-Fix #${created.issueNumber} ngay`, callback_data: `runfix:${created.issueNumber}` }]] }
            : undefined;
          await sendMessage(
            token,
            chatId,
            `📤 Đã chuyển toàn bộ nhận xét Advisor/Expert sang GitHub Issue ${created.issueNumber ? `#${created.issueNumber}` : ''} (nhãn \`auto-fix\`):\n${created.url}\n• Đã lưu thêm tại \`.agents/pipeline/latest_telegram_handoff.md\`.`,
            { threadId, replyMarkup: kb }
          );
        } else if (intent.action === 'status') {
          const paused = fs.existsSync(path.resolve(pauseFile));
          const prs = listOpenPrs(repo);
          await sendMessage(
            token,
            chatId,
            `[Trạng thái máy nhà]\n• Auto-Fix: ${paused ? '⏸️ ĐANG TẠM DỪNG' : '🟢 ĐANG BẬT'}\n• PR đang mở: ${prs.length}\n• Repo: ${repo}`,
            { threadId }
          );
        } else if (intent.action === 'prs') {
          const prs = listOpenPrs(repo);
          if (prs.length === 0) {
            await sendMessage(token, chatId, formatPrListMessage(prs), { threadId });
          } else {
            for (const pr of prs.slice(0, 5)) {
              await sendMessage(
                token,
                chatId,
                `PR #${pr.number}: ${pr.title}\nBranch: ${pr.headRefName} → ${pr.baseRefName}`,
                { threadId, replyMarkup: buildPrKeyboard(pr.number, pr.url) }
              );
            }
          }
        }
        return;
      }

      const hist = getHistory(chatId, threadId);
      pushHistory(chatId, threadId, 'Owner', intent.prompt);
      if (intent.role === 'both') {
        const advReply = runRoleCli('advisor', intent.prompt, hist);
        pushHistory(chatId, threadId, 'Advisor', advReply);
        await sendMessage(token, chatId, advReply, { threadId });

        const expReply = runRoleCli(
          'expert',
          `Chủ dự án hỏi: "${intent.prompt}". Advisor vừa góp ý ở trên — hãy bổ sung hoặc phản biện ngắn gọn từ góc nhìn kỹ thuật & thực thi.`,
          getHistory(chatId, threadId)
        );
        pushHistory(chatId, threadId, 'Expert', expReply);
        await sendMessage(token, chatId, expReply, { threadId, replyMarkup: buildFeedbackKeyboard() });
      } else {
        const reply = runRoleCli(intent.role, intent.prompt, hist);
        pushHistory(chatId, threadId, intent.role === 'advisor' ? 'Advisor' : 'Expert', reply);
        await sendMessage(token, chatId, reply, { threadId, replyMarkup: buildFeedbackKeyboard() });
      }
    } catch (err) {
      await sendMessage(token, chatId, `❌ Lỗi trả lời hội thoại: ${err.message}`, { threadId });
    }
    return;
  }

  try {
    if (cmd.command === 'status') {
      const paused = fs.existsSync(path.resolve(pauseFile));
      const prs = listOpenPrs(repo);
      await sendMessage(
        token,
        chatId,
        `[Trạng thái máy nhà]\n• Auto-Fix: ${paused ? '⏸️ ĐANG TẠM DỪNG' : '🟢 ĐANG BẬT'}\n• PR đang mở: ${prs.length}\n• Repo: ${repo}`,
        { threadId }
      );
    } else if (cmd.command === 'prs') {
      const prs = listOpenPrs(repo);
      if (prs.length === 0) {
        await sendMessage(token, chatId, formatPrListMessage(prs), { threadId });
      } else {
        for (const pr of prs.slice(0, 5)) {
          await sendMessage(
            token,
            chatId,
            `PR #${pr.number}: ${pr.title}\nBranch: ${pr.headRefName} → ${pr.baseRefName}`,
            { threadId, replyMarkup: buildPrKeyboard(pr.number, pr.url) }
          );
        }
      }
    } else if (cmd.command === 'pause') {
      togglePauseFile(pauseFile, true);
      await sendMessage(token, chatId, '⏸️ Đã bật Kill-Switch (.agents/PAUSE_AUTOFIX). Auto-Fix tạm dừng.', { threadId });
    } else if (cmd.command === 'resume') {
      togglePauseFile(pauseFile, false);
      await sendMessage(token, chatId, '▶️ Đã tắt Kill-Switch. Auto-Fix sẵn sàng chạy tiếp.', { threadId });
    } else if (cmd.command === 'advisor' || cmd.command === 'expert') {
      if (!cmd.args) {
        await sendMessage(token, chatId, `Cách dùng: /${cmd.command} <câu hỏi hoặc số PR>`, { threadId });
        return;
      }
      const hist = getHistory(chatId, threadId);
      pushHistory(chatId, threadId, 'Owner', cmd.args);
      const reply = runRoleCli(cmd.command, cmd.args, hist);
      pushHistory(chatId, threadId, cmd.command === 'advisor' ? 'Advisor' : 'Expert', reply);
      await sendMessage(token, chatId, reply, { threadId, replyMarkup: buildFeedbackKeyboard() });
    } else if (cmd.command === 'discuss') {
      if (!cmd.args) {
        await sendMessage(token, chatId, 'Cách dùng: /discuss <chủ đề để cả Advisor và Expert cùng bàn luận>', { threadId });
        return;
      }
      const hist = getHistory(chatId, threadId);
      pushHistory(chatId, threadId, 'Owner', cmd.args);
      const advReply = runRoleCli('advisor', cmd.args, hist);
      pushHistory(chatId, threadId, 'Advisor', advReply);
      await sendMessage(token, chatId, advReply, { threadId });

      const expReply = runRoleCli(
        'expert',
        `Chủ dự án mở thảo luận: "${cmd.args}". Hãy phản biện hoặc bổ sung góc nhìn kỹ thuật dựa trên ý kiến Advisor vừa nêu.`,
        getHistory(chatId, threadId)
      );
      pushHistory(chatId, threadId, 'Expert', expReply);
      await sendMessage(token, chatId, expReply, { threadId, replyMarkup: buildFeedbackKeyboard() });
    } else if (cmd.command === 'clear') {
      historyMap.delete(`${chatId}:${threadId || 0}`);
      await sendMessage(token, chatId, '🧹 Đã xóa lịch sử hội thoại của nhóm này — sẵn sàng cho chủ đề mới.', { threadId });
    } else if (cmd.command === 'help' || cmd.command === 'start') {
      await sendMessage(
        token,
        chatId,
        [
          'Lệnh điều khiển YourRefri Orchestrator:',
          '• Bấm Reply vào tin nhắn [Advisor] / [Expert] để chat nối tiếp nhiều lượt',
          '• /discuss <chủ đề> (hoặc gõ "both: ...") — Cả [Advisor] và [Expert] cùng bàn luận',
          '• /advisor <câu hỏi> · /expert <câu hỏi> — Hỏi riêng từng vai',
          '• /prs · /status · /pause · /resume · /clear',
        ].join('\n'),
        { threadId }
      );
    }
  } catch (err) {
    await sendMessage(token, chatId, `❌ Lỗi thực thi /${cmd.command}: ${err.message}`, { threadId });
  }
}

export async function runPollingLoop() {
  const token = process.env.TELEGRAM_BOT_TOKEN;
  const ownerId = process.env.OWNER_TELEGRAM_ID;
  const allowedChatId = process.env.TELEGRAM_CHAT_ID || '';
  const repo = process.env.GITHUB_REPO || 'anhvb702/thuc-tap-sinh';
  const pauseFile = process.env.PAUSE_FILE || '.agents/PAUSE_AUTOFIX';

  if (!token || !ownerId) {
    console.error('Thiếu biến môi trường bắt buộc: TELEGRAM_BOT_TOKEN và OWNER_TELEGRAM_ID.');
    process.exit(2);
  }

  console.log(`Telegram Orchestrator started (Long Polling) for repo=${repo}, ownerId=***`);
  const historyMap = new Map();
  let offset = 0;

  while (true) {
    try {
      const updates = await tgApi(token, 'getUpdates', {
        offset,
        timeout: 30,
        allowed_updates: ['message', 'callback_query'],
      });
      for (const u of updates) {
        offset = u.update_id + 1;
        await handleUpdate(u, { token, ownerId, allowedChatId, repo, pauseFile, historyMap });
      }
    } catch (err) {
      console.error(`Polling error: ${err.message}`);
      await new Promise((r) => setTimeout(r, 5000));
    }
  }
}

if (process.argv[1] && import.meta.url === pathToFileURL(path.resolve(process.argv[1])).href) {
  runPollingLoop();
}
