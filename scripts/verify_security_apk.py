#!/usr/bin/env python3
"""Fail publication if legacy privilege/control surfaces re-enter the actual APK."""
import argparse
import hashlib
import json
import re
import subprocess
import zipfile
from pathlib import Path

parser = argparse.ArgumentParser()
parser.add_argument('apk', type=Path)
parser.add_argument('--aapt', required=True)
parser.add_argument('--output', type=Path)
args = parser.parse_args()
def dump(*flags):
    return subprocess.check_output([args.aapt, 'dump', *flags, str(args.apk)], text=True)
permissions = dump('permissions')
badging = dump('badging')
manifest = subprocess.check_output([args.aapt, 'dump', 'xmltree', str(args.apk), 'AndroidManifest.xml'], text=True)
forbidden = ['SYSTEM_ALERT_WINDOW', 'MANAGE_EXTERNAL_STORAGE', 'WRITE_SETTINGS',
             'DISABLE_KEYGUARD', 'USE_FULL_SCREEN_INTENT', 'READ_SMS', 'RECEIVE_SMS',
             'READ_CONTACTS', 'READ_CALL_LOG', 'READ_PHONE_STATE', 'QUERY_ALL_PACKAGES',
             'CAMERA', 'ACCESS_BACKGROUND_LOCATION',
             'WRITE_EXTERNAL_STORAGE', 'RECEIVE_BOOT_COMPLETED',
             # Touch control and self repair go through a shell the user lends (wireless
             # debugging or Shizuku), never through rights of the app itself.
             'INJECT_EVENTS', 'INSTALL_PACKAGES', 'WRITE_SECURE_SETTINGS']
# Allowed on purpose (runtime permissions the user grants): RECORD_AUDIO for voice commands,
# ACCESS_FINE/COARSE_LOCATION for the in-car speed lock,
# READ_MEDIA_VIDEO/AUDIO and READ_EXTERNAL_STORAGE (max SDK 32) for the Media card,
# com.android.alarm SET_ALARM (install time) for assistant timers and alarms.
for name in forbidden:
    assert "name='android.permission." + name + "'" not in permissions, name
assert 'application-debuggable' not in badging, 'APK is debuggable'
assert 'BIND_ACCESSIBILITY_SERVICE' not in manifest
assert 'xposedmodule' not in manifest
# The only third-party permission added for the privileged helper.
assert "name='moe.shizuku.manager.permission.API_V23'" in permissions


def element(name):
    blocks = [b for b in re.split(r'\n\s*E: ', manifest) if f'="{name}"' in b]
    assert len(blocks) == 1, name
    return blocks[0]


def exported(block):
    return re.search(r'android:exported\([^)]*\)=\(type 0x12\)0x([0-9a-f]+)', block).group(1) != '0'


# The pairing service and repair screen are internal; Shizuku's provider is exported, so it
# must stay behind a system permission other apps cannot hold.
assert not exported(element('me.aap.fermata.privileged.PairingService'))
assert not exported(element('me.aap.fermata.setup.RepairActivity'))
shizuku = element('rikka.shizuku.ShizukuProvider')
assert exported(shizuku)
assert 'android:permission(0x01010006)="android.permission.INTERACT_ACROSS_USERS_FULL"' in shizuku
assert 'me.app.fermatax.auto.ProjectionActivity' in manifest
assert 'me.app.fermatax.auto.ProjectionService' in manifest
# Mola and Mola 2 use me.app.fermataX.auto.debug; Mola 3 adds ".mola3" and Boreal ".boreal".
assert re.search(r"package: name='me\.app\.fermataX\.auto(\.mola3|\.boreal)?\.debug'", badging)
removed = ['AccessibilityEventDispatcherService', 'XposedEventDispatcherService', 'Xposed', 'Su',
           'EventDispatcher', 'MirrorDisplay', 'MirrorActivity', 'MirrorService', 'MirrorServiceFS',
           'LauncherActivity']
with zipfile.ZipFile(args.apk) as apk:
    assert 'assets/xposed_init' not in apk.namelist()
    assert not any('/xml/accessibility.' in name or '/xml/filepaths.' in name for name in apk.namelist())
    for name in apk.namelist():
        if re.fullmatch(r'classes\d*\.dex', name):
            dex = apk.read(name)
            assert b'Lme/aap/utils/security/SecurityUtils$InsecureTrustManager;' not in dex
            assert b'Lde/robv/android/xposed/' not in dex
            for addon in ['audiobook', 'chat', 'cast', 'gdrive', 'podcast']:
                assert ('Lme/aap/fermata/addon/' + addon + '/').encode() not in dex, addon
            assert b'Lme/aap/fermata/addon/web/stremio/' not in dex, 'stremio'
            for cls in removed:
                assert ('Lme/app/fermatax/auto/' + cls + ';').encode() not in dex, cls
    assert 'res/drawable-nodpi-v4/dashboard_reference.jpg' not in apk.namelist(), 'Mola artwork packaged'
with args.apk.open('rb') as stream:
    checksum = hashlib.file_digest(stream, 'sha256').hexdigest()
report = {'apk': args.apk.name, 'sha256': checksum,
          'versionName': re.search(r"versionName='([^']+)'", badging).group(1),
          'versionCode': int(re.search(r"versionCode='(\d+)'", badging).group(1)),
          'forbiddenPermissionsAbsent': forbidden, 'debuggable': False,
          'legacyControlCodePackaged': False, 'nativeScreenCapturePresent': True,
          'userLentShellHelperPresent': True,
          'scope': 'Static APK checks; not a malware certification or bank/Play Protect approval.'}
if args.output: args.output.write_text(json.dumps(report, indent=2) + '\n')
print(json.dumps(report, indent=2))
