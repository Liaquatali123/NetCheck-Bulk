package com.liaquatali.netcheck.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test

class TargetParserTest {
    @Test fun parsesBareDomainAsExplicitTlsEndpoint() {
        val target = TargetParser.parse("example.com")
        assertNotNull(target)
        assertEquals("example.com", target!!.host)
        assertEquals(443, target.port)
        assertEquals("https", target.scheme)
        assertEquals("https://example.com/", target.httpUrl)
    }

    @Test fun parsesHttpAndHttpsUrls() {
        val https = TargetParser.parse("https://example.com/health")
        assertEquals(443, https?.port)
        assertEquals("https", https?.scheme)
        assertEquals("https://example.com/health", https?.httpUrl)
        val http = TargetParser.parse("http://example.com")
        assertEquals(80, http?.port)
        assertEquals("http://example.com/", http?.httpUrl)
    }

    @Test fun explicitTcpSchemeDoesNotImplyTls() {\n        val target = TargetParser.parse("tcp://example.com")\n        assertEquals("tcp", target?.scheme)\n        assertEquals(443, target?.port)\n    }\n\n    @Test fun parsesOnlyTheExplicitHostPort() {
        val target = TargetParser.parse("192.0.2.10:8443")
        assertEquals("192.0.2.10", target?.host)
        assertEquals(8443, target?.port)
    }

    @Test fun rejectsCidrAndNetworkExpansionSyntax() {
        assertNull(TargetParser.parse("192.168.1.0/24"))
        assertNull(TargetParser.parse("tcp://192.168.1.0/24"))
        assertNull(TargetParser.parse("192.168.1.1:443/24"))
        assertNull(TargetParser.parse("*.example.com"))
    }

    @Test fun rejectsAmbiguousOrUnsafeLocalTargets() {
        assertNull(TargetParser.parse(""))
        assertNull(TargetParser.parse("localhost"))
        assertNull(TargetParser.parse("router.local"))
        assertNull(TargetParser.parse("https://user:pass@example.com"))
        assertNull(TargetParser.parse("example.com/path"))
        assertNull(TargetParser.parse("example.com:70000"))
    }
}
