#!/usr/bin/env python3
"""从公开源码构建《一群小笨蛋》通用版 APK。

依赖：Python 3.10+、JDK 17、Android SDK Platform 35、Android Build-Tools 35.x。
不会读取或修改任何私人原版文件。首次运行会在 build/signing/ 生成仅供本地使用的签名，
该目录已被 .gitignore 忽略，请备份并妥善保管，不要上传或发给他人。

示例：
  python source/android/build_apk.py
  python source/android/build_apk.py --out downloads/snowday-universal.apk

也可用环境变量指定工具位置：
  ANDROID_HOME、ANDROID_BUILD_TOOLS、ANDROID_JAR、JAVA_HOME
"""
from __future__ import annotations

import argparse
import os
from pathlib import Path
import secrets
import shutil
import subprocess
import sys
import zipfile


HERE = Path(__file__).resolve().parent
REPO = HERE.parent.parent
BUILD = HERE / "build"
WORK = BUILD / "work"
SIGNING = BUILD / "signing"
PACKAGE = "fun.snowday.universal"


def versions_key(path: Path):
    parts = []
    for piece in path.name.replace("-", ".").split("."):
        parts.append(int(piece) if piece.isdigit() else piece)
    return parts


def discover(args):
    sdk = Path(args.sdk or os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT") or "").expanduser()
    if args.build_tools:
        build_tools = Path(args.build_tools).expanduser().resolve()
    elif os.environ.get("ANDROID_BUILD_TOOLS"):
        build_tools = Path(os.environ["ANDROID_BUILD_TOOLS"]).expanduser().resolve()
    else:
        found = [p for p in (sdk / "build-tools").glob("*") if (p / "aapt.exe").exists() or (p / "aapt").exists()]
        if not found:
            raise SystemExit("找不到 Android Build-Tools。请设置 ANDROID_HOME，或传入 --build-tools。")
        build_tools = sorted(found, key=versions_key, reverse=True)[0]
    if args.android_jar:
        android_jar = Path(args.android_jar).expanduser().resolve()
    elif os.environ.get("ANDROID_JAR"):
        android_jar = Path(os.environ["ANDROID_JAR"]).expanduser().resolve()
    else:
        android_jar = sdk / "platforms" / "android-35" / "android.jar"
    if not android_jar.exists():
        raise SystemExit(f"找不到 android.jar：{android_jar}")
    if args.jdk_bin:
        jdk = Path(args.jdk_bin).expanduser().resolve()
    elif os.environ.get("JAVA_HOME"):
        jdk = Path(os.environ["JAVA_HOME"]).expanduser() / "bin"
    else:
        # Build-Tools 的便携目录有时把 JDK 放在单独目录；常规安装则从 PATH 查找。
        candidates = list((sdk / "jdk").glob("jdk-*") / "bin")
        if candidates:
            jdk = candidates[0]
        else:
            which = shutil.which("javac")
            if not which:
                raise SystemExit("找不到 JDK。请设置 JAVA_HOME，或传入 --jdk-bin。")
            jdk = Path(which).parent
    exe = ".exe" if os.name == "nt" else ""
    tools = {
        "java": jdk / f"java{exe}",
        "javac": jdk / f"javac{exe}",
        "keytool": jdk / f"keytool{exe}",
        "aapt": build_tools / f"aapt{exe}",
        "zipalign": build_tools / f"zipalign{exe}",
        "d8": build_tools / "lib" / "d8.jar",
        "apksigner": build_tools / "lib" / "apksigner.jar",
        "android": android_jar,
    }
    missing = [str(v) for v in tools.values() if not v.exists()]
    if missing:
        raise SystemExit("构建工具不完整，缺少：\n" + "\n".join(missing))
    return tools


def run(*command, env=None, cwd=None):
    subprocess.run(list(map(str, command)), check=True, env=env, cwd=cwd)


def java(tools, jar, main, *args, env=None, cwd=None):
    run(tools["java"], "-cp", tools[jar], main, *args, env=env, cwd=cwd)


def prepare():
    if not (REPO / "index.html").is_file():
        raise SystemExit("缺少根目录 index.html。请先运行：node source/game/build.mjs")
    if WORK.exists():
        # 只清除脚本自己生成的临时工作目录，保留签名目录。
        assert WORK.resolve().is_relative_to(BUILD.resolve())
        shutil.rmtree(WORK)
    (WORK / "assets").mkdir(parents=True, exist_ok=True)
    (WORK / "classes").mkdir(exist_ok=True)
    (WORK / "dex").mkdir(exist_ok=True)
    for file in ("Gift.java", "SnowAudio.java", "AndroidManifest.xml"):
        shutil.copyfile(HERE / file, WORK / file)
    shutil.copytree(HERE / "res", WORK / "res")
    shutil.copytree(HERE / "assets" / "audio", WORK / "assets" / "audio")
    shutil.copyfile(REPO / "index.html", WORK / "assets" / "index.html")
    SIGNING.mkdir(parents=True, exist_ok=True)


def ensure_signing(tools):
    key = SIGNING / "snowday-local.p12"
    password_file = SIGNING / "release.pass"
    if key.exists() != password_file.exists():
        raise SystemExit("签名文件不完整。请备份或安全删除 build/signing 后重新生成。")
    if not key.exists():
        password_file.write_text(secrets.token_hex(25), encoding="ascii")
        try:
            password_file.chmod(0o600)
        except OSError:
            pass
        run(
            tools["keytool"], "-genkeypair", "-keystore", key,
            "-storepass:env", "SNOWDAY_LOCAL_SIGN_PASS", "-alias", "snowday",
            "-keyalg", "RSA", "-keysize", "3072", "-validity", "10000",
            "-dname", "CN=ryxucas, O=Snowday Gift, C=CN",
            env={**os.environ, "SNOWDAY_LOCAL_SIGN_PASS": password_file.read_text("ascii")},
        )
        print("已生成本地签名；请妥善保管 build/signing，后续更新 APK 需使用同一签名。")
    return key, password_file.read_text("ascii")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--sdk")
    parser.add_argument("--build-tools")
    parser.add_argument("--android-jar")
    parser.add_argument("--jdk-bin")
    parser.add_argument("--out", help="APK 输出路径，默认 source/android/build/snowday-universal.apk")
    args = parser.parse_args()
    tools = discover(args)
    prepare()
    key, password = ensure_signing(tools)
    env = {**os.environ, "SNOWDAY_LOCAL_SIGN_PASS": password}
    try:
        run(tools["javac"], "-encoding", "UTF-8", "-source", "8", "-target", "8",
            "-bootclasspath", tools["android"], "-d", WORK / "classes",
            WORK / "Gift.java", WORK / "SnowAudio.java")
        classes = [p.relative_to(WORK).as_posix() for p in sorted((WORK / "classes").rglob("*.class"))]
        # d8 对 Windows 上的绝对输出路径兼容性较差；在临时工作目录内用相对路径运行。
        java(tools, "d8", "com.android.tools.r8.D8", "--min-api", "26",
             "--lib", tools["android"], "--output", "dex", *classes, cwd=WORK)
        raw = WORK / "app-raw.apk"
        aligned = WORK / "app-aligned.apk"
        signed = WORK / "snowday-universal.apk"
        run(tools["aapt"], "package", "-f", "-M", "AndroidManifest.xml", "-S", "res",
            "-I", tools["android"], "-A", "assets", "-0", "ogg", "-0", "wav", "-F", raw, cwd=WORK)
        with zipfile.ZipFile(raw, "a") as z:
            z.write(WORK / "dex" / "classes.dex", "classes.dex", zipfile.ZIP_DEFLATED)
        run(tools["zipalign"], "-f", "4", raw, aligned)
        java(tools, "apksigner", "com.android.apksigner.ApkSignerTool", "sign",
             "--ks", key, "--ks-pass", "env:SNOWDAY_LOCAL_SIGN_PASS", "--out", signed, aligned, env=env)
        java(tools, "apksigner", "com.android.apksigner.ApkSignerTool", "verify", "--verbose", signed)
        run(tools["zipalign"], "-c", "4", signed)
        with zipfile.ZipFile(signed) as z:
            assert z.testzip() is None
            assert z.read("assets/index.html") == (REPO / "index.html").read_bytes()
            assert z.read("classes.dex").find(b"fun/snowday/universal/Gift") != -1
            sounds = [name for name in z.namelist() if name.startswith("assets/audio/")]
            assert len(sounds) == 22
            assert all(z.read(name) == (HERE / name).read_bytes() for name in sounds)
        out = Path(args.out).expanduser().resolve() if args.out else signed
        if out != signed:
            out.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(signed, out)
        print(f"构建完成：{out}（{out.stat().st_size} 字节）")
        print(f"包名：{PACKAGE}；最低 Android 8.0 / API 26；资源已核对。")
    finally:
        # 密码仅保留在本地签名文件供下次使用；不让环境变量留在当前进程之外。
        env.pop("SNOWDAY_LOCAL_SIGN_PASS", None)


if __name__ == "__main__":
    main()
