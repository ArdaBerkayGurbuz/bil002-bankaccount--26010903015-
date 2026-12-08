package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * hesap_durumu.feature için adım tanımları.
 * Durum makinesi (ACTIVE / FROZEN / CLOSED) senaryolarını iş diliyle sürer.
 */
public class HesapDurumuAdimlari {

    @Autowired
    private AccountService accountService;

    private Account hesap;
    private Exception yakalananHata;

    // Başlangıç durumu: önce ACTIVE hesap açılır, gerekirse istenen duruma getirilir.
    @Given("{word} durumda ve bakiyesi {double} TL olan bir hesap var")
    public void hesapVar(String durum, double bakiye) {
        hesap = accountService.createAccount("Durum Müşterisi", "STANDARD", bakiye);
        if (AccountStatus.FROZEN.name().equals(durum)) {
            accountService.freezeAccount(hesap.getAccountNumber());
        } else if (AccountStatus.CLOSED.name().equals(durum)) {
            accountService.closeAccount(hesap.getAccountNumber());
        }
    }

    // Başarılı beklenen geçişler: servis hata fırlatırsa senaryo kırmızı olur.
    @When("hesap dondurulur")
    public void hesapDondurulur() {
        accountService.freezeAccount(hesap.getAccountNumber());
    }

    @When("hesabın dondurması kaldırılır")
    public void dondurmaKaldirilir() {
        accountService.unfreezeAccount(hesap.getAccountNumber());
    }

    @When("hesap kapatılır")
    public void hesapKapatilir() {
        accountService.closeAccount(hesap.getAccountNumber());
    }

    // Reddedilmesi beklenen geçiş: işlem adı (dondur / çöz / kapat) servis metoduna eşlenir.
    @When("hesap üzerinde {string} işlemi denenir")
    public void islemDenenir(String islem) {
        try {
            switch (islem) {
                case "dondur":
                    accountService.freezeAccount(hesap.getAccountNumber());
                    break;
                case "çöz":
                    accountService.unfreezeAccount(hesap.getAccountNumber());
                    break;
                case "kapat":
                    accountService.closeAccount(hesap.getAccountNumber());
                    break;
                default:
                    throw new IllegalArgumentException("Bilinmeyen işlem: " + islem);
            }
        } catch (Exception e) {
            yakalananHata = e;
        }
    }

    @Then("hesabın durumu {word} olmalı")
    public void durumOlmali(String beklenenDurum) {
        AccountStatus gercek = accountService.getAccount(hesap.getAccountNumber()).getStatus();
        assertEquals(AccountStatus.valueOf(beklenenDurum), gercek);
    }

    @Then("hesabın bakiyesi {double} TL olarak korunmalı")
    public void bakiyeKorunmali(double beklenen) {
        double gercek = accountService.getAccount(hesap.getAccountNumber()).getBalance();
        assertEquals(beklenen, gercek, 0.001);
    }

    @Then("durum değişikliği reddedilmeli")
    public void degisiklikReddedilmeli() {
        assertNotNull(yakalananHata, "Durum değişikliğinin reddedilmesi bekleniyordu ama işlem başarılı oldu");
    }
}
