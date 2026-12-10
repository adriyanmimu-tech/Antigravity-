package com.example

import com.example.data.remote.AiRouterClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun extractFilePatches_parsesColonAndCommentPaths() {
        val md = """
            Here is your updated page:
            ```html:index.html
            <h1>Hello AntiGem</h1>
            ```

            And script:
            ```js
            // FILE: app.js
            console.log('ready');
            ```
        """.trimIndent()

        val patches = AiRouterClient.extractFilePatches(md)
        assertEquals(2, patches.size)
        assertEquals("index.html", patches[0].filePath)
        assertTrue(patches[0].content.contains("Hello AntiGem"))
        assertEquals("app.js", patches[1].filePath)
        assertEquals("console.log('ready');", patches[1].content)
    }

    @Test
    fun estimateTokens_returnsPositiveCount() {
        assertTrue(AiRouterClient.estimateTokens("AntiGem mobile IDE") > 0)
    }
}
