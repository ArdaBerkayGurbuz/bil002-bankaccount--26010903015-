package tr.edu.sakarya.bil002.integration;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

/**
 * Entegrasyon testleri (API-01 ... API-32): HTTP katmanından veritabanına kadar tüm akışı MockMvc ile sınar.
 *
 * Doğrulanan şeyler: HTTP durum kodu (201/200/400/404/409/422) ve JSON gövdesi (jsonPath).
 * Beklenen kodlar: docs/API.md ve Gereksinimler §7 (400 geçersiz girdi, 404 yok, 409 durum, 422 iş kuralı).
 * Her test kendi hesabını açar; ortak veritabanı paylaşıldığı için sabit hesap numarası kullanılmaz.
 * Kasıtlı hatayı yakalayan testler @Tag("hata") ile işaretlidir.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class AccountControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    // ---------------------------------- yardımcı metotlar ----------------------------------

    /** POST /api/accounts ile yeni hesap açar (201 bekler) ve hesap numarasını döndürür. */
    private String hesapAc(String tur, double bakiye) throws Exception {
        String govde = "{\"ownerName\":\"Test Musteri\",\"accountType\":\"" + tur
                + "\",\"initialBalance\":" + bakiye + "}";
        MvcResult sonuc = mockMvc.perform(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON).content(govde))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(sonuc.getResponse().getContentAsString(), "$.accountNumber");
    }

    /** Verilen yola gövdesiz POST isteği atar (freeze / unfreeze / close / interest için). */
    private ResultActions govdesizPost(String yol) throws Exception {
        return mockMvc.perform(post(yol));
    }

    /** Verilen hesaba JSON gövdeli para işlemi isteği atar (deposit / withdraw). */
    private ResultActions tutarla(String hesapNo, String islem, double tutar) throws Exception {
        return mockMvc.perform(post("/api/accounts/" + hesapNo + "/" + islem)
                .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":" + tutar + "}"));
    }

    // ===================================== POST /api/accounts =====================================

    // API-01 | R-1.6: Geçerli istek 201 döner; hesap ACTIVE, bakiye ve tür doğru, hesap no 10 haneli.
    @Test
    void createAccount_gecerliIstek_201Donmeli() throws Exception {
        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerName\":\"Ayse Yilmaz\",\"accountType\":\"STANDARD\","
                                + "\"initialBalance\":1000.0}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accountNumber").value(matchesPattern("[1-9][0-9]{9}")))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.balance").value(1000.0))
                .andExpect(jsonPath("$.accountType").value("STANDARD"));
    }

    // API-02 | R-1.1: Boş ad 400 Bad Request döner ve hata gövdesi status alanını içerir.
    @Test
    void createAccount_bosAd_400Donmeli() throws Exception {
        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerName\":\"\",\"accountType\":\"STANDARD\",\"initialBalance\":10.0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/accounts"));
    }

    // API-03 | R-1.2: Geçersiz hesap türü 400 döner.
    @Test
    void createAccount_gecersizTur_400Donmeli() throws Exception {
        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerName\":\"Ali\",\"accountType\":\"GOLD\",\"initialBalance\":10.0}"))
                .andExpect(status().isBadRequest());
    }

    // API-04 | R-1.4: Negatif başlangıç bakiyesi 400 dönmeli.
    // KASITLI HATA (H-02): uygulama negatif bakiyeyi reddetmeyip 201 dönüyor -> @Tag("hata")
    @Tag("hata")
    @Test
    void createAccount_negatifBakiye_400Donmeli() throws Exception {
        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerName\":\"Ali\",\"accountType\":\"STANDARD\",\"initialBalance\":-100.0}"))
                .andExpect(status().isBadRequest());
    }

    // API-05 | §7: Bozuk JSON gövdesi 400 döner.
    @Test
    void createAccount_bozukJson_400Donmeli() throws Exception {
        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON).content("{bozuk json"))
                .andExpect(status().isBadRequest());
    }

    // ===================================== GET /api/accounts =====================================

    // API-06 | Açılan hesap, tüm hesaplar listesinde yer almalı (bu uç noktanın hata durumu yoktur).
    @Test
    void getAllAccounts_acilanHesapListedeOlmali_200Donmeli() throws Exception {
        String hesapNo = hesapAc("STANDARD", 10.0);
        mockMvc.perform(get("/api/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.accountNumber=='" + hesapNo + "')]").exists());
    }

    // ================================= GET /api/accounts/{accountNumber} =================================

    // API-07 | R-10.1: Mevcut hesap 200 ile döner.
    @Test
    void getAccount_mevcutHesap_200Donmeli() throws Exception {
        String hesapNo = hesapAc("PREMIUM", 250.0);
        mockMvc.perform(get("/api/accounts/" + hesapNo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(hesapNo))
                .andExpect(jsonPath("$.balance").value(250.0));
    }

    // API-08 | R-10.2: Olmayan hesap için 404 Not Found dönmeli.
    // KASITLI HATA (H-14): kontrolcü hesap yoksa 404 yerine 200 OK (boş gövde) döndürüyor -> @Tag("hata")
    @Tag("hata")
    @Test
    void getAccount_bulunamayan_404Donmeli() throws Exception {
        mockMvc.perform(get("/api/accounts/0000000000"))
                .andExpect(status().isNotFound());
    }

    // ============================== POST /api/accounts/{no}/deposit ==============================

    // API-09 | R-2.5: Aktif hesaba para yatırma 200 döner ve bakiye güncellenir.
    @Test
    void deposit_aktifHesap_200Donmeli() throws Exception {
        String hesapNo = hesapAc("STANDARD", 1000.0);
        tutarla(hesapNo, "deposit", 500.0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(1500.0));
    }

    // API-10 | §7: amount alanı eksikse 400 döner.
    @Test
    void deposit_eksikTutar_400Donmeli() throws Exception {
        String hesapNo = hesapAc("STANDARD", 100.0);
        mockMvc.perform(post("/api/accounts/" + hesapNo + "/deposit")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    // API-11 | R-2.1: Olmayan hesaba yatırma 404 döner.
    @Test
    void deposit_olmayanHesap_404Donmeli() throws Exception {
        tutarla("0000000000", "deposit", 100.0).andExpect(status().isNotFound());
    }

    // API-12 | R-2.3: Dondurulmuş hesaba yatırma 409 Conflict döner.
    @Test
    void deposit_dondurulmusHesap_409Donmeli() throws Exception {
        String hesapNo = hesapAc("STANDARD", 100.0);
        govdesizPost("/api/accounts/" + hesapNo + "/freeze").andExpect(status().isOk());
        tutarla(hesapNo, "deposit", 50.0).andExpect(status().isConflict());
    }

    // API-13 | R-2.4: STANDARD yatırma limitini (10.000 TL) aşan tutar 422 döner.
    @Test
    void deposit_limitAsimi_422Donmeli() throws Exception {
        String hesapNo = hesapAc("STANDARD", 0.0);
        tutarla(hesapNo, "deposit", 10000.01).andExpect(status().isUnprocessableEntity());
    }

    // ============================== POST /api/accounts/{no}/withdraw ==============================

    // API-14 | R-3.6: Para çekme 200 döner ve bakiye azalır.
    @Test
    void withdraw_aktifHesap_200Donmeli() throws Exception {
        String hesapNo = hesapAc("STANDARD", 1000.0);
        tutarla(hesapNo, "withdraw", 200.0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(800.0));
    }

    // API-15 | R-3.4: Bakiyeden fazla çekim 422 döner.
    @Test
    void withdraw_yetersizBakiye_422Donmeli() throws Exception {
        String hesapNo = hesapAc("STANDARD", 100.0);
        tutarla(hesapNo, "withdraw", 150.0).andExpect(status().isUnprocessableEntity());
    }

    // API-16 | R-3.3: Dondurulmuş hesaptan çekim 409 dönmeli.
    // KASITLI HATA (H-03): uygulama hesap durumunu kontrol etmeden 200 dönüp parayı çekiyor -> @Tag("hata")
    @Tag("hata")
    @Test
    void withdraw_dondurulmusHesap_409Donmeli() throws Exception {
        String hesapNo = hesapAc("STANDARD", 500.0);
        govdesizPost("/api/accounts/" + hesapNo + "/freeze").andExpect(status().isOk());
        tutarla(hesapNo, "withdraw", 100.0).andExpect(status().isConflict());
    }

    // API-17 | R-3.2: 0 TL çekim 400 döner.
    @Test
    void withdraw_sifirTutar_400Donmeli() throws Exception {
        String hesapNo = hesapAc("STANDARD", 100.0);
        tutarla(hesapNo, "withdraw", 0.0).andExpect(status().isBadRequest());
    }

    // API-18 | R-3.1: Olmayan hesaptan çekim 404 döner.
    @Test
    void withdraw_olmayanHesap_404Donmeli() throws Exception {
        tutarla("0000000000", "withdraw", 10.0).andExpect(status().isNotFound());
    }

    // ============================== freeze / unfreeze / close ==============================

    // API-19 | R-5.2: ACTIVE hesap dondurulur (200) ve durum FROZEN olur, bakiye korunur.
    @Test
    void freeze_aktifHesap_200Donmeli() throws Exception {
        String hesapNo = hesapAc("STANDARD", 300.0);
        govdesizPost("/api/accounts/" + hesapNo + "/freeze")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FROZEN"))
                .andExpect(jsonPath("$.balance").value(300.0));
    }

    // API-20 | R-5.1: Kapalı hesabı dondurma 409 döner.
    @Test
    void freeze_kapaliHesap_409Donmeli() throws Exception {
        String hesapNo = hesapAc("STANDARD", 0.0);
        govdesizPost("/api/accounts/" + hesapNo + "/close").andExpect(status().isOk());
        govdesizPost("/api/accounts/" + hesapNo + "/freeze").andExpect(status().isConflict());
    }

    // API-21 | R-6.2: FROZEN hesabın dondurması kaldırılır (200), durum ACTIVE olur.
    @Test
    void unfreeze_dondurulmusHesap_200Donmeli() throws Exception {
        String hesapNo = hesapAc("STANDARD", 300.0);
        govdesizPost("/api/accounts/" + hesapNo + "/freeze").andExpect(status().isOk());
        govdesizPost("/api/accounts/" + hesapNo + "/unfreeze")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    // API-22 | R-6.1: ACTIVE hesapta unfreeze 409 döner.
    @Test
    void unfreeze_aktifHesap_409Donmeli() throws Exception {
        String hesapNo = hesapAc("STANDARD", 300.0);
        govdesizPost("/api/accounts/" + hesapNo + "/unfreeze").andExpect(status().isConflict());
    }

    // API-23 | R-7.3: Bakiyesi 0 olan hesap kapatılır (200), durum CLOSED olur.
    @Test
    void close_bakiyesizHesap_200Donmeli() throws Exception {
        String hesapNo = hesapAc("STANDARD", 0.0);
        govdesizPost("/api/accounts/" + hesapNo + "/close")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    // API-24 | R-7.2: Bakiyesi olan hesabı kapatma 409 dönmeli.
    // KASITLI HATA (H-07): uygulama bakiye kontrolü yapmadan hesabı kapatıyor (200) -> @Tag("hata")
    @Tag("hata")
    @Test
    void close_bakiyeliHesap_409Donmeli() throws Exception {
        String hesapNo = hesapAc("STANDARD", 250.0);
        govdesizPost("/api/accounts/" + hesapNo + "/close").andExpect(status().isConflict());
    }

    // API-25 | R-7.1: Zaten kapalı hesabı tekrar kapatma 409 döner.
    @Test
    void close_zatenKapaliHesap_409Donmeli() throws Exception {
        String hesapNo = hesapAc("STANDARD", 0.0);
        govdesizPost("/api/accounts/" + hesapNo + "/close").andExpect(status().isOk());
        govdesizPost("/api/accounts/" + hesapNo + "/close").andExpect(status().isConflict());
    }

    // ============================== POST /api/accounts/{no}/interest ==============================

    // API-26 | R-8.2, R-8.4: 12.000 TL STANDARD hesaba %3 yıllık faiz -> aylık 30 TL, yeni bakiye 12.030 TL.
    @Test
    void interest_aktifHesap_200Donmeli() throws Exception {
        String hesapNo = hesapAc("STANDARD", 12000.0);
        govdesizPost("/api/accounts/" + hesapNo + "/interest")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(12030.0));
    }

    // API-27 | R-8.1: Dondurulmuş hesaba faiz uygulanamaz (409).
    @Test
    void interest_dondurulmusHesap_409Donmeli() throws Exception {
        String hesapNo = hesapAc("STANDARD", 1000.0);
        govdesizPost("/api/accounts/" + hesapNo + "/freeze").andExpect(status().isOk());
        govdesizPost("/api/accounts/" + hesapNo + "/interest").andExpect(status().isConflict());
    }

    // API-28 | R-8.3: 1.000 TL STANDARD için aylık faiz 2,50 TL (bakiye 1.002,50) olmalı.
    // KASITLI HATA (H-10): tamsayı bölmesi yüzünden faiz 2,00 TL hesaplanıyor -> @Tag("hata")
    @Tag("hata")
    @Test
    void interest_kurusluFaiz_dogruBakiyeDonmeli() throws Exception {
        String hesapNo = hesapAc("STANDARD", 1000.0);
        govdesizPost("/api/accounts/" + hesapNo + "/interest")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(1002.5));
    }

    // ============================== GET /api/accounts/{no}/transactions ==============================

    // API-29 | R-9.2, R-9.3: İşlem geçmişi 200 döner; en yeni işlem (WITHDRAWAL) listenin başındadır.
    @Test
    void transactions_islemGecmisi_200Donmeli() throws Exception {
        String hesapNo = hesapAc("STANDARD", 1000.0);
        tutarla(hesapNo, "deposit", 500.0).andExpect(status().isOk());
        tutarla(hesapNo, "withdraw", 200.0).andExpect(status().isOk());
        mockMvc.perform(get("/api/accounts/" + hesapNo + "/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].type").value("WITHDRAWAL"))
                .andExpect(jsonPath("$[1].type").value("DEPOSIT"))
                .andExpect(jsonPath("$[0].status").value("SUCCESS"));
    }

    // API-30 | R-9.1: Olmayan hesabın işlem geçmişi 404 döner.
    @Test
    void transactions_olmayanHesap_404Donmeli() throws Exception {
        mockMvc.perform(get("/api/accounts/0000000000/transactions")).andExpect(status().isNotFound());
    }

    // ============================== GET /api/accounts/{no}/summary (TDD ile eklenen özellik) ==============================

    // API-31 | Özet: toplam yatırılan, toplam çekilen ve işlem sayısı doğru dönmeli.
    @Test
    void summary_mevcutHesap_200Donmeli() throws Exception {
        String hesapNo = hesapAc("STANDARD", 1000.0);
        tutarla(hesapNo, "deposit", 300.0).andExpect(status().isOk());
        tutarla(hesapNo, "withdraw", 100.0).andExpect(status().isOk());
        mockMvc.perform(get("/api/accounts/" + hesapNo + "/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDeposited").value(300.0))
                .andExpect(jsonPath("$.totalWithdrawn").value(100.0))
                .andExpect(jsonPath("$.transactionCount").value(2));
    }

    // API-32 | Özet: olmayan hesap için 404 döner.
    @Test
    void summary_olmayanHesap_404Donmeli() throws Exception {
        mockMvc.perform(get("/api/accounts/0000000000/summary")).andExpect(status().isNotFound());
    }
}
