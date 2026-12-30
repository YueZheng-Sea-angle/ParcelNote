# 参与开发

## 反馈与测试

在 [Issues](https://github.com/YueZheng-Sea-angle/ParcelNote/issues/new/choose) 提供版本、系统、操作步骤、实际结果和预期结果。请重新编写虚构样例，不要上传原始通知或真机截图。

- 识别、分类与去重在 [Book.java](app/src/cn/local/parcels/Book.java)，自定义规则在 [Rules.java](app/src/cn/local/parcels/Rules.java)。
- 修改规则时请补充 [测试用例](tests/BookTest.java)，同时覆盖误识别和漏识别。新增权限需要说明用途并同步隐私文档。
- 提交前运行以下命令。仅运行测试时需要 JDK 21 和 Bash，无需 SDK。

```sh
bash test.sh
```

## 本地构建

使用 macOS 或 Linux、Bash、zip、JDK 21、Android SDK Platform 35 和 Build Tools 35.0.0。默认读取 ANDROID_HOME，可用 ANDROID_JAR 和 BUILD_TOOLS 分别指定其他已安装平台的 android.jar 和工具目录。应用最低支持 Android 8.0，目标 API 35。

```sh
export ANDROID_HOME="$HOME/Library/Android/sdk"  # 按本机实际位置修改
bash build.sh
```

产物为 build/ParcelNote.apk。未指定 KEYSTORE 时自动创建本地调试密钥，调试产物仅用于测试。工作流会使用临时调试签名验证 APK 和权限，不使用正式签名。

## 发布检查

1. 同步更新清单版本号、设置页版本和 CHANGELOG。截图及测试只用合成数据。
2. 正式构建在可信本机完成。设置 KEYSTORE 为仓库外的密钥库绝对路径，使用安全方式提供环境变量 KS_PASS。密钥库与私钥应使用相同口令。不得提交私钥、口令或带个人信息的构建日志。
3. 检查自动测试、APK 签名证书、权限及升级兼容性。校验正式包与上一版本的签名证书相符。
4. 按 vX.Y.Z 打标签，在 Releases 附上 ParcelNote.apk 和 SHA256SUMS。请勿把调试包当成正式版分发。

贡献遵循仓库已有的 [MIT 许可证](LICENSE)。
