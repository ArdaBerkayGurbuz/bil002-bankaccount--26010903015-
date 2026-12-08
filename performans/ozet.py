#!/usr/bin/env python3
"""JMeter .jtl / .csv sonuç dosyasından rapor tablosu için özet üretir.

Kullanım:
    python performans/ozet.py performans/sonuclar/sonuclar.jtl

Çıktı (her örnekleyici etiketi için): örnek sayısı, ortalama yanıt süresi (ms), 90. persentil (ms),
saniyedeki istek sayısı (throughput) ve hata yüzdesi. RAPOR.md Bölüm 7 tablosu bu çıktıyla doldurulur.
"""
import csv
import math
import sys
from collections import defaultdict


def yuzdelik(degerler, oran):
    """En yakın sıra (nearest-rank) yöntemiyle persentil hesaplar."""
    sirali = sorted(degerler)
    sira = max(1, math.ceil(oran / 100.0 * len(sirali)))
    return sirali[sira - 1]


def main(dosya):
    gruplar = defaultdict(list)
    with open(dosya, newline="", encoding="utf-8") as f:
        for satir in csv.DictReader(f):
            gruplar[satir["label"]].append(satir)

    print("%-52s %7s %9s %8s %10s %8s" % ("Etiket", "Örnek", "Ort(ms)", "90p(ms)", "İstek/sn", "Hata %"))
    for etiket, satirlar in gruplar.items():
        sureler = [int(r["elapsed"]) for r in satirlar]
        baslangic = min(int(r["timeStamp"]) for r in satirlar)
        bitis = max(int(r["timeStamp"]) + int(r["elapsed"]) for r in satirlar)
        saniye = max((bitis - baslangic) / 1000.0, 0.001)
        hatali = sum(1 for r in satirlar if r["success"].lower() != "true")
        print("%-52s %7d %9.1f %8d %10.1f %8.2f" % (
            etiket[:52], len(satirlar), sum(sureler) / len(sureler), yuzdelik(sureler, 90),
            len(satirlar) / saniye, 100.0 * hatali / len(satirlar)))


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit("Kullanım: python performans/ozet.py <sonuclar.jtl>")
    main(sys.argv[1])
