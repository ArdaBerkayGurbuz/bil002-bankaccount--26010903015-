package tr.edu.sakarya.bil002.whitebox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.repository.TransactionRepository;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Beyaz kutu testleri: AccountService ve TransactionService içindeki
 * tüm if/else dallarını ve koşulları kapsayarak %80+ dal kapsamı (branch coverage) hedefler.
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
class AccountServiceWhiteBoxTest {

    @Autowired
    private AccountService accountService;

    // Zamana bağlı günlük limit kuralını test etmek için geçmiş tarihli kayıt ekleyeceğiz.
    @Autowired
    private TransactionRepository transactionRepository;

    // ===================== createAccount DALLARI =====================

    // Dal: ownerName == null -> true
    @Test
    void createAccount_nullAd_reddedilmeli() {
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount(null, "STANDARD", 100.0));
    }

    // Dal: ownerName.isBlank() -> true
    @Test
    void createAccount_bosAd_reddedilmeli() {
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("   ", "STANDARD", 100.0));
    }

    // Dal: !STANDARD && !PREMIUM -> true (geçersiz tür)
    @Test
    void createAccount_gecersizTur_reddedilmeli() {
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("Ali", "GOLD", 100.0));
    }

    // Dal: initialBalance != null ? initialBalance : 0.0 (null dalı, R-1.3)
    @Test
    void createAccount_nullBaslangicBakiyesi_sifirOlmali() {
        Account hesap = accountService.createAccount("Ali", "PREMIUM", null);
        assertEquals(0.0, hesap.getBalance(), 0.001);
        assertEquals("PREMIUM", hesap.getAccountType());
    }

    // ===================== findAccount / getAccount / getAllAccounts =====================

    // Dal: findAccount (var/yok), getAccount (yok -> AccountNotFoundException), getAllAccounts
    @Test
    void sorgulamaMetotlari_tumDallar() {
        Account hesap = accountService.createAccount("Sorgu Test", "STANDARD", 50.0);
        assertTrue(accountService.findAccount(hesap.getAccountNumber()).isPresent());
        assertTrue(accountService.findAccount("0000000000").isEmpty());
        assertFalse(accountService.getAllAccounts().isEmpty());
        assertThrows(AccountNotFoundException.class, () -> accountService.getAccount("0000000000"));
    }

    // ===================== deposit DALLARI =====================

    // Dal: amount == null -> true
    @Test
    void deposit_nullTutar_reddedilmeli() {
        Account hesap = accountService.createAccount("Test", "STANDARD", 100.0);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), null));
    }

    // Dal: checkDepositLimit PREMIUM (limit içi ve limit aşımı)
    @Test
    void deposit_premiumLimitIciVeAsimi() {
        Account hesap = accountService.createAccount("Premium", "PREMIUM", 0.0);
        Account guncel = accountService.deposit(hesap.getAccountNumber(), 50_000.0);
        assertEquals(50_000.0, guncel.getBalance(), 0.001);

        assertThrows(LimitExceededException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 50_000.01));
    }

    // KASITLI HATA (H-12) | R-2.7: Reddedilen para yatırmada FAILED işlem kaydı oluşturulmalı.
    @Tag("hata")
    @Test
    void deposit_reddedilenDeneme_failedKaydiOlusmali() {
        Account hesap = accountService.createAccount("Fail Deposit", "STANDARD", 100.0);
        assertThrows(LimitExceededException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 20_000.0));

        List<Transaction> gecmis = accountService.getTransactionHistory(hesap.getAccountNumber());
        boolean failedVarMi = gecmis.stream()
                .anyMatch(t -> t.getType() == TransactionType.DEPOSIT
                        && t.getStatus() == TransactionStatus.FAILED);
        assertTrue(failedVarMi, "Reddedilen deposit için FAILED kaydı bekleniyordu (R-2.7)");
    }

    // ===================== withdraw DALLARI =====================

    // Dal: amount == null ve amount <= 0
    @Test
    void withdraw_nullVeSifirTutar_reddedilmeli() {
        Account hesap = accountService.createAccount("Test", "STANDARD", 500.0);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), null));
        assertThrows(IllegalArgumentException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 0.0));
    }

    // Dal: checkDailyWithdrawalLimit STANDARD (limit içi ve limit aşımı)
    @Test
    void withdraw_gunlukLimitKontrol_standart() {
        Account hesap = accountService.createAccount("Std Cekim", "STANDARD", 10_000.0);
        accountService.withdraw(hesap.getAccountNumber(), 3_000.0);
        accountService.withdraw(hesap.getAccountNumber(), 2_000.0); // Toplam tam 5.000 TL (geçerli)
        assertEquals(5_000.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);

        assertThrows(LimitExceededException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 1.0));
    }

    // Dal: checkDailyWithdrawalLimit PREMIUM (limit içi ve limit aşımı)
    @Test
    void withdraw_gunlukLimitKontrol_premium() {
        Account hesap = accountService.createAccount("Prm Cekim", "PREMIUM", 30_000.0);
        accountService.withdraw(hesap.getAccountNumber(), 15_000.0);
        assertEquals(15_000.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), 0.001);

        assertThrows(LimitExceededException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 5_001.0));
    }

    // KASITLI HATA (H-11) | Bölüm 3 & G-6: Önceki günün çekimleri bugünün günlük limitine dahil edilmemeli.
    @Tag("hata")
    @Test
    void withdraw_dunYapilanCekim_bugununLimitiniEtkilememeli() {
        Account hesap = accountService.createAccount("Tarih Test", "STANDARD", 10_000.0);

        // Dün yapılmış 5.000 TL'lik başarılı çekimi doğrudan veritabanına yazıyoruz.
        Transaction dunkuCekim = new Transaction(
                hesap.getAccountNumber(), TransactionType.WITHDRAWAL, 5_000.0, 10_000.0,
                "Dünkü çekim", TransactionStatus.SUCCESS);
        dunkuCekim.setTimestamp(LocalDateTime.now().minusDays(1));
        transactionRepository.save(dunkuCekim);

        // Bugün limit sıfırlanmış olmalı; 1.000 TL çekilebilmeli.
        Account guncel = accountService.withdraw(hesap.getAccountNumber(), 1_000.0);
        assertEquals(9_000.0, guncel.getBalance(), 0.001);
    }

    // KASITLI HATA (H-13) | R-3.8: Reddedilen para çekmede FAILED işlem kaydı oluşturulmalı.
    @Tag("hata")
    @Test
    void withdraw_reddedilenDeneme_failedKaydiOlusmali() {
        Account hesap = accountService.createAccount("Fail Withdraw", "STANDARD", 10_000.0);
        assertThrows(LimitExceededException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 6_000.0));

        List<Transaction> gecmis = accountService.getTransactionHistory(hesap.getAccountNumber());
        boolean failedVarMi = gecmis.stream()
                .anyMatch(t -> t.getType() == TransactionType.WITHDRAWAL
                        && t.getStatus() == TransactionStatus.FAILED);
        assertTrue(failedVarMi, "Reddedilen withdraw için FAILED kaydı bekleniyordu (R-3.8)");
    }

    // ===================== transfer, freeze, unfreeze, close DALLARI =====================

    // Dal: transfer amount == null ve amount <= 0
    @Test
    void transfer_nullVeNegatifTutar_reddedilmeli() {
        Account h1 = accountService.createAccount("A", "STANDARD", 500.0);
        Account h2 = accountService.createAccount("B", "STANDARD", 500.0);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(h1.getAccountNumber(), h2.getAccountNumber(), null));
        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(h1.getAccountNumber(), h2.getAccountNumber(), -10.0));
    }

    // Dal: freezeAccount(CLOSED), unfreezeAccount(ACTIVE), closeAccount(CLOSED)
    @Test
    void durumGecisleri_kalanGecersizDallar() {
        Account aktif = accountService.createAccount("Durum", "STANDARD", 0.0);
        // ACTIVE hesap unfreeze edilemez
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.unfreezeAccount(aktif.getAccountNumber()));

        accountService.closeAccount(aktif.getAccountNumber());
        // CLOSED hesap freeze edilemez ve tekrar close edilemez
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.freezeAccount(aktif.getAccountNumber()));
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.closeAccount(aktif.getAccountNumber()));
    }

    // ===================== calculateInterest DALLARI =====================

    // Dal: STANDARD hesap tam bölünen bakiye (12.000 * 0.03 / 12 = 30.00 TL) -> Yeşil geçer ve dalı kapsar
    @Test
    void calculateInterest_standartHesap_dogruFaiz() {
        Account hesap = accountService.createAccount("Faiz Std", "STANDARD", 12_000.0);
        Account guncel = accountService.calculateInterest(hesap.getAccountNumber());
        assertEquals(12_030.0, guncel.getBalance(), 0.001);
    }

    // Dal: PREMIUM hesap tam bölünen bakiye (12.000 * 0.05 / 12 = 50.00 TL) -> Yeşil geçer ve dalı kapsar
    @Test
    void calculateInterest_premiumHesap_dogruFaiz() {
        Account hesap = accountService.createAccount("Faiz Prm", "PREMIUM", 12_000.0);
        Account guncel = accountService.calculateInterest(hesap.getAccountNumber());
        assertEquals(12_050.0, guncel.getBalance(), 0.001);
    }

    // Dal: requireActive(FROZEN) -> faiz reddedilmeli (R-8.1)
    @Test
    void calculateInterest_dondurulmusHesap_reddedilmeli() {
        Account hesap = accountService.createAccount("Faiz Frozen", "STANDARD", 1_000.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.calculateInterest(hesap.getAccountNumber()));
    }

    // KASITLI HATA (H-10) | R-8.3: 1000 TL STANDARD aylık faiz 2,50 TL olmalı (tamsayı bölmesi 2,00 TL hesaplıyor).
    @Tag("hata")
    @Test
    void calculateInterest_standartOndalikliFaiz_kurusaYuvarlanmali() {
        Account hesap = accountService.createAccount("Faiz Ondalik", "STANDARD", 1_000.0);
        Account guncel = accountService.calculateInterest(hesap.getAccountNumber());
        assertEquals(1_002.50, guncel.getBalance(), 0.001);
    }

    // KASITLI HATA (H-10) | R-8.3: 1000 TL PREMIUM aylık faiz 4,17 TL olmalı (tamsayı bölmesi 4,00 TL hesaplıyor).
    @Tag("hata")
    @Test
    void calculateInterest_premiumOndalikliFaiz_kurusaYuvarlanmali() {
        Account hesap = accountService.createAccount("Faiz Ondalik Prm", "PREMIUM", 1_000.0);
        Account guncel = accountService.calculateInterest(hesap.getAccountNumber());
        assertEquals(1_004.17, guncel.getBalance(), 0.001);
    }

    // ===================== getTransactionHistory =====================

    // Dal: İşlem geçmişi en yeniden eskiye sıralı dönmeli (R-9.3)
    @Test
    void getTransactionHistory_enYenidenEskiyeSirali() {
        Account hesap = accountService.createAccount("Gecmis", "STANDARD", 500.0);
        accountService.deposit(hesap.getAccountNumber(), 200.0);
        accountService.withdraw(hesap.getAccountNumber(), 100.0);

        List<Transaction> gecmis = accountService.getTransactionHistory(hesap.getAccountNumber());
        assertEquals(2, gecmis.size());
        assertEquals(TransactionType.WITHDRAWAL, gecmis.get(0).getType());
        assertEquals(TransactionType.DEPOSIT, gecmis.get(1).getType());
    }
}