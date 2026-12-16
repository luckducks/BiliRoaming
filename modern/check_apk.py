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
    print('Verified modern entry, scope, module properties and DEX references')
