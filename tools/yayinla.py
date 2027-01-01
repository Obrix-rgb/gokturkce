#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Göktürkçe Çeviri yayın aracı: derle -> APK kopyala -> update.json yaz -> commit/push -> GitHub Release.

Kullanım:
    python3 tools/yayinla.py --notlar "- madde 1\n- madde 2" [--atla] [--gereksiz-yukleme]

--atla            : yeniden derleme yapma (var olan APK'yı kullan)
--gereksiz-yukleme: aynı sürüm zaten Release'te varsa da tekrar yükle
"""
import argparse
import json
import os
import re
import shutil
import subprocess
import sys
import urllib.error
import urllib.parse
import urllib.request

KOK = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
REPO = "Obrix-rgb/gokturkce"
APK_ADI = "Gokturkce-Ceviri.apk"
APK_KLASORU = "/home/agora/APK"
INDIRME_KOPYA = ["/storage/emulated/0/Download", "/mnt/shared/Download"]
GRADLE = "/home/agora/tools/gradle-8.9/bin/gradle"
ENV = dict(os.environ, GRADLE_USER_HOME="/home/agora/.gradle", ANDROID_HOME="/home/agora/android-sdk")


def calistir(komut, **kw):
    print("+", " ".join(komut) if isinstance(komut, list) else komut)
    r = subprocess.run(komut, env=kw.pop("env", ENV), capture_output=True, text=True, **kw)
    if r.returncode != 0:
        print(r.stdout[-4000:])
        print(r.stderr[-4000:], file=sys.stderr)
        raise SystemExit("komut başarısız: %s" % komut)
    return r.stdout


def token():
    with open(os.path.expanduser("~/.gh_tok")) as f:
        return f.read().strip()


def api(yol, veri=None, yontem=None, ham=None, tip="application/json"):
    url = "https://api.github.com" + yol if yol.startswith("/") else yol
    govde = ham
    if veri is not None:
        govde = json.dumps(veri).encode("utf-8")
    istek = urllib.request.Request(url, data=govde, method=yontem or ("POST" if govde else "GET"))
    istek.add_header("Authorization", "Bearer " + token())
    istek.add_header("Accept", "application/vnd.github+json")
    if govde is not None:
        istek.add_header("Content-Type", tip)
    istek.add_header("X-GitHub-Api-Version", "2022-11-28")
    try:
        with urllib.request.urlopen(istek, timeout=120) as r:
            return json.loads(r.read().decode("utf-8") or "{}")
    except urllib.error.HTTPError as e:
        govde_metni = e.read().decode("utf-8", "replace")
        if e.code == 422 and "already_exists" in govde_metni:
            return {"_zaten_var": True}
        raise SystemExit("API hatası %s %s: %s" % (e.code, url, govde_metni[:800]))


def surum_oku():
    metin = open(os.path.join(KOK, "app", "build.gradle.kts"), encoding="utf-8").read()
    kod = int(re.search(r"versionCode\s*=\s*(\d+)", metin).group(1))
    ad = re.search(r'versionName\s*=\s*"([^"]+)"', metin).group(1)
    return kod, ad


def derle():
    calistir([GRADLE, "--no-daemon", "assembleRelease"], cwd=KOK)
    yol = os.path.join(KOK, "app/build/outputs/apk/release/app-release.apk")
    if not os.path.isfile(yol):
        raise SystemExit("APK bulunamadı: " + yol)
    return yol


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--notlar", default="")
    p.add_argument("--atla", action="store_true")
    p.add_argument("--gereksiz-yukleme", action="store_true")
    a = p.parse_args()

    kod, surum = surum_oku()
    print("sürüm: %s (kod %s)" % (surum, kod))

    apk = os.path.join(KOK, "app/build/outputs/apk/release/app-release.apk")
    if not a.atla:
        apk = derle()
    elif not os.path.isfile(apk):
        raise SystemExit("--atla verildi ama APK yok")

    boyut = os.path.getsize(apk)
    os.makedirs(APK_KLASORU, exist_ok=True)
    for yol in [os.path.join(APK_KLASORU, "Gokturkce-Ceviri-%s.apk" % surum), os.path.join(APK_KLASORU, APK_ADI)]:
        shutil.copyfile(apk, yol)
    for klasor in INDIRME_KOPYA:
        if os.path.isdir(klasor):
            try:
                shutil.copyfile(apk, os.path.join(klasor, "Gokturkce-Ceviri-%s.apk" % surum))
            except Exception as e:
                print("kopyalanamadı %s: %s" % (klasor, e))
    print("APK: %s (%d bayt)" % (apk, boyut))

    update = {
        "kod": kod,
        "surum": surum,
        "notlar": a.notlar,
        "boyut": boyut,
        "adres": "https://github.com/%s/releases/latest/download/%s" % (REPO, APK_ADI),
    }
    with open(os.path.join(KOK, "update.json"), "w", encoding="utf-8") as f:
        json.dump(update, f, ensure_ascii=False, indent=2)
        f.write("\n")

    # commit + push
    calistir(["git", "add", "-A"], cwd=KOK)
    durum = subprocess.run(["git", "status", "--porcelain"], cwd=KOK, capture_output=True, text=True).stdout.strip()
    if durum:
        calistir(["git", "-c", "user.name=Obrix-rgb", "-c", "user.email=obrix2897@proton.me",
                  "commit", "-m", "v%s: %s" % (surum, (a.notlar.splitlines() or [""])[0][:80] or "sürüm")], cwd=KOK)
        calistir(["git", "pull", "--rebase"], cwd=KOK)
        calistir(["git", "push", "origin", "HEAD:main"], cwd=KOK)
    else:
        print("commit edilecek değişiklik yok")

    # Release
    etiket = "v%s" % surum
    mevcut = None
    try:
        mevcut = api("/repos/%s/releases/tags/%s" % (REPO, etiket))
    except SystemExit:
        mevcut = None
    if mevcut and not a.gereksiz_yukleme:
        print("Release zaten var: %s (id %s) — varlıklar güncelleniyor" % (etiket, mevcut.get("id")))
        rel = mevcut
    else:
        govde = (a.notlar or "").strip() or "Sürüm %s" % surum
        rel = api("/repos/%s/releases" % REPO, {
            "tag_name": etiket,
            "name": etiket,
            "body": govde,
            "draft": False,
            "prerelease": False,
            "target_commitish": "main",
        })
    rid = rel["id"]
    for dosya, ad in [(apk, APK_ADI), (os.path.join(KOK, "update.json"), "update.json")]:
        with open(dosya, "rb") as f:
            veri = f.read()
        try:
            varlik = api("https://uploads.github.com/repos/%s/releases/%s/assets?name=%s" % (REPO, rid, urllib.parse.quote(ad)),
                         ham=veri, yontem="POST", tip="application/octet-stream")
            print("yüklendi: %s (%d bayt)" % (ad, len(veri)))
        except SystemExit as e:
            print("varlık yüklenemedi (zaten olabilir): %s" % e)
    print("Release: https://github.com/%s/releases/tag/%s" % (REPO, etiket))
    print("İndirme: https://github.com/%s/releases/latest/download/%s" % (REPO, APK_ADI))


if __name__ == "__main__":
    main()
