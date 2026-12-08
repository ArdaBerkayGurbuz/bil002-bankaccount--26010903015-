# Özellik: Hesap açma (Gereksinimler §5.1, R-1.1 ... R-1.7)
# Adım tanımları: src/test/java/tr/edu/sakarya/bil002/bdd/HesapAcmaAdimlari.java
# @hata etiketli senaryo kasıtlı bir hatayı yakalar; CI'da ayrı çalıştırılır ve kırmızı olması beklenir.

Feature: Hesap Açma
  Banka müşterisi olarak STANDARD veya PREMIUM türünde yeni bir hesap açmak istiyorum,
  böylece paramı güvenle saklayabilirim.

  # R-1.2, R-1.4, R-1.6: Geçerli ad, tür ve bakiye ile hesap ACTIVE durumda açılır.
  Scenario Outline: Geçerli bilgilerle hesap açılır
    When "<ad>" adına "<tur>" türünde <bakiye> TL bakiyeli hesap açılır
    Then hesap başarıyla oluşturulmuş olmalı
    And açılan hesabın durumu "ACTIVE" olmalı
    And açılan hesabın bakiyesi <bakiye> TL olmalı

    Examples:
      | ad          | tur      | bakiye |
      | Ayşe Yılmaz | STANDARD | 1000   |
      | Mehmet Kaya | PREMIUM  | 5000   |
      | Can Demir   | STANDARD | 0      |

  # R-1.3: Başlangıç bakiyesi verilmezse 0 kabul edilir. R-1.7: Açılışta işlem kaydı oluşmaz.
  Scenario: Başlangıç bakiyesi belirtilmezse hesap sıfır bakiyeyle açılır
    When "Zeynep Çelik" adına "STANDARD" türünde başlangıç bakiyesi belirtilmeden hesap açılır
    Then hesap başarıyla oluşturulmuş olmalı
    And açılan hesabın bakiyesi 0 TL olmalı
    And açılan hesap için işlem kaydı oluşmamış olmalı

  # R-1.1: Boş ad reddedilir.
  Scenario: Boş ad ile hesap açılamaz
    When "" adına "STANDARD" türünde 100 TL bakiyeli hesap açılmaya çalışılır
    Then hesap açılması reddedilmeli

  # R-1.1: Yalnızca boşluklardan oluşan ad reddedilir (tablo hücreleri kırpıldığı için ayrı senaryo).
  Scenario: Yalnızca boşluktan oluşan ad ile hesap açılamaz
    When yalnızca boşluklardan oluşan bir ad ile hesap açılmaya çalışılır
    Then hesap açılması reddedilmeli

  # R-1.2: Yalnızca birebir "STANDARD" veya "PREMIUM" kabul edilir.
  Scenario Outline: Geçersiz hesap türü ile hesap açılamaz
    When "Ali Veli" adına "<tur>" türünde 100 TL bakiyeli hesap açılmaya çalışılır
    Then hesap açılması reddedilmeli

    Examples:
      | tur      |
      | GOLD     |
      | standard |
      | Premium  |

  # R-1.4: Negatif başlangıç bakiyesi reddedilmeli.
  # KASITLI HATA (H-02): uygulama negatif bakiyeyle hesap açıyor.
  @hata
  Scenario: Negatif başlangıç bakiyesi ile hesap açılamaz
    When "Ali Veli" adına "STANDARD" türünde -100 TL bakiyeli hesap açılmaya çalışılır
    Then hesap açılması reddedilmeli
