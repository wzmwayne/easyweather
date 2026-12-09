# 在线模式 API

服务端由 `server/` 提供，与客户端共用 `shared` 的归一化逻辑，返回与导出文件同构的 JSON。

## GET /v1/weather

| 参数 | 必填 | 说明 |
| --- | --- | --- |
| lat | 是 | 纬度 |
| lon | 是 | 经度 |
| id | 否 | 城市唯一 ID（默认 geo:lat,lon） |
| name | 否 | 城市显示名 |
| admin1 | 否 | 省 |
| admin2 | 否 | 市 |
| timezone | 否 | IANA 时区，默认 Asia/Shanghai |
| cma | 否 | 中国天气网 9 位城市码，用于趋势数据 |
| nmc | 否 | 中央气象台 5 位站点码，用于实况 / 7 天 / 48 小时 / AQI |
| air | 否 | 是否返回空气质量，默认 true |

响应：`WeatherBundle`（见下），附带 `Cache-Control: public, max-age=600`。

## GET /healthz

返回纯文本 `ok`。

## WeatherBundle

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| schemaVersion | Int | 固定 1 |
| generatedAt | Long | 生成时间（秒） |
| source | String | 数据来源标记 |
| place | Place | 城市信息 |
| current | CurrentWeather? | 当前天气 |
| hourly | HourlyPoint[] | 最多 48 小时 |
| daily | DailyPoint[] | 最多 16 天 |
| trend | TrendBlock? | 17–40 天趋势，含 error 字段说明不可用原因 |
| air | AirQuality? | 国标 AQI |
| cachedAt | Long? | 客户端缓存时间（秒） |
| notes | String[] | 降级说明 |

逐时 / 逐日点额外带 `precipitationMm`（中央气象台降水量），降水概率为 Open-Meteo 与 nmc 降水量下限（60%）取较大值。

所有数值均为标准单位：温度 °C、风速 km/h、气压 hPa、能见度 km、降水 mm、污染物 μg/m³。
单位换算只在前端进行。

## 导出格式

```json
{
  "app": "easyweather",
  "schemaVersion": 1,
  "exportedAt": 1730000000,
  "settings": { }
}
```
