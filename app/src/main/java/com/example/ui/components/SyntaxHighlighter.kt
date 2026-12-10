package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.example.data.model.EditorThemePreset

class CodeSyntaxVisualTransformation(
    private val fileName: String,
    private val theme: EditorThemePreset
) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        return TransformedText(
            text = highlightCode(text.text, fileName, theme),
            offsetMapping = OffsetMapping.Identity
        )
    }

    companion object {
        private val keywordRegex = Regex(
            """\b(fun|val|var|class|data|object|interface|enum|package|import|return|if|else|when|for|while|try|catch|throw|suspend|private|public|override|const|let|function|async|await|export|default|from|new|this|true|false|null|undefined|def|elif|pass|with|as|in|not|and|or|yield|lambda|None|True|False)\b"""
        )
        private val stringRegex = Regex("""("([^"\\]|\\.)*"|'([^'\\]|\\.)*'|`([^`\\]|\\.)*`)""")
        private val commentRegex = Regex("""(//[^\n]*|/\*[\s\S]*?\*/|<!--[\s\S]*?-->|#[^\n]*)""")
        private val numberRegex = Regex("""\b\d+(\.\d+)?\b""")
        private val tagRegex = Regex("""</?[a-zA-Z][a-zA-Z0-9-]*|/>|>""")

        fun highlightCode(code: String, fileName: String, theme: EditorThemePreset): AnnotatedString {
            if (code.length > 24_000) {
                return AnnotatedString(code)
            }
            val ext = fileName.substringAfterLast('.', "").lowercase()
            val kwColor = Color(theme.keywordHex)
            val strColor = Color(theme.stringHex)
            val cmtColor = Color(theme.commentHex)
            val numColor = Color(theme.numberHex)
            val tagColor = Color(theme.tagHex)

            return buildAnnotatedString {
                append(code)

                if (ext == "html" || ext == "htm" || ext == "xml" || ext == "svg") {
                    for (m in tagRegex.findAll(code)) {
                        addStyle(SpanStyle(color = tagColor, fontWeight = FontWeight.Medium), m.range.first, m.range.last + 1)
                    }
                }

                for (m in numberRegex.findAll(code)) {
                    addStyle(SpanStyle(color = numColor), m.range.first, m.range.last + 1)
                }

                for (m in keywordRegex.findAll(code)) {
                    addStyle(SpanStyle(color = kwColor, fontWeight = FontWeight.SemiBold), m.range.first, m.range.last + 1)
                }

                for (m in stringRegex.findAll(code)) {
                    addStyle(SpanStyle(color = strColor), m.range.first, m.range.last + 1)
                }

                for (m in commentRegex.findAll(code)) {
                    val text = m.value
                    if (text.startsWith("#") && (ext == "css" || ext == "html" || ext == "htm")) continue
                    addStyle(SpanStyle(color = cmtColor, fontStyle = FontStyle.Italic), m.range.first, m.range.last + 1)
                }
            }
        }
    }
}
