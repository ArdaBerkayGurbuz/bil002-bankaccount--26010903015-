package tr.edu.sakarya.bil002.whitebox;

import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.Random;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.util.ReflectionTestUtils;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Beyaz kutu testi: hesap numarası üretiminin benzersizlik garantisi (R-1.5).
 *
 * Kaynak kod incelemesi: AccountService.generateAccountNumber() rastgele bir sayı üretir ve bu sayının
 * veritabanında zaten var olup olmadığını KONTROL ETMEZ; Account.accountNumber alanında da benzersizlik
 * kısıtı (unique constraint) yoktur. Normalde çakışma ihtimali çok düşüktür (9 milyar olasılık),
 * bu yüzden hata sıradan bir testle görünmez. Beyaz kutu bakış açısıyla, servisin rastgele sayı
 * üretecini (Random) aynı tohumla (seed) iki kez kurarak "şanssız çakışma" durumunu zorlarız.
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
class AccountNumberWhiteBoxTest {

    @Autowired
    private AccountService accountService;

    // R-1.5: "Hiçbir koşulda iki hesap aynı numarayı almamalıdır."
    // KASITLI/KOD HATASI (H-16): Benzersizlik kontrolü olmadığı için aynı numara iki hesaba verilir -> @Tag("hata")
    @Tag("hata")
    @Test
    void createAccount_ayniNumaraUretilirse_ikinciHesapFarkliNumaraAlmali() {
        // Orijinal rastgele sayı üretecini sakla; test bitince geri koyacağız (diğer testler etkilenmesin).
        Object orijinalUretec = ReflectionTestUtils.getField(accountService, "random");
        try {
            // Aynı tohum (42) = aynı sayı dizisi. İlk hesap ile ikinci hesap aynı numarayı "şanssızlıkla" üretir.
            ReflectionTestUtils.setField(accountService, "random", new Random(42));
            Account birinci = accountService.createAccount("Cakisma Bir", "STANDARD", 10.0);

            ReflectionTestUtils.setField(accountService, "random", new Random(42));
            Account ikinci = accountService.createAccount("Cakisma Iki", "STANDARD", 10.0);

            assertNotEquals(birinci.getAccountNumber(), ikinci.getAccountNumber(),
                    "İki farklı hesap aynı hesap numarasını almış (R-1.5 ihlali)");
        } finally {
            ReflectionTestUtils.setField(accountService, "random", orijinalUretec);
        }
    }
}
