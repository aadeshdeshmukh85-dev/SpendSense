package app;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.web.server.ResponseStatusException;

class SpendSenseTest {
    @Test void exactPaise(){
        assertEquals(101,SpendSense.money(new BigDecimal("1.01")));
        assertEquals(10000000,SpendSense.money(new BigDecimal("100000")));
    }
    @Test void invalidMoney(){
        for(String x:new String[]{"-1","0","0.001","100000.01"})
            assertThrows(ResponseStatusException.class,()->SpendSense.money(new BigDecimal(x)));
    }
    @Test void riskBands() throws Exception {
        Risk model=new Risk();
        assertTrue(model.local(350,false,0)<40);
        assertTrue(model.local(95000,true,5)>=80);
    }
}
