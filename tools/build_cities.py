# 生成全国县级城市库（名称、经纬度、中国天气网城市码）
import json, os, re, sys, time, urllib.parse, urllib.request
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
            time.sleep(0.8 * (i + 1))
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
    admin1 = province.replace("省", "").replace("市", "").replace("自治区", "").replace("壮族", "").replace("回族", "").replace("维吾尔", "")
    for item in res:
        a1 = (item.get("admin1") or "").replace("省", "").replace("市", "").replace("自治区", "")
        if a1 and (admin1 in a1 or a1 in admin1):
            return item
    return res[0]

def main():
    provinces = get_json(BASE + "/china.html")
    print("省份数", len(provinces), flush=True)
    tasks = []
    for pcode, pname in provinces.items():
        cities = get_json(f"{BASE}/provshi/{pcode}.html")
        for ckey, cname in cities.items():
            if pcode in MUNICIPALITIES:
                county_base = pcode
                county_suffix = "00"
            else:
                county_base = pcode + ckey
                county_suffix = ""
            counties = get_json(f"{BASE}/station/{county_base if pcode in MUNICIPALITIES else county_base}.html")
            for kkey, kname in counties.items():
                if pcode in MUNICIPALITIES:
                    code = pcode + kkey + "00"
                else:
                    code = county_base + kkey
                tasks.append({"code": code, "name": kname, "city": cname, "province": pname})
        print("已收集", pname, len(cities), flush=True)

    print("待地理编码", len(tasks), flush=True)
    cache = {}

    def work(t):
        key = (t["name"], t["province"])
        if key in cache:
            g = cache[key]
        else:
            g = geocode(t["name"], t["province"])
            cache[key] = g
            time.sleep(0.05)
        if not g:
            return None
        return {**t, "lat": round(g["latitude"], 4), "lon": round(g["longitude"], 4),
                "tz": g.get("timezone") or "Asia/Shanghai"}

    out = []
    done = 0
    with ThreadPoolExecutor(max_workers=4) as ex:
        for res in ex.map(work, tasks):
            done += 1
            if res:
                out.append(res)
            if done % 200 == 0:
                print("地理编码进度", done, "/", len(tasks), flush=True)

    out.sort(key=lambda x: x["code"])
    os.makedirs("data", exist_ok=True)
    with open("data/cities.json", "w", encoding="utf-8") as f:
        json.dump(out, f, ensure_ascii=False, separators=(",", ":"))
    print("完成", len(out), "条，写入 data/cities.json", flush=True)

if __name__ == "__main__":
    main()
