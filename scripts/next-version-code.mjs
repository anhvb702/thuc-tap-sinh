#!/usr/bin/env node
/**
 * Deterministic version_code / version_name resolver & Firebase App ID extractor
 * for YourRefri CD pipelines (developer -> Firebase, main -> Google Play).
 * Zero external dependencies (Node 18+ ESM).
 */

import fs from 'node:fs';
import path from 'node:path';
import { pathToFileURL } from 'node:url';

export function resolveVersion({
  explicitCode = '',
  explicitName = '',
  runNumber = 1,
  baseOffset = 20,
  baseVersionName = '1.0',
  channel = 'play',
}) {
  let versionCode;
  if (explicitCode !== undefined && String(explicitCode).trim() !== '' && String(explicitCode).trim().toLowerCase() !== 'auto') {
    const parsed = Number.parseInt(String(explicitCode).trim(), 10);
    if (!Number.isInteger(parsed) || parsed < 1 || String(parsed) !== String(explicitCode).trim()) {
      throw new Error(`Invalid explicit version_code: "${explicitCode}" (must be positive integer)`);
    }
    versionCode = parsed;
  } else {
    const run = Number.parseInt(String(runNumber), 10);
    const offset = Number.parseInt(String(baseOffset), 10);
    if (!Number.isInteger(run) || run < 1) {
      throw new Error(`Invalid runNumber: "${runNumber}"`);
    }
    if (!Number.isInteger(offset) || offset < 0) {
      throw new Error(`Invalid baseOffset: "${baseOffset}"`);
    }
    versionCode = offset + run;
  }

  let versionName;
  if (explicitName !== undefined && String(explicitName).trim() !== '' && String(explicitName).trim().toLowerCase() !== 'auto') {
    versionName = String(explicitName).trim();
  } else if (channel === 'firebase') {
    versionName = `${baseVersionName}.${versionCode}-dev`;
  } else {
    versionName = `${baseVersionName}.${versionCode}`;
  }

  return { versionCode, versionName };
}

export function extractFirebaseAppId(googleServicesJsonText, packageName = 'com.loitu.yourrefri') {
  const parsed = JSON.parse(googleServicesJsonText);
  const clients = Array.isArray(parsed?.client) ? parsed.client : [];
  for (const client of clients) {
    const pkg = client?.client_info?.android_client_info?.package_name;
    const appId = client?.client_info?.mobilesdk_app_id;
    if (pkg === packageName && typeof appId === 'string' && appId.trim()) {
      return appId.trim();
    }
  }
  throw new Error(`Could not find mobilesdk_app_id for package "${packageName}" in google-services.json`);
}

function parseArgs(argv) {
  const opts = {
    explicitCode: '',
    explicitName: '',
    runNumber: process.env.GITHUB_RUN_NUMBER || '1',
    baseOffset: '20',
    baseVersionName: '1.0',
    channel: 'play',
    googleServicesFile: '',
    packageName: 'com.loitu.yourrefri',
  };
  for (let i = 0; i < argv.length; i += 1) {
    const a = argv[i];
    if (a === '--explicit-code') opts.explicitCode = argv[++i] ?? '';
    else if (a === '--explicit-name') opts.explicitName = argv[++i] ?? '';
    else if (a === '--run-number') opts.runNumber = argv[++i] ?? '1';
    else if (a === '--base-offset') opts.baseOffset = argv[++i] ?? '20';
    else if (a === '--base-version-name') opts.baseVersionName = argv[++i] ?? '1.0';
    else if (a === '--channel') opts.channel = argv[++i] ?? 'play';
    else if (a === '--extract-firebase-app-id') opts.googleServicesFile = argv[++i] ?? '';
    else if (a === '--package') opts.packageName = argv[++i] ?? 'com.loitu.yourrefri';
  }
  return opts;
}

export function main(argv = process.argv.slice(2)) {
  const opts = parseArgs(argv);
  if (opts.googleServicesFile) {
    const raw = fs.readFileSync(path.resolve(opts.googleServicesFile), 'utf8');
    console.log(extractFirebaseAppId(raw, opts.packageName));
    return 0;
  }
  const result = resolveVersion(opts);
  console.log(JSON.stringify(result));
  return 0;
}

if (process.argv[1] && import.meta.url === pathToFileURL(path.resolve(process.argv[1])).href) {
  process.exit(main());
}
