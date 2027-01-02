"""Build Terra Profunda using local NeoForge, Minecraft and Distant Horizons libraries."""
from pathlib import Path
import argparse
import json
import os
import shutil
import subprocess
import tempfile
import zipfile

ROOT=Path(__file__).resolve().parent
BUILD=ROOT/'build'
MOD=BUILD/'terra-profunda-1.21.1-7.4.2.jar'
VERSION='21.1.269'

def compile_jar(target, source, classpath, resources):
    with tempfile.TemporaryDirectory(dir=BUILD) as tmp:
        javac = ['javac', '--release', '21', '-encoding', 'UTF-8', '-proc:none',
                 '-cp', os.pathsep.join(map(str, classpath)), '-d', tmp]
        subprocess.run(javac + sorted(map(str, source.rglob('*.java'))), check=True)
        shutil.copytree(resources, tmp, dirs_exist_ok=True)
        with zipfile.ZipFile(target, 'w', zipfile.ZIP_DEFLATED) as archive:
            for f in sorted(Path(tmp).rglob('*')):
                if f.is_file():
                    if f.suffix == '.json':
                        json.loads(f.read_text(encoding='utf-8'))
                    path = f.relative_to(tmp).as_posix()
                    archive.writestr(zipfile.ZipInfo(path), f.read_bytes(), zipfile.ZIP_DEFLATED)


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('libraries',type=Path)
    for name,key in [('client','TERRA_CLIENT'),('dh','TERRA_DH')]:
        parser.add_argument('--'+name,default=os.environ.get(key),type=Path,required=not os.environ.get(key))
    parser.add_argument('--patched-client',type=Path,default=os.environ.get('NEOFORGE_CLIENT'),help='NeoForge client patch JAR from the same 1.21.1 installation')
    args=parser.parse_args()
    libs=args.libraries.resolve()
    neo=libs/'net/neoforged/neoforge'/VERSION
    patched=neo/f'neoforge-{VERSION}-server.jar'
    cp=[patched]+sorted(p for p in libs.rglob('*.jar') if p!=patched and not p.name.endswith('fatjar.jar') and p.name!='server-1.21.1.jar')
    BUILD.mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(dir=BUILD) as tmp:
        extras=Path(tmp)/'mixinextras.jar'
        with zipfile.ZipFile(neo/f'neoforge-{VERSION}-universal.jar') as archive:
            extras.write_bytes(archive.read('META-INF/jarjar/mixinextras-neoforge-0.5.5.jar'))
        if not args.patched_client:
            lib=next((p for p in args.client.resolve().parents if p.name=='libraries'),None)
            if lib: args.patched_client=lib/'net/neoforged/neoforge'/VERSION/f'neoforge-{VERSION}-client.jar'
        if not args.patched_client or not args.patched_client.is_file():
            parser.error('Pass --patched-client pointing to the installed NeoForge 21.1.269 client patch JAR')
        deps=[*cp,args.patched_client.resolve(),args.client.resolve(),args.dh.resolve(),extras]
        target = Path(tmp) / MOD.name
        compile_jar(target, ROOT / 'src/main/java', deps, ROOT / 'src/main/resources')
        target.replace(MOD)
    print(MOD)


if __name__ == '__main__':
    main()
