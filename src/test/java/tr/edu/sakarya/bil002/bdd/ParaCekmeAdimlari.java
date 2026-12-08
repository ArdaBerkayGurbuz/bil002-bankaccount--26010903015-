package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * para_cekme.feature için adım tanımları.
 * Her senaryoda yeni bir hesap açılır; böylece senaryolar ortak veritabanında birbirini etkilemez.
 */
public class ParaCekmeAdimlari {

    @Autowired
    private AccountService accountService;

    private Account hesap;
    private Exception yakalananHata;

    // Senaryonun başlangıç durumu: istenen türde ve bakiyede yeni bir hesap.
    @Given("bakiyesi {int} TL olan {word} bir hesabım var")
    public void hesabimVar(int bakiye, String tur) {
        hesap = accountService.createAccount("Çekim Müşterisi", tur, (double) bakiye);
    }

    @Given("hesabım dondurulmuş")
    public void hesabimDondurulmus() {
        accountService.freezeAccount(hesap.getAccountNumber());
    }

    // Başarılı beklenen çekim: servis hata fırlatırsa senaryo kırmızı olur (H-04, H-05 böyle yakalanır).
    @When("hesabımdan {double} TL çekilir")
    public void paraCekilir(double tutar) {
        accountService.withdraw(hesap.getAccountNumber(), tutar);
    }

    // Reddedilmesi beklenen çekim: hata yakalanıp saklanır, "çekim reddedilmeli" adımında doğrulanır.
    @When("hesabımdan {double} TL çekilmeye çalışılır")
    public void paraCekilmeyeCalisilir(double tutar) {
        try {
            accountService.withdraw(hesap.getAccountNumber(), tutar);
        } catch (Exception e) {
            yakalananHata = e;
        }
    }

    @Then("hesabımda {double} TL kalmalı")
    public void bakiyeKalmali(double beklenen) {
        double gercek = accountService.getAccount(hesap.getAccountNumber()).getBalance();
        assertEquals(beklenen, gercek, 0.001);
    }

    @Then("çekim reddedilmeli")
    public void cekimReddedilmeli() {
        assertNotNull(yakalananHata, "Çekimin reddedilmesi bekleniyordu ama işlem başarılı oldu");
    }
}
