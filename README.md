# 轻天气 EasyWeather

一个轻量、低开销的中文天气 App：默认本地模式开箱即用，在线模式作为备选。

## v1 功能

- 当前天气、48 小时逐小时、7 天逐日预报（含白天/夜间早晚分段）
- 空气质量（中央气象台国标 AQI，可关闭）
- 多城市（最多 10 个，省 / 市 / 区县三级可选）
- 本地模式（端上直连 Open-Meteo）与在线模式（自托管 Ktor 服务端）
- 空气质量（中国 HJ 633-2012 国标 AQI，端侧折算，可关闭）
- 单位、主题（含纯黑）、24 小时制、数据导出 / 导入
- Android / iOS / 桌面（Compose Multiplatform），共享 Kotlin 逻辑

## 技术栈

- Kotlin Multiplatform + Compose Multiplatform
- shared 模块：上游请求、归一化、领域模型（App 与服务端复用）
- Ktor 服务端：复用 shared 归一化逻辑，输出同一份 JSON

## 目录

    shared/      # KMP 共享模块：模型、Open-Meteo、中国天气网趋势、AQI、设置、仓库
    composeApp/  # Compose Multiplatform 应用（Android / iOS / 桌面）
    server/      # Ktor 服务端（在线模式）
    iosApp/      # iOS 壳工程（xcodegen 生成 Xcode 工程）
    docs/        # API 与数据格式说明
    tools/       # 城市库生成脚本

## 下载（自动预发行版）

所有编译都在 GitHub Actions 上完成，每次构建会自动发布为 **测试构建（prerelease）**，固定 tag 覆盖更新。
预发行版未经完整测试，可能无法运行，仅供试用；正式版本会在打 tag 时单独发布。

| 平台 | 页面 | ghproxy 加速下载 |
| --- | --- | --- |
| Android（arm64） | [android-nightly](https://github.com/wzmwayne/easyweather/releases/tag/android-nightly) | [app-debug-arm64.apk](https://cdn.gh-proxy.com/https://github.com/wzmwayne/easyweather/releases/download/android-nightly/app-debug-arm64.apk) |
| Android 低版本改包（实验） | 同上 | [app-lowmin19-arm64.apk](https://cdn.gh-proxy.com/https://github.com/wzmwayne/easyweather/releases/download/android-nightly/app-lowmin19-arm64.apk) |
| iOS（未签名，需自行签名） | [ios-nightly](https://github.com/wzmwayne/easyweather/releases/tag/ios-nightly) | [easyweather-unsigned.ipa](https://cdn.gh-proxy.com/https://github.com/wzmwayne/easyweather/releases/download/ios-nightly/easyweather-unsigned.ipa) |
| 服务端 | [server-nightly](https://github.com/wzmwayne/easyweather/releases/tag/server-nightly) | [easyweather-server.zip](https://cdn.gh-proxy.com/https://github.com/wzmwayne/easyweather/releases/download/server-nightly/easyweather-server.zip) |

ghproxy 用法：在任意 GitHub 链接前加 `https://cdn.gh-proxy.com/`。

## 构建

- android.yml：debug APK（arm64，仓库 testkey 签名）、minSdk 降到 19 的改包 APK
- ios.yml：未签名 IPA（需自行签名）
- server.yml：服务端发行包

三条流水线都会上传 Artifact，并自动更新对应的 prerelease。

## 数据源

- 全部天气数据：中央气象台 nmc.cn（公开 JSON，无鉴权、非正式文档）
- 城市库：nmc 站点 + 民政区划（阿里 DataV），共 3460 条

## 限制

- Compose Multiplatform 的 Android 下限为 API 21；minSdk 19 的改包仅供测试，不保证在 Android 4.4 上稳定运行
- 城市库部分区县暂用驻地坐标近似，天气数据可能按城市中心返回
- 仅提供 nmc 有的数据：没有 8 天以上逐日预报，也没有趋势、雷达图、紫外线
- 不收集任何用户数据，无第三方统计 SDK

## 许可

AGPL-3.0，见 LICENSE。