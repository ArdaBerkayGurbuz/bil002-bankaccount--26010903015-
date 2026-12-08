package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * faiz_hesaplama.feature için adım tanımları.
 * Beklenen faiz değerleri Gereksinimler §5.8 örnek tablosundan alınmıştır (kod değil belge referanstır).
 */
public class FaizAdimlari {

    @Autowired
    private AccountService accountService;

    private Account hesap;
    private Exception yakalananHata;

    @Given("bakiyesi {double} TL olan {word} bir hesap var")
    public void hesapVar(double bakiye, String tur) {
        hesap = accountService.createAccount("Faiz Müşterisi", tur, bakiye);
    }

    @Given("faiz hesabı dondurulmuş")
    public void hesapDondurulmus() {
        accountService.freezeAccount(hesap.getAccountNumber());
    }

    @Given("faiz hesabı kapatılmış")
    public void hesapKapatilmis() {
        accountService.closeAccount(hesap.getAccountNumber());
    }

    // Başarılı beklenen faiz uygulaması: servis hata fırlatırsa senaryo kırmızı olur.
    @When("aylık faiz hesaplanır")
    public void faizHesaplanir() {
        accountService.calculateInterest(hesap.getAccountNumber());
    }

    // Reddedilmesi beklenen faiz uygulaması: hata yakalanıp saklanır.
    @When("aylık faiz hesaplanmaya çalışılır")
    public void faizHesaplanmayaCalisilir() {
        try {
            accountService.calculateInterest(hesap.getAccountNumber());
        } catch (Exception e) {
            yakalananHata = e;
        }
    }

    @Then("faiz sonrası bakiye {double} TL olmalı")
    public void bakiyeOlmali(double beklenen) {
        double gercek = accountService.getAccount(hesap.getAccountNumber()).getBalance();
        assertEquals(beklenen, gercek, 0.001);
    }

    @Then("faiz kaydı işlem geçmişinde görünmeli")
    public void faizKaydiGorunmeli() {
        boolean varMi = accountService.getTransactionHistory(hesap.getAccountNumber()).stream()
                .anyMatch(t -> t.getType() == TransactionType.INTEREST
                        && t.getStatus() == TransactionStatus.SUCCESS);
        assertTrue(varMi, "İşlem geçmişinde INTEREST / SUCCESS kaydı bulunamadı (R-8.5)");
    }

    @Then("faiz uygulaması reddedilmeli")
    public void faizReddedilmeli() {
        assertNotNull(yakalananHata, "Faiz uygulamasının reddedilmesi bekleniyordu ama işlem başarılı oldu");
    }
}
