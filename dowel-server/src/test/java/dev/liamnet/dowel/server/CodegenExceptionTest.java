package dev.liamnet.dowel.server;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

class CodegenExceptionTest {

    @Test
    void namesTheCodeAfterTheClass() {
        assertEquals("QUOTA_EXCEEDED", new QuotaExceededException(5).code(), "the class name without Exception");
    }

    @Test
    void sendsOnlyInstanceFieldsAsParams() {
        assertEquals(Map.of("limit", 5), new QuotaExceededException(5).params(), "static fields aren't params");
    }
}
