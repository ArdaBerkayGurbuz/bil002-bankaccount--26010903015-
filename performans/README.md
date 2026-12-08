# Performans ve Eşzamanlılık Testi (JMeter — canlı servis)

Test planı: `bankaccount-yuk-testi.jmx` — sunucudaki canlı servise (`https://lab.mykucukkara.com`) karşı çalışır.

## Plan yapısı

| Bölüm | Ne yapar |
|-------|----------|
| setUp | Üç hesap açar: yatırma hesabı (0 TL), transfer kaynağı A (100.000 TL), transfer hedefi B (0 TL). |
| Senaryo 1 | 50 eşzamanlı kullanıcı, 60 sn: aynı hesaba 10 TL yatırma + bakiye sorgulama. |
| Senaryo 2 | 20 eşzamanlı kullanıcı, 30 sn: A hesabından B hesabına 1 TL transfer. |
| tearDown | Bakiyeleri okur; yatırma bakiyesini (başarılı istek × 10 TL) ve A + B toplamını (100.000 TL) kontrol eder. Tutarsızlık varsa "Tutarlılık kontrolü" örnekleyicisi **başarısız** olur. |

## Çalıştırma (token'ı kendiniz yazın, paylaşmayın)

```powershell
# Depo kök dizininden. Önce canlı servis örneğini https://lab.mykucukkara.com portalından başlatın.
jmeter -n -t performans\bankaccount-yuk-testi.jmx -Jtoken=<TOKEN> `
       -l performans\sonuclar\sonuclar.jtl -e -o performans\sonuclar\html-rapor
python performans\ozet.py performans\sonuclar\sonuclar.jtl
```

Önemli notlar:

- `-Jtoken=<TOKEN>` olarak kendi token'ınızı verin. Token dosyaya yazılmamıştır; paylaşılmamalıdır.
- "Kapasite dolu" ya da çok sayıda hata görürseniz `-Jusers=20` ile kullanıcı sayısını düşürüp tekrar deneyin.
- Çıktı klasörü (`html-rapor`) zaten varsa JMeter hata verir; önce silin.
- Tutarlılık sonucu `performans/sonuclar/tutarlilik-sonucu.txt` dosyasına da yazılır (JMeter'in çalıştığı dizine göre).
- Sonuç dosyalarını (`sonuclar.jtl`, `html-rapor/` ekran görüntüleri, `tutarlilik-sonucu.txt`) `performans/sonuclar/`
  altında bırakıp commit edin; `RAPOR.md` Bölüm 7 tablosunu `ozet.py` çıktısıyla doldurun.
