"""Offline Java rebuild using libraries from the included application archive."""
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
import shutil, subprocess, os

os.chdir(Path(__file__).resolve().parent)
target=Path('target')
target.mkdir(exist_ok=True)
libs=target/'lib'
classes=target/'classes'
for folder in [libs,classes]:
    if folder.exists(): shutil.rmtree(folder)
    folder.mkdir()
with ZipFile('SpendSense.jar') as template:
    for name in template.namelist():
        if name.startswith('BOOT-INF/lib/') and name.endswith('.jar'):
            (libs/Path(name).name).write_bytes(template.read(name))
    subprocess.run(['javac','--release','17','-encoding','UTF-8','-parameters','-cp',str(libs/'*'),'-d',str(classes),
                    *map(str,Path('src/main/java').rglob('*.java'))],check=True)
    shutil.copytree('src/main/resources',classes,dirs_exist_ok=True)
    with ZipFile(target/'SpendSense.jar','w') as out:
        for item in template.infolist():
            if not item.filename.startswith('BOOT-INF/classes/'):
                out.writestr(item,template.read(item))
        for path in [classes,*classes.rglob('*')]:
            out.write(path,'BOOT-INF/classes/'+path.relative_to(classes).as_posix(),compress_type=ZIP_DEFLATED)
print('Ready. Run java -jar target/SpendSense.jar')
