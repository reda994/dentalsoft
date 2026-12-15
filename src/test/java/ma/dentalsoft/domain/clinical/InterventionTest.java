package ma.dentalsoft.domain.clinical;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InterventionTest {
    @Test
    void subtotalMultipliesQuantityAndRoundsHalfUpToTwoDecimals() {
        Intervention intervention = new Intervention();
        intervention.setQuantite(3);
        intervention.setPrixUnitaire(new BigDecimal("12.345"));

        assertEquals(new BigDecimal("37.04"), intervention.getSousTotal());
    }
}
