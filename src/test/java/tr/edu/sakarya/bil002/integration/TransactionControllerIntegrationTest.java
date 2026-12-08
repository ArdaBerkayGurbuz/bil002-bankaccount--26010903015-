package tr.edu.sakarya.bil002.integration;

import static org.hamcrest.Matchers.hasSize;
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
 * Transfer ve işlem geçmişi uç noktaları için entegrasyon testleri (API-33 ... API-42).
 *
 * POST /api/transactions/transfer      -> 200, 400, 404, 409, 422
 * GET  /api/transactions/{accountNumber} -> 200, 404
 * Kasıtlı hatayı yakalayan testler @Tag("hata") ile işaretlidir.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class TransactionControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    // ---------------------------------- yardımcı metotlar ----------------------------------

    /** Yeni bir STANDARD hesap açar ve hesap numarasını döndürür. */
    private String hesapAc(double bakiye) throws Exception {
        String govde = "{\"ownerName\":\"Transfer Musteri\",\"accountType\":\"STANDARD\",\"initialBalance\":"
                + bakiye + "}";
        MvcResult sonuc = mockMvc.perform(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON).content(govde))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(sonuc.getResponse().getContentAsString(), "$.accountNumber");
    }

    /** POST /api/transactions/transfer isteği atar. */
    private ResultActions transfer(String kaynak, String hedef, double tutar) throws Exception {
        String govde = "{\"fromAccount\":\"" + kaynak + "\",\"toAccount\":\"" + hedef + "\",\"amount\":" + tutar
                + "}";
        return mockMvc.perform(post("/api/transactions/transfer")
                .contentType(MediaType.APPLICATION_JSON).content(govde));
    }

    /** Hesabı dondurur (200 bekler). */
    private void dondur(String hesapNo) throws Exception {
        mockMvc.perform(post("/api/accounts/" + hesapNo + "/freeze")).andExpect(status().isOk());
    }

    // ===================================== POST /api/transactions/transfer =====================================

    // API-33 | R-4.6: Geçerli transfer 200 döner; yanıt gövdesi tutarı içerir ve iki bakiye güncellenir.
    @Test
    void transfer_gecerliIstek_200Donmeli() throws Exception {
        String kaynak = hesapAc(1000.0);
        String hedef = hesapAc(200.0);

        transfer(kaynak, hedef, 250.0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.fromAccount").value(kaynak))
                .andExpect(jsonPath("$.toAccount").value(hedef))
                .andExpect(jsonPath("$.amount").value(250.0));

        mockMvc.perform(get("/api/accounts/" + kaynak)).andExpect(jsonPath("$.balance").value(750.0));
        mockMvc.perform(get("/api/accounts/" + hedef)).andExpect(jsonPath("$.balance").value(450.0));
    }

    // API-34 | R-4.4: Aynı hesaba transfer 400 dönmeli.
    // KASITLI HATA (H-09): uygulama fromAccount == toAccount kontrolü yapmıyor (200 dönüyor) -> @Tag("hata")
    @Tag("hata")
    @Test
    void transfer_ayniHesap_400Donmeli() throws Exception {
        String hesap = hesapAc(500.0);
        transfer(hesap, hesap, 100.0).andExpect(status().isBadRequest());
    }

    // API-35 | §7: Zorunlu alan (toAccount) eksikse 400 döner.
    @Test
    void transfer_eksikAlan_400Donmeli() throws Exception {
        String kaynak = hesapAc(500.0);
        mockMvc.perform(post("/api/transactions/transfer").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fromAccount\":\"" + kaynak + "\",\"amount\":10.0}"))
                .andExpect(status().isBadRequest());
    }

    // API-36 | R-4.2: Hedef hesap yoksa 404 döner.
    @Test
    void transfer_olmayanHedefHesap_404Donmeli() throws Exception {
        String kaynak = hesapAc(500.0);
        transfer(kaynak, "0000000000", 10.0).andExpect(status().isNotFound());
    }

    // API-37 | R-4.3: Kaynak hesap dondurulmuşsa 409 döner.
    @Test
    void transfer_kaynakDondurulmus_409Donmeli() throws Exception {
        String kaynak = hesapAc(500.0);
        String hedef = hesapAc(0.0);
        dondur(kaynak);
        transfer(kaynak, hedef, 10.0).andExpect(status().isConflict());
    }

    // API-38 | R-4.3: Hedef hesap dondurulmuşsa 409 dönmeli.
    // KASITLI HATA (H-08): uygulama hedef hesabın durumunu kontrol etmiyor (200 dönüyor) -> @Tag("hata")
    @Tag("hata")
    @Test
    void transfer_hedefDondurulmus_409Donmeli() throws Exception {
        String kaynak = hesapAc(500.0);
        String hedef = hesapAc(0.0);
        dondur(hedef);
        transfer(kaynak, hedef, 10.0).andExpect(status().isConflict());
    }

    // API-39 | R-4.5: Yetersiz bakiye 422 döner.
    @Test
    void transfer_yetersizBakiye_422Donmeli() throws Exception {
        String kaynak = hesapAc(100.0);
        String hedef = hesapAc(0.0);
        transfer(kaynak, hedef, 150.0).andExpect(status().isUnprocessableEntity());
    }

    // API-40 | R-4.1: 0 TL transfer 400 döner.
    @Test
    void transfer_sifirTutar_400Donmeli() throws Exception {
        String kaynak = hesapAc(100.0);
        String hedef = hesapAc(0.0);
        transfer(kaynak, hedef, 0.0).andExpect(status().isBadRequest());
    }

    // ===================================== GET /api/transactions/{accountNumber} =====================================

    // API-41 | R-4.7: Transfer sonrası her iki hesabın geçmişinde TRANSFER / SUCCESS kaydı bulunur.
    @Test
    void history_transferSonrasiKayitlar_200Donmeli() throws Exception {
        String kaynak = hesapAc(1000.0);
        String hedef = hesapAc(0.0);
        transfer(kaynak, hedef, 100.0).andExpect(status().isOk());

        mockMvc.perform(get("/api/transactions/" + kaynak))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].type").value("TRANSFER"))
                .andExpect(jsonPath("$[0].status").value("SUCCESS"));
        mockMvc.perform(get("/api/transactions/" + hedef))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("TRANSFER"));
    }

    // API-42 | R-9.1: Olmayan hesabın işlem geçmişi 404 döner.
    @Test
    void history_olmayanHesap_404Donmeli() throws Exception {
        mockMvc.perform(get("/api/transactions/0000000000")).andExpect(status().isNotFound());
    }
}
