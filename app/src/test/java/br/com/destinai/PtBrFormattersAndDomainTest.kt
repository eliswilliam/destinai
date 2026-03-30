package br.com.destinai

import br.com.destinai.core.common.PtBrFormatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class PtBrFormattersAndDomainTest {

    @Test
    fun formatBrl_deve_formatar_centavos_no_padrao_brasileiro() {
        val formatted = PtBrFormatters.formatBrl(532000L)
        assertTrue(formatted.contains("5.320,00"))
    }

    @Test
    fun formatDateRangePtBr_no_mesmo_mes_deve_exibir_formato_curto() {
        val start = LocalDate.of(2027, 3, 12)
        val end = LocalDate.of(2027, 3, 19)
        val formatted = PtBrFormatters.formatDateRangePtBr(start, end)
        assertEquals("12 a 19 mar 2027", formatted)
    }

    @Test
    fun formatDurationPtBr_deve_exibir_horas_e_minutos_corretamente() {
        assertEquals("2 h", PtBrFormatters.formatDurationPtBr(120))
        assertEquals("1 h 30", PtBrFormatters.formatDurationPtBr(90))
        assertEquals("45 min", PtBrFormatters.formatDurationPtBr(45))
    }

    @Test
    fun formatTime_deve_exibir_HH_mm() {
        assertEquals("09:00", PtBrFormatters.formatTime(LocalTime.of(9, 0)))
        assertEquals("15:30", PtBrFormatters.formatTime(LocalTime.of(15, 30)))
    }
}
