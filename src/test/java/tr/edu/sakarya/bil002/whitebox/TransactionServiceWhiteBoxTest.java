package tr.edu.sakarya.bil002.whitebox;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import tr.edu.sakarya.bil002.dto.AccountSummaryResponse;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.repository.TransactionRepository;
import tr.edu.sakarya.bil002.service.AccountService;
import tr.edu.sakarya.bil002.service.TransactionService;

/**
 * Beyaz kutu testi: TransactionService.calculateSummary / sumByType dalları (TDD ile eklenen özellik).
 *
 * sumByType içindeki filtre iki koşul içerir: (işlem tipi eşleşiyor) VE (durum SUCCESS).
 * Dal kapsamı için dört kombinasyonun da çalışması gerekir. "Durum SUCCESS değil" dalı yalnızca
 * veritabanında FAILED bir kayıt varsa çalışır; uygulama FAILED kayıt üretmediği için (H-12, H-13)
 * bu kaydı doğrudan repository ile ekleyerek dalı zorlarız.
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
class TransactionServiceWhiteBoxTest {

    @Autowired
    private AccountService accountService;

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private TransactionRepository transactionRepository;

    // Dal: tip eşleşmiyor (DEPOSIT toplanırken WITHDRAWAL atlanır) ve durum FAILED (atlanır).
    @Test
    void calculateSummary_basarisizVeFarkliTipliKayitlarToplamaKatilmamali() {
        Account hesap = accountService.createAccount("Ozet Test", "STANDARD", 1_000.0);
        String hesapNo = hesap.getAccountNumber();
        accountService.deposit(hesapNo, 300.0);
        accountService.withdraw(hesapNo, 100.0);

        // Başarısız bir yatırma ve başarısız bir çekme kaydı: toplamlara dahil edilmemeli.
        transactionRepository.save(new Transaction(hesapNo, TransactionType.DEPOSIT, 9_999.0, 1_200.0,
                "Başarısız yatırma", TransactionStatus.FAILED));
        transactionRepository.save(new Transaction(hesapNo, TransactionType.WITHDRAWAL, 8_888.0, 1_200.0,
                "Başarısız çekme", TransactionStatus.FAILED));

        AccountSummaryResponse ozet = transactionService.calculateSummary(hesapNo);

        assertEquals(300.0, ozet.getTotalDeposited(), 0.001);
        assertEquals(100.0, ozet.getTotalWithdrawn(), 0.001);
    }

    // Dal: hiç işlem yok -> boş liste, toplamlar 0 ve işlem sayısı 0.
    @Test
    void calculateSummary_islemYoksa_sifirDonmeli() {
        Account hesap = accountService.createAccount("Ozet Bos", "STANDARD", 50.0);

        AccountSummaryResponse ozet = transactionService.calculateSummary(hesap.getAccountNumber());

        assertEquals(0.0, ozet.getTotalDeposited(), 0.001);
        assertEquals(0.0, ozet.getTotalWithdrawn(), 0.001);
        assertEquals(0, ozet.getTransactionCount());
    }
}
