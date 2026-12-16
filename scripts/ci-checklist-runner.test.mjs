import test from 'node:test';
import assert from 'node:assert/strict';
import {
  globToRegExp,
  matchesAnyPattern,
  validateConfig,
  selectChecks,
  detectRequiredTools,
  evaluateVerdict,
  renderMarkdownReport,
  REPORT_MARKER,
} from './ci-checklist-runner.mjs';

test('globToRegExp handles **, *, ? and special chars', () => {
  assert.equal(globToRegExp('**').test('feat/abc/def'), true);
  assert.equal(globToRegExp('feat/**').test('feat/ci-tool'), true);
  assert.equal(globToRegExp('feat/**').test('feat/a/b'), true);
  assert.equal(globToRegExp('feat/**').test('fix/ci-tool'), false);
  assert.equal(globToRegExp('release/v?.0').test('release/v1.0'), true);
  assert.equal(globToRegExp('release/v?.0').test('release/v10.0'), false);
  assert.equal(globToRegExp('**/*.kt').test('shared/src/Main.kt'), true);
  assert.equal(globToRegExp('**/*.kt').test('Main.kt'), true);
});

test('matchesAnyPattern supports positive and negated patterns', () => {
  assert.equal(matchesAnyPattern('feat/login', ['**', '!docs/**']), true);
  assert.equal(matchesAnyPattern('docs/readme', ['**', '!docs/**']), false);
  assert.equal(matchesAnyPattern('main', ['main', 'release/**']), true);
  assert.equal(matchesAnyPattern('fix/bug', ['main', 'release/**']), false);
  assert.equal(matchesAnyPattern('anything', []), true);
});

test('validateConfig accepts valid config and catches invalid fields', () => {
  const good = {
    version: 1,
    projectName: 'Demo',
    checks: [
      {
        id: 'unit-test',
        name: 'Unit Tests',
        branches: ['**'],
        run: 'echo ok',
        severity: 'required',
        enabled: true,
        timeoutSeconds: 120,
      },
    ],
  };
  assert.deepEqual(validateConfig(good), { valid: true, errors: [] });

  const bad = {
    version: 2,
    checks: [
      {
        id: 'dup id!',
        name: '',
        branches: [],
        run: '',
        severity: 'blocker',
        timeoutSeconds: -5,
      },
    ],
  };
  const res = validateConfig(bad);
  assert.equal(res.valid, false);
  assert.ok(res.errors.length >= 5);
});

test('selectChecks filters by enabled, branch, paths, and onlyIds', () => {
  const cfg = {
    version: 1,
    checks: [
      {
        id: 'disabled',
        name: 'Disabled',
        branches: ['**'],
        run: 'echo 1',
        severity: 'required',
        enabled: false,
      },
      {
        id: 'shared-test',
        name: 'Shared Test',
        branches: ['feat/**', 'main'],
        paths: ['shared/**'],
        run: './gradlew :shared:testDebugUnitTest',
        severity: 'required',
        enabled: true,
      },
      {
        id: 'release-check',
        name: 'Release Check',
        branches: ['release/**'],
        run: 'echo release',
        severity: 'required',
        enabled: true,
      },
    ],
  };

  const selectedHit = selectChecks(cfg, {
    branch: 'feat/new-ui',
    changedFiles: ['shared/src/Foo.kt'],
  });
  assert.equal(selectedHit[0].decision, 'skip');
  assert.equal(selectedHit[1].decision, 'run');
  assert.equal(selectedHit[2].decision, 'skip');
  assert.deepEqual(detectRequiredTools(selectedHit).sort(), ['gradle', 'jdk']);

  const selectedPathMiss = selectChecks(cfg, {
    branch: 'feat/new-ui',
    changedFiles: ['README.md'],
  });
  assert.equal(selectedPathMiss[1].decision, 'skip');
  assert.deepEqual(detectRequiredTools(selectedPathMiss), []);
});

test('evaluateVerdict blocks only on required failure and passes on advisory failure', () => {
  const advisoryOnly = evaluateVerdict([
    { id: 'a', severity: 'required', status: 'PASS' },
    { id: 'b', severity: 'advisory', status: 'FAIL' },
    { id: 'c', severity: 'required', status: 'SKIP' },
  ]);
  assert.equal(advisoryOnly.verified, true);
  assert.equal(advisoryOnly.advisoryFailed, 1);
  assert.equal(advisoryOnly.requiredFailed, 0);

  const requiredBlocked = evaluateVerdict([
    { id: 'a', severity: 'required', status: 'PASS' },
    { id: 'b', severity: 'required', status: 'TIMEOUT' },
  ]);
  assert.equal(requiredBlocked.verified, false);
  assert.equal(requiredBlocked.requiredFailed, 1);
});

test('renderMarkdownReport includes marker, verdict, table, and error details', () => {
  const results = [
    { id: 'lint', name: 'Lint', severity: 'required', status: 'PASS', durationMs: 420, note: 'Đạt' },
    {
      id: 'test',
      name: 'Tests',
      severity: 'required',
      status: 'FAIL',
      durationMs: 2500,
      note: 'Exit code 1',
      outputTail: 'AssertionError: expected 1 to equal 2',
    },
  ];
  const verdict = evaluateVerdict(results);
  const md = renderMarkdownReport({
    config: { projectName: 'YourRefri' },
    branch: 'feat/ci',
    commitSha: '1234567890abcdef',
    results,
    verdict,
  });

  assert.ok(md.startsWith(REPORT_MARKER));
  assert.ok(md.includes('BLOCKED'));
  assert.ok(md.includes('`feat/ci`'));
  assert.ok(md.includes('AssertionError: expected 1 to equal 2'));
});
