package com.gabrielrbro.brisa

import com.gabrielrbro.brisa.atualizacao.lerRelease
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AtualizadorTest {
    private fun release(tag: String, arquivos: String) =
        """{"tag_name":"$tag","body":" Novidades ","assets":[$arquivos]}"""

    private val apk =
        """{"name":"Brisa.apk","digest":"sha256:abc123","browser_download_url":"https://exemplo/Brisa.apk"}"""

    @Test
    fun `le numero, endereco e conferencia do APK`() {
        val v = lerRelease(release("v1.0.42", """{"name":"notas.txt","digest":"sha256:x"},$apk"""))!!
        assertEquals(42, v.numero)
        assertEquals("1.0.42", v.nome)
        assertEquals("Novidades", v.notas)
        assertEquals("https://exemplo/Brisa.apk", v.apk)
        assertEquals("abc123", v.sha256)
    }

    @Test
    fun `ignora release sem APK, sem conferencia ou com tag estranha`() {
        assertNull(lerRelease(release("v1.0.42", "")))
        assertNull(lerRelease(release("v1.0.42", """{"name":"Brisa.apk","browser_download_url":"https://x"}""")))
        assertNull(lerRelease(release("beta", apk)))
    }
}
