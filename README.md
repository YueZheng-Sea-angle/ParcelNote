<div align="center">

# 取件101

出门前看一眼还有几件，到了驿站取一件、勾一件。

[**下载 Android 安装包**](https://github.com/YueZheng-Sea-angle/ParcelNote/releases/latest/download/ParcelNote.apk)　·　[版本记录](https://github.com/YueZheng-Sea-angle/ParcelNote/releases)　·　[隐私说明](docs/privacy.md)　·　[反馈问题](https://github.com/YueZheng-Sea-angle/ParcelNote/issues/new/choose)

[![Android](https://github.com/YueZheng-Sea-angle/ParcelNote/actions/workflows/android.yml/badge.svg)](https://github.com/YueZheng-Sea-angle/ParcelNote/actions/workflows/android.yml)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-00664f)
[![MIT](https://img.shields.io/badge/license-MIT-00664f)](LICENSE)

<img src="docs/screenshots/light.png" width="36%" alt="浅色清单，近邻宝按柜号排列，驿站保留分段取件码">
&nbsp;&nbsp;
<img src="docs/screenshots/dark.png" width="36%" alt="跟随系统的深色清单">

<sub>界面演示使用虚构通知。应用不会预填这些包裹。</sub>

</div>

## 从短信到清单

取件101 在手机上识别快递通知，分别统计近邻宝和驿站。没有账号、广告、联网权限或后台短信监听。可以只用手动模式。

1. 从 [Releases](https://github.com/YueZheng-Sea-angle/ParcelNote/releases/latest) 下载 **ParcelNote.apk**，在 Android 手机上安装。
2. 选择「允许读取短信」或「暂不开启，手动添加」。自动模式默认扫描最近 14 天，首次导入后请把此前已经取走的包裹勾掉。
3. 到取件点后，点卡片放大或复制取件码，点右侧圆圈标记已取。勾错了，到「已取」点绿色对勾就能移回。
4. 长按桌面空白处，在系统小组件列表里添加「取件101 · 待取件数」。组件显示上次保存的数量，点按即可打开应用。

### 取件地点不同，显示方式也不同

| 虚构通知片段 | 清单显示 |
| --- | --- |
| 凭「4455-6677」到东门驿站9号柜P2取件 | 近邻宝 · 9号柜 P2 · **44556677** |
| 包裹已在云朵园区3号柜滞留，请取件00112233 | 近邻宝 · 3号柜 · **00112233** |
| 请凭2-4-0101到青桃北门驿站取件 | 青桃北门驿站 · **2-4-0101** |
| 取件码B-8-0202，快件尾号0000已送达西门服务站 | 西门服务站 · **B-8-0202** |

根据近邻宝标记，或八位数字码和柜号来判断柜件。其他品牌的相似通知可能分错组。点卡片 → 编辑，可改码、来源、地点和分组，也能删除记录。柜号不同的同码包裹会分开保留。

## 按学校习惯调整

点右上角的滑杆图标进入设置。

- **扫描范围**可选 3、7、14、30 天。每次回到前台或点刷新时读取所选时间段。缩短范围不会清空已有记录。超过该时限才打开应用可能漏件。
- **地点别名**每行填写一组，如 `青桃北门驿站=北门`。多个别名匹配时优先用最长的原名。别名只影响卡片显示。
- **提示词**填写取件码前的专用文字，如 `领包号,提件口令`。按字面匹配，不执行正则表达式。请避免使用通用词，以免误收其他短信中的数字。
- **清空已取记录**需要确认。数据只保存在本机，删除后无法从云端恢复。

## 常见问题

**没有短信权限选项怎么办？** [Android 对读取短信有安装授权限制](https://developer.android.com/reference/android/Manifest.permission#READ_SMS)。可以用右上角的 ＋ 粘贴多条通知，每行一条，或直接输入 `2-4-0101`、`3号柜 00112233`。部分厂商可能只返回部分短信或空结果。

**代签收等于取走了吗？** 应用不会把代签收当成已取。短期内同码、来源和地点相符的提醒会合并。普通通知按 7 天、催取按 10 天匹配。已取一天后出现同码的新普通通知会按新件处理。号码复用、跨站点、长间隔提醒和一条短信多件都可能造成误判。每条短信最多提取一个码。

**如何更新？** 从同一仓库下载新版 APK 覆盖安装。包名为 `cn.local.parcels`。自行编译的调试包与正式版签名不同，请勿为测试卸载有重要记录的版本。

## 开发与反馈

项目使用 Java 和 Android 原生控件，无第三方运行库。使用 JDK 21 执行 `bash test.sh` 即可测试识别与合并逻辑。构建 APK 和提交改动见 [贡献指南](CONTRIBUTING.md)。

反馈请使用**完全虚构的短信**，避免提交真实取件码、地址、手机号或通知截图。

[MIT License](LICENSE) · [更新日志](CHANGELOG.md)
