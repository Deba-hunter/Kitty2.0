#!/usr/bin/env python3
"""Optional Android UI test dependencies, separate from the app and its build."""
from pathlib import Path
import os, json, hashlib, shutil, zipfile
from urllib.request import urlopen
from concurrent.futures import ThreadPoolExecutor
root=Path(__file__).resolve().parents[1]
dest=Path(os.environ.get("KITTY_TEST_CACHE",root/"build"/"robo")).resolve()
dest.mkdir(parents=True,exist_ok=True)
def prepare(entry):
    url=entry["url"]
    f=dest/url.rsplit("/",1)[1]
    if not f.exists():
        part=f.with_suffix(".part")
        with urlopen(url,timeout=240) as src,part.open('wb') as output:
            shutil.copyfileobj(src,output)
        part.replace(f)
    with f.open("rb") as data:
        if hashlib.file_digest(data,"sha256").hexdigest()!=entry["sha256"]:
            raise ValueError("Unexpected content for "+f.name)
    if f.suffix==".aar":
        with zipfile.ZipFile(f) as z:
            f=f.with_suffix(".jar")
            f.write_bytes(z.read("classes.jar"))
    return str(f)
deps=json.loads((root/'tools'/'robo-lock.json').read_text())
with ThreadPoolExecutor(4) as pool:
    paths=list(pool.map(prepare,deps))
print(os.pathsep.join(f for f in paths if 'android-all-instrumented-' not in f))
