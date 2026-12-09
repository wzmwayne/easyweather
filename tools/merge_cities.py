# 合并省/市/区县三级城市库，并生成 Kotlin 常量
import json, os

CAPITAL = {
    "北京": "北京", "天津": "天津", "上海": "上海", "重庆": "重庆",
    "河北": "石家庄", "山西": "太原", "内蒙古": "呼和浩特", "辽宁": "沈阳",
    "吉林": "长春", "黑龙江": "哈尔滨", "江苏": "南京", "浙江": "杭州",
    "安徽": "合肥", "福建": "福州", "江西": "南昌", "山东": "济南",
    "河南": "郑州", "湖北": "武汉", "湖南": "长沙", "广东": "广州",
    "广西": "南宁", "海南": "海口", "四川": "成都", "贵州": "贵阳",
    "云南": "昆明", "西藏": "拉萨", "陕西": "西安", "甘肃": "兰州",
    "青海": "西宁", "宁夏": "银川", "新疆": "乌鲁木齐",
    "香港": "香港", "澳门": "澳门", "台湾": "台北",
}

with open("data/cities.json", encoding="utf-8") as f:
    counties = json.load(f)

province_items = {}
city_items = {}
for c in counties:
    province_items.setdefault(c["province"], []).append(c)
    city_items.setdefault((c["province"], c["city"]), []).append(c)

entries = []

# 省级：用省会城市的坐标和城市码
for province, items in province_items.items():
    capital = CAPITAL.get(province)
    seat = next((x for x in items if x["city"] == capital), None) or items[0]
    entries.append((province, "", 1, seat["code"], seat["lat"], seat["lon"]))

# 市级
for (province, city), items in city_items.items():
    if city == province:
        continue
    seat = next((x for x in items if x["name"] == city), None) or items[0]
    entries.append((province, city, 2, seat["code"], seat["lat"], seat["lon"]))

# 区县级
for c in counties:
    if c["name"] == c["city"] or c["name"] == c["province"]:
        continue
    admin2 = "" if c["city"] == c["province"] else c["city"]
    entries.append((c["province"], c["name"], 3, c["code"], c["lat"], c["lon"]))

nmc_by_code = {c["code"]: c.get("nmcCode", "") for c in counties}

lines = []
def add(code, name, admin1, admin2, level, lat, lon):
    nmc = nmc_by_code.get(code, "")
    lines.append("%s|%s|%s|%s|%d|%s|%s|%s" % (code, name, admin1, admin2, level, lat, lon, nmc))

for province, _, level, code, lat, lon in [e for e in entries if e[2] == 1]:
    add(code, province, "", "", 1, lat, lon)
for province, city, level, code, lat, lon in [e for e in entries if e[2] == 2]:
    add(code, city, province, "", 2, lat, lon)
for province, name, level, code, lat, lon in [e for e in entries if e[2] == 3]:
    admin2 = ""
    # 区县所属城市从 counties 查
    admin2 = next((c["city"] for c in counties if c["code"] == code), "")
    if admin2 == province:
        admin2 = ""
    add(code, name, province, admin2, 3, lat, lon)

def escape(text):
    return text.replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$")

chunks = []
for i in range(0, len(lines), 120):
    chunks.append("\n".join(escape(x) for x in lines[i:i + 120]))

kotlin = ['package com.easyweather.shared.city', '', 'object CitiesData {', '    val DATA: String = listOf(']
for chunk in chunks:
    kotlin.append('        """' + chunk + '""",')
kotlin.append('    ).joinToString("\\n")')
kotlin.append('}')
kotlin.append('')

out = "shared/src/commonMain/kotlin/com/easyweather/shared/city/CitiesData.kt"
os.makedirs(os.path.dirname(out), exist_ok=True)
with open(out, "w", encoding="utf-8") as f:
    f.write("\n".join(kotlin))

print("省", len([x for x in entries if x[2] == 1]))
print("市", len([x for x in entries if x[2] == 2]))
print("区县", len([x for x in entries if x[2] == 3]))
print("写入", out)
