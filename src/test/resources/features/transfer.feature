# Özellik: Hesaplar arası transfer (Gereksinimler §5.4, R-4.1 ... R-4.8, G-4, G-5)
# Adım tanımları: src/test/java/tr/edu/sakarya/bil002/bdd/TransferAdimlari.java
# @hata etiketli senaryolar kasıtlı hataları yakalar; CI'da ayrı çalıştırılır ve kırmızı olması beklenir.

Feature: Hesaplar Arası Transfer
  Banka müşterisi olarak başka bir hesaba para göndermek istiyorum,
  ancak yalnızca iki hesap da aktifse ve bakiyem yeterliyse işlem yapılmalı.

  # R-4.6: Kaynaktan tutar düşülür, hedefe eklenir.
  Scenario: İki aktif hesap arasında transfer yapılır
    Given gönderen hesapta 1000 TL ve alıcı hesapta 200 TL var
    When gönderenden alıcıya 400 TL transfer edilir
    Then gönderen hesapta 600 TL kalmalı
    And alıcı hesapta 600 TL olmalı

  # R-4.5: Bakiyenin tamamı transfer edilebilir (sınır değer).
  Scenario: Gönderenin bakiyesinin tamamı transfer edilebilir
    Given gönderen hesapta 500 TL ve alıcı hesapta 0 TL var
    When gönderenden alıcıya 500 TL transfer edilir
    Then gönderen hesapta 0 TL kalmalı
    And alıcı hesapta 500 TL olmalı

  # Veri güdümlü: toplam para transferle değişmemeli (para yaratılmaz / kaybolmaz).
  Scenario Outline: Transferde iki hesabın toplam bakiyesi korunur
    Given gönderen hesapta <gonderen> TL ve alıcı hesapta <alici> TL var
    When gönderenden alıcıya <tutar> TL transfer edilir
    Then iki hesabın toplam bakiyesi <toplam> TL olmalı

    Examples:
      | gonderen | alici | tutar | toplam |
      | 1000     | 200   | 400   | 1200   |
      | 500      | 0     | 0.01  | 500    |
      | 250      | 250   | 250   | 500    |

  # R-4.5, G-4, G-5: Yetersiz bakiyede transfer reddedilir, iki bakiye de değişmez.
  Scenario: Yetersiz bakiyeyle transfer reddedilir
    Given gönderen hesapta 100 TL ve alıcı hesapta 200 TL var
    When gönderenden alıcıya 150 TL transfer edilmeye çalışılır
    Then transfer reddedilmeli
    And gönderen hesapta 100 TL kalmalı
    And alıcı hesapta 200 TL olmalı

  # R-4.3: Kaynak hesap dondurulmuşsa transfer reddedilir.
  Scenario: Kaynak hesap dondurulmuşsa transfer reddedilir
    Given gönderen hesapta 1000 TL ve alıcı hesapta 200 TL var
    And gönderen hesap dondurulmuş
    When gönderenden alıcıya 100 TL transfer edilmeye çalışılır
    Then transfer reddedilmeli
    And gönderen hesapta 1000 TL kalmalı

  # R-4.1: Sıfır tutarlı transfer reddedilir.
  Scenario: Sıfır tutarlı transfer reddedilir
    Given gönderen hesapta 1000 TL ve alıcı hesapta 200 TL var
    When gönderenden alıcıya 0 TL transfer edilmeye çalışılır
    Then transfer reddedilmeli

  # R-4.3: Hedef hesap dondurulmuşsa transfer reddedilmeli ve para gönderenden çıkmamalı.
  # KASITLI HATA (H-08): uygulama hedef hesabın durumunu kontrol etmiyor.
  @hata
  Scenario: Hedef hesap dondurulmuşsa transfer reddedilir
    Given gönderen hesapta 1000 TL ve alıcı hesapta 200 TL var
    And alıcı hesap dondurulmuş
    When gönderenden alıcıya 100 TL transfer edilmeye çalışılır
    Then transfer reddedilmeli
    And gönderen hesapta 1000 TL kalmalı

  # R-4.4: Aynı hesaba transfer reddedilir.
  # KASITLI HATA (H-09): uygulama fromAccount == toAccount kontrolü yapmıyor.
  @hata
  Scenario: Aynı hesaba transfer reddedilir
    Given gönderen hesapta 1000 TL ve alıcı hesapta 200 TL var
    When gönderen hesaptan aynı hesaba 100 TL transfer edilmeye çalışılır
    Then transfer reddedilmeli
