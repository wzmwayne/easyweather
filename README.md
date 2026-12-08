# 轻天气 EasyWeather

一个轻量、低开销的中文天气 App：默认本地模式开箱即用，在线模式作为备选。

## v1 功能

- 当前天气、48 小时逐小时、16 天逐日预报
- 16–40 天趋势（中国天气网数据，明确标注“非精确预报”，数值灰显）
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

## 构建

所有编译都在 GitHub Actions 上完成，见 .github/workflows/：

- android.yml：debug APK（arm64，测试签名）、release APK（未签名）、minSdk 降到 19 的改包 APK
- ios.yml：未签名 IPA（需自行签名）
- server.yml：服务端发行包

workflow 产物在对应运行记录的 Artifacts 中下载。

## 数据源

- 天气与空气质量：Open-Meteo（CC BY 4.0）
- 17–40 天趋势：中国天气网 calendar 接口（非公开接口，可能随时变更）
- 城市库：中国天气网城市编码 + Open-Meteo Geocoding 坐标

## 限制

- Compose Multiplatform 的 Android 下限为 API 21；minSdk 19 的改包仅供测试，不保证在 Android 4.4 上稳定运行
- 趋势数据为统计参考，不是精确预报
- 不收集任何用户数据，无第三方统计 SDK

## 许可

AGPL-3.0，见 LICENSE。
