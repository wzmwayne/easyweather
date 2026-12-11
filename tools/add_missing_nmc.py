# 补录 nmc 有、现有城市库缺失的站点（兵团市、别名站等）
import json, time, urllib.parse, urllib.request

NMC = "data/nmc_cities.json"
CITY = "data/cities.json"


def norm(s):
    for x in ["市", "区", "县", "自治县", "旗"]:
        if len(s) > len(x) + 1 and s.endswith(x):
            return s[:-len(x)]
    return s


def geocode(name):
    q = urllib.parse.urlencode({"name": name, "count": 5, "language": "zh", "format": "json", "countryCode": "CN"})
    req = urllib.request.Request(
        "https://geocoding-api.open-meteo.com/v1/search?" + q,
        headers={"User-Agent": "Mozilla/5.0"},
    )
    try:
        with urllib.request.urlopen(req, timeout=15) as r:
            res = json.loads(r.read().decode("utf-8")).get("results") or []
        return res[0] if res else None
    except Exception:
        return None


def main():
    nmc = json.load(open(NMC, encoding="utf-8"))
    cities = json.load(open(CITY, encoding="utf-8"))
    have = {norm(c["name"]) for c in cities}

    missing = []
    for item in nmc:
        if norm(item["name"]) in have:
            continue
        missing.append(item)
    print("待补", len(missing), flush=True)

    added = 0
    for item in missing:
        g = geocode(item["name"])
        if g is None:
            continue
        cities.append({
            "code": "nmc" + item["nmcCode"],
            "name": norm(item["name"]),
            "city": norm(item["name"]),
            "province": item["province"].replace("省", "").replace("市", "").replace("自治区", "").replace("特别行政区", ""),
            "lat": round(g["latitude"], 4),
            "lon": round(g["longitude"], 4),
            "tz": "Asia/Shanghai",
            "cmaCode": "",
            "nmcCode": item["nmcCode"],
        })
        have.add(norm(item["name"]))
        added += 1
        time.sleep(0.05)

    json.dump(cities, open(CITY, "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    print("补录", added, "总计", len(cities), flush=True)


if __name__ == "__main__":
    main()
