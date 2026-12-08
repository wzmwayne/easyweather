# 补全直辖市/特别行政区的区县（此前的 station 编码拼写有误）
import json, time, urllib.parse, urllib.request

BASE = "https://www.weather.com.cn/data/city3jdata"
HDRS = {
    "Referer": "https://www.weather.com.cn/",
    "User-Agent": "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36",
}
MUNICIPALITIES = {"10101", "10102", "10103", "10104"}


def get(url, timeout=20):
    req = urllib.request.Request(url, headers=HDRS)
    for i in range(3):
        try:
            with urllib.request.urlopen(req, timeout=timeout) as r:
                return r.read().decode("utf-8", "ignore")
        except Exception:
            time.sleep(0.8 * (i + 1))
    return None


def get_json(url):
    raw = get(url)
    try:
        return json.loads(raw.strip()) if raw else {}
    except Exception:
        return {}


def geocode(name, province):
    q = urllib.parse.urlencode({"name": name, "count": 10, "language": "zh", "format": "json", "countryCode": "CN"})
    raw = get("https://geocoding-api.open-meteo.com/v1/search?" + q)
    if not raw:
        return None
    try:
        res = json.loads(raw).get("results") or []
    except Exception:
        return None
    if not res:
        return None
    admin1 = province.replace("省", "").replace("市", "")
    for item in res:
        a1 = (item.get("admin1") or "").replace("省", "").replace("市", "")
        if a1 and (admin1 in a1 or a1 in admin1):
            return item
    return res[0]


def main():
    data = json.load(open("data/cities.json", encoding="utf-8"))
    data = [x for x in data if x["code"][:5] not in MUNICIPALITIES]
    have = {x["code"] for x in data}
    provinces = get_json(BASE + "/china.html")
    added = 0

    for pcode, pname in provinces.items():
        if pcode not in MUNICIPALITIES:
            continue
        counties = get_json(BASE + "/station/" + pcode + "00.html")
        seat = None
        for kkey, kname in counties.items():
            code = pcode + kkey + "00"
            if code in have:
                continue
            g = geocode(kname, pname)
            if g is None and seat is not None:
                g = {"latitude": seat["lat"], "longitude": seat["lon"], "timezone": "Asia/Shanghai"}
            if g is None:
                g = geocode(pname, pname)
            if g is None:
                continue
            item = {"code": code, "name": kname, "city": pname, "province": pname,
                    "lat": round(g["latitude"], 4), "lon": round(g["longitude"], 4),
                    "tz": g.get("timezone") or "Asia/Shanghai"}
            if seat is None:
                seat = item
            data.append(item)
            have.add(code)
            added += 1

    # 澳门等没有区县列表的地区，补一条省级条目
    for pcode, pname in provinces.items():
        if any(x["province"] == pname for x in data):
            continue
        g = geocode(pname, pname)
        if g is None and pname == "澳门":
            g = {"latitude": 22.1987, "longitude": 113.5439, "timezone": "Asia/Macau"}
        if g is None:
            continue
        code = pcode + "0101"
        data.append({"code": code, "name": pname, "city": pname, "province": pname,
                     "lat": round(g["latitude"], 4), "lon": round(g["longitude"], 4),
                     "tz": g.get("timezone") or "Asia/Shanghai"})
        added += 1

    data.sort(key=lambda x: x["code"])
    json.dump(data, open("data/cities.json", "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    print("新增", added, "总计", len(data))


if __name__ == "__main__":
    main()
