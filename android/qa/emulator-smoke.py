#!/usr/bin/env python3
"""Yalnız belirtilen emülatörde kumandayla temel uygulama akışını doğrular."""
import argparse
from pathlib import Path
import subprocess
import time
import xml.etree.ElementTree as ET

parser=argparse.ArgumentParser()
parser.add_argument('--adb', required=True)
parser.add_argument('--serial', default='emulator-5580')
parser.add_argument('--package', default='com.onuratabay.tvchannels')
parser.add_argument('--screenshots', default='distribution/play/screenshots/en-US')
a=parser.parse_args()
if not a.serial.startswith('emulator-'):
    parser.error('Bu senaryo gerçek TV üzerinde çalıştırılmaz.')

def adb(*args, binary=False):
    return subprocess.check_output([a.adb,'-s',a.serial,*args],text=not binary,timeout=30)
def key(code):
    adb('shell','input','keyevent',str(code)); time.sleep(.3)
def tree():
    adb('shell','uiautomator','dump','/data/local/tmp/tvkm-smoke.xml')
    return ET.fromstring(adb('shell','cat','/data/local/tmp/tvkm-smoke.xml'))
def focused():
    return [n.attrib.get('text','') for n in tree().iter('node') if n.attrib.get('focused')=='true']
def target(text, limit=25):
    for _ in range(limit):
        if text in focused(): return
        key(20)
    raise AssertionError('Remote focus did not reach '+text)
def assert_text(text):
    assert any(text in n.attrib.get('text','') for n in tree().iter('node')), text

def screenshot(name):
    out=Path(a.screenshots); out.mkdir(parents=True,exist_ok=True)
    (out/name).write_bytes(adb('exec-out','screencap','-p',binary=True))

adb('shell','am','start','-n',a.package+'/com.tvkanallari.app.MainActivity')
time.sleep(1)
assert_text('TV Channel Manager')
target('Try sample list')
key(23)
assert_text('Replace the current document')
# Android diyalog düğmelerini yalnız bu test emülatöründeki bilinen örnek liste için seç.
for _ in range(4):
    if 'Continue' in focused(): break
    key(22)
assert 'Continue' in focused()
key(23)
assert_text('5 channels')
screenshot('01-channel-list.png')
# Listeye sol yön ile geç, ilk kanalı seç ve taşıma menüsünü doğrula.
key(21)
key(23)
assert_text('Move up')
screenshot('02-channel-actions.png')
key(4)
# Yeniden başlatma otomatik kaydı korumalıdır.
adb('shell','am','force-stop',a.package)
adb('shell','am','start','-n',a.package+'/com.tvkanallari.app.MainActivity')
time.sleep(.6)
assert_text('5 channels')
print('PASS: TV launcher activity, DPAD focus, sample loading, channel actions and restart persistence')
