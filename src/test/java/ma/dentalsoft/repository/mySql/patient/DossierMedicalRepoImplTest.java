package ma.dentalsoft.repository.mySql.patient;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class DossierMedicalRepoImplTest {
    @Test void generatedDossierNumbersMatchTheRequiredFormat() {
        for (int i = 0; i < 1_000; i++) {
            assertTrue(DossierMedicalRepoImpl.generateNumber().matches("DM-[0-9]{8}"));
        }
    }
}
