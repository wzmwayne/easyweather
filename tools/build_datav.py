# 从阿里 DataV 行政区划接口生成完整区县列表（含中心点坐标）
import json, time, urllib.request

BASE = "https://geo.datav.aliyun.com/areas_v3/bound/"


def get(url):
    req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"})
    for i in range(3):
        try:
            with urllib.request.urlopen(req, timeout=30) as r:
                return json.loads(r.read().decode("utf-8"))
        except Exception:
            time.sleep(0.6 * (i + 1))
    return None


def features(adcode):
    data = get(BASE + str(adcode) + "_full.json")
    if not data:
        return []
    return data.get("features", [])


def props(f):
    p = f.get("properties", {})
    center = p.get("center") or [0.0, 0.0]
    return p.get("adcode"), p.get("name", ""), p.get("level", ""), center[0], center[1]


def main():
    provinces = [props(f) for f in features(100000) if f.get("properties", {}).get("level") == "province"]
    print("省级", len(provinces), flush=True)
    out = []
    for pad, pname, _, plon, plat in provinces:
        rows = []
        for child in features(pad):
            cad, cname, clevel, clon, clat = props(child)
            if clevel == "city":
                for d in features(cad):
                    dad, dname, dlevel, dlon, dlat = props(d)
                    if dlevel == "district":
                        rows.append([dname, pname, cname, dad, dlat, dlon])
            elif clevel == "district":
                rows.append([cname, pname, pname, cad, clat, clon])
        print(pname, len(rows), flush=True)
        out.extend(rows)

    seen = set()
    unique = []
    for row in out:
        if row[3] in seen:
            continue
        seen.add(row[3])
        unique.append(row)

    with open("data/districts.json", "w", encoding="utf-8") as f:
        json.dump(unique, f, ensure_ascii=False, separators=(",", ":"))
    print("总", len(unique), flush=True)
    print("汉阳", [r for r in unique if r[0] == "汉阳区"][:2], flush=True)


if __name__ == "__main__":
    main()
