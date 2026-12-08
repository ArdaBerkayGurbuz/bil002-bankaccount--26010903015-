package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Kara kutu testleri: yalnızca GEREKSINIMLER.md belgesine göre tasarlanmıştır.
 * Her test kendi yeni hesabını açar (test izolasyonu için).
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
class AccountServiceBlackBoxTest {

    // Spring Boot, AccountService nesnesini otomatik oluşturup buraya bağlar.
    @Autowired
    private AccountService accountService;

    // ===================== EP TESTLERİ — Denklik Sınıfı Bölümleme =====================

    // EP-01 | R-2.5: Geçerli denklik sınıfı (pozitif tutar) bakiyeye eklenmeli.
    @Test
    void deposit_gecerliMiktar_basarili() {
        Account hesap = accountService.createAccount("Ali Yılmaz", "STANDARD", 100.0);
        Account guncel = accountService.deposit(hesap.getAccountNumber(), 250.0);
        assertEquals(350.0, guncel.getBalance(), 0.001);
    }

    // EP-02 | R-2.2: 0 TL geçersiz sınıftır, reddedilmeli.
    // KASITLI HATA (H-01): Uygulama 0 TL yatırmaya izin veriyor -> @Tag("hata")
    @Tag("hata")
    @Test
    void deposit_sifirMiktar_reddedilmeli() {
        Account hesap = accountService.createAccount("Ali Yılmaz", "STANDARD", 100.0);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 0.0));
    }

    // EP-03 | R-2.2: Negatif tutar geçersiz sınıftır, reddedilmeli ve bakiye değişmemeli (G-4).
    @Test
    void deposit_negatifMiktar_reddedilmeli() {
        Account hesap = accountService.createAccount("Ali Yılmaz", "STANDARD", 100.0);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), -50.0));
        assertEquals(100.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);
    }

    // EP-04 | R-2.3: FROZEN (dondurulmuş) hesaba para yatırma reddedilmeli.
    @Test
    void deposit_dondurulmusHesap_reddedilmeli() {
        Account hesap = accountService.createAccount("Ayşe Kaya", "STANDARD", 200.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 100.0));
    }

    // EP-05 | R-2.3: CLOSED (kapalı) hesaba para yatırma reddedilmeli.
    @Test
    void deposit_kapaliHesap_reddedilmeli() {
        Account hesap = accountService.createAccount("Ayşe Kaya", "STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 100.0));
    }

    // EP-06 | R-1.4: Negatif başlangıç bakiyesi ile hesap açma reddedilmeli.
    // KASITLI HATA (H-02): Uygulama negatif başlangıç bakiyesini reddetmiyor -> @Tag("hata")
    @Tag("hata")
    @Test
    void createAccount_negatifBaslangicBakiyesi_reddedilmeli() {
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("Mehmet Demir", "STANDARD", -100.0));
    }

    // EP-07 | R-3.3: FROZEN hesaptan para çekme reddedilmeli.
    // KASITLI HATA (H-03): Uygulama withdraw içinde hesap durumunu kontrol etmiyor -> @Tag("hata")
    @Tag("hata")
    @Test
    void withdraw_dondurulmusHesap_reddedilmeli() {
        Account hesap = accountService.createAccount("Zeynep Ak", "STANDARD", 500.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 100.0));
    }

    // ===================== BVA TESTLERİ — Sınır Değer Analizi =====================

    // BVA-01 | R-2.2: Alt sınır dışı (0.00 TL) reddedilmeli.
    // KASITLI HATA (H-01): 0 TL sınırı reddedilmiyor -> @Tag("hata")
    @Tag("hata")
    @Test
    void deposit_sifirTL_sinirDegeri() {
        Account hesap = accountService.createAccount("Can Öz", "STANDARD", 100.0);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 0.0));
    }

    // BVA-02 | G-1, R-2.2: Minimum geçerli sınır (1 kuruş = 0.01 TL) kabul edilmeli.
    @Test
    void deposit_birKurus_minimumGecerli() {
        Account hesap = accountService.createAccount("Can Öz", "STANDARD", 100.0);
        Account guncel = accountService.deposit(hesap.getAccountNumber(), 0.01);
        assertEquals(100.01, guncel.getBalance(), 0.001);
    }

    // BVA-03 | Bölüm 3, R-2.4: STANDARD üst sınır tam 10.000,00 TL kabul edilmeli (dahil).
    @Test
    void deposit_standartMaksimum_10000TL() {
        Account hesap = accountService.createAccount("Can Öz", "STANDARD", 0.0);
        Account guncel = accountService.deposit(hesap.getAccountNumber(), 10_000.00);
        assertEquals(10_000.00, guncel.getBalance(), 0.001);
    }

    // BVA-04 | Bölüm 3, R-2.4: STANDARD üst sınır + 1 kuruş (10.000,01 TL) reddedilmeli.
    @Test
    void deposit_standartMaksimumuAsan_10001TL() {
        Account hesap = accountService.createAccount("Can Öz", "STANDARD", 0.0);
        assertThrows(LimitExceededException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 10_000.01));
    }

    // BVA-05 | R-3.4: Tam bakiye çekimi sınır değeri (bakiye 0 olabilir) kabul edilmeli.
    // KASITLI HATA (H-04): Uygulama amount >= balance dediği için tam bakiyeyi reddediyor -> @Tag("hata")
    @Tag("hata")
    @Test
    void withdraw_tamBakiye_cekilebilmeli() {
        Account hesap = accountService.createAccount("Ece Su", "STANDARD", 500.0);
        Account guncel = accountService.withdraw(hesap.getAccountNumber(), 500.0);
        assertEquals(0.0, guncel.getBalance(), 0.001);
    }

    // BVA-06 | R-3.4: Bakiye + 1 kuruş (500.01 TL) çekimi reddedilmeli.
    @Test
    void withdraw_bakiyedenFazla_reddedilmeli() {
        Account hesap = accountService.createAccount("Ece Su", "STANDARD", 500.0);
        assertThrows(InsufficientBalanceException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 500.01));
    }

    // BVA-07 | Bölüm 3, R-3.5: PREMIUM günlük çekim üst sınırı tam 20.000,00 TL kabul edilmeli.
    // KASITLI HATA (H-05): Uygulama PREMIUM limitte >= kullandığı için tam 20.000 TL'yi reddediyor -> @Tag("hata")
    @Tag("hata")
    @Test
    void withdraw_premiumGunlukLimitTamSinir_20000TL() {
        Account hesap = accountService.createAccount("Deniz Aydın", "PREMIUM", 25_000.0);
        Account guncel = accountService.withdraw(hesap.getAccountNumber(), 20_000.0);
        assertEquals(5_000.0, guncel.getBalance(), 0.001);
    }

    // ===================== DURUM GEÇİŞ TESTLERİ (Gereksinimler §4.2) =====================

    // ST-01 | R-5.1, R-5.2: ACTIVE -> FROZEN geçişi başarılı ve bakiye korunmalı.
    @Test
    void hesap_aktiftenDonduruldu() {
        Account hesap = accountService.createAccount("Veli Koç", "STANDARD", 300.0);
        Account guncel = accountService.freezeAccount(hesap.getAccountNumber());
        assertEquals(AccountStatus.FROZEN, guncel.getStatus());
        assertEquals(300.0, guncel.getBalance(), 0.001);
    }

    // ST-02 | R-6.1, R-6.2: FROZEN -> ACTIVE geçişi başarılı ve bakiye korunmalı.
    @Test
    void hesap_donduruldutanAktife() {
        Account hesap = accountService.createAccount("Veli Koç", "STANDARD", 300.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        Account guncel = accountService.unfreezeAccount(hesap.getAccountNumber());
        assertEquals(AccountStatus.ACTIVE, guncel.getStatus());
        assertEquals(300.0, guncel.getBalance(), 0.001);
    }

    // ST-03 | R-7.1, R-7.2, R-7.3: Bakiye 0 iken ACTIVE -> CLOSED geçişi başarılı olmalı.
    @Test
    void hesap_aktiftenKapali() {
        Account hesap = accountService.createAccount("Veli Koç", "STANDARD", 0.0);
        Account guncel = accountService.closeAccount(hesap.getAccountNumber());
        assertEquals(AccountStatus.CLOSED, guncel.getStatus());
    }

    // ST-04 | R-6.1, R-7.4: CLOSED son durumdur, unfreeze ile tekrar açılamaz.
    @Test
    void hesap_kapaliHesapYenidenAcilamaz() {
        Account hesap = accountService.createAccount("Veli Koç", "STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.unfreezeAccount(hesap.getAccountNumber()));
    }

    // ST-05 | R-7.1, R-7.2: Bakiye 0 iken FROZEN -> CLOSED geçişi başarılı olmalı.
    @Test
    void hesap_dondurulmusHesapKapatma_bakiyeSifirsa() {
        Account hesap = accountService.createAccount("Veli Koç", "STANDARD", 0.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        Account guncel = accountService.closeAccount(hesap.getAccountNumber());
        assertEquals(AccountStatus.CLOSED, guncel.getStatus());
    }

    // ST-06 | R-5.1: Zaten FROZEN olan hesabı tekrar dondurma reddedilmeli.
    // KASITLI HATA (H-06): Uygulama FROZEN hesabı tekrar dondurmaya izin veriyor -> @Tag("hata")
    @Tag("hata")
    @Test
    void hesap_zatenDondurulmusTekrarDondurma_reddedilmeli() {
        Account hesap = accountService.createAccount("Veli Koç", "STANDARD", 100.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.freezeAccount(hesap.getAccountNumber()));
    }

    // ST-07 | R-7.2: Bakiyesi 0 olmayan (bakiyeli) hesap kapatılamaz.
    // KASITLI HATA (H-07): Uygulama bakiye kontrolü yapmadan hesabı kapatıyor -> @Tag("hata")
    @Tag("hata")
    @Test
    void hesap_bakiyeliHesapKapatma_reddedilmeli() {
        Account hesap = accountService.createAccount("Veli Koç", "STANDARD", 250.0);
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.closeAccount(hesap.getAccountNumber()));
    }

    // ===================== KARAR TABLOSU — Transfer ve Limit Kuralları =====================

    // DT-01 | R-4.3, R-4.6: Kaynak ACTIVE + Hedef ACTIVE + Bakiye yeterli -> Transfer başarılı.
    @Test
    void transfer_ikisiDeAktif_basarili() {
        Account kaynak = accountService.createAccount("Ahmet", "STANDARD", 1000.0);
        Account hedef = accountService.createAccount("Mehmet", "STANDARD", 200.0);
        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 400.0);

        assertEquals(600.0, accountService.getAccount(kaynak.getAccountNumber()).getBalance(), 0.001);
        assertEquals(600.0, accountService.getAccount(hedef.getAccountNumber()).getBalance(), 0.001);
    }

    // DT-02 | R-4.3: Kaynak FROZEN + Hedef ACTIVE -> Transfer reddedilmeli.
    @Test
    void transfer_kaynakDondurulmus_reddedilmeli() {
        Account kaynak = accountService.createAccount("Ahmet", "STANDARD", 1000.0);
        Account hedef = accountService.createAccount("Mehmet", "STANDARD", 200.0);
        accountService.freezeAccount(kaynak.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 100.0));
    }

    // DT-03 | R-4.3: Kaynak ACTIVE + Hedef FROZEN -> Transfer reddedilmeli.
    // KASITLI HATA (H-08): Uygulama hedef hesabın durumunu kontrol etmiyor -> @Tag("hata")
    @Tag("hata")
    @Test
    void transfer_hedefDondurulmus_reddedilmeli() {
        Account kaynak = accountService.createAccount("Ahmet", "STANDARD", 1000.0);
        Account hedef = accountService.createAccount("Mehmet", "STANDARD", 200.0);
        accountService.freezeAccount(hedef.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 100.0));
    }

    // DT-04 | R-4.4: Aynı hesaptan aynı hesaba transfer reddedilmeli.
    // KASITLI HATA (H-09): Uygulama fromAccount == toAccount kontrolü yapmıyor -> @Tag("hata")
    @Tag("hata")
    @Test
    void transfer_ayniHesap_reddedilmeli() {
        Account hesap = accountService.createAccount("Ahmet", "STANDARD", 1000.0);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(hesap.getAccountNumber(), hesap.getAccountNumber(), 100.0));
    }

    // DT-05 | R-4.5: Kaynak bakiye yetersizse transfer reddedilmeli, bakiyeler değişmemeli (G-5).
    @Test
    void transfer_yetersizBakiye_reddedilmeli() {
        Account kaynak = accountService.createAccount("Ahmet", "STANDARD", 100.0);
        Account hedef = accountService.createAccount("Mehmet", "STANDARD", 200.0);

        assertThrows(InsufficientBalanceException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 150.0));
        assertEquals(100.0, accountService.getAccount(kaynak.getAccountNumber()).getBalance(), 0.001);
        assertEquals(200.0, accountService.getAccount(hedef.getAccountNumber()).getBalance(), 0.001);
    }
}