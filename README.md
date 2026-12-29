# 语燕输入法 · Android（个人 Fork）

本仓库是 [语燕输入法 Android 官方仓库](https://github.com/gurecn/YuyanIme-android) 的个人 fork，主要改进英文输入、九宫格拼音和剪贴板等功能。感谢原作者及所有贡献者。

如需体验本 fork 的改动，请参考[编译构建](#编译构建)。如需安装原作者发布的版本，请前往[官方版下载](#官方版下载)。

## 本 fork 的主要改动

- [英文输入](#英文空格与标点)时，按空格可保留原文并插入空格。点选候选词后自动补空格，输入标点时自动调整空格位置。
- [九宫格拼音](#九宫格拼音)默认关闭上划输入数字，减少快速打字时的误触。可在设置中重新开启。
- 剪贴板分区显示已固定的内容和最近记录，支持自动清理、暂停记录、敏感内容过滤和多选管理。
- 更新至 Emoji 18.0，内置 Noto Color Emoji 字体，支持长按选择表情变体。

## 原项目简介

语燕输入法取“雨燕”灵巧、敏捷之意，基于 [Rime 引擎](https://github.com/rime/librime) 构建，支持九宫格、全键、双拼等输入方式。输入法完全离线运行，无广告，安装后按引导启用即可使用。

语燕输入法遵循最小权限原则，不申请网络、存储、位置、辅助功能等权限。输入过程中不发起网络请求，不采集或上传输入内容。用户词频等数据仅保存在本机，敏感场景可开启无痕模式。各平台的具体说明见[官方网站](https://www.emzz.cn/)和[官方隐私政策](https://www.emzz.cn/privacypolicy.html)（[仓库内镜像](./privacypolicy.md)）。

### 官方各平台仓库

三个平台各自维护独立仓库，共用同一套 Rime 引擎与词库。

| 平台 | 包名 | 形态 | 仓库 |
|---|---|---|---|
| Android | `com.yuyan.pinyin` | 输入法服务 | [gurecn/YuyanIme-android](https://github.com/gurecn/YuyanIme-android)（上游仓库） |
| iOS | `com.yuyan.pinyin` | 主应用 + 键盘扩展 | [gurecn/YuyanIme-iOS](https://github.com/gurecn/YuyanIme-iOS) |
| HarmonyOS | `com.yuyan.pinyin.hm` | 输入法定制扩展 | [gurecn/YuyanIme-ohos](https://github.com/gurecn/YuyanIme-ohos) |

## 官方版下载

**以下链接和二维码均为原作者的官方版下载渠道。** 本 fork 的改动仅适用于从本仓库构建的版本。

- 从 [GitHub Releases](https://github.com/gurecn/YuyanIme-android/releases) 或 [Gitee Releases](https://gitee.com/gurecn/YuyanIme-android/releases) 下载安装包。
- 在[华为应用市场](https://appgallery.huawei.com/app/C120082121)安装，或查看 Google Play [封闭测试申请说明](https://github.com/gurecn/YuyanIme-android/discussions/949)。

| 官方版扫码下载（GitHub） | 官方版扫码下载（Gitee） |
|---|---|
| <img src="images/download/github.png" width="160" alt="原作者官方版 GitHub 下载二维码"> | <img src="images/download/gitee.png" width="160" alt="原作者官方版 Gitee 下载二维码"> |

## 功能概览

全拼（九宫格 / 全键）、双拼（小鹤、智能 ABC、自然码、紫光、微软、搜狗、乱序 17）、手写、五笔画、智能英文；
单手键盘、悬浮键盘、键盘尺寸与位置调节、空格滑动移动光标、键盘数字行、按键音效与振动、候选字号五档、深色主题自动切换；
主题与皮肤、剪贴板联想、常用语、符号与花漾字、用户数据导出 / 导入、全面屏导航栏优化、隐藏输入法图标。

官方版各平台的功能差异见[官方网站](https://www.emzz.cn/)。

### 英文空格与标点

在「输入设置 → 英文输入」中可以分别调整以下选项，默认均开启。

- **按空格保留原文并插入空格**。输入 `iPhone` 后按一次空格，会保留大小写并插入一个空格。关闭后，空格键选择当前候选词。
- **选择英文候选词后自动加空格**。点选 `Google` 后自动补一个空格。紧接着输入标点会去掉这个空格，得到 `Google,` 或 `Google.`。手动输入的空格会保留。
- **英文标点后自动加空格**。输入英文逗号、句号、问号、叹号、冒号、分号或省略号后，开始输入下一个英文单词时才补空格，例如 `Hello, world`。手动输入空格不会重复补空格，小数和连续标点也不会被拆开。网址、邮箱和密码输入框不启用此功能。

前两项随「英文单词补全」一起生效，标点后的自动空格也支持英文直输。中文模式下，空格键仍然用于选词。

### 九宫格拼音

「主题 → 键盘样式 → 九宫格拼音上划输入数字」默认关闭。快速打字时，即使手指向上滑动，数字所在的键也按普通点击处理。需要上划输入数字时，同时开启「上划选择符号」和此选项即可。长按菜单、上划标点和空格左右滑动不受此选项影响。

## 目录结构

```
YuyanIme-android/
├── app/          应用壳：Application、输入法声明、method.xml
├── imesdk/       输入法核心：键盘 UI、候选与方案管理、词库与预编译库
│   ├── libs/                         libyuyanime.so / libyuyanwriting.so
│   └── src/main/assets/rime/         编译好的词库（build/*.bin）与 opencc 映射
├── images/       文档配图与下载二维码
└── keystore/     签名材料（已 gitignore，不入库）
```

Gradle 侧两个模块：`:app` 依赖 `:imesdk`（见 `settings.gradle`）。

## 编译构建

### 环境要求

| 项 | 值 |
|---|---|
| JDK | OpenJDK 17 |
| Gradle | 8.13（wrapper 自带，无需本机安装） |
| Android Gradle Plugin | 8.12.2 |
| Kotlin | 2.3.0 |
| compileSdk / targetSdk / minSdk | 36 / 36 / 23 |
| IDE | Android Studio Rabbit 2 2026.2.2 |

### 从命令行构建本 fork

```sh
git clone https://github.com/cg6367/YuyanIme-android.git
cd YuyanIme-android
export ANDROID_HOME=~/Library/Android/sdk   # Windows 改成自己的 SDK 路径
./gradlew assembleDebug
```

产物在 `app/build/outputs/apk/debug/yuyanIme_<versionCode>_debug.apk`。未配置签名材料时，debug 变体使用 AGP 自带的调试证书，可直接安装调试。

如需跟进官方更新，可在项目目录中添加上游仓库。

```sh
git remote add upstream git@github.com:gurecn/YuyanIme-android.git
```

### Android Studio

导入根目录即可，IDE 会自动配置 Android 开发环境；选择目标设备后运行，设备会自动安装并启动语燕输入法。

### 发布签名

发布签名需自备证书。在项目根目录新建 `keystore/`，放入 `*.jks` 与 `keystore.properties`：

```properties
storeFile=keystore/your-release.jks
storePassword=testPassword
keyAlias=testalias
keyPassword=testPassword
```

`keystore/` 整个目录已在 `.gitignore` 中，**不要提交任何密钥材料**。

## 已知问题

- **小米手机键盘菜单点击设置无反应**：跳转应用界面需借助`后台弹出界面`权限，请手动开启：设置 → 应用管理 → 语燕输入法 → 权限管理 → 允许`后台弹出界面`。
- **三星手机按键音量调节无效**：本应用以系统`通知`音量作为按键音量基准，三星则跟随`系统`音量；手机静音时无按键音。

## 许可证与授权声明

本仓库源码依据 [BSD-3-Clause License](./LICENSE) **永久免费开源**（含商用，无需公开你的项目源码），采用**双授权模式**：

**一、开源代码（BSD 3-Clause）** — 可自由使用、研究、修改、分发本仓库公开源码，分发时需保留版权声明与免责声明。

**二、预编译库（`.so`）不适用 BSD** — 内置技术保护措施：

- *未获商业授权*：可集成调试、测试、试用；**不得擅自修改或更换应用包名**，否则核心验证失败，输入功能无法初始化。
- *获得商业授权*：为你指定的包名提供专属预编译库，解除试用期与包名绑定限制。

上述限制**仅针对我们分发的闭源 `.so`**。本仓库公开的是上层调用框架与接口层代码，**不含**对 librime 核心的优化与修改；若需不受包名限制的核心库，可自行改造上游 [librime](https://github.com/rime/librime)（同为 BSD 3-Clause），或联系作者获取商业授权版本。

上游 librime 的完整版权声明见 [NOTICE](./NOTICE)。

## 鸣谢

感谢以下优秀的开源社区贡献：
- [RIME](http://rime.im)
- [同文输入法](https://github.com/osfans)
- [小企鹅输入法](https://github.com/fcitx5-android/fcitx5-android)
- [雾凇拼音](https://github.com/iDvel/rime-ice)
- [白霜拼音](https://github.com/gaboolic/rime-frost)

## 反馈与联系

- 如果问题只在本 fork 中出现，请在本仓库的[相关提交](https://github.com/cg6367/YuyanIme-android/commits/master/)下留言，附上键盘布局和复现步骤。
- 如果官方版也能复现，请通过[官方仓库 Issues](https://github.com/gurecn/YuyanIme-android/issues)、官方版应用内反馈或邮件 <gurecn@163.com> 联系原作者。

更多上游项目可在[原作者的 GitHub 主页](https://github.com/gurecn)查看。

## 官方仓库 Star 历史

[![Star History Chart](https://api.star-history.com/svg?repos=gurecn/YuyanIme-android&type=Date)](https://star-history.com/#gurecn/YuyanIme-android&Date)
