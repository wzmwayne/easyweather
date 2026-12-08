# 补全未地理编码成功的区县：先尝试“区县+城市”，再退回城市驻地坐标
import json, time, urllib.parse, urllib.request
from concurrent.futures import ThreadPoolExecutor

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
            time.sleep(0.6 * (i + 1))
    return None


def get_json(url):
    raw = get(url)
    if not raw:
        return {}
    try:
        return json.loads(raw.strip())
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
    admin1 = province.replace("省", "").replace("市", "").replace("自治区", "")
    for item in res:
        a1 = (item.get("admin1") or "").replace("省", "").replace("市", "").replace("自治区", "")
        if a1 and (admin1 in a1 or a1 in admin1):
            return item
    return res[0]


def main():
    with open("data/cities.json", encoding="utf-8") as f:
        known = json.load(f)
    known_by_code = {x["code"]: x for x in known}

    provinces = get_json(BASE + "/china.html")
    tasks = []
    for pcode, pname in provinces.items():
        cities = get_json(BASE + "/provshi/" + pcode + ".html")
        for ckey, cname in cities.items():
            if pcode in MUNICIPALITIES:
                county_base = pcode
            else:
                county_base = pcode + ckey
            counties = get_json(BASE + "/station/" + county_base + ".html")
            for kkey, kname in counties.items():
                code = pcode + kkey + "00" if pcode in MUNICIPALITIES else county_base + kkey
                tasks.append({"code": code, "name": kname, "city": cname, "province": pname})

    missing = [t for t in tasks if t["code"] not in known_by_code]
    print("总", len(tasks), "已有", len(known), "待补", len(missing), flush=True)

    def fill(t):
        g = geocode(t["name"] + t["city"], t["province"]) or geocode(t["name"], t["province"])
        if g:
            return {**t, "lat": round(g["latitude"], 4), "lon": round(g["longitude"], 4),
                    "tz": g.get("timezone") or "Asia/Shanghai", "approx": False}
        return None

    filled = []
    with ThreadPoolExecutor(max_workers=6) as ex:
        for i, res in enumerate(ex.map(fill, missing), 1):
            if res:
                filled.append(res)
            if i % 150 == 0:
                print("补全进度", i, "/", len(missing), flush=True)

    by_city = {}
    for item in known + filled:
        by_city.setdefault((item["province"], item["city"]), []).append(item)

    final = list(known) + filled
    have = {x["code"] for x in final}
    approx = []
    for t in missing:
        if t["code"] in have:
            continue
        seat = next((x for x in by_city.get((t["province"], t["city"]), []) if x["name"] == t["city"]), None)
        if seat is None:
            seat = next((x for x in by_city.get((t["province"], t["city"]), [])), None)
        if seat is None:
            continue
        approx.append({**t, "lat": seat["lat"], "lon": seat["lon"], "tz": seat["tz"], "approx": True})
        have.add(t["code"])

    all_items = final + approx
    all_items.sort(key=lambda x: x["code"])
    with open("data/cities.json", "w", encoding="utf-8") as f:
        json.dump(all_items, f, ensure_ascii=False, separators=(",", ":"))
    print("最终", len(all_items), "其中驻地近似", len(approx), flush=True)


if __name__ == "__main__":
    main()
