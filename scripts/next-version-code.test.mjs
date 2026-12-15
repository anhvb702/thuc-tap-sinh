import test from 'node:test';
import assert from 'node:assert/strict';
import { resolveVersion, extractFirebaseAppId } from './next-version-code.mjs';

test('resolveVersion uses explicit values when provided', () => {
  const res = resolveVersion({
    explicitCode: '42',
    explicitName: '1.2.3',
    runNumber: 5,
    baseOffset: 20,
  });
  assert.deepEqual(res, { versionCode: 42, versionName: '1.2.3' });
});

test('resolveVersion computes monotonic auto version for play and firebase channels', () => {
  const playRes = resolveVersion({
    explicitCode: 'auto',
    explicitName: 'auto',
    runNumber: 7,
    baseOffset: 20,
    baseVersionName: '1.1',
    channel: 'play',
  });
  assert.deepEqual(playRes, { versionCode: 27, versionName: '1.1.27' });

  const fbRes = resolveVersion({
    runNumber: 3,
    baseOffset: 20,
    baseVersionName: '1.1',
    channel: 'firebase',
  });
  assert.deepEqual(fbRes, { versionCode: 23, versionName: '1.1.23-dev' });
});

test('resolveVersion rejects invalid explicit code', () => {
  assert.throws(() => resolveVersion({ explicitCode: '0' }));
  assert.throws(() => resolveVersion({ explicitCode: '12abc' }));
  assert.throws(() => resolveVersion({ explicitCode: '-5' }));
});

test('extractFirebaseAppId finds mobilesdk_app_id for matching package', () => {
  const sample = JSON.stringify({
    client: [
      {
        client_info: {
          mobilesdk_app_id: '1:123456:android:abcdef',
          android_client_info: { package_name: 'com.loitu.yourrefri' },
        },
      },
    ],
  });
  assert.equal(extractFirebaseAppId(sample, 'com.loitu.yourrefri'), '1:123456:android:abcdef');
  assert.throws(() => extractFirebaseAppId(sample, 'com.other.app'));
});
