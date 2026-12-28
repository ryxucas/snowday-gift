# 一群小笨蛋

> 十二只。没有一只承认自己是。

<p align="center">
  <img src="assets/dumpling.png" width="225" alt="普通笨蛋：白色圆团身体、深色描边、点状眼睛、短线嘴、短手短脚的日常站立造型">
  &nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;
  <img src="assets/red-hat.png" width="225" alt="红帽子：同样白色圆团身体，戴着一顶歪歪的红帽子，白色帽檐与圆球">
</p>
<p align="center">十一只普通笨蛋，和一只红帽子。</p>

《一群小笨蛋》是一个原创、零依赖、纯前端的圣诞互动小礼物。十二只线条小团子住在手机里，其中一只戴着歪歪的红帽子。它们会打雪仗、堆雪人、躲在盒子里、偷吃胡萝卜鼻子，还可能在圣诞节悄悄种出一棵只属于这一局的圣诞树。

**立即游玩：[https://ryxucas.github.io/snowday-gift/](https://ryxucas.github.io/snowday-gift/)**

## 怎么玩

- 轻点空白处：小锤子敲下来，附近的笨蛋会抖一下。
- 在空白处长按：小旋涡把它们吸过来；等围好再松手，看看谁忘了摔倒。
- 约一秒内连点三下：把它们吓得四处逃跑，再一起回头。
- 按住一只拖动：它会蹬腿，附近的同伴会来救；手上拿的东西还可能掉下来被偷吃或藏起。
- 点礼盒、追空盒、点信纸：有两种拆礼物方式，也有会赌气的红帽子。
- 不知道下一步做什么：直接放着不管。单人圣诞小动作、双人互动、随机种树和节日剧情都会自己出现。

建议先体验游戏，再翻开下方攻略。它会剧透一部分彩蛋。

## 攻略与下载

本仓库默认发布和展示的是**通用版**：信中写着“圣诞快乐！”，不包含为特定朋友准备的专属称呼。

| 文件 | 用途 |
| --- | --- |
| [在线游玩](https://ryxucas.github.io/snowday-gift/) | 手机和电脑浏览器直接打开，无需安装 |
| [通用版图文攻略 PDF](guides/snowday-guide-universal.pdf) | 13 页看图清单，96 张关键图、每个现象一句白话 |
| [通用版互动图鉴 HTML](https://ryxucas.github.io/snowday-gift/guides/snowday-guide-universal.html) | 可直接在线打开，也可下载后离线打勾、筛选未发现内容 |
| [通用版安卓 APK](downloads/snowday-universal.apk) | Android 8.0 及以上；网页版则无需安装 |

iPhone 可直接打开在线链接；在 Safari 中还能通过分享菜单“添加到主屏幕”。微信内如果无法直接切换 Safari，可以复制链接到 Safari 打开。攻略 HTML 下载后如系统只显示源码，可以先解压/保存为 `.html` 再用浏览器打开；PDF 最适合直接阅读。

## 仓库内容

```text
.
├── index.html                     # 在线版 & 通用版，单个 HTML 内嵌脚本、图形和音频
├── guides/
│   ├── snowday-guide-universal.pdf
│   └── snowday-guide-universal.html
├── downloads/
│   └── snowday-universal.apk       # 与通用版 HTML 对应的安卓安装包
├── source/
│   ├── game/
│   │   ├── index.template.html     # 可读游戏源代码模板
│   │   ├── build.mjs               # 零依赖构建脚本
│   │   └── assets/                 # 通用版信纸 SVG 和两首内嵌音乐
│   └── android/
│       ├── Gift.java               # 安卓 WebView 入口
│       ├── SnowAudio.java          # 原生音频桥
│       ├── AndroidManifest.xml
│       ├── build_apk.py            # 使用 Android SDK 构建并签名通用版 APK
│       ├── res/                    # 图标及主题资源
│       └── assets/audio/           # 供原生播放器使用的音频资源
├── LICENSE                         # PolyForm Noncommercial 1.0.0
├── NOTICE.md                       # 原创声明、形象保护和非商用条款
└── README.md
```

专属纪念版和带专属称呼的私人文件没有放进公开仓库，原文件仍由作者自行保留。

## 本地运行

网页完全离线、没有后端，也没有模型 API 调用。浏览器直接打开通用版 `index.html` 即可，或者在本目录启动任意静态文件服务器：

```bash
python -m http.server 8080
```

然后打开 `http://localhost:8080/`。

## 从源码重新构建网页

只需要 Node.js 18 或更新版本，不需要安装 npm 依赖：

```bash
node source/game/build.mjs
```

脚本会把模板中的信纸、日常配乐和读信配乐替换成单文件内嵌资源，生成根目录的 `index.html`。生成文件与线上通用版一致，可直接部署到 GitHub Pages 或其他静态托管。

也可指定输出位置：

```bash
node source/game/build.mjs --out dist/index.html
```

音乐作为内嵌 MP3、信纸作为内嵌 SVG，页面不会向第三方请求资源。首次触摸/点击后才会解锁浏览器音频，这是 Safari 等移动浏览器的正常限制。

## 安卓工程说明

`source/android/` 提供的是轻量 WebView 外壳源码：它读取打包进 `assets/index.html` 的网页，并通过 `SnowAudio` 桥接安卓原生音频。仓库保留了通用版安卓成品 `downloads/snowday-universal.apk`，其包名为 `fun.snowday.universal`，因此能与早期纪念版同时安装。

如需自行编译，需要 Android SDK（API 35 与 Build-Tools 35.x）、JDK 17。脚本使用 `aapt`、`d8`、`zipalign` 和 `apksigner`，首次构建会在被忽略的 `source/android/build/` 中生成自己的本地签名材料。请勿把个人签名密钥、密码或包含私人称呼的构建文件上传到公开仓库。更详细的说明见 [source/android/README.md](source/android/README.md)。

## 开源与授权

- **程序源代码**：按 [PolyForm Noncommercial License 1.0.0](LICENSE) 公开，可阅读、学习、修改和用于非商业用途。
- **角色、插画、攻略图文、原创音频等素材**：按 CC BY-NC-ND 4.0 提供，可用于非商业、署名、原样的分享。
- **禁止商业使用**：不得出售、付费分发、商业宣传、制作商业周边或暗示官方代言。
- **保护角色形象**：小笨蛋、红帽子及其组合形象不得擅自用于商标、品牌吉祥物、商品包装或商业衍生品；商业授权须另行取得作者书面许可。
- GitHub 的 Fork 功能不代表放弃版权或允许商用；Fork 和改版仍须保留署名及许可。

完整说明请阅读 [NOTICE.md](NOTICE.md)。

> 严格来说，由于禁止商业使用，本项目属于“源码公开、非商业授权”，并不是 OSI 定义下允许任意商业利用的开源许可证。作者选择公开全部程序源码供非商业学习和交流，同时保留原创角色与美术作品的权利。

## 设计原则

- 十一只普通笨蛋加一只红帽子，总共十二只，各有自己的表情、动作和小心思。
- 零后端、零模型 token、零第三方运行时依赖，一个 HTML 就能运行。
- 圣诞树和礼盒一旦出现不会因其他互动消失；有人种过树后不再重复种树。
- 动作有先后节奏，拿在手里的东西应该真的被使用，脚下一律不画阴影。
- 节日氛围来自角色自己的行为，无需写一大段煽情表白。

## 致谢

感谢每一位愿意停下手、看完十二只笨蛋把 Christmas 过完的人。

Copyright © 2026 ryxucas. 保留所有未明确授予的权利。
