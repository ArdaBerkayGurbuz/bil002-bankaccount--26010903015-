# Özellik: Hesap durumları ve geçişler (Gereksinimler §4.1, §4.2, R-5.x, R-6.x, R-7.x)
# Adım tanımları: src/test/java/tr/edu/sakarya/bil002/bdd/HesapDurumuAdimlari.java
# @hata etiketli senaryolar kasıtlı hataları yakalar; CI'da ayrı çalıştırılır ve kırmızı olması beklenir.

Feature: Hesap Durumu Yönetimi
  Banka görevlisi olarak hesapları dondurmak, dondurmayı kaldırmak ve kapatmak istiyorum,
  ancak kapalı hesap tekrar açılamamalı ve bakiyesi olan hesap kapatılamamalı.

  # R-5.1, R-5.2: ACTIVE hesap dondurulur, bakiye değişmez.
  Scenario: Aktif hesap dondurulur
    Given ACTIVE durumda ve bakiyesi 300 TL olan bir hesap var
    When hesap dondurulur
    Then hesabın durumu FROZEN olmalı
    And hesabın bakiyesi 300 TL olarak korunmalı

  # R-6.1, R-6.2: FROZEN hesabın dondurması kaldırılır, bakiye değişmez.
  Scenario: Dondurulmuş hesabın dondurması kaldırılır
    Given FROZEN durumda ve bakiyesi 300 TL olan bir hesap var
    When hesabın dondurması kaldırılır
    Then hesabın durumu ACTIVE olmalı
    And hesabın bakiyesi 300 TL olarak korunmalı

  # R-7.1, R-7.2, R-7.3: Bakiyesi 0 olan ACTIVE veya FROZEN hesap kapatılabilir.
  Scenario Outline: Bakiyesi sıfır olan hesap kapatılır
    Given <durum> durumda ve bakiyesi 0 TL olan bir hesap var
    When hesap kapatılır
    Then hesabın durumu CLOSED olmalı

    Examples:
      | durum  |
      | ACTIVE |
      | FROZEN |

  # §4.2 geçersiz geçişler: reddedilir ve durum değişmez (G-4).
  # R-7.4: CLOSED son durumdur, hiçbir yolla tekrar açılamaz.
  Scenario Outline: Geçersiz durum geçişleri reddedilir
    Given <durum> durumda ve bakiyesi 0 TL olan bir hesap var
    When hesap üzerinde "<islem>" işlemi denenir
    Then durum değişikliği reddedilmeli
    And hesabın durumu <durum> olmalı

    Examples:
      | durum  | islem  |
      | ACTIVE | çöz    |
      | CLOSED | dondur |
      | CLOSED | çöz    |
      | CLOSED | kapat  |

  # R-5.1: Zaten dondurulmuş hesap tekrar dondurulamaz.
  # KASITLI HATA (H-06): uygulama FROZEN hesabın tekrar dondurulmasına izin veriyor.
  @hata
  Scenario: Zaten dondurulmuş hesap tekrar dondurulamaz
    Given FROZEN durumda ve bakiyesi 100 TL olan bir hesap var
    When hesap üzerinde "dondur" işlemi denenir
    Then durum değişikliği reddedilmeli

  # R-7.2: Bakiyesi olan hesap kapatılamaz (müşterinin parası kaybolmamalı).
  # KASITLI HATA (H-07): uygulama bakiye kontrolü yapmadan hesabı kapatıyor.
  @hata
  Scenario Outline: Bakiyesi olan hesap kapatılamaz
    Given <durum> durumda ve bakiyesi 250 TL olan bir hesap var
    When hesap üzerinde "kapat" işlemi denenir
    Then durum değişikliği reddedilmeli
    And hesabın durumu <durum> olmalı

    Examples:
      | durum  |
      | ACTIVE |
      | FROZEN |
