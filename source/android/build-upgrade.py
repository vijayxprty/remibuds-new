#!/usr/bin/env python3
"""Build a same-package upgrade only with the pinned Remibuds certificate.
Passwords are read by Gradle/keytool from environment variables, never printed or saved.
"""
import argparse
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys

root = Path(__file__).resolve().parent
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--keystore', default=os.environ.get('CARE_KEYSTORE'))
parser.add_argument('--alias', default=os.environ.get('CARE_KEY_ALIAS', 'remybirds'))
parser.add_argument('--gradle', default=os.environ.get('GRADLE', 'gradle'))
args = parser.parse_args()
if not args.keystore or not Path(args.keystore).is_file():
    sys.exit('Original signing keystore required. No replacement key will be generated.')
if not all(os.environ.get(k) for k in ['CARE_STORE_PASSWORD', 'CARE_KEY_PASSWORD']):
    sys.exit('Set CARE_STORE_PASSWORD and CARE_KEY_PASSWORD securely before building.')
sdk = Path(os.environ.get('ANDROID_HOME') or os.environ.get('ANDROID_SDK_ROOT') or '')
versions = sorted((sdk / 'build-tools').glob('*'), key=lambda p: [int(n) for n in re.findall(r'\d+', p.name)])
if not versions:
    sys.exit('ANDROID_HOME must identify an Android SDK with build-tools.')
apksigner = versions[-1] / 'apksigner'
keytool = Path(os.environ['JAVA_HOME']) / 'bin/keytool' if os.environ.get('JAVA_HOME') else 'keytool'
pin = root / 'release-certificate.sha256'
if not pin.is_file() or not re.fullmatch(r'[0-9a-f]{64}', pin.read_text().strip()):
    sys.exit('Missing or invalid Remibuds release certificate fingerprint.')
expected = pin.read_text().strip()
def run(argv, env=None):
    return subprocess.run([str(x) for x in argv], check=True, capture_output=True, text=True, env=env).stdout
try:
    listing = run([keytool, '-list', '-v', '-keystore', args.keystore, '-alias', args.alias,
                   '-storepass:env', 'CARE_STORE_PASSWORD'])
    actual = re.search(r'SHA256:\s*([0-9A-Fa-f:]+)', listing).group(1).replace(':', '').lower()
except (subprocess.CalledProcessError, AttributeError):
    sys.exit('Could not verify the original keystore. Check its alias and credentials; no APK was built.')
if actual != expected:
    sys.exit('Signing certificate differs from the pinned Remibuds release. Refusing to build an incompatible update.')
# Always refresh the complete packaged UI before assembly.
shutil.copytree(root.parent / 'web', root / 'app/src/main/assets/web', dirs_exist_ok=True)
env = os.environ.copy()
env['CARE_KEYSTORE'] = str(Path(args.keystore).resolve())
env['CARE_KEY_ALIAS'] = args.alias
subprocess.run([args.gradle, '-p', str(root), ':app:testReleaseUnitTest', ':app:lintRelease', ':app:assembleRelease'], check=True, env=env)
apk = root / 'app/build/outputs/apk/release/app-release.apk'
verified = run([apksigner, 'verify', '--print-certs', apk])
badging = run([versions[-1] / 'aapt', 'dump', 'badging', apk])
if "package: name='app.remybirds'" not in badging:
    sys.exit('Output package differs from app.remybirds. Do not distribute this APK.')
if "application-label:'Remibuds'" not in badging or 'application-debuggable' in badging:
    sys.exit('Unexpected release label or debuggable build. Do not distribute this APK.')
if re.findall(r'certificate SHA-256 digest: ([0-9a-f]+)', verified) != [expected]:
    sys.exit('Output certificate verification failed. Do not distribute this APK.')
print('Verified same-certificate Remibuds upgrade:', apk)
