package tr.edu.sakarya.bil002.tdd;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * TDD (Red-Green-Refactor) testi: GET /api/accounts/{accountNumber}/summary
 * Yeni eklenen hesap özeti özelliğinin doğru çalıştığını doğrular.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AccountSummaryTddTest {

    // MockMvc, gerçek sunucu açmadan HTTP isteklerini simüle etmemizi sağlar.
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountService accountService;

    @Test
    void getAccountSummary_gecerliHesap_ozetBilgileriDonmeli() throws Exception {
        // 1. Hazırlık: Yeni hesap açıp 2 para yatırma (500 + 200 = 700) ve 1 çekme (150) yapıyoruz.
        Account hesap = accountService.createAccount("TDD Test", "STANDARD", 100.0);
        String hesapNo = hesap.getAccountNumber();
        accountService.deposit(hesapNo, 500.0);
        accountService.deposit(hesapNo, 200.0);
        accountService.withdraw(hesapNo, 150.0);

        // 2. İstek ve Doğrulama: GET /api/accounts/{no}/summary 200 OK ve doğru toplamları dönmeli.
        mockMvc.perform(get("/api/accounts/{accountNumber}/summary", hesapNo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(hesapNo))
                .andExpect(jsonPath("$.totalDeposited").value(700.0))
                .andExpect(jsonPath("$.totalWithdrawn").value(150.0))
                .andExpect(jsonPath("$.transactionCount").value(3));
    }

    @Test
    void getAccountSummary_olmayanHesap_404Donmeli() throws Exception {
        // Mevcut olmayan hesap için 404 Not Found beklenir.
        mockMvc.perform(get("/api/accounts/{accountNumber}/summary", "0000000000"))
                .andExpect(status().isNotFound());
    }
}