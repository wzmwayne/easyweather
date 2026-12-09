# 合并「气象站城市库」与「民政区划区县库」，生成带 cma/nmc 码的 CitiesData.kt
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

PROV_SUFFIX = ["省", "市", "自治区", "特别行政区", "壮族", "回族", "维吾尔"]
DIST_SUFFIX = ["自治县", "自治旗", "区", "县", "市", "旗"]


def norm_province(name):
    for s in PROV_SUFFIX:
        name = name.replace(s, "")
    return name


def norm_name(name):
    for s in DIST_SUFFIX:
        if name.endswith(s) and len(name) > len(s) + 1:
            return name[:-len(s)]
    return name


def main():
    stations = json.load(open("data/cities.json", encoding="utf-8"))
    districts = json.load(open("data/districts.json", encoding="utf-8"))

    for c in stations:
        c["province"] = norm_province(c["province"])
        c["city"] = norm_name(c["city"])
        c.setdefault("cmaCode", c["code"])
        c.setdefault("nmcCode", c.get("nmcCode", ""))

    # 父城市码表
    parent = {}
    for c in stations:
        if c["name"] == c["city"] or norm_name(c["name"]) == c["city"]:
            parent.setdefault((c["province"], c["city"]), (c.get("cmaCode", ""), c.get("nmcCode", "")))

    existing = {(c["province"], norm_name(c["name"])) for c in stations}
    added = []
    for name, province, city, adcode, lat, lon in districts:
        p = norm_province(province)
        c = norm_name(city)
        n = norm_name(name)
        if (p, n) in existing:
            continue
        cma, nmc = parent.get((p, c), ("", ""))
        added.append({
            "code": str(adcode),
            "name": n,
            "city": c,
            "province": p,
            "lat": round(lat, 4),
            "lon": round(lon, 4),
            "tz": "Asia/Shanghai",
            "cmaCode": cma or str(adcode),
            "nmcCode": nmc,
        })
        existing.add((p, n))

    all_items = stations + added
    print("站点条目", len(stations), "补录区县", len(added), "合计", len(all_items))

    provinces = sorted({c["province"] for c in all_items})
    by_province = {}
    by_city = {}
    for c in all_items:
        by_province.setdefault(c["province"], []).append(c)
        by_city.setdefault((c["province"], c["city"]), []).append(c)

    rows = []

    def add_row(code, name, admin1, admin2, level, lat, lon, cma, nmc):
        rows.append("%s|%s|%s|%s|%d|%s|%s|%s|%s" % (code, name, admin1, admin2, level, lat, lon, cma, nmc))

    for province in provinces:
        capital = CAPITAL.get(province)
        items = by_province[province]
        seat = next((x for x in items if x["city"] == capital), None) or items[0]
        add_row(seat.get("cmaCode", seat["code"]), province, "", "", 1,
                seat["lat"], seat["lon"], seat.get("cmaCode", seat["code"]), seat.get("nmcCode", ""))

    for (province, city), items in by_city.items():
        if city == province:
            continue
        seat = next((x for x in items if norm_name(x["name"]) == city), None) or items[0]
        add_row(seat.get("cmaCode", seat["code"]), city, province, "", 2,
                seat["lat"], seat["lon"], seat.get("cmaCode", seat["code"]), seat.get("nmcCode", ""))

    seen = set()
    for c in all_items:
        name = norm_name(c["name"])
        if name == c["city"] or name == c["province"]:
            continue
        key = (c["province"], c["city"], name)
        if key in seen:
            continue
        seen.add(key)
        admin2 = "" if c["city"] == c["province"] else c["city"]
        add_row(c["code"], name, c["province"], admin2, 3, c["lat"], c["lon"],
                c.get("cmaCode", c["code"]), c.get("nmcCode", ""))

    lines = rows
    chunks = ["\n".join(lines[i:i + 120]) for i in range(0, len(lines), 120)]
    kotlin = ["package com.easyweather.shared.city", "", "object CitiesData {", "    val DATA: String = listOf("]
    for chunk in chunks:
        kotlin.append('        """' + chunk.replace('"', '\\"').replace("$", "\\$") + '""",')
    kotlin.append('    ).joinToString("\\n")')
    kotlin.append("}")
    kotlin.append("")

    out = "shared/src/commonMain/kotlin/com/easyweather/shared/city/CitiesData.kt"
    os.makedirs(os.path.dirname(out), exist_ok=True)
    open(out, "w", encoding="utf-8").write("\n".join(kotlin))
    print("行数", len(lines), "汉阳", [r for r in lines if "|汉阳|" in r][:2])
    print("写入", out)


if __name__ == "__main__":
    main()
