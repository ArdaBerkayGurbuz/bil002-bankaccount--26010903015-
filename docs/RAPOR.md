# BIL 002 Dönem Projesi Test Raporu

**Öğrenci Adı:** Arda Berkay Gürbüz
**Öğrenci No:** 26010903015
**Tarih:** 8 Aralık 2026
**Kısım 1 Repo URL (BankAccount):** https://github.com/ArdaBerkayGurbuz/bil002-bankaccount--26010903015-
**Kısım 2 Repo URL (Selenium + Cucumber):** https://github.com/ArdaBerkayGurbuz/bil002-selenium-cucumber-26010903015

> Bu rapor BYS üzerinden teslim edilir (son tarih: 18 Aralık 2026 Cuma). Bölüm 1–10 Kısım 1'i, "KISIM 2" başlığı Selenium/Cucumber çalışmasını kapsar.
>
> **Okuma notu:** Tablolardaki test metot adları doğrudan kaynak koddan üretilmiştir. `✔` = `mvn test -DexcludedGroups=hata` (CI'nın zorunlu yeşil kolu) içinde geçen test; `✘ (H-xx)` = `@Tag("hata")` / `@hata` ile işaretli, kasıtlı hatayı yakalayan (kırmızı olması beklenen) test. Doğrulama koşusu (8 Aralık 2026, yerel Maven): `mvn -B checkstyle:check` → 0 ihlal; `mvn -B test -DexcludedGroups=hata` → **146 test, 0 hata (yeşil)**; `mvn -B test -Dgroups=hata` → **41 test, hepsi kırmızı (29 JUnit + 12 BDD senaryosu)** — yani etiketlenen her test bir kasıtlı hatayı yakaladı, hiçbiri yanlışlıkla geçmedi. Doğrulanan commit: `76f3699` (GitHub Actions çalışması 48075378057 aynı sonucu verdi).

---

## 1. Statik Test Sonuçları

Araçlar: **Checkstyle** (`checkstyle.xml`, Maven `checkstyle:check`, CI'nın ilk adımı) ve **manuel kod incelemesi** (kaynak koda bakarak güvenlik/doğruluk gözden geçirmesi). SonarQube kullanılmadı; bunun yerine aşağıdaki incelemeyi yaptım ve bulguları gereksinimlerle eşleştirdim.

**Checkstyle sonucu:** `mvn checkstyle:check` → **0 ihlal** (ilk koşuda TDD ile eklenen 4 `src/main` dosyasında `NewlineAtEndOfFile` ihlali çıktı; dosya sonlarına satır eklenerek giderildi — commit "style: …"). Kurallar: 4 boşluk girinti, satır başına en çok 120 sütun, import sırası (static → java → javax → jakarta → org → com → io → tr), yıldızlı/kullanılmayan import yok. Yeni eklediğim tüm test dosyaları bu kurallara göre yazıldı.

| # | Araç | Dosya:Satır | Kural / Bulgu | Önem | Yorum |
|---|------|-------------|---------------|------|-------|
| 1 | Manuel inceleme | `AccountService.java:172` | `getBalance().longValue() * annualRate / 100 / 12` — `longValue()` bakiyenin kuruş kısmını atar, bölme tamsayı yapılır | Yüksek | R-8.3 "kuruşa yuvarlanır" kuralını ihlal eder → **H-10** |
| 2 | Manuel inceleme | `AccountService.java:208` | `if (amount >= account.getBalance())` — eşitlik de reddediliyor | Orta | Tam bakiye çekimi engellenir (R-3.4) → **H-04** |
| 3 | Manuel inceleme | `AccountService.java:80` | `amount < 0` — sıfır geçiyor | Orta | R-2.2 "sıfırdan büyük olmalı" → **H-01** |
| 4 | Manuel inceleme | `AccountService.java:46-55` | `initialBalance` için negatiflik kontrolü yok | Yüksek | R-1.4 → **H-02** |
| 5 | Manuel inceleme | `AccountService.java:94` (`withdraw`) | Hesap durumu (`ACTIVE`) hiç denetlenmiyor | Yüksek | R-3.3 → **H-03** |
| 6 | Manuel inceleme | `AccountService.java:134` (`freezeAccount`) | Yalnızca `CLOSED` reddediliyor, `FROZEN` tekrar dondurulabiliyor | Orta | R-5.1 → **H-06** |
| 7 | Manuel inceleme | `AccountService.java:156` (`closeAccount`) | Bakiye sıfır mı kontrolü yok | Yüksek | R-7.2 → **H-07** |
| 8 | Manuel inceleme | `AccountService.java:201` (`validateTransferParties`) | Yalnızca kaynak hesap kontrol ediliyor; hedef durumu ve kaynak=hedef denetimi yok | Yüksek | R-4.3, R-4.4 → **H-08, H-09** |
| 9 | Manuel inceleme | `AccountService.java:221` + `TransactionService.java:43` | `getDailyWithdrawalTotal` tarih filtresi uygulamıyor, geçmiş günler de toplanıyor | Yüksek | G-6 → **H-11** |
| 10 | Manuel inceleme | `AccountService.java:234` (`generateAccountNumber`) | Rastgele sayı üretilip veritabanında benzersizlik denetlenmiyor | Yüksek | R-1.5 → **H-16** |
| 11 | Manuel inceleme | `AccountController.java:51` | `.orElse(ResponseEntity.ok(null))` — bulunamayan hesap 200 + boş gövde döner | Orta | R-10.2 → **H-14** |
| 12 | Manuel inceleme | `AccountService` (tümü) | Reddedilen yatırma/çekimde `FAILED` işlem kaydı oluşturulmuyor | Düşük | R-2.7, R-3.8 → **H-12, H-13** |
| 13 | Manuel inceleme | `Account` bakiyesi `Double` | Para için kayan nokta kullanımı birikimli yuvarlama hatası riski taşır (`BigDecimal` önerilir) | Düşük | Tasarım notu — kuruş toleransı (G-2) sayesinde testler 0,001 tolerans kullanır; kasıtlı hata listesinde yok |
| 14 | Manuel inceleme | `AccountService.deposit/withdraw/transfer` | Okuma-değiştirme-yazma adımlarında kilit/versiyon yok (`@Transactional` yeterli izolasyon sağlamaz) | Yüksek | Eşzamanlı isteklerde kayıp güncelleme → **H-15** (JMeter ile doğrulandı) |

---

## 2. Kara Kutu Test Vakaları

Kaynak koda bakmadan, yalnızca `docs/GEREKSINIMLER.md` kullanılarak tasarlandı. Sınıflar: `AccountServiceBlackBoxTest` (ilk 26 test) ve `AccountServiceBlackBoxEkTest` (bölümleri tamamlayan ek vakalar). Toplam: 22 EP + 20 BVA + 11 ST + 11 DT = **64 test**.

### 2.1 Denklik Sınıfı Tablosu

| Test ID | Test Metodu | Giriş | Beklenen | Gerçekleşen | Sonuç |
|---|---|---|---|---|---|
| EP-01 | `AccountServiceBlackBoxTest.deposit_gecerliMiktar_basarili` | Aktif hesaba geçerli tutar (pozitif) yatırma | Bakiye artar | Beklendiği gibi | ✔ |
| EP-02 | `AccountServiceBlackBoxTest.deposit_sifirMiktar_reddedilmeli` | Yatırma tutarı = 0 (geçersiz sınıf) | Reddedilir (400) | 0 TL kabul edildi (kontrol `amount < 0`) | ✘ (H-01) |
| EP-03 | `AccountServiceBlackBoxTest.deposit_negatifMiktar_reddedilmeli` | Yatırma tutarı < 0 (geçersiz sınıf) | Reddedilir, bakiye değişmez | Beklendiği gibi | ✔ |
| EP-04 | `AccountServiceBlackBoxTest.deposit_dondurulmusHesap_reddedilmeli` | FROZEN hesaba yatırma | Reddedilir (409) | Beklendiği gibi | ✔ |
| EP-05 | `AccountServiceBlackBoxTest.deposit_kapaliHesap_reddedilmeli` | CLOSED hesaba yatırma | Reddedilir (409) | Beklendiği gibi | ✔ |
| EP-06 | `AccountServiceBlackBoxTest.createAccount_negatifBaslangicBakiyesi_reddedilmeli` | Negatif başlangıç bakiyesiyle hesap açma | Reddedilir (400) | Negatif bakiyeli hesap açıldı | ✘ (H-02) |
| EP-07 | `AccountServiceBlackBoxTest.withdraw_dondurulmusHesap_reddedilmeli` | FROZEN hesaptan çekim | Reddedilir (409) | Çekim gerçekleşti (durum kontrolü yok) | ✘ (H-03) |
| EP-08 | `AccountServiceBlackBoxEkTest.createAccount_nullAd_reddedilmeli` | ownerName = null | Reddedilir (400) | Beklendiği gibi | ✔ |
| EP-09 | `AccountServiceBlackBoxEkTest.createAccount_bosAd_reddedilmeli` | ownerName = "" (boş) | Reddedilir (400) | Beklendiği gibi | ✔ |
| EP-10 | `AccountServiceBlackBoxEkTest.createAccount_yalnizcaBosluklardanOlusanAd_reddedilmeli` | ownerName yalnızca boşluk | Reddedilir (400) | Beklendiği gibi | ✔ |
| EP-11 | `AccountServiceBlackBoxEkTest.createAccount_tanimsizHesapTuru_reddedilmeli` | accountType = GOLD (tanımsız tür) | Reddedilir (400) | Beklendiği gibi | ✔ |
| EP-12 | `AccountServiceBlackBoxEkTest.createAccount_kucukHarfliHesapTuru_reddedilmeli` | accountType = "standard" (küçük harf) | Reddedilir (400) | Beklendiği gibi | ✔ |
| EP-13 | `AccountServiceBlackBoxEkTest.createAccount_nullHesapTuru_reddedilmeli` | accountType = null | Reddedilir (400) | Beklendiği gibi | ✔ |
| EP-14 | `AccountServiceBlackBoxEkTest.createAccount_sifirBaslangicBakiyesi_aktifVeKayitsiz` | Başlangıç bakiyesi 0 | Hesap ACTIVE açılır, işlem kaydı oluşmaz (R-1.7) | Beklendiği gibi | ✔ |
| EP-15 | `AccountServiceBlackBoxEkTest.createAccount_hesapNumarasiFormati_gecerliOlmali` | Hesap açma sonrası hesap numarası | 10 hane, yalnızca rakam, ilk hane 0 değil | Beklendiği gibi | ✔ |
| EP-16 | `AccountServiceBlackBoxEkTest.deposit_olmayanHesap_bulunamadiHatasi` | Olmayan hesaba yatırma | Hesap bulunamadı (404) | Beklendiği gibi | ✔ |
| EP-17 | `AccountServiceBlackBoxEkTest.withdraw_negatifTutar_reddedilmeli` | Negatif tutarla çekim | Reddedilir, bakiye değişmez | Beklendiği gibi | ✔ |
| EP-18 | `AccountServiceBlackBoxEkTest.withdraw_kapaliHesap_durumHatasiVermeli` | CLOSED hesaptan çekim | Durum hatası (409) | Durum hatası yerine 'Yetersiz bakiye' (422) fırlatıldı; durum kontrolü hiç yok | ✘ (H-03) |
| EP-19 | `AccountServiceBlackBoxEkTest.transfer_olmayanHedefHesap_bulunamadiHatasi` | Transfer: hedef hesap yok | Hesap bulunamadı (404) | Beklendiği gibi | ✔ |
| EP-20 | `AccountServiceBlackBoxEkTest.transfer_sifirTutar_reddedilmeli` | Transfer tutarı = 0 | Reddedilir (400) | Beklendiği gibi | ✔ |
| EP-21 | `AccountServiceBlackBoxEkTest.calculateInterest_kapaliHesap_reddedilmeli` | CLOSED hesaba faiz uygulama | Reddedilir (409) | Beklendiği gibi | ✔ |
| EP-22 | `AccountServiceBlackBoxEkTest.getTransactionHistory_dondurulmusHesap_sorgulanabilmeli` | FROZEN hesabın işlem geçmişini sorgulama | Sorgulanabilir (R-9.4) | Beklendiği gibi | ✔ |

### 2.2 Sınır Değer Analizi Tablosu

| Test ID | Test Metodu | Değişken | Sınır | Test Değeri (TL) | Beklenen | Gerçekleşen | Sonuç |
|---|---|---|---|---|---|---|---|
| BVA-01 | `AccountServiceBlackBoxTest.deposit_sifirTL_sinirDegeri` | Yatırma tutarı | alt sınır 0 | 0,00 | Reddedilir | 0 TL kabul edildi (kontrol `amount < 0`) | ✘ (H-01) |
| BVA-02 | `AccountServiceBlackBoxTest.deposit_birKurus_minimumGecerli` | Yatırma tutarı | min geçerli 0,01 | 0,01 | Kabul | Beklendiği gibi | ✔ |
| BVA-03 | `AccountServiceBlackBoxTest.deposit_standartMaksimum_10000TL` | Yatırma (STANDARD) | üst sınır 10.000 | 10.000,00 | Kabul | Beklendiği gibi | ✔ |
| BVA-04 | `AccountServiceBlackBoxTest.deposit_standartMaksimumuAsan_10001TL` | Yatırma (STANDARD) | üst sınır + 0,01 | 10.000,01 | Reddedilir (422) | Beklendiği gibi | ✔ |
| BVA-05 | `AccountServiceBlackBoxTest.withdraw_tamBakiye_cekilebilmeli` | Çekim tutarı | bakiye = 500 | 500,00 (tam bakiye) | Kabul, bakiye 0 | Tam bakiye çekimi reddedildi (InsufficientBalance, `amount >= balance`) | ✘ (H-04) |
| BVA-06 | `AccountServiceBlackBoxTest.withdraw_bakiyedenFazla_reddedilmeli` | Çekim tutarı | bakiye + 0,01 | 500,01 | Reddedilir (422) | Beklendiği gibi | ✔ |
| BVA-07 | `AccountServiceBlackBoxTest.withdraw_premiumGunlukLimitTamSinir_20000TL` | Günlük çekim (PREMIUM) | limit 20.000 | 20.000,00 | Kabul | PREMIUM'da tam 20.000 TL reddedildi (LimitExceeded, `>=`) | ✘ (H-05) |
| BVA-08 | `AccountServiceBlackBoxEkTest.deposit_premiumMaksimum_50000TL` | Yatırma (PREMIUM) | üst sınır 50.000 | 50.000,00 | Kabul | Beklendiği gibi | ✔ |
| BVA-09 | `AccountServiceBlackBoxEkTest.deposit_premiumMaksimumuAsan_50001TL` | Yatırma (PREMIUM) | üst sınır + 0,01 | 50.000,01 | Reddedilir (422) | Beklendiği gibi | ✔ |
| BVA-10 | `AccountServiceBlackBoxEkTest.deposit_standartSinirinAltinda_9999_99TL` | Yatırma (STANDARD) | üst sınır − 0,01 | 9.999,99 | Kabul | Beklendiği gibi | ✔ |
| BVA-11 | `AccountServiceBlackBoxEkTest.withdraw_sifirTL_reddedilmeli` | Çekim tutarı | alt sınır 0 | 0,00 | Reddedilir (400) | Beklendiği gibi | ✔ |
| BVA-12 | `AccountServiceBlackBoxEkTest.withdraw_birKurus_minimumGecerli` | Çekim tutarı | min geçerli 0,01 | 0,01 | Kabul | Beklendiği gibi | ✔ |
| BVA-13 | `AccountServiceBlackBoxEkTest.withdraw_standartGunlukLimitTamSinir_5000TL` | Günlük çekim (STANDARD) | limit 5.000 | 5.000,00 | Kabul | Beklendiği gibi | ✔ |
| BVA-14 | `AccountServiceBlackBoxEkTest.withdraw_standartGunlukLimiteAsan_5000_01TL` | Günlük çekim (STANDARD) | limit + 0,01 | 5.000,01 | Reddedilir (422) | Beklendiği gibi | ✔ |
| BVA-15 | `AccountServiceBlackBoxEkTest.withdraw_premiumGunlukLimiteAsan_20000_01TL` | Günlük çekim (PREMIUM) | limit + 0,01 | 20.000,01 | Reddedilir (422) | Beklendiği gibi | ✔ |
| BVA-16 | `AccountServiceBlackBoxEkTest.transfer_tamBakiye_basarili` | Transfer tutarı | kaynak bakiye | bakiyenin tamamı | Kabul (R-4.5) | Beklendiği gibi | ✔ |
| BVA-17 | `AccountServiceBlackBoxEkTest.transfer_bakiyeVeBirKurus_reddedilmeli` | Transfer tutarı | bakiye + 0,01 | bakiye + 0,01 | Reddedilir (422) | Beklendiği gibi | ✔ |
| BVA-18 | `AccountServiceBlackBoxEkTest.transfer_birKurus_minimumGecerli` | Transfer tutarı | min geçerli 0,01 | 0,01 | Kabul | Beklendiği gibi | ✔ |
| BVA-19 | `AccountServiceBlackBoxEkTest.createAccount_eksiBirKurusBaslangicBakiyesi_reddedilmeli` | Başlangıç bakiyesi | alt sınır 0 | −0,01 | Reddedilir (400) | Negatif bakiyeli hesap açıldı | ✘ (H-02) |
| BVA-20 | `AccountServiceBlackBoxEkTest.closeAccount_birKurusBakiyeli_reddedilmeli` | Kapatma: bakiye | sıfır | 0,01 | Reddedilir (409) | Bakiyeli hesap kapatıldı (para erişilemez oldu) | ✘ (H-07) |

### 2.3 Karar Tablosu

**Tablo A — Transfer (R-4.2 … R-4.5):**

| Koşul / Eylem | K1 | K2 | K3 | K4 | K5 | K6 | K7 | K8 | K9 |
|---|---|---|---|---|---|---|---|---|---|
| **Koşul:** Kaynak hesap var | E | E | E | E | E | E | E | **H** | E |
| Hedef hesap var | E | E | E | E | E | E | E | E | **H** |
| Kaynak durumu | ACTIVE | FROZEN | CLOSED | ACTIVE | ACTIVE | ACTIVE | ACTIVE | — | ACTIVE |
| Hedef durumu | ACTIVE | ACTIVE | ACTIVE | FROZEN | CLOSED | ACTIVE | ACTIVE | — | — |
| Kaynak ≠ Hedef | E | E | E | E | E | **H** | E | E | E |
| Bakiye yeterli | E | E | E | E | E | E | **H** | E | E |
| **Eylem:** Transfer | Başarılı | Red (409) | Red (409) | Red (409) | Red (409) | Red (400) | Red (422) | Red (404) | Red (404) |
| Test ID | DT-01 | DT-02 | DT-08 | DT-03 | DT-09 | DT-04 | DT-05 | DT-11 | EP-19 |
| Sonuç | ✔ | ✔ | ✔ | ✘ H-08 | ✘ H-08 | ✘ H-09 | ✔ | ✔ | ✔ |

Test metotları: K1 `AccountServiceBlackBoxTest.transfer_ikisiDeAktif_basarili`, K2 `AccountServiceBlackBoxTest.transfer_kaynakDondurulmus_reddedilmeli`, K3 `AccountServiceBlackBoxEkTest.transfer_kaynakKapali_reddedilmeli`, K4 `AccountServiceBlackBoxTest.transfer_hedefDondurulmus_reddedilmeli` (+ bakiyelerin değişmediği kontrol: `AccountServiceBlackBoxEkTest.transfer_hedefDondurulmus_bakiyelerDegismemeli`), K5 `AccountServiceBlackBoxEkTest.transfer_hedefKapali_reddedilmeli`, K6 `AccountServiceBlackBoxTest.transfer_ayniHesap_reddedilmeli`, K7 `AccountServiceBlackBoxTest.transfer_yetersizBakiye_reddedilmeli`, K8 `AccountServiceBlackBoxEkTest.transfer_olmayanKaynakHesap_bulunamadiHatasi`, K9 `AccountServiceBlackBoxEkTest.transfer_olmayanHedefHesap_bulunamadiHatasi`.

**Tablo B — Hesap türü × işlem limitleri (Bölüm 3):**

| Koşul / Eylem | K1 | K2 | K3 | K4 |
|---|---|---|---|---|
| **Koşul:** Hesap türü | STANDARD | PREMIUM | STANDARD | PREMIUM |
| İşlem / tutar | Yatırma 10.000,01 | Yatırma 10.000,01 | Çekim 5.000,01 (günlük) | Çekim 6.000 (günlük) |
| **Eylem:** | Red (422) | Kabul | Red (422) | Kabul |
| Test ID | BVA-04 | DT-06 | BVA-14 | DT-07 |
| Sonuç | ✔ | ✔ | ✔ | ✔ |

### 2.4 Durum Geçiş Tablosu

§4.2 geçiş tablosundaki 12 satırın tamamı kapsanmıştır (geçerli geçişler + yasak geçişler).

| Test ID | Test Metodu | Başlangıç Durumu | Olay | Beklenen Durum | Gerçekleşen Durum | Sonuç |
|---|---|---|---|---|---|---|
| ST-01 | `AccountServiceBlackBoxTest.hesap_aktiftenDonduruldu` | ACTIVE | freeze | FROZEN | FROZEN | ✔ |
| ST-02 | `AccountServiceBlackBoxTest.hesap_donduruldutanAktife` | FROZEN | unfreeze | ACTIVE | ACTIVE | ✔ |
| ST-03 | `AccountServiceBlackBoxTest.hesap_aktiftenKapali` | ACTIVE (bakiye 0) | close | CLOSED | CLOSED | ✔ |
| ST-04 | `AccountServiceBlackBoxTest.hesap_kapaliHesapYenidenAcilamaz` | CLOSED | unfreeze | CLOSED (reddedilir) | CLOSED (reddedilir) | ✔ |
| ST-05 | `AccountServiceBlackBoxTest.hesap_dondurulmusHesapKapatma_bakiyeSifirsa` | FROZEN (bakiye 0) | close | CLOSED | CLOSED | ✔ |
| ST-06 | `AccountServiceBlackBoxTest.hesap_zatenDondurulmusTekrarDondurma_reddedilmeli` | FROZEN | freeze | FROZEN (reddedilir) | FROZEN (tekrar dondurma kabul edildi) | ✘ (H-06) |
| ST-07 | `AccountServiceBlackBoxTest.hesap_bakiyeliHesapKapatma_reddedilmeli` | ACTIVE (bakiye > 0) | close | ACTIVE (reddedilir) | CLOSED (bakiyeli hesap kapandı) | ✘ (H-07) |
| ST-08 | `AccountServiceBlackBoxEkTest.hesap_aktifHesapCozmeyiDeneme_reddedilmeli` | ACTIVE | unfreeze | ACTIVE (reddedilir) | ACTIVE (reddedilir) | ✔ |
| ST-09 | `AccountServiceBlackBoxEkTest.hesap_dondurulmusBakiyeliHesapKapatma_reddedilmeli` | FROZEN (bakiye > 0) | close | FROZEN (reddedilir) | CLOSED (bakiyeli hesap kapandı) | ✘ (H-07) |
| ST-10 | `AccountServiceBlackBoxEkTest.hesap_kapaliHesapDondurma_reddedilmeli` | CLOSED | freeze | CLOSED (reddedilir) | CLOSED (reddedilir) | ✔ |
| ST-11 | `AccountServiceBlackBoxEkTest.hesap_kapaliHesabiTekrarKapatma_reddedilmeli` | CLOSED | close | CLOSED (reddedilir) | CLOSED (reddedilir) | ✔ |

---

## 3. Beyaz Kutu Test Sonuçları

Sınıflar: `AccountServiceWhiteBoxTest` (her dal için ayrı yorum satırlı test), `TransactionServiceWhiteBoxTest`, `AccountNumberWhiteBoxTest`. JaCoCo raporu: `target/site/jacoco/index.html`; özet CSV: `docs/kapsama/jacoco.csv`; görüntü: `docs/img/jacoco-kapsama.png`.

**Branch Coverage:** genel **%96,4** (54/56 dal); iş mantığı sınıflarında **%100** — `AccountService` 48/48, `TransactionService` 4/4.
**Statement (Instruction/Line) Coverage:** satır **%84,0** (289/344), komut (instruction) **%90,0** (1232/1369), metot %83,3 (115/138). İş mantığı sınıflarında satır kapsaması %100'dür: `AccountService` 109/109, `TransactionService` 22/22, `AccountController` 18/18, `TransactionController` 9/9. Ölçüm: GitHub Actions çalışması 48075378057 (JaCoCo 0.8.12, `jacoco.csv`).

![JaCoCo kapsama özeti](img/jacoco-kapsama.png)

> Not: JaCoCo, `hata` etiketli testleri de sayar (hepsi `mvn test` ile birlikte koşar). Etiketli testler hatayı yakalayıp *kırmızı* olsa bile ilgili dallar çalıştırıldığı için kapsama hesabına girer.

| Metot | Dal (koşul) | Test Metodu | Kapsandı mı? |
|---|---|---|---|
| `createAccount` | `ownerName == null` | `AccountServiceWhiteBoxTest.createAccount_nullAd_reddedilmeli` | ✔ |
| `createAccount` | `ownerName.isBlank()` | `…createAccount_bosAd_reddedilmeli` | ✔ |
| `createAccount` | geçersiz tür | `…createAccount_gecersizTur_reddedilmeli` | ✔ |
| `createAccount` | `initialBalance == null` → 0 | `…createAccount_nullBaslangicBakiyesi_sifirOlmali` | ✔ |
| `findAccount/getAccount/getAllAccounts` | var / yok | `…sorgulamaMetotlari_tumDallar` | ✔ |
| `deposit` | `amount == null` | `…deposit_nullTutar_reddedilmeli` | ✔ |
| `checkDepositLimit` | PREMIUM limit içi / aşım | `…deposit_premiumLimitIciVeAsimi` | ✔ |
| `deposit` | reddedilen denemede FAILED kaydı | `…deposit_reddedilenDeneme_failedKaydiOlusmali` | ✔ (✘ H-12) |
| `withdraw` | `amount == null`, `<= 0` | `…withdraw_nullVeSifirTutar_reddedilmeli` | ✔ |
| `checkDailyWithdrawalLimit` | STANDARD limit içi / aşım | `…withdraw_gunlukLimitKontrol_standart` | ✔ |
| `checkDailyWithdrawalLimit` | PREMIUM limit içi / aşım | `…withdraw_gunlukLimitKontrol_premium` | ✔ |
| `getDailyWithdrawalTotal` | dünkü çekim bugüne sayılmamalı | `…withdraw_dunYapilanCekim_bugununLimitiniEtkilememeli` | ✔ (✘ H-11) |
| `withdraw` | reddedilen denemede FAILED kaydı | `…withdraw_reddedilenDeneme_failedKaydiOlusmali` | ✔ (✘ H-13) |
| `transfer` | `amount == null`, `<= 0` | `…transfer_nullVeNegatifTutar_reddedilmeli` | ✔ |
| `freeze/unfreeze/close` | kalan geçersiz durum dalları | `…durumGecisleri_kalanGecersizDallar` | ✔ |
| `calculateInterest` | STANDARD tam bölünen | `…calculateInterest_standartHesap_dogruFaiz` | ✔ |
| `calculateInterest` | PREMIUM tam bölünen | `…calculateInterest_premiumHesap_dogruFaiz` | ✔ |
| `calculateInterest` | `requireActive` (FROZEN) | `…calculateInterest_dondurulmusHesap_reddedilmeli` | ✔ |
| `calculateInterest` | kuruşlu sonuç (STANDARD / PREMIUM) | `…calculateInterest_standartOndalikliFaiz_…`, `…premiumOndalikliFaiz_…` | ✔ (✘ H-10) |
| `getTransactionHistory` | en yeniden eskiye sıralama | `…getTransactionHistory_enYenidenEskiyeSirali` | ✔ |
| `TransactionService.sumByType` | `type` ≠ aranan, `status` ≠ SUCCESS, boş liste | `TransactionServiceWhiteBoxTest.calculateSummary_basarisizVeFarkliTipliKayitlarToplamaKatilmamali`, `…calculateSummary_islemYoksa_sifirDonmeli` | ✔ |
| `generateAccountNumber` | aynı numara tekrar üretilirse | `AccountNumberWhiteBoxTest.createAccount_ayniNumaraUretilirse_ikinciHesapFarkliNumaraAlmali` | ✔ (✘ H-16) |

**Kapsanamayan dallar ve nedenleri:** Kaçan 2 dal tamamen `GlobalExceptionHandler.handleOther` içindeki `ex instanceof ErrorResponse` koşulunun iki yönüdür (0/2). Bu, tüm özel iş kuralı istisnalarının yakalanmadığı durumda çalışan genel güvenlik ağıdır; MockMvc/servis testlerinde tanımlı hiçbir istek bu yola düşmediği için tetiklenmemiştir, iş mantığı dalı değildir. Kalan %16 satır boşluğu `model` sınıflarındaki getter/setter (`Account` 29/41, `Transaction` 23/37), istek DTO'larındaki erişimciler (`DepositRequest`, `WithdrawRequest`, `TransferRequest`, `AccountCreateRequest`) ve `BankAccountApplication.main` içindeki altyapı kodundan oluşur.

---

## 4. TDD Uygulaması

**Özellik:** `GET /api/accounts/{accountNumber}/summary` — hesap özeti (toplam yatırılan, toplam çekilen, işlem sayısı). Gereksinim belgesindeki hiçbir kuralı değiştirmez; yalnızca yeni bir okuma uç noktasıdır (ödevin TDD için tek izin verdiği `src/main` ekleme alanı).

- **Kırmızı (Red):** Önce `AccountSummaryTddTest` yazıldı; uç nokta henüz yok → test başarısız (404 / derleme hatası). Commit: `9bf35be test(red): hesap ozeti endpointi icin basarisiz TDD testi eklendi`.
  Hata çıktısı (9bf35be commit'i üzerinde GitHub Actions çalışması 48077446926, `AccountSummaryTddTest`):
  ```
  [ERROR] Tests run: 2, Failures: 1, Errors: 0, Skipped: 0 -- in tr.edu.sakarya.bil002.tdd.AccountSummaryTddTest
  [ERROR] ...AccountSummaryTddTest.getAccountSummary_gecerliHesap_ozetBilgileriDonmeli <<< FAILURE!
  java.lang.AssertionError: Status expected:<200> but was:<404>
  	at ...AccountSummaryTddTest.getAccountSummary_gecerliHesap_ozetBilgileriDonmeli(AccountSummaryTddTest.java:42)
  ```
  Uç nokta henüz olmadığı için 404 döner; test kırmızıdır. Aynı commit'te diğer tüm testler (örn. `AccountServiceBlackBoxTest` 16/16) geçmektedir.
- **Yeşil (Green):** Testi geçiren en küçük kod: `AccountController.getAccountSummary` ve `AccountService.getAccountSummary` (+ `AccountSummaryResponse` DTO). Commit: `d4e89f9 feat(green): hesap ozeti endpointi (GET /api/accounts/{no}/summary) eklendi`.
- **Yeniden düzenleme (Refactor):** Toplam hesaplamaları `AccountService` içinden `TransactionService.calculateSummary/sumByType` katmanına taşındı; davranış değişmedi, testler yeşil kaldı. Commit: `769f501 refactor: hesap ozeti hesaplamasi TransactionService katmanina tasindi`.
- **Ek test:** Refactor sonrası oluşan yeni dalları kapatmak için `TransactionServiceWhiteBoxTest` eklendi (FAILED ve farklı tipli kayıtlar toplama girmemeli).

**İlgili commit'ler:** `9bf35be` (red) → `d4e89f9` (green) → `769f501` (refactor).

---

## 5. BDD Senaryoları

Cucumber-JVM 7.18.1 + `cucumber-spring`; özellikler Gherkin, adım metinleri Türkçe. Çalıştırıcı: `CucumberRunnerTest`. `@hata` etiketi senaryoda veya `Examples:` bloğunda kullanılır (CI ana kolda `-DexcludedGroups=hata` ile dışlanır).

| Feature Dosyası | Senaryo Sayısı (Outline açılımıyla) | Açıklama | Sonuç |
|---|---|---|---|
| `ornek_senaryo.feature` | 2 | Para yatırma: geçerli tutar, dondurulmuş hesaba yatırma (şablonla gelen örnek, `ParaYatirmaAdimlari`) | ✔ |
| `hesap_acma.feature` | 10 | Hesap açma: tür/ad geçerli-geçersiz örnekleri, başlangıç bakiyesi (negatif bakiye ✘ H-02) | ✔ / 1 ✘ |
| `para_cekme.feature` | 13 | Çekim: limitler (STANDARD/PREMIUM), yetersiz bakiye, durum kontrolü (✘ H-03, H-04, H-05) | ✔ / 3 ✘ |
| `transfer.feature` | 10 | Transfer: başarılı, yetersiz bakiye, durum kombinasyonları (✘ H-08, H-09) | ✔ / 2 ✘ |
| `hesap_durumu.feature` | 11 | Dondurma/çözme/kapatma geçişleri (✘ H-06, H-07) | ✔ / 3 ✘ |
| `faiz_hesaplama.feature` | 9 | Faiz: tam bölünen ve kuruşlu bakiyeler (✘ H-10) | ✔ / 3 ✘ |
| **Toplam** | **55** | 6 feature, 5 yeni adım sınıfı + 1 mevcut | 43 ✔ beklenen (CI), 12 `@hata` |

Cucumber çıktısı: ana kolda `Tests run: 43, Failures: 0` (55 senaryo − 12 `@hata`); `@hata` kolunda `Tests run: 12, Failures: 10, Errors: 2` (hepsi kırmızı, beklenen). Kanıt: GitHub Actions çalışması 48075378057 günlüğü (Testleri çalıştır / `@hata` adımları).

---

## 6. Entegrasyon ve API Testleri

Üç katman:
1. **MockMvc entegrasyon testleri** (Spring bağlamı + H2): `AccountControllerIntegrationTest` (API-01…API-32) ve `TransactionControllerIntegrationTest` (API-33…API-42) — toplam **42 test**. TDD'nin `AccountSummaryTddTest` testleri de uç noktayı sınar (API-31/32 ile aynı uç).
2. **Postman koleksiyonu:** `docs/postman/bankaccount.postman_collection.json` — **64 istek (PM-01…PM-64)**, her istekte `pm.test`; ortamlar `BIL002-Yerel` ve `BIL002-Canli` (token için yer tutucu; token repoya yazılmaz). 7 klasör; son klasör yalnızca yerelde çalışan `/summary` uç noktasını sınar (canlı sunucu TDD özelliğini içermez).
3. **Canlı servis koşusu:** koleksiyon `BIL002-Canli` ortamıyla çalıştırıldı → bkz. Bölüm 9.2.

| Test ID | Test Metodu | Metot | Endpoint | Beklenen Kod | Gerçekleşen Kod | Sonuç |
|---|---|---|---|---|---|---|
| API-01 | `AccountControllerIntegrationTest.createAccount_gecerliIstek_201Donmeli` | POST | `/api/accounts` | 201 | 201 | ✔ |
| API-02 | `AccountControllerIntegrationTest.createAccount_bosAd_400Donmeli` | POST | `/api/accounts` | 400 | 400 | ✔ |
| API-03 | `AccountControllerIntegrationTest.createAccount_gecersizTur_400Donmeli` | POST | `/api/accounts` | 400 | 400 | ✔ |
| API-04 | `AccountControllerIntegrationTest.createAccount_negatifBakiye_400Donmeli` | POST | `/api/accounts` | 400 | 200 (negatif bakiyeli hesap açıldı) | ✘ (H-02) |
| API-05 | `AccountControllerIntegrationTest.createAccount_bozukJson_400Donmeli` | POST | `/api/accounts` | 400 | 400 | ✔ |
| API-06 | `AccountControllerIntegrationTest.getAllAccounts_acilanHesapListedeOlmali_200Donmeli` | GET | `/api/accounts` | 200 | 200 | ✔ |
| API-07 | `AccountControllerIntegrationTest.getAccount_mevcutHesap_200Donmeli` | GET | `/api/accounts/{no}` | 200 | 200 | ✔ |
| API-08 | `AccountControllerIntegrationTest.getAccount_bulunamayan_404Donmeli` | GET | `/api/accounts/{no} (yok)` | 404 | 200 (gövde null) | ✘ (H-14) |
| API-09 | `AccountControllerIntegrationTest.deposit_aktifHesap_200Donmeli` | POST | `/api/accounts/{no}/deposit` | 200 | 200 | ✔ |
| API-10 | `AccountControllerIntegrationTest.deposit_eksikTutar_400Donmeli` | POST | `/api/accounts/{no}/deposit` | 400 | 400 | ✔ |
| API-11 | `AccountControllerIntegrationTest.deposit_olmayanHesap_404Donmeli` | POST | `/api/accounts/{no}/deposit (yok)` | 404 | 404 | ✔ |
| API-12 | `AccountControllerIntegrationTest.deposit_dondurulmusHesap_409Donmeli` | POST | `/api/accounts/{no}/deposit (FROZEN)` | 409 | 409 | ✔ |
| API-13 | `AccountControllerIntegrationTest.deposit_limitAsimi_422Donmeli` | POST | `/api/accounts/{no}/deposit (limit)` | 422 | 422 | ✔ |
| API-14 | `AccountControllerIntegrationTest.withdraw_aktifHesap_200Donmeli` | POST | `/api/accounts/{no}/withdraw` | 200 | 200 | ✔ |
| API-15 | `AccountControllerIntegrationTest.withdraw_yetersizBakiye_422Donmeli` | POST | `/api/accounts/{no}/withdraw (yetersiz)` | 422 | 422 | ✔ |
| API-16 | `AccountControllerIntegrationTest.withdraw_dondurulmusHesap_409Donmeli` | POST | `/api/accounts/{no}/withdraw (FROZEN)` | 409 | 200 (çekim yapıldı) | ✘ (H-03) |
| API-17 | `AccountControllerIntegrationTest.withdraw_sifirTutar_400Donmeli` | POST | `/api/accounts/{no}/withdraw (0 TL)` | 400 | 400 | ✔ |
| API-18 | `AccountControllerIntegrationTest.withdraw_olmayanHesap_404Donmeli` | POST | `/api/accounts/{no}/withdraw (yok)` | 404 | 404 | ✔ |
| API-19 | `AccountControllerIntegrationTest.freeze_aktifHesap_200Donmeli` | POST | `/api/accounts/{no}/freeze` | 200 | 200 | ✔ |
| API-20 | `AccountControllerIntegrationTest.freeze_kapaliHesap_409Donmeli` | POST | `/api/accounts/{no}/freeze (CLOSED)` | 409 | 409 | ✔ |
| API-21 | `AccountControllerIntegrationTest.unfreeze_dondurulmusHesap_200Donmeli` | POST | `/api/accounts/{no}/unfreeze` | 200 | 200 | ✔ |
| API-22 | `AccountControllerIntegrationTest.unfreeze_aktifHesap_409Donmeli` | POST | `/api/accounts/{no}/unfreeze (ACTIVE)` | 409 | 409 | ✔ |
| API-23 | `AccountControllerIntegrationTest.close_bakiyesizHesap_200Donmeli` | POST | `/api/accounts/{no}/close` | 200 | 200 | ✔ |
| API-24 | `AccountControllerIntegrationTest.close_bakiyeliHesap_409Donmeli` | POST | `/api/accounts/{no}/close (bakiyeli)` | 409 | 200 (bakiyeli hesap kapandı) | ✘ (H-07) |
| API-25 | `AccountControllerIntegrationTest.close_zatenKapaliHesap_409Donmeli` | POST | `/api/accounts/{no}/close (CLOSED)` | 409 | 409 | ✔ |
| API-26 | `AccountControllerIntegrationTest.interest_aktifHesap_200Donmeli` | POST | `/api/accounts/{no}/interest` | 200 | 200 | ✔ |
| API-27 | `AccountControllerIntegrationTest.interest_dondurulmusHesap_409Donmeli` | POST | `/api/accounts/{no}/interest (FROZEN)` | 409 | 409 | ✔ |
| API-28 | `AccountControllerIntegrationTest.interest_kurusluFaiz_dogruBakiyeDonmeli` | POST | `/api/accounts/{no}/interest (kuruşlu)` | 200 | 200 (bakiye 1.002,00 — kuruş kesildi) | ✘ (H-10) |
| API-29 | `AccountControllerIntegrationTest.transactions_islemGecmisi_200Donmeli` | GET | `/api/accounts/{no}/transactions` | 200 | 200 | ✔ |
| API-30 | `AccountControllerIntegrationTest.transactions_olmayanHesap_404Donmeli` | GET | `/api/accounts/{no}/transactions (yok)` | 404 | 404 | ✔ |
| API-31 | `AccountControllerIntegrationTest.summary_mevcutHesap_200Donmeli` | GET | `/api/accounts/{no}/summary (TDD)` | 200 | 200 | ✔ |
| API-32 | `AccountControllerIntegrationTest.summary_olmayanHesap_404Donmeli` | GET | `/api/accounts/{no}/summary (yok)` | 404 | 404 | ✔ |
| API-33 | `TransactionControllerIntegrationTest.transfer_gecerliIstek_200Donmeli` | POST | `/api/transactions/transfer` | 200 | 200 | ✔ |
| API-34 | `TransactionControllerIntegrationTest.transfer_ayniHesap_400Donmeli` | POST | `/api/transactions/transfer (aynı hesap)` | 400 | 200 (aynı hesaba transfer) | ✘ (H-09) |
| API-35 | `TransactionControllerIntegrationTest.transfer_eksikAlan_400Donmeli` | POST | `/api/transactions/transfer (eksik alan)` | 400 | 400 | ✔ |
| API-36 | `TransactionControllerIntegrationTest.transfer_olmayanHedefHesap_404Donmeli` | POST | `/api/transactions/transfer (hedef yok)` | 404 | 404 | ✔ |
| API-37 | `TransactionControllerIntegrationTest.transfer_kaynakDondurulmus_409Donmeli` | POST | `/api/transactions/transfer (kaynak FROZEN)` | 409 | 409 | ✔ |
| API-38 | `TransactionControllerIntegrationTest.transfer_hedefDondurulmus_409Donmeli` | POST | `/api/transactions/transfer (hedef FROZEN)` | 409 | 200 (FROZEN hedefe transfer) | ✘ (H-08) |
| API-39 | `TransactionControllerIntegrationTest.transfer_yetersizBakiye_422Donmeli` | POST | `/api/transactions/transfer (yetersiz)` | 422 | 422 | ✔ |
| API-40 | `TransactionControllerIntegrationTest.transfer_sifirTutar_400Donmeli` | POST | `/api/transactions/transfer (0 TL)` | 400 | 400 | ✔ |
| API-41 | `TransactionControllerIntegrationTest.history_transferSonrasiKayitlar_200Donmeli` | GET | `/api/transactions/{no}` | 200 | 200 | ✔ |
| API-42 | `TransactionControllerIntegrationTest.history_olmayanHesap_404Donmeli` | GET | `/api/transactions/{no} (yok)` | 404 | 404 | ✔ |

Postman koleksiyonu canlı servise karşı `newman` ile koşuldu (8 Aralık 2026; ham çıktı `docs/postman/sonuclar/newman-canli.txt`, JSON `newman-canli.json`; token çıktılardan temizlidir). **64 istek, 114 doğrulama: 96 geçti, 18 başarısız.** Başarısız 18 doğrulamanın 16'sı kasıtlı hataları yakalayan (14 istek), 2'si canlıda bulunmayan yerel TDD uç noktasına aittir (PM-63, beklenen). Ayrıntı Bölüm 9.3'te.

---

## 7. Performans Testi Sonuçları

Araç: Apache JMeter — `performans/bankaccount-yuk-testi.jmx`; özet betiği `performans/ozet.py` (JTL → ort., 90p, throughput, hata %); sonuçlar `performans/sonuclar/`. Hedef: canlı servis (token `-Jtoken` ile komut satırından verilir, dosyaya yazılmaz). `serialize_threadgroups=true`; setUp hesapları açar, tearDown tutarlılık denetimi yapar.

| Senaryo | Kullanıcı Sayısı | Ort. Yanıt Süresi (ms) | 90p (ms) | Throughput (istek/sn) | Hata % |
|---|---|---|---|---|---|
| S1: Para yatırma 10 TL (`Para yatır 10 TL`, 6290 istek), 60 sn | 50 | 124,8 | 150 | 104,8 | 0,00 |
| S1: Bakiye sorgulama (`Bakiye sorgula`, 6268 istek), 60 sn | 50 | 120,8 | 143 | 105,2 | 0,00 |
| S2: Transfer A→B 1 TL (2477 istek), 30 sn | 20 | 116,9 | 135 | 82,4 | 0,00 |

**Yorum:** Toplam 15.043 istek 1 dk 33 sn'de tamamlandı (ortalama 121 ms, en yüksek 817 ms; ilk saniyedeki bağlantı kurulumu). Ortalama yanıt süreleri 117–125 ms, 90. persentil 135–150 ms'dir; yani 90p ortalamanın yaklaşık %15–20 üzerindedir ve dağılım dardır — 50 eşzamanlı kullanıcıda bile servis kararlı ve hızlıdır. Hata yüzdesi API örnekleyicilerinde **%0**'dır: her istek 200 OK döndü (HTTP düzeyinde hata yok). Tek hatalı örnek (%0,01) tutarlılık denetimidir; yani sorun hız değil **veri doğruluğudur** — servis hızlı ama eşzamanlı yazmalarda yanlış sonuç üretiyor.

**Tutarlılık denetimi (tearDown):** Yatırım hesabının son bakiyesi = başarılı yatırma sayısı × 10 TL olmalı; A+B toplamı = 100.000 TL korunmalı. Sonuç dosyası: `performans/sonuclar/tutarlilik-sonucu.txt` → **Tutarsız (H-15 doğrulandı):**

| Denetim | Beklenen | Gerçekleşen | Fark |
|---|---|---|---|
| Yatırma hesabı bakiyesi (6290 başarılı yatırma × 10 TL) | 62.900 TL | **46.910 TL** | −15.990 TL (≈ 1.599 yatırma kayboldu, %25) |
| Hesap B bakiyesi (2477 başarılı transfer × 1 TL) | 2.477 TL | **1.932 TL** | −545 TL |
| A + B toplamı (para korunmalı) | 100.000 TL | **100.053 TL** | +53 TL (yoktan para oluştu) |

Bütün istekler 200 döndüğü hâlde bakiyeler tutmuyor: aynı hesaba eşzamanlı yapılan okuma-değiştirme-yazma adımları birbirinin üzerine yazıyor (kayıp güncelleme). Sonuç dosyası: `performans/sonuclar/tutarlilik-sonucu.txt`.

Grafik / HTML rapor: JMeter HTML panosu `performans/sonuclar/html-rapor/index.html`; ham örnekler `sonuclar.jtl`; özet `ozet-ciktisi.txt`.

---

## 8. CI/CD Pipeline

`.github/workflows/ci.yml` (şablonla gelen, **değiştirilmedi**): checkout → Java 17 → Maven önbellek → **Checkstyle** → derleme → **`mvn test -DexcludedGroups=hata`** (zorunlu yeşil) → sonuçları ayırma → **`mvn test -Dgroups=hata`** (`continue-on-error`, kırmızı beklenir) → Summary'ye `@hata` özeti → JaCoCo + test raporu artifact'ları.

- Yeşil rozet: README'nin başında (`actions/workflows/ci.yml/badge.svg`).
- Son çalışma bağlantısı: https://github.com/ArdaBerkayGurbuz/bil002-bankaccount--26010903015-/actions/runs/48075378057 (yeşil: 146 test geçti; `@hata` kolunda 41 testin 41'i kırmızı = hatayı yakaladı).
- Pipeline ekran görüntüsü:

  ![CI pipeline](img/ci-pipeline.png)
- Summary sayfasındaki `@hata` özeti (41 testin 41'i hatayı yakaladı):

  ![CI @hata özeti](img/ci-hata-ozeti.png)

---

## 9. Bulunan Hatalar

### 9.1 Özet tablo

| Hata No | Açıklama | Hangi Teknikle Bulundu | Etki Seviyesi |
|---|---|---|---|
| H-01 | 0 TL yatırma kabul ediliyor | EP, BVA | Orta |
| H-02 | Negatif başlangıç bakiyesiyle hesap açılabiliyor | EP, BVA, API, BDD | Yüksek |
| H-03 | FROZEN/CLOSED hesaptan para çekilebiliyor | EP, API, BDD | Yüksek |
| H-04 | Tam bakiye çekimi reddediliyor (`>=`) | BVA, BDD | Orta |
| H-05 | PREMIUM günlük limitin tamamı (20.000 TL) reddediliyor | BVA, BDD | Orta |
| H-06 | FROZEN hesap tekrar dondurulabiliyor | Durum geçişi, BDD | Orta |
| H-07 | Bakiyesi olan hesap kapatılabiliyor | Durum geçişi, BVA, API, BDD | Kritik |
| H-08 | Transfer FROZEN/CLOSED hedef hesaba yapılabiliyor | Karar tablosu, API, BDD | Kritik |
| H-09 | Aynı hesaba transfer yapılabiliyor | Karar tablosu, API, BDD | Yüksek |
| H-10 | Faiz tamsayı bölmesiyle kuruşları kaybediyor | Beyaz kutu, API, BDD | Kritik |
| H-11 | Günlük çekim limiti tüm günlerin toplamından hesaplanıyor | Beyaz kutu | Yüksek |
| H-12 | Reddedilen yatırmada `FAILED` işlem kaydı oluşmuyor | Beyaz kutu | Düşük |
| H-13 | Reddedilen çekimde `FAILED` işlem kaydı oluşmuyor | Beyaz kutu | Düşük |
| H-14 | Olmayan hesap sorgusu 404 yerine 200 + boş gövde dönüyor | API | Orta |
| H-15 | Eşzamanlı isteklerde bakiye güncellemeleri kaybolabiliyor (yarış durumu) | Performans (JMeter) / canlı servis | Kritik (**JMeter ile doğrulandı**) |
| H-16 | Hesap numarası benzersizliği garanti edilmiyor | Beyaz kutu (statik inceleme + yansıma testi) | Yüksek |

### 9.2 Ayrıntılı kayıtlar

**H-01 — 0 TL yatırma kabul ediliyor**
- İhlal: R-2.2 (tutar sıfırdan büyük olmalı).
- Yeniden üretme: ACTIVE hesap aç (bakiye 100) → `POST /deposit {"amount": 0}`.
- Beklenen / Gerçekleşen: 400 Bad Request, bakiye 100 / 200 OK, işlem kaydı oluşur (kontrol `amount < 0`).
- Yakalayan test: `AccountServiceBlackBoxTest.deposit_sifirMiktar_reddedilmeli`, `AccountServiceBlackBoxTest.deposit_sifirTL_sinirDegeri`.

**H-02 — Negatif başlangıç bakiyesi**
- İhlal: R-1.4.
- Yeniden üretme: `POST /api/accounts {"ownerName":"A","accountType":"STANDARD","initialBalance":-100}`.
- Beklenen / Gerçekleşen: 400 / 201 Created, bakiye −100.
- Yakalayan test: `AccountServiceBlackBoxTest.createAccount_negatifBaslangicBakiyesi_reddedilmeli`, `AccountServiceBlackBoxEkTest.createAccount_eksiBirKurusBaslangicBakiyesi_reddedilmeli`, `AccountControllerIntegrationTest.createAccount_negatifBakiye_400Donmeli`; `hesap_acma.feature` (negatif bakiye örneği).

**H-03 — FROZEN/CLOSED hesaptan çekim**
- İhlal: R-3.3.
- Yeniden üretme: bakiyeli hesabı dondur → `POST /withdraw {"amount": 50}`.
- Beklenen / Gerçekleşen: 409 Conflict, bakiye değişmez / 200 OK, bakiye düştü.
- Yakalayan test: `AccountServiceBlackBoxTest.withdraw_dondurulmusHesap_reddedilmeli`, `AccountServiceBlackBoxEkTest.withdraw_kapaliHesap_durumHatasiVermeli`, `AccountControllerIntegrationTest.withdraw_dondurulmusHesap_409Donmeli`; `para_cekme.feature` — "Dondurulmuş hesaptan para çekilemez".

**H-04 — Tam bakiye çekimi reddediliyor**
- İhlal: R-3.4 (`amount <= bakiye`; bakiyenin tamamı çekilebilir).
- Yeniden üretme: bakiye 500 → `withdraw 500`.
- Beklenen / Gerçekleşen: 200, bakiye 0 / 422 Unprocessable (`amount >= balance`).
- Yakalayan test: `AccountServiceBlackBoxTest.withdraw_tamBakiye_cekilebilmeli`; `para_cekme.feature` — "Bakiyenin tamamı çekilebilir".

**H-05 — PREMIUM günlük limit sınırı**
- İhlal: Bölüm 3 / R-3.5 (limit dahil).
- Yeniden üretme: PREMIUM hesap (bakiye 25.000) → `withdraw 20000`.
- Beklenen / Gerçekleşen: 200 / 422 (PREMIUM'da `>=`).
- Yakalayan test: `AccountServiceBlackBoxTest.withdraw_premiumGunlukLimitTamSinir_20000TL`; `para_cekme.feature` — "PREMIUM hesaptan günlük limitin tamamı çekilebilir".

**H-06 — Çift dondurma**
- İhlal: R-5.1 (yalnızca ACTIVE dondurulabilir).
- Yeniden üretme: hesabı dondur → tekrar `freeze`.
- Beklenen / Gerçekleşen: 409, durum FROZEN / 200 OK.
- Yakalayan test: `AccountServiceBlackBoxTest.hesap_zatenDondurulmusTekrarDondurma_reddedilmeli`; `hesap_durumu.feature`.

**H-07 — Bakiyeli hesabı kapatma**
- İhlal: R-7.2 (bakiye 0 olmalı).
- Yeniden üretme: bakiye 100 olan hesap → `close`.
- Beklenen / Gerçekleşen: 409, durum ACTIVE / 200, durum CLOSED (100 TL erişilemez kalır).
- Yakalayan test: `AccountServiceBlackBoxTest.hesap_bakiyeliHesapKapatma_reddedilmeli`, `AccountServiceBlackBoxEkTest.hesap_dondurulmusBakiyeliHesapKapatma_reddedilmeli`, `AccountServiceBlackBoxEkTest.closeAccount_birKurusBakiyeli_reddedilmeli`, `AccountControllerIntegrationTest.close_bakiyeliHesap_409Donmeli`; `hesap_durumu.feature`.

**H-08 — FROZEN/CLOSED hedefe transfer**
- İhlal: R-4.3 (iki hesap da ACTIVE olmalı), G-4/G-5.
- Yeniden üretme: A (ACTIVE, 500) ve B (FROZEN) → `POST /api/transactions/transfer A→B 100`.
- Beklenen / Gerçekleşen: 409, bakiyeler değişmez / 200, A 400, B 100.
- Yakalayan test: `AccountServiceBlackBoxTest.transfer_hedefDondurulmus_reddedilmeli`, `AccountServiceBlackBoxEkTest.transfer_hedefKapali_reddedilmeli`, `AccountServiceBlackBoxEkTest.transfer_hedefDondurulmus_bakiyelerDegismemeli`, `TransactionControllerIntegrationTest.transfer_hedefDondurulmus_409Donmeli`; `transfer.feature`.

**H-09 — Aynı hesaba transfer**
- İhlal: R-4.4.
- Yeniden üretme: `POST transfer {"fromAccount":X,"toAccount":X,"amount":10}`.
- Beklenen / Gerçekleşen: 400 / 200 + gereksiz işlem kayıtları.
- Yakalayan test: `AccountServiceBlackBoxTest.transfer_ayniHesap_reddedilmeli`, `TransactionControllerIntegrationTest.transfer_ayniHesap_400Donmeli`; `transfer.feature`.

**H-10 — Faiz hesabında kuruş kaybı**
- İhlal: R-8.3 (kuruşa yuvarlama; formül bakiye × oran / 12).
- Yeniden üretme: STANDARD hesap bakiye 1.000 → `interest`.
- Beklenen / Gerçekleşen: faiz 2,50 TL (bakiye 1.002,50) / faiz 2,00 TL (`longValue()` ve tamsayı bölmesi). PREMIUM 1.000 TL için beklenen 4,17, gerçekleşen 4,00.
- Yakalayan test: `AccountServiceWhiteBoxTest.calculateInterest_standartOndalikliFaiz_kurusaYuvarlanmali`, `…premiumOndalikliFaiz_kurusaYuvarlanmali`, `AccountControllerIntegrationTest.interest_kurusluFaiz_dogruBakiyeDonmeli`; `faiz_hesaplama.feature`.
- Not: Tam bölünen bakiyelerde (12.000 TL) hata görünmez — bu yüzden yalnızca belirli bir tutar seçildiğinde yakalandı.

**H-11 — Günlük limit tüm günleri topluyor**
- İhlal: Bölüm 3 ve G-6 ("gün" = yerel 00:00–23:59).
- Yeniden üretme: dün 5.000 TL çekilmiş (veritabanına geçmiş tarihli kayıt) → bugün 1.000 TL çek (STANDARD, limit 5.000).
- Beklenen / Gerçekleşen: 200 / 422 limit aşıldı.
- Yakalayan test: `AccountServiceWhiteBoxTest.withdraw_dunYapilanCekim_bugununLimitiniEtkilememeli`. Yalnızca beyaz kutuyla bulunabildi: kara kutu testleri aynı gün içinde çalıştığından tarih filtresinin yokluğu görünmez.

**H-12 / H-13 — `FAILED` işlem kaydı yok**
- İhlal: R-2.7 (yatırma), R-3.8 (çekim); R-9.2.
- Yeniden üretme: STANDARD hesaba 10.000,01 yatır (veya bakiyeden fazla çek) → işlem geçmişini sorgula.
- Beklenen / Gerçekleşen: geçmişte `FAILED` kayıt / kayıt yok.
- Yakalayan test: `AccountServiceWhiteBoxTest.deposit_reddedilenDeneme_failedKaydiOlusmali`, `…withdraw_reddedilenDeneme_failedKaydiOlusmali`.
- Etki: Düşük (denetim izi eksikliği; para etkilenmez).

**H-14 — Olmayan hesap sorgusu 200 dönüyor**
- İhlal: R-10.2.
- Yeniden üretme: `GET /api/accounts/9999999999`.
- Beklenen / Gerçekleşen: 404 Not Found / 200 OK + boş gövde (`orElse(ResponseEntity.ok(null))`).
- Yakalayan test: `AccountControllerIntegrationTest.getAccount_bulunamayan_404Donmeli`; Postman: "olmayan hesap sorgusu → 404" isteği.

**H-15 — Yarış durumu (eşzamanlı istekler)**
- İhlal: R-2.5 / R-4.6 (bakiye doğruluğu), G-5.
- Yeniden üretme: aynı hesaba çok sayıda eşzamanlı 10 TL yatırma (JMeter S1, 50 kullanıcı).
- Beklenen / Gerçekleşen: son bakiye = başarılı yatırma sayısı × 10 / **6290 yatırma → 62.900 TL beklenirken 46.910 TL** (transferde A+B = 100.053 TL, B 1.932 TL; beklenen 100.000 / 2.477). **Canlı serviste JMeter ile doğrulandı.**
- Yakalayan test: `performans/bankaccount-yuk-testi.jmx` (tearDown tutarlılık denetimi). Yalnızca eşzamanlılık altında görülebilir; birim ve MockMvc testleri tek iş parçacığıyla çalıştığı için yakalayamaz.

**H-16 — Hesap numarası benzersizliği**
- İhlal: R-1.5 ("hiçbir koşulda, eşzamanlı istekler dahil, iki hesap aynı numarayı almamalı").
- Yeniden üretme: üretici (`Random`) aynı tohumla iki kez kurulur → iki hesap açılır.
- Beklenen / Gerçekleşen: iki farklı numara / aynı numara; ikinci kayıt birincinin üzerine yazar veya karışıklık yaratır.
- Yakalayan test: `AccountNumberWhiteBoxTest.createAccount_ayniNumaraUretilirse_ikinciHesapFarkliNumaraAlmali` (yansıma ile üretici sabitlenir; test sonunda geri yüklenir).

### 9.3 Canlı Servis Kabul ve Keşif Testi (§5.9)

Canlı servise (`https://lab.mykucukkara.com/s/<TOKEN>`) yalnızca API üzerinden eriştim; her senaryoda yeni hesap açıldı (veritabanı bellekte, yeniden başlatmada sıfırlanır). Postman koleksiyonu `BIL002-Canli` ortamıyla çalıştırıldı.

- Sonuç: 64 istekten **50'si** tüm doğrulamalarını geçti; **14 istek** kasıtlı hatayı yakaladı (toplam 16 başarısız doğrulama): PM-05 → H-02 (negatif başlangıç bakiyesi 201), PM-09 → H-14 (olmayan hesap 200), PM-11 → H-01 (0 TL yatırma 200), PM-18 → H-12 (FAILED yatırma kaydı yok), PM-24 → H-04 (tam bakiye çekimi 422), PM-28 → H-13 (FAILED çekim kaydı yok), PM-30 → H-05 (PREMIUM 20.000 TL çekimi 422), PM-33 → H-06 (tekrar dondurma 200), PM-35 → H-03 (dondurulmuş hesaptan çekim 200), PM-36 → H-08 (FROZEN hedefe transfer 200), PM-47 → H-07 (bakiyeli hesabı kapatma 200), PM-49 → H-09 (aynı hesaba transfer 200), PM-59 ve PM-61 → H-10 (faiz 1002 / 1004 çıktı; 1002,5 / 1004,17 beklenir). PM-63 (2 doğrulama) canlıda olmayan yerel uç noktadır; 404 beklenen ve hata sayılmaz.
- Canlı servis ile yerel arasındaki fark: Yerelde bulduğumuz 16 hatanın **13'ü (H-01…H-10, H-12, H-13, H-14) canlıda da aynen görüldü**; davranış kod incelemesiyle uyumludur, yani canlı servis yerel kodla aynı kasıtlı hataları içeriyor. Postman ile görülmeyenler: H-11 (geçmiş tarihli kayıt gerektirir), H-16 (üretici sabitlenerek yalnızca birim testle gösterilir) ve H-15 (JMeter ile görüldü). Yeni bir hata (H-17) bulunmadı.
- **Yalnızca canlı servis/eşzamanlılıkla bulunan:** H-15 (JMeter tutarlılık denetimi) ve R-1.5'in eşzamanlı yönü. **Gözlem:** 70 eşzamanlı kullanıcıyla yatırma bakiyesi %25, transfer hedef bakiyesi %22 oranında eksik kaldı; A+B toplamı 53 TL fazla çıktı. Bu, tek iş parçacıklı hiçbir testle (birim, MockMvc, Postman) görülemez; yalnızca eşzamanlı yükte ortaya çıkar. Hesap numarası çakışması bu koşuda gözlenmedi (yalnızca 3 hesap açıldı).
- Not: `GET /summary` canlıda yoktur (TDD ile yerelde eklenen uç nokta); bu nedenle Postman'de "yalnızca yerel" klasöründedir ve canlı koşuda 404 beklenir.

---

## 10. Sonuç ve Değerlendirme

**Hangi teknik hangi tür hatayı buldu?**

| Teknik | Yakaladığı hata türü | Örnek |
|---|---|---|
| Denklik sınıfları (EP) | Yasaklı girişlerin/durumların kabul edilmesi | H-01, H-02, H-03 |
| Sınır değer analizi (BVA) | `<` / `<=` / `>=` gibi eşitlik hataları | H-01, H-04, H-05 |
| Durum geçişi | Geçersiz durum geçişlerine izin verilmesi | H-06, H-07 |
| Karar tablosu | Koşul kombinasyonlarında atlanan kontroller | H-08, H-09 |
| Beyaz kutu | Girdiyle değil koda özgü hatalar (tamsayı bölmesi, tarih filtresi, eksik kayıt, benzersizlik) | H-10, H-11, H-12, H-13, H-16 |
| API/MockMvc | HTTP sözleşmesi hataları (yanlış durum kodu) | H-14 |
| BDD | Aynı hataları iş diliyle ve örnek tablosuyla doğrulama | H-01…H-10 |
| Performans/JMeter | Eşzamanlılık, yarış durumu | H-15 |

**Yalnızca belirli bir teknikle bulunabilenler:**
- **H-10** (faiz): kara kutu EP/BVA testleri tam bölünen tutarlarla (12.000 TL) geçer; yalnızca formülü bilerek seçilen kuruşlu tutar (1.000 TL) hatayı ortaya çıkarır.
- **H-11**: tarih filtresini görmek için geçmiş tarihli kayıt gerekir; kod yapısı bilinmeden bu senaryo tasarlanmaz.
- **H-12/H-13**: reddedilme anındaki yan etkiyi (işlem kaydı) yalnızca depoyu doğrudan inceleyen testler görür.
- **H-15/H-16**: eşzamanlılık ve benzersizlik, tek iş parçacıklı testlerde görünmez.

**Neyi farklı yapardım?**
1. Gereksinimden kural–test izlenebilirlik tablosunu (R-kodu × Test ID) en baştan çıkarırdım; bazı ek vakaları (ST-08…ST-11, EP-08…EP-14) sonradan tamamlamak zorunda kaldım.
2. Faiz ve limit gibi hesaplamalarda rastgele değil, "kuruşlu" ve "tam bölünen" değer çiftlerini en başta birlikte seçerdim.
3. Eşzamanlılık testini (JMeter) erken yapıp H-15'i bir CI adımına bağlardım.
4. Statik analiz için SonarQube'u kurardım (bu çalışmada Checkstyle + manuel inceleme kullanıldı).

**Genel değerlendirme:** Toplam **187 test** (146 ana kol + 41 `@hata`); `@hata` testlerinin 29'u JUnit `@Tag("hata")`, 12'si BDD `@hata` senaryosudur ve CI'da ayrı kolda koşar. 16 farklı hata kaydedildi (H-15 JMeter doğrulamasına bağlı). Ana CI kolu yeşil; `@hata` kolu kırmızı — beklenen ve istenen durum.

---

# KISIM 2 — Selenium + Cucumber (Web Otomasyonu)

Ayrı depo: https://github.com/ArdaBerkayGurbuz/bil002-selenium-cucumber-26010903015 (herkese açık; Issues açık).

## K2.1 Seçilen Uygulama

- **Site / uygulama:** https://www.saucedemo.com (Sauce Labs'ın otomasyon eğitimi için yayımladığı demo mağaza).
- **Neden seçildi:** Kararlı, herkese açık, giriş + ürün listeleme + sepet + ödeme akışı sunuyor; birden fazla sayfa ve işlev tek sitede sınanabiliyor. Yalnızca sitenin yayımladığı demo hesaplar kullanıldı; CAPTCHA/gerçek ödeme yok; toplam 19 kısa senaryo olduğundan siteye yük bindirilmedi.
- **Test edilen akışlar:** (1) Giriş/çıkış, (2) ürün sepete ekleme–çıkarma, (3) ödeme akışı (bilgi formu → özet → sipariş tamamlandı).

## K2.2 Senaryo Tablosu

| Feature Dosyası | Senaryo Sayısı | Pozitif/Negatif | Scenario Outline? | Kısa Açıklama |
|---|---|---|---|---|
| `giris.feature` | 6 (1 + 4 + 1) | 2 pozitif / 4 negatif | Evet (4 örnek) | Geçerli giriş; kilitli kullanıcı, yanlış şifre, boş kullanıcı adı, boş şifre; çıkış |
| `sepet.feature` | 6 (1 + 3 + 2) | 5 pozitif / 1 karşıt akış | Evet (3 örnek) | Ürün ekleme, farklı ürünler, iki ürün, ürün çıkarma |
| `odeme.feature` | 5 (1 + 3 + 1) | 1 pozitif / 3 negatif / 1 alternatif akış | Evet (3 örnek) | Başarılı sipariş; ad, soyad, posta kodu eksik; ödemeden vazgeçilince sepete dönüş ve ürünün korunması |
| `odeme_ozeti.feature` | 1 | 1 pozitif (hesaplama) | Hayır | İki ürünlü siparişte ara toplam = ürün fiyatları toplamı; toplam = ara toplam + vergi (tutarlar sayfadan okunup kodda hesaplanır) |
| `detay.feature` | 1 | 1 pozitif (tutarlılık) | Hayır | Ürün detayındaki ad ve fiyat listedekiyle aynı; geri düğmesi listeye döner |
| **Toplam** | **19** | | 3 Outline | 5 feature, 19 senaryo |

## K2.3 Page Object Model Yapısı

| Page Sınıfı | Sorumluluğu |
|---|---|
| `BasePage` | Ortak bekleme yardımcıları (`WebDriverWait` + `ExpectedConditions`), tıklama/yazma/okuma |
| `LoginPage` | Giriş sayfası: kullanıcı adı, şifre, giriş düğmesi, hata mesajı |
| `InventoryPage` | Ürünler sayfası: sepete ekleme, sepet rozeti, sepete gitme, menüden çıkış |
| `ProductDetailPage` | Ürün detay sayfası: ad, fiyat, listeye dönüş |
| `CartPage` | Sepet sayfası: ürün listesi, ürün çıkarma, ödemeye geçiş |
| `CheckoutPage` | Ödeme: bilgi formu, iptal (Cancel), onay (Finish), özet tutarları (ara toplam, vergi, toplam), tamamlandı mesajı, doğrulama hataları |

Adım tanımları (`GirisAdimlari`, `SepetAdimlari`, `OdemeAdimlari`, `DetayAdimlari`) hiçbir locator içermez; yalnızca page metotlarını çağırır. `TestContext` (PicoContainer) senaryo başına bir tarayıcı ve sayfa nesnelerini paylaştırır; `Hooks` başarısızlıkta ekran görüntüsü alır ve tarayıcıyı kapatır.

## K2.4 Bekleme (Wait) Stratejisi

`Thread.sleep` hiç kullanılmadı. Tüm beklemeler `BasePage` içinde toplandı: `visibilityOfElementLocated`, `elementToBeClickable`, `presenceOfAllElementsLocatedBy`, `urlContains`, `invisibilityOfElementLocated` (10 sn üst sınır). Sayfa geçişleri URL beklemesiyle (`inventory.html`, `cart.html`, `checkout-step-two.html`, `checkout-complete.html`), "yok olması beklenen" öğeler (boş sepet, sepet rozeti) görünmezlik beklemesiyle doğrulanır. Böylece testler hem hızlı hem kararlıdır.

## K2.5 Karşılaşılan Sorunlar ve Çözümler

| Sorun | Çözüm |
|---|---|
| Ürün düğmesi kimlikleri ürün adından türüyor (`add-to-cart-sauce-labs-backpack`) | Tek yerde (`InventoryPage.kisaAd`) dönüştürüldü, ürün adı Gherkin'de iş diliyle kaldı |
| CSS sınıfları kırılgan | `id` ve `data-test` öznitelikleri tercih edildi |
| Boş alan senaryoları (`Examples` boş hücre) | `yaz()` boş metinde yalnızca `clear()` yapar; Cucumber tablo hücreleri kırpıldığı için boşluk-yalnızca değerler kullanılmadı |
| Sepet rozeti 0 olunca DOM'dan kalkıyor | Görünürlük yerine `invisibilityOfElementLocated` beklendi |
| Tarayıcı kalıntısı sonraki senaryoyu etkiler | Her senaryoda yeni tarayıcı, `@After` içinde `quit`; CI'da şifre yöneticisi/kaydet penceresi kapalı seçeneklerle |
| CI'da pencere yok | `-Dheadless=true` ile headless Chrome |
| Sepet sayfasında ürün adı okunurken `StaleElementReferenceException` (CI'daki ilk koşuda 16 senaryodan 1'i) | Okuma, `BasePage.metinleriAl` içinde `WebDriverWait.ignoring(StaleElementReferenceException)` ile baştan denenir; `Thread.sleep` eklenmedi |

## K2.6 Çalıştırma Sonucu

`mvn test -Dheadless=true` → `Tests run: 19, Failures: 0, Errors: 0, Skipped: 0` (`BUILD SUCCESS`; GitHub Actions headless Chrome).

Cucumber HTML raporu CI'da `target/cucumber.html` olarak artifact'a yüklenir (yerelde `mvn test` sonrası `target/cucumber.html`). CI çalışması:

![Kısım 2 CI](img/k2-ci-yesil.png)
GitHub Actions: https://github.com/ArdaBerkayGurbuz/bil002-selenium-cucumber-26010903015/actions/runs/48081817103 (başarılı; rozet depo README'sinde).
