package uy.topcat.pd_backend.validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import uy.topcat.pd_backend.exception.BusinessException;

import static org.junit.jupiter.api.Assertions.*;

class CiValidationTest {

    private final CiValidation validator = new CiValidation();

    @ParameterizedTest
    @ValueSource(strings = {
        "11111111",
        "12345672",
        "1234561",
        "123458"
    })
    void esValida_aceptaSoloDigitosValidos(String ci) {
        assertTrue(validator.isValid(ci, null), "Debió aceptar: " + ci);
        assertTrue(CedulaUruguaya.esValida(ci), "Debió aceptar: " + ci);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        "   ",
        "abc",
        "1234567a",
        "abc12345672",
        "1.234.567-2",
        "1234567-2",
        "123.456-1",
        "12.345-8",
        " 12345672 ",
        "1..234.567-2",
        "1234567--2",
        "12/345/678",
        "---",
        "12345",
        "123456789",
        "00000000",
        "0.000.000-0",
        "12345678",
        "1.234.567-8",
        "123.456-9",
        "12.345-0"
    })
    void esValida_rechazaFormatosYEntradasInvalidasSinExcepciones(String ci) {
        assertFalse(validator.isValid(ci, null), "Debió rechazar: " + ci);
        assertFalse(CedulaUruguaya.esValida(ci), "Debió rechazar: " + ci);
    }

    @Test
    void normalizar_devuelveSoloDigitosParaValidas() {
        assertEquals("12345672", CedulaUruguaya.normalizar("12345672"));
        assertEquals("1234561", CedulaUruguaya.normalizar("1234561"));
        assertEquals("123458", CedulaUruguaya.normalizar("123458"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "abc", "12345", "1.234.567-2", "1234567-2", " 12345672 ", "12345678", "00000000"})
    void normalizar_lanzaBusinessExceptionParaInvalidas(String ci) {
        assertThrows(BusinessException.class, () -> CedulaUruguaya.normalizar(ci));
    }

    @Test
    void normalizarParaBusqueda_normalizaSoloEntradasNumericas() {
        assertEquals("50000033", CedulaUruguaya.normalizarParaBusqueda("5.000.003-3"));
        assertEquals("5000", CedulaUruguaya.normalizarParaBusqueda("5.000"));
        assertEquals("Ana", CedulaUruguaya.normalizarParaBusqueda(" Ana "));
        assertEquals("---", CedulaUruguaya.normalizarParaBusqueda("---"));
        assertEquals("", CedulaUruguaya.normalizarParaBusqueda(null));
    }
}
