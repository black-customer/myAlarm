# 起身（UpLock）

一个必须离开床、完成实体任务才能停止的 Android 闹钟。

![起身主页](docs/uplock-home.png)

![扫码停止界面](docs/uplock-ringing.png)

当前 MVP 支持：

- 按星期重复的单个精确闹钟
- 锁屏全屏响铃、持续振动与循环播放系统闹铃
- 扫描绑定在指定位置的二维码后停止
- 写入并碰触指定 NFC 标签后停止
- 手机重启、改时间、改时区或更新应用后自动恢复闹钟
- 首次设置中的精确闹钟、通知、全屏提醒和相机权限检查
- “试响一次”验收真实响铃流程
- 完全离线运行；应用没有网络权限，也不会上传相机画面或闹钟数据

## 直接安装

已经生成的测试安装包位于：

`app/build/outputs/apk/debug/app-debug.apk`

1. 把 APK 发送到 Android 手机上并打开。
2. 如果系统拦截，允许当前文件管理器“安装未知应用”。
3. 按应用内的 3 个步骤设置时间、任务点和系统权限。
4. 二维码模式下，使用“分享 / 打印二维码”把二维码发到电脑打印，或交给另一台设备保存；不要只留在闹钟手机里。
5. 把二维码贴在洗手台、厨房或门口，再点主页“试响一次”。
6. 锁屏再测试一次。部分品牌手机还需要在系统设置中允许应用自启动和后台运行。

> Android 不允许第三方应用阻止关机、强制停止或卸载。正常按电源键锁屏、按返回键、按音量键都不会完成停止流程；彻底关机或强制停止仍能中断任何第三方闹钟。

## NFC 使用方法

准备一枚可写的 NDEF NFC 标签（常见 NTAG213/215/216 均可）。在任务设置中选择“碰 NFC”，开启手机 NFC，点“写入 NFC 标签”并贴近标签。写入成功后再把标签固定到指定位置。

写入会覆盖标签当前的 NDEF 内容。已经锁死、只读或容量不足的标签不能使用。

## 从源码构建

要求：JDK 17、Android SDK 35、Android Build Tools 35.0.0。

```powershell
powershell -ExecutionPolicy Bypass -File scripts/verify.ps1
```

这个命令会检查项目护栏、运行 JVM 单元测试与 Android Lint，并生成 debug APK。Android Studio 打开本目录后会自动识别 Gradle 工程；首次构建需要联网下载依赖。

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

接下来优先完成可靠性 Alpha：拆分过大的 UI 文件、补齐仪器测试、在 Android 12+ 真机完成 QR/NFC/锁屏/重启/省电验收，再考虑多闹钟等新功能。当前证据见 [STATUS](docs/STATUS.md)，完整计划见 [ROADMAP](docs/ROADMAP.md)，现有工程债见 [TECH_DEBT](docs/TECH_DEBT.md)。应用商店工作目前明确延期。
