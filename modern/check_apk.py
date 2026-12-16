from pathlib import Path
import sys
from zipfile import ZipFile

base = Path(__file__).parent / 'src/main/resources'
with ZipFile(sys.argv[1]) as apk:
    assert apk.testzip() is None
    for name in ('module.prop', 'scope.list', 'java_init.list'):
        key = 'META-INF/xposed/' + name
        assert apk.read(key).decode().splitlines() == (base / key).read_text().splitlines(), key
    assert 'assets/xposed_init' not in apk.namelist()
    dex = [apk.read(n) for n in apk.namelist() if n.endswith('.dex')]
    for name in ('ModernEntry', 'StatusActivity'):
        assert any(('Lme/iacn/biliroaming/modern/' + name + ';').encode() in d for d in dex), name
    assert not any(b'Lde/robv/android/xposed/' in d for d in dex)
    modules = Path(__file__).with_name('business.txt').read_text().splitlines()
    assert len(set(modules)) == 50
    for name in modules:
        assert any(('/' + name + ';').encode() in data for data in dex), name
    for abi in ('arm64-v8a', 'armeabi-v7a', 'x86'):
        assert 'lib/' + abi + '/libbiliroaming.so' in apk.namelist()
    print('Verified 50 business references and three ABIs')
