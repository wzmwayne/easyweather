# 将 nmc.cn 站点码合并进城市库；缺失的区县尝试补录
import json, sys, time, urllib.parse, urllib.request

NMC_FILE = "data/nmc_cities.json"
CITY_FILE = "data/cities.json"

SUFFIX = ["省", "市", "自治区", "特别行政区", "壮族", "回族", "维吾尔"]


def norm_province(name):
    for s in SUFFIX:
        name = name.replace(s, "")
    return name


def norm_name(name):
    for s in ["市", "区", "县", "自治县", "旗"]:
        if len(name) > 2 and name.endswith(s):
            return name[:-len(s)]
    return name


def geocode(name, province):
    q = urllib.parse.urlencode({"name": name, "count": 5, "language": "zh", "format": "json", "countryCode": "CN"})
    req = urllib.request.Request(
        "https://geocoding-api.open-meteo.com/v1/search?" + q,
        headers={"User-Agent": "Mozilla/5.0"},
    )
    try:
        with urllib.request.urlopen(req, timeout=15) as r:
            res = json.loads(r.read().decode("utf-8")).get("results") or []
        if not res:
            return None
        return res[0]
    except Exception:
        return None


def main():
    cities = json.load(open(CITY_FILE, encoding="utf-8"))
    nmc = json.load(open(NMC_FILE, encoding="utf-8"))

    index = {}
    for item in nmc:
        key = (norm_province(item["province"]), norm_name(item["name"]))
        index.setdefault(key, item["nmcCode"])

    matched = 0
    unmatched_city = []
    for c in cities:
        key = (norm_province(c["province"]), norm_name(c["name"]))
        code = index.get(key, "")
        c["nmcCode"] = code
        if code:
            matched += 1

    print("城市库", len(cities), "匹配到 nmc 码", matched)

    have = {(norm_province(c["province"]), norm_name(c["name"])) for c in cities}
    missing = []
    for item in nmc:
        key = (norm_province(item["province"]), norm_name(item["name"]))
        if key in have:
            continue
        missing.append(item)

    print("未收录的 nmc 条目", len(missing))
    want = sys.argv[1] if len(sys.argv) > 1 else ""
    if want:
        sample = [m for m in missing if want in m["name"]]
        print("包含", want, "的条目:", [(m["name"], m["province"], m["nmcCode"]) for m in sample][:20])

    if "--add" in sys.argv:
        added = 0
        for item in missing:
            g = geocode(item["name"], item["province"])
            if g is None:
                continue
            cities.append({
                "code": "",
                "name": item["name"],
                "city": item["name"],
                "province": norm_province(item["province"]),
                "lat": round(g["latitude"], 4),
                "lon": round(g["longitude"], 4),
                "tz": g.get("timezone") or "Asia/Shanghai",
                "approx": False,
                "nmcCode": item["nmcCode"],
            })
            added += 1
            time.sleep(0.03)
        print("补录", added)

    json.dump(cities, open(CITY_FILE, "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    print("写入", CITY_FILE)


if __name__ == "__main__":
    main()
