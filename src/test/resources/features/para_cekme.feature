# Özellik: Para çekme (Gereksinimler §5.3, R-3.1 ... R-3.8 ve Bölüm 3 limitleri)
# Adım tanımları: src/test/java/tr/edu/sakarya/bil002/bdd/ParaCekmeAdimlari.java
# @hata etiketli senaryolar kasıtlı hataları yakalar; CI'da ayrı çalıştırılır ve kırmızı olması beklenir.

Feature: Para Çekme
  Banka müşterisi olarak hesabımdan para çekmek istiyorum,
  ancak bakiyem, hesap durumum ve günlük limitim bunu izin verdiği ölçüde.

  # R-3.6: Başarılı çekimde yeni bakiye = eski bakiye - tutar.
  Scenario: Yeterli bakiyeyle para çekilir
    Given bakiyesi 1000 TL olan STANDARD bir hesabım var
    When hesabımdan 300 TL çekilir
    Then hesabımda 700 TL kalmalı

  # R-3.4, G-4: Bakiyeden fazla çekim reddedilir ve bakiye değişmez.
  Scenario: Bakiyeden fazla para çekilemez
    Given bakiyesi 100 TL olan STANDARD bir hesabım var
    When hesabımdan 150 TL çekilmeye çalışılır
    Then çekim reddedilmeli
    And hesabımda 100 TL kalmalı

  # R-3.5: STANDARD hesapta günlük limit 5.000 TL; aynı gün toplamı aşan çekim reddedilir.
  Scenario: Günlük çekim limiti dolunca yeni çekim reddedilir
    Given bakiyesi 10000 TL olan STANDARD bir hesabım var
    When hesabımdan 5000 TL çekilir
    And hesabımdan 1 TL çekilmeye çalışılır
    Then çekim reddedilmeli
    And hesabımda 5000 TL kalmalı

  # Bölüm 3: Limit kapsayıcıdır; tür farkı limiti değiştirir (PREMIUM'da 6.000 TL çekilebilir).
  Scenario Outline: Günlük limit içindeki çekimler yapılır
    Given bakiyesi <bakiye> TL olan <tur> bir hesabım var
    When hesabımdan <tutar> TL çekilir
    Then hesabımda <kalan> TL kalmalı

    Examples:
      | tur      | bakiye | tutar | kalan |
      | STANDARD | 10000  | 5000  | 5000  |
      | STANDARD | 10000  | 4999  | 5001  |
      | PREMIUM  | 30000  | 6000  | 24000 |

  # Bölüm 3: Limitin 1 kuruş üstü reddedilir (sınır değer).
  Scenario Outline: Günlük limiti aşan çekim reddedilir
    Given bakiyesi <bakiye> TL olan <tur> bir hesabım var
    When hesabımdan <tutar> TL çekilmeye çalışılır
    Then çekim reddedilmeli
    And hesabımda <bakiye> TL kalmalı

    Examples:
      | tur      | bakiye | tutar    |
      | STANDARD | 10000  | 5000.01  |
      | PREMIUM  | 30000  | 20000.01 |

  # R-3.2: Sıfır veya negatif tutar reddedilir.
  Scenario Outline: Geçersiz tutarlı çekim reddedilir
    Given bakiyesi 500 TL olan STANDARD bir hesabım var
    When hesabımdan <tutar> TL çekilmeye çalışılır
    Then çekim reddedilmeli
    And hesabımda 500 TL kalmalı

    Examples:
      | tutar |
      | 0     |
      | -10   |

  # R-3.4: Bakiyenin tamamı çekilebilir (çekim sonrası bakiye 0 olabilir).
  # KASITLI HATA (H-04): uygulama tam bakiye çekimini reddediyor (amount >= balance).
  @hata
  Scenario: Bakiyenin tamamı çekilebilir
    Given bakiyesi 500 TL olan STANDARD bir hesabım var
    When hesabımdan 500 TL çekilir
    Then hesabımda 0 TL kalmalı

  # Bölüm 3, R-3.5: PREMIUM günlük limit tam 20.000 TL çekilebilir (sınır dahil).
  # KASITLI HATA (H-05): uygulama PREMIUM limitte >= kullandığı için tam 20.000 TL'yi reddediyor.
  @hata
  Scenario: PREMIUM hesaptan günlük limitin tamamı çekilebilir
    Given bakiyesi 25000 TL olan PREMIUM bir hesabım var
    When hesabımdan 20000 TL çekilir
    Then hesabımda 5000 TL kalmalı

  # R-3.3: Dondurulmuş hesaptan çekim reddedilir ve bakiye değişmez.
  # KASITLI HATA (H-03): uygulama hesap durumunu kontrol etmeden parayı çekiyor.
  @hata
  Scenario: Dondurulmuş hesaptan para çekilemez
    Given bakiyesi 500 TL olan STANDARD bir hesabım var
    And hesabım dondurulmuş
    When hesabımdan 100 TL çekilmeye çalışılır
    Then çekim reddedilmeli
    And hesabımda 500 TL kalmalı
