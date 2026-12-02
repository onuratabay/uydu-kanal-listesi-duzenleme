#!/usr/bin/env python3
"""Yerel yükleme anahtarıyla test/dağıtım çıktıları üretir; sırları yazdırmaz."""
import argparse
import json
import os
from pathlib import Path
import secrets
import shutil
import subprocess

ROOT = Path(__file__).resolve().parent.parent
SIGNING = ROOT / '.signing'
parser = argparse.ArgumentParser()
parser.add_argument('--create-upload-key', action='store_true')
parser.add_argument('--gradle', default=str(ROOT / 'android' / 'gradlew'))
args = parser.parse_args()
credentials = SIGNING / 'upload-credentials.json'
keystore = SIGNING / 'upload.jks'

if args.create_upload_key:
    if credentials.exists() or keystore.exists():
        parser.error('İmzalama dosyaları zaten var; mevcut anahtarın üzerine yazılmaz.')
    SIGNING.mkdir(mode=0o700, exist_ok=True)
    SIGNING.chmod(0o700)
    values = {'alias': 'tv-channel-manager', 'storePassword': secrets.token_urlsafe(40), 'keyPassword': secrets.token_urlsafe(40)}
    # JKS ayrı anahtar parolasını destekler. Parolalar komut satırına verilmez.
    env = os.environ.copy()
    env['TVKM_KEY_STORE_PASSWORD'] = values['storePassword']
    env['TVKM_KEY_PASSWORD'] = values['keyPassword']
    subprocess.run(['keytool', '-genkeypair', '-noprompt', '-storetype', 'JKS', '-keystore', str(keystore),
        '-alias', values['alias'], '-keyalg', 'RSA', '-keysize', '4096', '-validity', '10000',
        '-dname', 'CN=Onur Atabay', '-storepass:env', 'TVKM_KEY_STORE_PASSWORD', '-keypass:env', 'TVKM_KEY_PASSWORD'],
        env=env, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.PIPE)
    keystore.chmod(0o600)
    with os.fdopen(os.open(credentials, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600), 'w') as file:
        json.dump(values, file)
    print('Yerel yükleme anahtarı oluşturuldu. .signing klasörü sürüm kontrolüne dahil değildir.')

if not credentials.exists() or not keystore.exists():
    parser.error('Yükleme anahtarı yok. İlk oluşturma için --create-upload-key kullanın.')
values = json.loads(credentials.read_text())
env = os.environ.copy()
env.update(TVKM_UPLOAD_STORE=str(keystore), TVKM_UPLOAD_STORE_PASSWORD=values['storePassword'],
    TVKM_UPLOAD_KEY_ALIAS=values['alias'], TVKM_UPLOAD_KEY_PASSWORD=values['keyPassword'])
subprocess.run([args.gradle, '-p', str(ROOT / 'android'), 'testDebugUnitTest', 'assembleDebug', 'assembleRelease', 'bundleRelease', 'lint', '--no-daemon'], env=env, check=True)
destination = ROOT / 'distribution' / 'builds'
destination.mkdir(parents=True, exist_ok=True)
for source, name in [
    ('apk/debug/app-debug.apk', 'tv-channel-manager-internal.apk'),
    ('apk/release/app-release.apk', 'tv-channel-manager-release.apk'),
    ('bundle/release/app-release.aab', 'tv-channel-manager-release.aab'),
]:
    shutil.copy2(ROOT / 'android' / 'app' / 'build' / 'outputs' / source, destination / name)
print('Test APK, imzalı dağıtım APK ve AAB: distribution/builds/')
