#!/usr/bin/env python3
"""Prepare pinned upstream assets without trusting a preexisting download."""
from pathlib import Path
from urllib.request import urlopen
import os, shutil, hashlib, zipfile
root=Path(__file__).resolve().parents[1]
cache=Path(os.environ.get("KITTY_CACHE",str(root/"build"/"cache"))).resolve()
cache.mkdir(parents=True,exist_ok=True)
dest=root/"build"/"deps"
for name,url,sha in [
  ("voice.zip","https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip","30f26242c4eb449f948e42cb302dd7a686cb29a3423a8367f99ff41780942498"),
  ("vosk.aar","https://repo.maven.apache.org/maven2/com/alphacephei/vosk-android/0.3.75/vosk-android-0.3.75.aar","ab2f8b91ac8051561aa325546b35fed9a68b36b8121bac5c6fb927525c4adfad"),
  ("jna.aar","https://repo.maven.apache.org/maven2/net/java/dev/jna/jna/5.18.1/jna-5.18.1.aar","7f053e3ec99e14dd71259c82c1c8a02738d64a13c31226b2acc170f3060951e0"),
  ("json.jar","https://repo.maven.apache.org/maven2/org/json/json/20240303/json-20240303.jar","3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed")]:
    target=cache/name
    if not target.exists():
        temp=target.with_suffix(".part")
        with urlopen(url,timeout=120) as res, temp.open("wb") as out:shutil.copyfileobj(res,out)
        temp.replace(target)
    if hashlib.sha256(target.read_bytes()).hexdigest()!=sha:raise SystemExit("Dependency checksum mismatch "+name)
    if name=="json.jar":
        shutil.copyfile(target,dest/"json.jar")
        continue
    with zipfile.ZipFile(target) as z:
        for item in z.namelist():
            if item.endswith("/") or ".." in item:continue
            if name=="voice.zip":path=dest/"assets"/"speech"/item.split("/",1)[1]
            elif item=="classes.jar":path=dest/(name[:-4]+".jar")
            elif item.startswith("jni/") and item.split("/")[1] in ["arm64-v8a","armeabi-v7a","x86","x86_64"]:path=dest/"lib"/item[4:]
            else:continue
            if path.exists() and path.stat().st_size==z.getinfo(item).file_size:continue
            path.parent.mkdir(exist_ok=True,parents=True)
            with z.open(item) as src,path.open("wb") as f:shutil.copyfileobj(src,f)
