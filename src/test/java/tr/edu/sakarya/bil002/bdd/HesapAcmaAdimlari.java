package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * hesap_acma.feature için adım tanımları.
 * Cucumber her senaryo için bu sınıftan yeni bir nesne üretir; bu yüzden alanlardaki durum
 * (açılan hesap, yakalanan hata) senaryolar arasında karışmaz.
 */
public class HesapAcmaAdimlari {

    // Spring, gerçek servisi buraya bağlar; senaryolar iş mantığını doğrudan servis üzerinden sürer.
    @Autowired
    private AccountService accountService;

    private Account hesap;
    private Exception yakalananHata;

    // Başarılı beklenen açılış: servis hata fırlatırsa senaryo kırmızı olur.
    @When("{string} adına {string} türünde {double} TL bakiyeli hesap açılır")
    public void hesapAcilir(String ad, String tur, double bakiye) {
        hesap = accountService.createAccount(ad, tur, bakiye);
    }

    // R-1.3: initialBalance = null gönderilir (bakiye belirtilmedi).
    @When("{string} adına {string} türünde başlangıç bakiyesi belirtilmeden hesap açılır")
    public void hesapBakiyesizAcilir(String ad, String tur) {
        hesap = accountService.createAccount(ad, tur, null);
    }

    // Reddedilmesi beklenen açılış: hata yakalanıp saklanır, "reddedilmeli" adımında doğrulanır.
    @When("{string} adına {string} türünde {double} TL bakiyeli hesap açılmaya çalışılır")
    public void hesapAcilmayaCalisilir(String ad, String tur, double bakiye) {
        try {
            hesap = accountService.createAccount(ad, tur, bakiye);
        } catch (Exception e) {
            yakalananHata = e;
        }
    }

    // Tablo hücreleri kırpıldığı için yalnızca boşluktan oluşan ad bu özel adımla denenir.
    @When("yalnızca boşluklardan oluşan bir ad ile hesap açılmaya çalışılır")
    public void bosluklaHesapAcilmayaCalisilir() {
        try {
            hesap = accountService.createAccount("     ", "STANDARD", 100.0);
        } catch (Exception e) {
            yakalananHata = e;
        }
    }

    @Then("hesap başarıyla oluşturulmuş olmalı")
    public void hesapOlusturulmusOlmali() {
        assertNotNull(hesap, "Hesap oluşturulmalıydı");
        // R-1.5: 10 haneli, yalnızca rakam, ilk hane 0 değil.
        assertTrue(hesap.getAccountNumber().matches("[1-9][0-9]{9}"),
                "Hesap numarası biçimi hatalı: " + hesap.getAccountNumber());
    }

    @Then("açılan hesabın durumu {string} olmalı")
    public void hesapDurumuOlmali(String beklenenDurum) {
        assertEquals(AccountStatus.valueOf(beklenenDurum), hesap.getStatus());
    }

    @Then("açılan hesabın bakiyesi {double} TL olmalı")
    public void hesapBakiyesiOlmali(double beklenen) {
        assertEquals(beklenen, hesap.getBalance(), 0.001);
    }

    @Then("açılan hesap için işlem kaydı oluşmamış olmalı")
    public void islemKaydiOlusmamisOlmali() {
        assertTrue(accountService.getTransactionHistory(hesap.getAccountNumber()).isEmpty(),
                "Hesap açılışında işlem kaydı oluşmamalı (R-1.7)");
    }

    @Then("hesap açılması reddedilmeli")
    public void hesapAcilmasiReddedilmeli() {
        assertNotNull(yakalananHata, "Hesap açılışının reddedilmesi bekleniyordu ama hesap açıldı");
    }
}
