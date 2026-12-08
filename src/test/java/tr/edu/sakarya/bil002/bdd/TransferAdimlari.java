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
 * transfer.feature için adım tanımları.
 * Her senaryo kendi gönderen ve alıcı hesaplarını açar; bakiyeler her zaman servisten tekrar okunur.
 */
public class TransferAdimlari {

    @Autowired
    private AccountService accountService;

    private Account gonderen;
    private Account alici;
    private Exception yakalananHata;

    // Başlangıç durumu: iki STANDARD hesap açılır.
    @Given("gönderen hesapta {double} TL ve alıcı hesapta {double} TL var")
    public void hesaplarVar(double gonderenBakiye, double aliciBakiye) {
        gonderen = accountService.createAccount("Gönderen", "STANDARD", gonderenBakiye);
        alici = accountService.createAccount("Alıcı", "STANDARD", aliciBakiye);
    }

    @Given("gönderen hesap dondurulmuş")
    public void gonderenDondurulmus() {
        accountService.freezeAccount(gonderen.getAccountNumber());
    }

    @Given("alıcı hesap dondurulmuş")
    public void aliciDondurulmus() {
        accountService.freezeAccount(alici.getAccountNumber());
    }

    // Başarılı beklenen transfer: servis hata fırlatırsa senaryo kırmızı olur.
    @When("gönderenden alıcıya {double} TL transfer edilir")
    public void transferEdilir(double tutar) {
        accountService.transfer(gonderen.getAccountNumber(), alici.getAccountNumber(), tutar);
    }

    // Reddedilmesi beklenen transfer: hata yakalanıp saklanır, "transfer reddedilmeli" adımında doğrulanır.
    @When("gönderenden alıcıya {double} TL transfer edilmeye çalışılır")
    public void transferEdilmeyeCalisilir(double tutar) {
        try {
            accountService.transfer(gonderen.getAccountNumber(), alici.getAccountNumber(), tutar);
        } catch (Exception e) {
            yakalananHata = e;
        }
    }

    // R-4.4: kaynak ve hedef aynı hesap numarası.
    @When("gönderen hesaptan aynı hesaba {double} TL transfer edilmeye çalışılır")
    public void ayniHesabaTransfer(double tutar) {
        try {
            accountService.transfer(gonderen.getAccountNumber(), gonderen.getAccountNumber(), tutar);
        } catch (Exception e) {
            yakalananHata = e;
        }
    }

    @Then("gönderen hesapta {double} TL kalmalı")
    public void gonderenBakiyesi(double beklenen) {
        assertEquals(beklenen, accountService.getAccount(gonderen.getAccountNumber()).getBalance(), 0.001);
    }

    @Then("alıcı hesapta {double} TL olmalı")
    public void aliciBakiyesi(double beklenen) {
        assertEquals(beklenen, accountService.getAccount(alici.getAccountNumber()).getBalance(), 0.001);
    }

    @Then("iki hesabın toplam bakiyesi {double} TL olmalı")
    public void toplamBakiye(double beklenenToplam) {
        double toplam = accountService.getAccount(gonderen.getAccountNumber()).getBalance()
                + accountService.getAccount(alici.getAccountNumber()).getBalance();
        assertEquals(beklenenToplam, toplam, 0.001);
    }

    @Then("transfer reddedilmeli")
    public void transferReddedilmeli() {
        assertNotNull(yakalananHata, "Transferin reddedilmesi bekleniyordu ama işlem başarılı oldu");
    }
}
