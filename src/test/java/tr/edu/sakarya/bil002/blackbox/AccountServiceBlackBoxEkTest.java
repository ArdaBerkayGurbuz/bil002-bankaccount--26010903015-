package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Kara kutu testlerinin devamı (EP-08 ... EP-22, BVA-08 ... BVA-20, ST-08 ... ST-11, DT-06 ... DT-11).
 *
 * Amaç: AccountServiceBlackBoxTest dosyasında kalan boşlukları kapatmak:
 *  - Gereksinimler §4.2 durum geçiş tablosundaki 11 satırın tamamı,
 *  - Limit kuralları için karar tablosu (hesap türü x tutar),
 *  - Hesap açma (createAccount) için denklik sınıfları,
 *  - PREMIUM yatırma ve STANDARD günlük çekim sınır değerleri.
 *
 * Bu testler yalnızca GEREKSINIMLER.md'ye bakılarak yazılmıştır (kaynak koda bakılmadan tasarlanan kara kutu).
 * Her test kendi yeni hesabını açar; hiçbir test başka testin verisine güvenmez.
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
class AccountServiceBlackBoxEkTest {

    // Spring, test edilen servisi buraya otomatik bağlar.
    @Autowired
    private AccountService accountService;

    // ============ EP: Hesap açma (createAccount) için geçerli / geçersiz denklik sınıfları ============

    // EP-08 | R-1.1: ownerName = null geçersiz sınıftır, reddedilmeli.
    @Test
    void createAccount_nullAd_reddedilmeli() {
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount(null, "STANDARD", 100.0));
    }

    // EP-09 | R-1.1: ownerName = "" (boş) geçersiz sınıftır, reddedilmeli.
    @Test
    void createAccount_bosAd_reddedilmeli() {
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("", "STANDARD", 100.0));
    }

    // EP-10 | R-1.1: Yalnızca boşluklardan oluşan ad geçersiz sınıftır, reddedilmeli.
    @Test
    void createAccount_yalnizcaBosluklardanOlusanAd_reddedilmeli() {
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("     ", "STANDARD", 100.0));
    }

    // EP-11 | R-1.2: Tanımsız hesap türü (GOLD) geçersiz sınıftır, reddedilmeli.
    @Test
    void createAccount_tanimsizHesapTuru_reddedilmeli() {
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("Ali", "GOLD", 100.0));
    }

    // EP-12 | R-1.2: Küçük harfli tür ("standard") birebir eşleşmediği için reddedilmeli.
    @Test
    void createAccount_kucukHarfliHesapTuru_reddedilmeli() {
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("Ali", "standard", 100.0));
    }

    // EP-13 | R-1.2: accountType = null reddedilmeli.
    @Test
    void createAccount_nullHesapTuru_reddedilmeli() {
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("Ali", null, 100.0));
    }

    // EP-14 | R-1.4, R-1.6, R-1.7: Başlangıç bakiyesi 0 geçerlidir; hesap ACTIVE açılır ve işlem kaydı oluşmaz.
    @Test
    void createAccount_sifirBaslangicBakiyesi_aktifVeKayitsiz() {
        Account hesap = accountService.createAccount("Ali", "STANDARD", 0.0);
        assertEquals(0.0, hesap.getBalance(), 0.001);
        assertEquals(AccountStatus.ACTIVE, hesap.getStatus());
        assertTrue(accountService.getTransactionHistory(hesap.getAccountNumber()).isEmpty(),
                "Hesap açılışında işlem kaydı oluşmamalı (R-1.7)");
    }

    // EP-15 | R-1.5: Hesap numarası 10 haneli, yalnızca rakam ve ilk hane 0 olmamalı.
    @Test
    void createAccount_hesapNumarasiFormati_gecerliOlmali() {
        Account hesap = accountService.createAccount("Veli", "PREMIUM", 10.0);
        assertNotNull(hesap.getAccountNumber());
        assertTrue(hesap.getAccountNumber().matches("[1-9][0-9]{9}"),
                "Hesap numarası 10 haneli olmalı ve 0 ile başlamamalı: " + hesap.getAccountNumber());
    }

    // EP-16 | R-2.1: Olmayan hesaba para yatırma "hesap bulunamadı" hatası vermeli.
    @Test
    void deposit_olmayanHesap_bulunamadiHatasi() {
        assertThrows(AccountNotFoundException.class, () -> accountService.deposit("0000000000", 100.0));
    }

    // EP-17 | R-3.2, G-4: Negatif tutarla çekim reddedilmeli ve bakiye değişmemeli.
    @Test
    void withdraw_negatifTutar_reddedilmeli() {
        Account hesap = accountService.createAccount("Ece", "STANDARD", 300.0);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), -20.0));
        assertEquals(300.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    // EP-18 | R-3.3: CLOSED (kapalı) hesaptan çekim, durum hatasıyla reddedilmeli.
    // KASITLI HATA (H-03): withdraw hesap durumunu hiç kontrol etmiyor -> @Tag("hata")
    @Tag("hata")
    @Test
    void withdraw_kapaliHesap_durumHatasiVermeli() {
        Account hesap = accountService.createAccount("Ece", "STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 100.0));
    }

    // EP-19 | R-4.2: Hedef hesap yoksa transfer "hesap bulunamadı" ile reddedilmeli.
    @Test
    void transfer_olmayanHedefHesap_bulunamadiHatasi() {
        Account kaynak = accountService.createAccount("Kaynak", "STANDARD", 500.0);
        assertThrows(AccountNotFoundException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), "0000000000", 50.0));
        assertEquals(500.0, accountService.getAccount(kaynak.getAccountNumber()).getBalance(), 0.001);
    }

    // EP-20 | R-4.1: Sıfır tutarlı transfer geçersiz sınıftır, reddedilmeli.
    @Test
    void transfer_sifirTutar_reddedilmeli() {
        Account kaynak = accountService.createAccount("Kaynak", "STANDARD", 500.0);
        Account hedef = accountService.createAccount("Hedef", "STANDARD", 0.0);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 0.0));
    }

    // EP-21 | R-8.1: CLOSED hesaba faiz uygulanmaz (reddedilir).
    @Test
    void calculateInterest_kapaliHesap_reddedilmeli() {
        Account hesap = accountService.createAccount("Kapali", "STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.calculateInterest(hesap.getAccountNumber()));
    }

    // EP-22 | R-9.4: Hesap durumu (FROZEN) işlem geçmişi sorgulamayı engellemez.
    @Test
    void getTransactionHistory_dondurulmusHesap_sorgulanabilmeli() {
        Account hesap = accountService.createAccount("Gecmis", "STANDARD", 100.0);
        accountService.deposit(hesap.getAccountNumber(), 50.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        assertEquals(1, accountService.getTransactionHistory(hesap.getAccountNumber()).size());
    }

    // ============ BVA: Sınır değer analizi (sınırın altı / sınır / üstü) ============

    // BVA-08 | Bölüm 3, R-2.4: PREMIUM için tam 50.000,00 TL yatırma kabul edilmeli (sınır dahil).
    @Test
    void deposit_premiumMaksimum_50000TL() {
        Account hesap = accountService.createAccount("Premium", "PREMIUM", 0.0);
        Account guncel = accountService.deposit(hesap.getAccountNumber(), 50_000.00);
        assertEquals(50_000.00, guncel.getBalance(), 0.001);
    }

    // BVA-09 | Bölüm 3, R-2.4: PREMIUM için 50.000,01 TL yatırma reddedilmeli (sınırın 1 kuruş üstü).
    @Test
    void deposit_premiumMaksimumuAsan_50001TL() {
        Account hesap = accountService.createAccount("Premium", "PREMIUM", 0.0);
        assertThrows(LimitExceededException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 50_000.01));
        assertEquals(0.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    // BVA-10 | Bölüm 3, R-2.4: STANDARD için 9.999,99 TL (sınırın 1 kuruş altı) kabul edilmeli.
    @Test
    void deposit_standartSinirinAltinda_9999_99TL() {
        Account hesap = accountService.createAccount("Standart", "STANDARD", 0.0);
        Account guncel = accountService.deposit(hesap.getAccountNumber(), 9_999.99);
        assertEquals(9_999.99, guncel.getBalance(), 0.001);
    }

    // BVA-11 | R-3.2: 0 TL çekim sınırı reddedilmeli.
    @Test
    void withdraw_sifirTL_reddedilmeli() {
        Account hesap = accountService.createAccount("Cekim", "STANDARD", 100.0);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 0.0));
    }

    // BVA-12 | G-1, R-3.2: Minimum geçerli çekim (0,01 TL) kabul edilmeli.
    @Test
    void withdraw_birKurus_minimumGecerli() {
        Account hesap = accountService.createAccount("Cekim", "STANDARD", 100.0);
        Account guncel = accountService.withdraw(hesap.getAccountNumber(), 0.01);
        assertEquals(99.99, guncel.getBalance(), 0.001);
    }

    // BVA-13 | Bölüm 3, R-3.5: STANDARD günlük limit tam 5.000,00 TL kabul edilmeli (sınır dahil).
    @Test
    void withdraw_standartGunlukLimitTamSinir_5000TL() {
        Account hesap = accountService.createAccount("Standart", "STANDARD", 10_000.0);
        Account guncel = accountService.withdraw(hesap.getAccountNumber(), 5_000.00);
        assertEquals(5_000.00, guncel.getBalance(), 0.001);
    }

    // BVA-14 | Bölüm 3, R-3.5: STANDARD için 5.000,01 TL çekim reddedilmeli (limitin 1 kuruş üstü).
    @Test
    void withdraw_standartGunlukLimiteAsan_5000_01TL() {
        Account hesap = accountService.createAccount("Standart", "STANDARD", 10_000.0);
        assertThrows(LimitExceededException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 5_000.01));
        assertEquals(10_000.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    // BVA-15 | Bölüm 3, R-3.5: PREMIUM için 20.000,01 TL çekim reddedilmeli (limitin 1 kuruş üstü).
    @Test
    void withdraw_premiumGunlukLimiteAsan_20000_01TL() {
        Account hesap = accountService.createAccount("Premium", "PREMIUM", 30_000.0);
        assertThrows(LimitExceededException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 20_000.01));
        assertEquals(30_000.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    // BVA-16 | R-4.5: Kaynak bakiyenin tamamı transfer edilebilmeli (sınır dahil).
    @Test
    void transfer_tamBakiye_basarili() {
        Account kaynak = accountService.createAccount("Kaynak", "STANDARD", 500.0);
        Account hedef = accountService.createAccount("Hedef", "STANDARD", 0.0);
        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 500.0);
        assertEquals(0.0, accountService.getAccount(kaynak.getAccountNumber()).getBalance(), 0.001);
        assertEquals(500.0, accountService.getAccount(hedef.getAccountNumber()).getBalance(), 0.001);
    }

    // BVA-17 | R-4.5: Kaynak bakiye + 0,01 TL transfer reddedilmeli.
    @Test
    void transfer_bakiyeVeBirKurus_reddedilmeli() {
        Account kaynak = accountService.createAccount("Kaynak", "STANDARD", 500.0);
        Account hedef = accountService.createAccount("Hedef", "STANDARD", 0.0);
        assertThrows(InsufficientBalanceException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 500.01));
    }

    // BVA-18 | G-1, R-4.1: Minimum geçerli transfer (0,01 TL) kabul edilmeli.
    @Test
    void transfer_birKurus_minimumGecerli() {
        Account kaynak = accountService.createAccount("Kaynak", "STANDARD", 10.0);
        Account hedef = accountService.createAccount("Hedef", "STANDARD", 0.0);
        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 0.01);
        assertEquals(0.01, accountService.getAccount(hedef.getAccountNumber()).getBalance(), 0.001);
    }

    // BVA-19 | R-1.4: Başlangıç bakiyesi -0,01 TL (sıfırın hemen altı) reddedilmeli.
    // KASITLI HATA (H-02): createAccount negatif başlangıç bakiyesini reddetmiyor -> @Tag("hata")
    @Tag("hata")
    @Test
    void createAccount_eksiBirKurusBaslangicBakiyesi_reddedilmeli() {
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("Sinir", "STANDARD", -0.01));
    }

    // BVA-20 | R-7.2: Bakiye 0,01 TL iken (sıfırın hemen üstü) hesap kapatılamaz.
    // KASITLI HATA (H-07): closeAccount bakiye kontrolü yapmıyor -> @Tag("hata")
    @Tag("hata")
    @Test
    void closeAccount_birKurusBakiyeli_reddedilmeli() {
        Account hesap = accountService.createAccount("Sinir", "STANDARD", 0.01);
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.closeAccount(hesap.getAccountNumber()));
    }

    // ============ ST: Durum geçişi — §4.2 tablosunda daha önce test edilmeyen satırlar ============

    // ST-08 | §4.2: ACTIVE + unfreezeAccount -> reddedilir, durum ACTIVE kalır (R-6.1, G-4).
    @Test
    void hesap_aktifHesapCozmeyiDeneme_reddedilmeli() {
        Account hesap = accountService.createAccount("Durum", "STANDARD", 100.0);
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.unfreezeAccount(hesap.getAccountNumber()));
        assertEquals(AccountStatus.ACTIVE, accountService.getAccount(hesap.getAccountNumber()).getStatus());
    }

    // ST-09 | §4.2: FROZEN + closeAccount (bakiye != 0) -> reddedilir, durum FROZEN kalır (R-7.2).
    // KASITLI HATA (H-07): closeAccount bakiye kontrolü yapmıyor -> @Tag("hata")
    @Tag("hata")
    @Test
    void hesap_dondurulmusBakiyeliHesapKapatma_reddedilmeli() {
        Account hesap = accountService.createAccount("Durum", "STANDARD", 100.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.closeAccount(hesap.getAccountNumber()));
        assertEquals(AccountStatus.FROZEN, accountService.getAccount(hesap.getAccountNumber()).getStatus());
    }

    // ST-10 | §4.2: CLOSED + freezeAccount -> reddedilir, durum CLOSED kalır.
    @Test
    void hesap_kapaliHesapDondurma_reddedilmeli() {
        Account hesap = accountService.createAccount("Durum", "STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.freezeAccount(hesap.getAccountNumber()));
        assertEquals(AccountStatus.CLOSED, accountService.getAccount(hesap.getAccountNumber()).getStatus());
    }

    // ST-11 | §4.2: CLOSED + closeAccount -> reddedilir (zaten kapalı), durum CLOSED kalır.
    @Test
    void hesap_kapaliHesabiTekrarKapatma_reddedilmeli() {
        Account hesap = accountService.createAccount("Durum", "STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.closeAccount(hesap.getAccountNumber()));
        assertEquals(AccountStatus.CLOSED, accountService.getAccount(hesap.getAccountNumber()).getStatus());
    }

    // ============ DT: Karar tablosu — limit kuralları (hesap türü x tutar) ve transfer eklemeleri ============

    // DT-06 | Bölüm 3: PREMIUM + 10.000,01 TL yatırma KABUL edilir (STANDARD'da reddedilen tutar; tür etkisi).
    @Test
    void limitTablosu_premiumIcinStandartLimitiAsanYatirma_kabulEdilmeli() {
        Account hesap = accountService.createAccount("Premium", "PREMIUM", 0.0);
        Account guncel = accountService.deposit(hesap.getAccountNumber(), 10_000.01);
        assertEquals(10_000.01, guncel.getBalance(), 0.001);
    }

    // DT-07 | Bölüm 3: PREMIUM + 6.000 TL çekim KABUL edilir (STANDARD'da reddedilen tutar; tür etkisi).
    @Test
    void limitTablosu_premiumIcinStandartLimitiAsanCekim_kabulEdilmeli() {
        Account hesap = accountService.createAccount("Premium", "PREMIUM", 10_000.0);
        Account guncel = accountService.withdraw(hesap.getAccountNumber(), 6_000.0);
        assertEquals(4_000.0, guncel.getBalance(), 0.001);
    }

    // DT-08 | R-4.3: Kaynak CLOSED + hedef ACTIVE -> transfer reddedilmeli.
    @Test
    void transfer_kaynakKapali_reddedilmeli() {
        Account kaynak = accountService.createAccount("Kaynak", "STANDARD", 0.0);
        Account hedef = accountService.createAccount("Hedef", "STANDARD", 100.0);
        accountService.closeAccount(kaynak.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 10.0));
    }

    // DT-09 | R-4.3: Kaynak ACTIVE + hedef CLOSED -> transfer reddedilmeli.
    // KASITLI HATA (H-08): transfer hedef hesabın durumunu kontrol etmiyor -> @Tag("hata")
    @Tag("hata")
    @Test
    void transfer_hedefKapali_reddedilmeli() {
        Account kaynak = accountService.createAccount("Kaynak", "STANDARD", 500.0);
        Account hedef = accountService.createAccount("Hedef", "STANDARD", 0.0);
        accountService.closeAccount(hedef.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 100.0));
    }

    // DT-10 | G-4, G-5: Hedefi FROZEN olan reddedilmiş transferde kaynak bakiye değişmemeli (para kaybolmamalı).
    // KASITLI HATA (H-08): hedef kontrolü olmadığı için işlem gerçekleşiyor, para dondurulmuş hesaba gidiyor.
    @Tag("hata")
    @Test
    void transfer_hedefDondurulmus_bakiyelerDegismemeli() {
        Account kaynak = accountService.createAccount("Kaynak", "STANDARD", 500.0);
        Account hedef = accountService.createAccount("Hedef", "STANDARD", 50.0);
        accountService.freezeAccount(hedef.getAccountNumber());
        try {
            accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 100.0);
        } catch (InvalidAccountStateException beklenenHata) {
            // Gereksinime uygun davranış: işlem reddedilir; aşağıdaki doğrulamalar bakiyeleri kontrol eder.
        }
        assertEquals(500.0, accountService.getAccount(kaynak.getAccountNumber()).getBalance(), 0.001);
        assertEquals(50.0, accountService.getAccount(hedef.getAccountNumber()).getBalance(), 0.001);
    }

    // DT-11 | R-4.2: Kaynak hesap yoksa transfer "hesap bulunamadı" ile reddedilmeli.
    @Test
    void transfer_olmayanKaynakHesap_bulunamadiHatasi() {
        Account hedef = accountService.createAccount("Hedef", "STANDARD", 100.0);
        assertThrows(AccountNotFoundException.class,
                () -> accountService.transfer("0000000000", hedef.getAccountNumber(), 10.0));
    }
}
