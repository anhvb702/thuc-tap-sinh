#!/usr/bin/env node
/**
 * CI Checklist Runner (zero external dependencies, Node 18+ ESM).
 * Reads `.github/ci-checklist.json`, filters checks by branch & changed paths,
 * runs commands with per-check timeout, writes Markdown/JSON reports, and
 * exits 0 (VERIFIED) or 1 (BLOCKED on required check failure).
 */

import fs from 'node:fs';
import path from 'node:path';
import { execSync, spawnSync } from 'node:child_process';
import { pathToFileURL } from 'node:url';

export const REPORT_MARKER = '<!-- ci-checklist-report -->';

export function globToRegExp(pattern) {
  const normalized = String(pattern).replace(/\\/g, '/').trim();
  let regex = '^';
  let i = 0;
  while (i < normalized.length) {
    const ch = normalized[i];
    if (ch === '*') {
      if (normalized[i + 1] === '*') {
        if (normalized[i + 2] === '/') {
          // `**/` matches zero or more path segments
          regex += '(?:.*/)?';
          i += 3;
          continue;
        }
        regex += '.*';
        i += 2;
        continue;
      }
      regex += '[^/]*';
      i += 1;
      continue;
    }
    if (ch === '?') {
      regex += '[^/]';
      i += 1;
      continue;
    }
    if (/[.+^${}()|[\]\\]/.test(ch)) {
      regex += '\\' + ch;
    } else {
      regex += ch;
    }
    i += 1;
  }
  regex += '$';
  return new RegExp(regex);
}

export function matchesAnyPattern(value, patterns) {
  if (!Array.isArray(patterns) || patterns.length === 0) {
    return true;
  }
  const normalizedValue = String(value).replace(/\\/g, '/');
  const positives = [];
  const negatives = [];
  for (const raw of patterns) {
    const p = String(raw).trim();
    if (!p) continue;
    if (p.startsWith('!')) {
      negatives.push(globToRegExp(p.slice(1)));
    } else {
      positives.push(globToRegExp(p));
    }
  }
  const positiveMatch =
    positives.length === 0 ? true : positives.some((re) => re.test(normalizedValue));
  if (!positiveMatch) return false;
  if (negatives.some((re) => re.test(normalizedValue))) return false;
  return true;
}

export function validateConfig(config) {
  const errors = [];
  if (!config || typeof config !== 'object') {
    return { valid: false, errors: ['Config root must be a JSON object.'] };
  }
  if (config.version !== 1) {
    errors.push(`Unsupported config version "${config.version}" (expected 1).`);
  }
  if (!Array.isArray(config.checks)) {
    errors.push('Config must contain a "checks" array.');
    return { valid: false, errors };
  }
  const seenIds = new Set();
  config.checks.forEach((check, idx) => {
    const label = `checks[${idx}]`;
    if (!check || typeof check !== 'object') {
      errors.push(`${label} must be an object.`);
      return;
    }
    if (typeof check.id !== 'string' || !/^[a-zA-Z0-9._-]+$/.test(check.id)) {
      errors.push(`${label}.id must be a non-empty alphanumeric/dash/underscore string.`);
    } else if (seenIds.has(check.id)) {
      errors.push(`Duplicate check id "${check.id}".`);
    } else {
      seenIds.add(check.id);
    }
    if (typeof check.name !== 'string' || !check.name.trim()) {
      errors.push(`${label}.name must be a non-empty string.`);
    }
    if (typeof check.run !== 'string' || !check.run.trim()) {
      errors.push(`${label}.run must be a non-empty shell command.`);
    }
    if (!['required', 'advisory'].includes(check.severity)) {
      errors.push(`${label}.severity must be "required" or "advisory".`);
    }
    if (!Array.isArray(check.branches) || check.branches.length === 0) {
      errors.push(`${label}.branches must be a non-empty array of glob patterns.`);
    }
    if (check.paths !== undefined && !Array.isArray(check.paths)) {
      errors.push(`${label}.paths must be an array of glob patterns when provided.`);
    }
    if (
      check.timeoutSeconds !== undefined &&
      (typeof check.timeoutSeconds !== 'number' || check.timeoutSeconds <= 0)
    ) {
      errors.push(`${label}.timeoutSeconds must be a positive number.`);
    }
  });
  return { valid: errors.length === 0, errors };
}

export function selectChecks(config, { branch, changedFiles = null, onlyIds = [] }) {
  const onlySet = onlyIds.length > 0 ? new Set(onlyIds) : null;
  return config.checks.map((check) => {
    if (check.enabled === false) {
      return { check, decision: 'skip', skipReason: 'Disabled in config' };
    }
    if (onlySet && !onlySet.has(check.id)) {
      return { check, decision: 'skip', skipReason: 'Excluded by --only' };
    }
    if (!matchesAnyPattern(branch, check.branches)) {
      return {
        check,
        decision: 'skip',
        skipReason: `Branch \`${branch}\` not in [${check.branches.join(', ')}]`,
      };
    }
    if (Array.isArray(check.paths) && check.paths.length > 0 && Array.isArray(changedFiles)) {
      const matched = changedFiles.some((file) => matchesAnyPattern(file, check.paths));
      if (!matched) {
        return {
          check,
          decision: 'skip',
          skipReason: `No changed files match [${check.paths.join(', ')}]`,
        };
      }
    }
    return { check, decision: 'run', skipReason: '' };
  });
}

export function detectRequiredTools(selected) {
  const tools = new Set();
  for (const item of selected) {
    if (item.decision !== 'run') continue;
    const reqs = Array.isArray(item.check.requires) ? item.check.requires : [];
    for (const r of reqs) tools.add(String(r).toLowerCase());
    if (/\bgradlew(\.bat)?\b/i.test(item.check.run)) {
      tools.add('jdk');
      tools.add('gradle');
    }
  }
  return Array.from(tools);
}

export function evaluateVerdict(results) {
  let passed = 0;
  let requiredFailed = 0;
  let advisoryFailed = 0;
  let skipped = 0;
  let planned = 0;

  for (const r of results) {
    if (r.status === 'PASS') passed += 1;
    else if (r.status === 'SKIP') skipped += 1;
    else if (r.status === 'PLANNED') planned += 1;
    else if (r.status === 'FAIL' || r.status === 'TIMEOUT') {
      if (r.severity === 'required') requiredFailed += 1;
      else advisoryFailed += 1;
    }
  }

  return {
    verified: requiredFailed === 0,
    passed,
    requiredFailed,
    advisoryFailed,
    skipped,
    planned,
    total: results.length,
  };
}

function formatDuration(ms) {
  if (ms == null) return '—';
  if (ms < 1000) return `${ms}ms`;
  const sec = (ms / 1000).toFixed(1);
  return `${sec}s`;
}

function escapePipe(text) {
  return String(text ?? '').replace(/\|/g, '\\|').replace(/\r?\n/g, ' ');
}

function statusBadge(result) {
  switch (result.status) {
    case 'PASS':
      return '✅ PASS';
    case 'SKIP':
      return '⏭️ SKIP';
    case 'PLANNED':
      return '🧪 DRY-RUN';
    case 'TIMEOUT':
      return result.severity === 'required' ? '⏱️ TIMEOUT' : '⚠️ TIMEOUT';
    case 'FAIL':
      return result.severity === 'required' ? '❌ FAIL' : '⚠️ WARN';
    default:
      return result.status;
  }
}

export function renderMarkdownReport({
  config,
  branch,
  commitSha = '',
  results,
  verdict,
  dryRun = false,
}) {
  const title = config.projectName
    ? `CI Checklist Verify — ${config.projectName}`
    : 'CI Checklist Verify';
  const verdictLine = dryRun
    ? `🧪 **DRY-RUN** — ${verdict.planned} task sẽ chạy, ${verdict.skipped} task bỏ qua`
    : verdict.verified
      ? `✅ **VERIFIED** — Đạt toàn bộ tiêu chí bắt buộc (${verdict.passed} pass, ${verdict.advisoryFailed} cảnh báo, ${verdict.skipped} skip)`
      : `❌ **BLOCKED** — ${verdict.requiredFailed} task bắt buộc chưa đạt (${verdict.passed} pass, ${verdict.advisoryFailed} cảnh báo, ${verdict.skipped} skip)`;

  const lines = [
    REPORT_MARKER,
    `## ${title}`,
    '',
    verdictLine,
    '',
    `- **Branch:** \`${branch}\`${commitSha ? ` · **Commit:** \`${commitSha.slice(0, 7)}\`` : ''}`,
    '',
    '| Trạng thái | Task | Mức độ | Thời gian | Ghi chú |',
    '| --- | --- | --- | --- | --- |',
  ];

  for (const r of results) {
    const note = r.status === 'SKIP' ? r.note : r.note || '';
    lines.push(
      `| ${statusBadge(r)} | **${escapePipe(r.name)}** (\`${r.id}\`) | \`${r.severity}\` | ${formatDuration(r.durationMs)} | ${escapePipe(note)} |`
    );
  }

  const failedWithLogs = results.filter(
    (r) => (r.status === 'FAIL' || r.status === 'TIMEOUT') && r.outputTail
  );
  if (failedWithLogs.length > 0) {
    lines.push('', '### Chi tiết lỗi');
    for (const r of failedWithLogs) {
      lines.push(
        '',
        `<details>`,
        `<summary>${statusBadge(r)} ${escapePipe(r.name)} (\`${r.id}\`)</summary>`,
        '',
        '```text',
        r.outputTail.trim(),
        '```',
        '</details>'
      );
    }
  }

  lines.push('');
  return lines.join('\n');
}

function detectBranch() {
  if (process.env.GITHUB_HEAD_REF) return process.env.GITHUB_HEAD_REF;
  if (process.env.GITHUB_REF_NAME) return process.env.GITHUB_REF_NAME;
  try {
    return execSync('git rev-parse --abbrev-ref HEAD', { encoding: 'utf8' }).trim();
  } catch {
    return 'unknown';
  }
}

function detectCommitSha() {
  if (process.env.GITHUB_SHA) return process.env.GITHUB_SHA;
  try {
    return execSync('git rev-parse HEAD', { encoding: 'utf8' }).trim();
  } catch {
    return '';
  }
}

function detectChangedFiles(baseRef) {
  const candidates = [];
  if (baseRef) {
    candidates.push(`${baseRef}...HEAD`);
  } else if (process.env.GITHUB_BASE_REF) {
    candidates.push(`origin/${process.env.GITHUB_BASE_REF}...HEAD`);
  } else if (
    process.env.GITHUB_EVENT_BEFORE &&
    !/^0+$/.test(process.env.GITHUB_EVENT_BEFORE)
  ) {
    candidates.push(`${process.env.GITHUB_EVENT_BEFORE}...HEAD`);
  } else {
    candidates.push('HEAD~1...HEAD');
  }

  for (const range of candidates) {
    try {
      const out = execSync(`git diff --name-only ${range}`, {
        encoding: 'utf8',
        stdio: ['ignore', 'pipe', 'ignore'],
      });
      return out
        .split(/\r?\n/)
        .map((s) => s.trim())
        .filter(Boolean);
    } catch {
      // Try next fallback or return null (meaning cannot determine diff, so do not skip path-filtered checks)
    }
  }
  return null;
}

function tailLines(text, maxLines = 40) {
  if (!text) return '';
  const all = text.split(/\r?\n/);
  if (all.length <= maxLines) return text;
  return ['...(truncated)...', ...all.slice(-maxLines)].join('\n');
}

function runShellCommand(command, timeoutSeconds) {
  const start = Date.now();
  const isWin = process.platform === 'win32';
  const shell = isWin ? true : '/bin/bash';
  const res = spawnSync(command, {
    shell,
    encoding: 'utf8',
    timeout: Math.round((timeoutSeconds || 600) * 1000),
    maxBuffer: 10 * 1024 * 1024,
    env: process.env,
  });
  const durationMs = Date.now() - start;
  const combined = [res.stdout || '', res.stderr || ''].filter(Boolean).join('\n');
  if (res.error && res.error.code === 'ETIMEDOUT') {
    return {
      status: 'TIMEOUT',
      exitCode: 124,
      durationMs,
      outputTail: tailLines(combined || `Timed out after ${timeoutSeconds}s`),
      note: `Quá thời gian ${timeoutSeconds}s`,
    };
  }
  if (res.status === 0) {
    return {
      status: 'PASS',
      exitCode: 0,
      durationMs,
      outputTail: '',
      note: 'Đạt',
    };
  }
  return {
    status: 'FAIL',
    exitCode: res.status ?? 1,
    durationMs,
    outputTail: tailLines(combined || (res.error ? String(res.error) : 'Non-zero exit')),
    note: `Exit code ${res.status ?? 1}`,
  };
}

function parseArgs(argv) {
  const opts = {
    config: '.github/ci-checklist.json',
    branch: '',
    base: '',
    changedFiles: null,
    dryRun: false,
    planJson: false,
    summaryFile: '',
    jsonFile: '',
    only: [],
  };
  for (let i = 0; i < argv.length; i += 1) {
    const arg = argv[i];
    if (arg === '--config') opts.config = argv[++i];
    else if (arg === '--branch') opts.branch = argv[++i];
    else if (arg === '--base') opts.base = argv[++i];
    else if (arg === '--changed-files') {
      const raw = argv[++i] || '';
      opts.changedFiles = raw
        .split(',')
        .map((s) => s.trim())
        .filter(Boolean);
    } else if (arg === '--dry-run') opts.dryRun = true;
    else if (arg === '--plan-json') opts.planJson = true;
    else if (arg === '--summary-file') opts.summaryFile = argv[++i];
    else if (arg === '--json-file') opts.jsonFile = argv[++i];
    else if (arg === '--only') {
      opts.only = (argv[++i] || '')
        .split(',')
        .map((s) => s.trim())
        .filter(Boolean);
    } else if (arg === '--help' || arg === '-h') {
      console.log(
        'Usage: node scripts/ci-checklist-runner.mjs [--config .github/ci-checklist.json] [--branch <name>] [--base <ref>] [--changed-files a,b] [--dry-run] [--plan-json] [--summary-file <path>] [--json-file <path>] [--only id1,id2]'
      );
      process.exit(0);
    }
  }
  return opts;
}

export function main(argv = process.argv.slice(2)) {
  const opts = parseArgs(argv);
  const configPath = path.resolve(opts.config);
  if (!fs.existsSync(configPath)) {
    console.error(`CI Checklist config not found: ${configPath}`);
    process.exit(2);
  }

  let config;
  try {
    config = JSON.parse(fs.readFileSync(configPath, 'utf8'));
  } catch (err) {
    console.error(`Invalid JSON in ${configPath}: ${err.message}`);
    process.exit(2);
  }

  const validation = validateConfig(config);
  if (!validation.valid) {
    console.error('Invalid CI Checklist config:');
    for (const err of validation.errors) console.error(`  - ${err}`);
    process.exit(2);
  }

  const branch = opts.branch || detectBranch();
  const commitSha = detectCommitSha();
  const changedFiles =
    opts.changedFiles !== null ? opts.changedFiles : detectChangedFiles(opts.base);
  const selected = selectChecks(config, {
    branch,
    changedFiles,
    onlyIds: opts.only,
  });
  const requiredTools = detectRequiredTools(selected);

  if (opts.planJson) {
    const plan = {
      branch,
      commitSha,
      changedFilesCount: changedFiles ? changedFiles.length : null,
      needsJdk: requiredTools.includes('jdk') || requiredTools.includes('gradle'),
      requiredTools,
      runIds: selected.filter((s) => s.decision === 'run').map((s) => s.check.id),
      skipIds: selected.filter((s) => s.decision === 'skip').map((s) => s.check.id),
    };
    console.log(JSON.stringify(plan, null, 2));
    return 0;
  }

  const results = [];
  for (const item of selected) {
    const { check, decision, skipReason } = item;
    if (decision === 'skip') {
      results.push({
        id: check.id,
        name: check.name,
        severity: check.severity,
        status: 'SKIP',
        durationMs: null,
        note: skipReason,
        outputTail: '',
      });
      continue;
    }

    if (opts.dryRun) {
      results.push({
        id: check.id,
        name: check.name,
        severity: check.severity,
        status: 'PLANNED',
        durationMs: null,
        note: `Sẽ chạy: ${check.run}`,
        outputTail: '',
      });
      continue;
    }

    console.log(`\n▶ [${check.severity.toUpperCase()}] ${check.name} (${check.id})`);
    console.log(`  $ ${check.run}`);
    const outcome = runShellCommand(check.run, check.timeoutSeconds || 600);
    console.log(`  → ${outcome.status} (${formatDuration(outcome.durationMs)})`);
    if (outcome.outputTail) {
      console.log(outcome.outputTail);
    }
    results.push({
      id: check.id,
      name: check.name,
      severity: check.severity,
      ...outcome,
    });
  }

  const verdict = evaluateVerdict(results);
  const markdown = renderMarkdownReport({
    config,
    branch,
    commitSha,
    results,
    verdict,
    dryRun: opts.dryRun,
  });

  if (opts.summaryFile) {
    fs.mkdirSync(path.dirname(path.resolve(opts.summaryFile)), { recursive: true });
    fs.writeFileSync(opts.summaryFile, markdown, 'utf8');
  }
  if (opts.jsonFile) {
    fs.mkdirSync(path.dirname(path.resolve(opts.jsonFile)), { recursive: true });
    fs.writeFileSync(
      opts.jsonFile,
      JSON.stringify({ branch, commitSha, verdict, results }, null, 2),
      'utf8'
    );
  }

  console.log('\n' + markdown);
  return opts.dryRun || verdict.verified ? 0 : 1;
}

if (process.argv[1] && import.meta.url === pathToFileURL(path.resolve(process.argv[1])).href) {
  process.exit(main());
}
