# 抓取 nmc.cn 的省市站点列表（含不透明站点码）
import json, time, urllib.request

BASE = "https://www.nmc.cn"
UA = "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36"


def get_json(url):
    req = urllib.request.Request(url, headers={"User-Agent": UA, "Referer": BASE + "/"})
    for i in range(3):
        try:
            with urllib.request.urlopen(req, timeout=20) as r:
                return json.loads(r.read().decode("utf-8", "ignore"))
        except Exception:
            time.sleep(0.8 * (i + 1))
    return []


def main():
    provinces = get_json(BASE + "/rest/province/all")
    print("省份", len(provinces), flush=True)
    out = []
    for p in provinces:
        cities = get_json(BASE + "/rest/province/" + p["code"])
        for c in cities:
            out.append({
                "nmcCode": c.get("code", ""),
                "name": c.get("city", ""),
                "province": c.get("province", p["name"]),
                "provinceCode": p["code"],
            })
        print(p["name"], len(cities), flush=True)
    out.sort(key=lambda x: (x["province"], x["name"]))
    with open("data/nmc_cities.json", "w", encoding="utf-8") as f:
        json.dump(out, f, ensure_ascii=False, separators=(",", ":"))
    print("总", len(out), flush=True)
    print("汉阳:", [x for x in out if x["name"] == "汉阳"][:3], flush=True)


if __name__ == "__main__":
    main()
