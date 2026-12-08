# Özellik: Aylık faiz hesaplama (Gereksinimler §5.8, R-8.1 ... R-8.5)
# Formül: aylık_faiz = (bakiye x yıllık_oran) / 12, kuruşa yuvarlanır. STANDARD %3, PREMIUM %5.
# Adım tanımları: src/test/java/tr/edu/sakarya/bil002/bdd/FaizAdimlari.java
# @hata etiketli senaryo kasıtlı bir hatayı yakalar; CI'da ayrı çalıştırılır ve kırmızı olması beklenir.

Feature: Aylık Faiz Hesaplama
  Banka müşterisi olarak hesabıma her ay doğru tutarda faiz yatırılmasını istiyorum.

  # R-8.2, R-8.3, R-8.4: Tam bölünen bakiyelerde faiz hesabı (kuruş problemi olmayan örnekler).
  Scenario Outline: Tam bölünen bakiyelerde aylık faiz doğru hesaplanır
    Given bakiyesi <bakiye> TL olan <tur> bir hesap var
    When aylık faiz hesaplanır
    Then faiz sonrası bakiye <yeniBakiye> TL olmalı

    Examples:
      | tur      | bakiye | yeniBakiye |
      | STANDARD | 12000  | 12030      |
      | PREMIUM  | 12000  | 12050      |
      | STANDARD | 0      | 0          |

  # R-8.5: Faiz uygulanınca işlem geçmişine INTEREST / SUCCESS kaydı eklenir.
  Scenario: Uygulanan faiz işlem geçmişine yazılır
    Given bakiyesi 12000 TL olan STANDARD bir hesap var
    When aylık faiz hesaplanır
    Then faiz kaydı işlem geçmişinde görünmeli

  # R-8.1: Dondurulmuş hesaba faiz uygulanmaz.
  Scenario: Dondurulmuş hesaba faiz uygulanmaz
    Given bakiyesi 1000 TL olan STANDARD bir hesap var
    And faiz hesabı dondurulmuş
    When aylık faiz hesaplanmaya çalışılır
    Then faiz uygulaması reddedilmeli
    And faiz sonrası bakiye 1000 TL olmalı

  # R-8.1: Kapalı hesaba faiz uygulanmaz.
  Scenario: Kapalı hesaba faiz uygulanmaz
    Given bakiyesi 0 TL olan STANDARD bir hesap var
    And faiz hesabı kapatılmış
    When aylık faiz hesaplanmaya çalışılır
    Then faiz uygulaması reddedilmeli

  # R-8.3: Faiz kuruşa yuvarlanır (yarım yukarı). Gereksinimler §5.8 örnek tablosundaki değerler.
  # KASITLI HATA (H-10): uygulama tamsayı bölmesi yaptığı için kuruşları kesiyor.
  @hata
  Scenario Outline: Kuruşlu faiz tutarları doğru hesaplanır ve yuvarlanır
    Given bakiyesi <bakiye> TL olan <tur> bir hesap var
    When aylık faiz hesaplanır
    Then faiz sonrası bakiye <yeniBakiye> TL olmalı

    Examples:
      | tur      | bakiye  | yeniBakiye |
      | STANDARD | 1000    | 1002.50    |
      | PREMIUM  | 1000    | 1004.17    |
      | PREMIUM  | 2500.50 | 2510.92    |
