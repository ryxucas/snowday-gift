# 安卓 WebView 外壳源码

这是《一群小笨蛋》安卓版的轻量封装源码，适用于编译通用版 APK。

## 文件

- `Gift.java`：创建 WebView，从应用安装包的 `assets/index.html` 加载离线页面，处理返回键（优先关闭信纸或对话框）。
- `SnowAudio.java`：原生 `MediaPlayer`/音频焦点桥，供网页通过 `SnowAudio` JavaScript interface 使用，处理播放、暂停、循环与音量。
- `AndroidManifest.xml`：应用清单，包名 `fun.snowday.universal`，最低 Android 8.0（API 26），目标 API 35，不申请网络或其他危险权限。
- `res/`：应用图标、红帽矢量和主题颜色。

## 自行编译

仓库不包含签名证书、密码或构建工具本体。请准备 Android SDK Build-Tools（含 `aapt`、`d8`、`zipalign`、`apksigner`）、Android API 35 的 `android.jar` 和 JDK 17，然后按常规顺序：

1. 将根目录构建出的通用版 `index.html` 复制到临时的 `assets/index.html`，把 `square.mp3`、`bells.mp3` 等音频按成品一致的方式放入安装包。**最简单的方式是直接使用已发布的 `downloads/snowday-universal.apk` 或从自己的构建环境读取该 APK 的音频资源。**
2. 用 `javac -source 8 -target 8` 编译 `Gift.java` 和 `SnowAudio.java`，再用 `d8 --min-api 26` 生成 `classes.dex`。
3. 用 `aapt package` 将清单、资源、`assets/` 和 `android.jar` 打包，加入 `classes.dex`。
4. 用 `zipalign -f 4` 对齐，再用你自己的密钥执行 `apksigner sign`，最后用 `apksigner verify` 和 `zipalign -c 4` 验证。

构建产物、证书和密码属于个人发布材料，不应回传到公开仓库。

## 关于音频资源

仓库根目录的 `index.html` 已内嵌音频，浏览器可直接播放。已发布的通用版 APK 还包含 `assets/audio/` 下的压缩音频文件，由成品验证步骤与原始音频逐一核对。若只研究网页源码或给浏览器版本改功能，不需要改动安卓外壳。
