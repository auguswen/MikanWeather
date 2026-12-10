"""Compute the 24 solar-term dates (Asia/Taipei) and emit a Java-ready table."""
import math


def sun_longitude(jd):
    """Apparent geocentric solar longitude in degrees (Meeus low precision)."""
    t = (jd - 2451545.0) / 36525.0
    l0 = 280.46646 + 36000.76983 * t + 0.0003032 * t * t
    m = 357.52911 + 35999.05029 * t - 0.0001537 * t * t
    c = (1.914602 * math.sin(math.radians(m)) + 0.019993 * math.sin(math.radians(2 * m))
         + 0.000289 * math.sin(math.radians(3 * m)))
    omega = 125.04 - 1934.136 * t
    lam = l0 + c - 0.00569 - 0.00478 * math.sin(math.radians(omega))
    return lam % 360.0


def jd_from_datetime(y, mo, d, h=0):
    if mo <= 2:
        y -= 1
        mo += 12
    a = y // 100
    b = 2 - a + a // 4
    return (math.floor(365.25 * (y + 4716)) + math.floor(30.6001 * (mo + 1)) + d + b
            - 1524.5 + h / 24.0)


NODES = [
    ("小寒", 285), ("大寒", 300), ("立春", 315), ("雨水", 330), ("驚蟄", 345), ("春分", 0),
    ("清明", 15), ("穀雨", 30), ("立夏", 45), ("小滿", 60), ("芒種", 75), ("夏至", 90),
    ("小暑", 105), ("大暑", 120), ("立秋", 135), ("處暑", 150), ("白露", 165), ("秋分", 180),
    ("寒露", 195), ("霜降", 210), ("立冬", 225), ("小雪", 240), ("大雪", 255), ("冬至", 270),
]


def find_term(year, target):
    """Return (month, day) in Taipei time when the sun reaches target longitude."""
    start = jd_from_datetime(year, 1, 1)
    end = jd_from_datetime(year + 1, 1, 1)
    prev = sun_longitude(start)
    step = 0.25
    jd = start
    while jd < end:
        lam = sun_longitude(jd)
        d_prev = (prev - target) % 360.0
        d_now = (lam - target) % 360.0
        if d_prev > 300 and d_now < 60:
            lo, hi = jd - step, jd
            for _ in range(60):
                mid = (lo + hi) / 2
                if (sun_longitude(mid) - target) % 360.0 > 300:
                    lo = mid
                else:
                    hi = mid
            jd_t = (lo + hi) / 2 + 69.0 / 86400.0  # TT -> UT
            epoch = jd_t - 2440587.5
            import datetime
            dt = datetime.datetime(1970, 1, 1) + datetime.timedelta(days=epoch)
            dt += datetime.timedelta(hours=8)  # Taipei
            return dt.month, dt.day
        prev = lam
        jd += step
    raise RuntimeError("not found")


years = list(range(2024, 2037))
rows = []
for y in years:
    days = []
    for name, lon in NODES:
        mo, d = find_term(y, lon)
        days.append(f"{d:02d}")
    rows.append(f"{y}:" + "".join(days))

print("YEARS", years[0], years[-1])
print(len(rows[0]))
for r in rows:
    print(r)
