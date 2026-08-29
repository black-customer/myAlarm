# 起身（UpLock）

一个必须离开床、完成实体任务才能停止的 Android 闹钟。

![起身主页](docs/uplock-home.png)

![扫码停止界面](docs/uplock-ringing.png)

当前 MVP 支持：

- 按星期重复的单个精确闹钟
- 系统允许时锁屏全屏响铃，并提供持续通知入口、振动与循环播放系统闹铃
- 扫描绑定在指定位置的二维码后停止
- 写入并碰触指定 NFC 标签后停止
- 手机重启、改时间、改时区或更新应用后自动恢复闹钟
- 首次设置中的精确闹钟、通知、全屏提醒、相机和防退出特殊权限检查
- “立即试响”验证声音/停止页，“1 分钟后真实测试”验证正式系统定时链路
- 响铃时进入 Home 会显示防退出层；最近任务保留持续通知/系统提示，并在 2 秒后返回停止任务
- 完全离线运行；应用没有网络权限，也不会上传相机画面或闹钟数据

## 直接安装

可覆盖更新的测试安装包由 alpha 构建脚本生成，位于：

`dist/UpLock-alpha-<版本号>.apk`

不要把 `app-debug.apk` 发送给测试用户；它不是稳定签名的交付物。

1. 把 APK 发送到 Android 手机上并打开。
2. 如果系统拦截，允许当前文件管理器“安装未知应用”。
3. 按应用内的 3 个步骤设置时间、任务点和系统权限，并允许“显示在其他应用上层”以启用防退出保护。
4. 二维码模式下，使用“分享 / 打印二维码”把二维码发到电脑打印，或交给另一台设备保存；不要只留在闹钟手机里。
5. 把二维码贴在洗手台、厨房或门口，先点主页“立即试响声音和停止页”。
6. 再点“1 分钟后真实测试”，分别在亮屏和锁屏状态等待。亮屏时 Android 可能显示悬浮通知；点“打开停止页”或打开应用即可进入扫码页。
7. 部分品牌手机还需要在系统设置中允许应用自启动和后台运行。

> 防退出层只在响铃期间工作，不会监视其他应用。Android 不允许第三方应用阻止关机、强制停止、卸载或所有厂商“一键清理”。正常锁屏、按返回键、按音量键或离开任务页都不会完成停止流程；彻底关机或强制停止仍能中断任何第三方闹钟。

覆盖更新要求新旧 APK 的签名证书一致且新包版本号不降低。本项目只把 `scripts/build-alpha.ps1` / `scripts/build-alpha.sh` 生成的 `dist/` APK 作为可升级交付物；签名与故障恢复说明见 [SIGNING](docs/SIGNING.md)。

## NFC 使用方法

准备一枚可写的 NDEF NFC 标签（推荐搜索购买“NTAG213/215/216 可写 NFC 标签/贴纸”）。在任务设置中选择“碰 NFC”，开启手机 NFC，点“写入 NFC 标签”，把手机背部 NFC 感应区贴住标签直到提示成功，再把标签固定到指定位置。

写入会覆盖标签当前的 NDEF 内容。已经锁死、只读或容量不足的标签不能使用；不要尝试写入银行卡、身份证、公交卡或门禁卡。

## 从源码构建

要求：JDK 17、Android SDK 35、Android Build Tools 35.0.0。

```powershell
powershell -ExecutionPolicy Bypass -File scripts/verify.ps1
```

这个命令会检查项目护栏、运行 JVM 单元测试与 Android Lint，并生成 debug APK。Android Studio 打开本目录后会自动识别 Gradle 工程；首次构建需要联网下载依赖。

需要生成交付给手机覆盖安装的稳定签名包时，运行：

```powershell
powershell -ExecutionPolicy Bypass -File scripts/build-alpha.ps1 `
  -PhysicalEvidencePath docs/evidence/<日期>/alpha2-release-gate.md
```

`0.2.0-alpha.2` 当前只有 `versionCode 3` 的候选源码；在 Android 12+ 真机 QR 核心验收、设备门禁和升级保留证据全部通过前，构建脚本会拒绝生成 `dist/UpLock-alpha-0.2.0-alpha.2.apk`。当前仍可交付的稳定基线是已生成的 `0.2.0-alpha.1`。

任何人工或 AI 开发都必须先遵守 [AGENTS.md](AGENTS.md)。详细规范见 [开发指南](docs/DEVELOPMENT.md)、[测试策略](docs/TESTING.md)、[架构说明](docs/ARCHITECTURE.md) 和 [贡献规范](CONTRIBUTING.md)。

## 工程结构

- `data/`：闹钟时间、星期、任务类型和随机凭证的本地持久化
- `alarm/`：精确调度、开机恢复、前台响铃服务
- `challenge/`：二维码生成/识别与 NFC NDEF 读写
- `ui/`：首次设置、主页、锁屏任务界面和视觉主题
- `AlarmRingingActivity`：锁屏显示、屏蔽返回/音量键、只在凭证匹配后停止服务

二维码只包含一个随机 UUID 凭证，不包含姓名、时间或位置。二维码识别直接使用 APK 内的 ZXing 解码器，不下载模型、不发送诊断数据，也不依赖网络。

## 当前阶段与下一步

功能 MVP 已完成，项目正在从“能运行”升级为“可安全长期迭代”。当前工程基线包括根目录开发契约、架构决策记录、一键质量门禁、Lint 新增告警阻断、CI、变更记录和仓库级 QA Skill。

可靠性 Alpha 的持久化、恢复调度、进程/Activity 重建、服务停止资源和模拟器升级探针已经补齐；下一步是在 Android 12+ 真机复验正式闹钟入口、错误/正确 QR/NFC、锁屏、重启、省电、隔夜和厂商清理行为。通过前不生成 alpha.2 分发包，也不进入多闹钟开发。当前证据见 [STATUS](docs/STATUS.md)，完整计划见 [ROADMAP](docs/ROADMAP.md)，现有工程债见 [TECH_DEBT](docs/TECH_DEBT.md)。应用商店工作目前明确延期。
