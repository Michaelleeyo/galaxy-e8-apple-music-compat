# 构建说明

## 可用工具

本页按版本列出构建入口；功能说明和运行验证见对应版本文档。

Python3.10+；JDK21（本地21.0.13+9）；Android平台 android-34/android.jar；现有 Android build-tools 中 d8.jar、zipalign、apksigner.jar；smali工具；38图标构建另需APKEditor 1.4.9。

早期Root启动门槛与车机网络许可可使用 `tools/patch_early_compatibility.py` 对用户自行提取的7.0.0/1614 `classes2.dex` smali目录应用严格补丁。完整命令、锚点和边界见 [早期兼容说明](early-compatibility.md)。该工具只生成修改后的smali/DEX输入，不包含Apple APK或签名材料。

```sh
python tools/build_adapter.py --jdk <JDK根目录> --android-jar <android.jar> --d8 <d8.jar> --out <仓库外构建目录>
python tools/patch_ui.py <外部ActionJSInterface.smali> --dry-run
python tools/patch_ui.py <外部ActionJSInterface.smali>
```

编译占位接口只进入classpath，不打入adapter.jar/DEX。build_adapter.py生成适配器DEX，随后使用下方update_adapter.py组装到已有基线。patch_ui.py用于原UI接入点的smali修改，校验锚点并生成备份；现有34及后续成品已含该接入，不重复应用。

## 基于34/35维护最终认证适配器

编译adapter后，以34/35成品为基线，仅替换origin.apk中的classes6.dex，再对齐并签名。用于修改FinalAccount/Completion；早期兼容改动保持基线内容。

```sh
python tools/update_adapter.py <自备34或35.apk> <编译输出/classes.dex> <新的候选.apk> --expected-input-sha <基线SHA256> --java <java> --zipalign <zipalign> --apksigner <apksigner.jar> --keystore <keystore路径> --alias <原别名> --expected-cert 113307a4a4974d875fff074b6f79ef557abef81aac845c145b88bc529c62eed3
```

工具校验输入哈希/签名，限制内层只变classes6.dex、外层只变origin.apk，并检查签名不改变有效内容。ZIP重组可能改变归档字节，不保证最终APK哈希复现。

涉及新UI Hook、AM++或其他DEX的功能不在此增量命令的允许范围；应单独设计补丁与回归。

## 34 → 35 无损重打包

以34APK为输入，先核对清单extractNativeLibs=true。签名参数中的keystore与alias使用基线证书对应配置。签名密码由环境变量E8_SIGN_PASSWORD提供，密钥密码不同时另设E8_KEY_PASSWORD。

```sh
python tools/repack.py <34.apk> <35-new.apk> --extract-native-libs-confirmed --java <java> --zipalign <zipalign> --apksigner <apksigner.jar> --keystore <keystore路径> --alias <原别名> --expected-cert 113307a4a4974d875fff074b6f79ef557abef81aac845c145b88bc529c62eed3
python tools/verify_apk.py <34.apk> <35-new.apk>
```

输出文件必须尚不存在。重打包后检查输入/输出证书、非签名内容集合与哈希，以及签名和16KB对齐。

## 支持的构建链

已有早期Root/蜂窝严格补丁，以及34/35认证增量更新、34→35压缩、35→36界面修复、36→37均衡器入口隐藏、37→38图标替换和38→39播放器模块放大工具。尚不支持从官方干净包一键重建全部历史兼容内容；缺口主要是早期横屏生命周期及历史基线组装。各阶段输入哈希见发布清单。

## 发布前检查

按预期修改范围比较宿主、模块、资源及原生库；检查ABI、签名和对齐；更新发布清单与版本验证记录。运行回归见 [验证矩阵](testing.md)。

## 35 → 36界面修复

以35为基线，准备并组装宿主及模块UI DEX。认证适配器保持不变。工作目录必须尚不存在。

```sh
python tools/prepare_car_ui.py --baseline <35.apk> --expected-input-sha 4e2b203ff2d8af8c6b989cd1a166310667efc0e1ce51326325fd29eb9dd3fc63 --work <外部工作目录> --java <java> --baksmali <baksmali.jar> --smali <smali.jar>
python tools/build_car_ui.py --baseline <35.apk> --expected-input-sha 4e2b203ff2d8af8c6b989cd1a166310667efc0e1ce51326325fd29eb9dd3fc63 --host-dex <工作目录/host-classes2.dex> --module-dex <工作目录/module-classes2.dex> --output <36.apk> --java <java> --zipalign <zipalign> --apksigner <apksigner.jar> --keystore <keystore路径> --alias <原别名>
```

密码使用前述环境变量。工具校验真实35基线摘要及证书，修改歌单按钮的位图密度与AM++播放器布局后，重新签名模块及外层包，并限制有效条目差异范围。对应AM++源码补丁及验证范围见 [36修改说明](ui36-preview.md)。输出仍为宿主7.0.0/1614，可沿用原证书覆盖安装；36是本项目交付序号。

## 36 → 37隐藏均衡器入口

```sh
python tools/hide_equalizer.py --baseline <36.apk> --expected-input-sha 1d3ad9daeb18c39f96f12b0e68cdcea8f6de4fe2e4829ed676eb82861cb4412e --work <新的工作目录> --output <37.apk> --java <java> --baksmali <baksmali.jar> --smali <smali.jar> --zipalign <zipalign> --apksigner <apksigner.jar> --keystore <keystore路径> --alias <原别名>
```

仅修改宿主classes3.dex中的设置列表，详情见 [37说明](ui37-hide-equalizer.md)。

## 37 → 38深浅色启动图标

使用外部APKEditor及仓库内两张182×104 PNG构建，命令、差异范围和实车验证边界见 [38图标说明](ui38-theme-icons.md)。签名配置与其他增量工具相同。

## 38 → 39播放器放大

`tools/build_ui39.py` 闭合38→39增量构建：从SHA256匹配的38基线提取AM++模块 `classes2.dex`，修改共享歌曲/列表页几何参数，重新组装并签名内层模块，替换、对齐并签名外层APK，最后限制有效差异范围。AM++原始集成属于上游项目和输入基线，不在此重复实现。

```powershell
# 运行前在当前进程环境中提供 E8_SIGN_PASSWORD；
# 密钥密码不同时另提供 E8_KEY_PASSWORD。

python tools/build_ui39.py `
  --baseline <38.apk> `
  --work <新的外部工作目录> `
  --output <39.apk> `
  --java <java> `
  --baksmali <baksmali.jar> `
  --smali <smali.jar> `
  --zipalign <zipalign> `
  --apksigner <apksigner.jar> `
  --keystore <你的keystore> `
  --alias <你的alias>
```

默认要求38基线SHA256为 `73d1028ded0ed2749f5ff08be67f1c4405534c3051579c365283e7d753ea6d99`。输出使用构建者在本地提供的签名；内层模块和外层APK必须使用同一证书。仓库不保存keystore、密码或私钥。若需覆盖安装已有版本，可用 `--expected-output-cert <SHA256>` 强制检查证书。工作目录和输出文件必须尚不存在。实际改动与验证边界见 [39说明](ui39-player-enlarge.md)。

## 实车播放恢复、菜单定位和头像修正

增量补丁针对内层宿主 APK，已核对输入 SHA256 为
`1e1cfbce502ae8aff4750395421d86fe485fce259bb0844723a887d7c7646e80`。
在 apktool 解码后的内层目录分别应用 `patches/playback-recovery.patch`、
`menu-position.patch`、`drawer-footer.patch` 和 `avatar-density.patch`
（后面三个也位于 patches 目录）。先用 `git apply --check` 检查。
把 `src/local/e8/ui/` 下三个 Java 类用 Android SDK 编译为 DEX，
将其反汇编结果并入内层 `smali_classes2`，再组装。测试目录里的替身类仅供桌面 JVM 使用。
替换内层宿主的 classes.dex 和 classes2.dex 后，沿用原有外层打包签名流程。

播放请求仍有效时，播放器可对特定 Lease 准备失败限次重试，并在恢复时重新申请音频焦点。
实车一次 -84 故障自动恢复出声。另一条 -20/-42650 恢复路径保留播放位置并重新准备媒体源，
每个播放器每分钟最多两次。该路径已通过合成异常测试，仍待同类实车故障验证。
菜单补丁修正横向窗口偏移，头像补丁处理侧栏底部边距和圆形位图密度。最终视觉效果仍待确认。
