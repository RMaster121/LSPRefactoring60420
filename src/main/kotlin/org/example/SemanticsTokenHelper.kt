package org.example

import org.eclipse.lsp4j.SemanticTokenTypes

object SemanticTokensHelper {
    val tokenTypesLegend = listOf(
        SemanticTokenTypes.Keyword,
        SemanticTokenTypes.Macro,
        SemanticTokenTypes.Number,
        SemanticTokenTypes.Parameter,
        SemanticTokenTypes.Method
    )

    fun getTokenTypeIndex(tokenType: TokenType, text: String): Int {
        return when (tokenType) {
            TokenType.KEYWORD -> 0
            TokenType.COMMAND -> 1
            TokenType.NUMBER -> 2
            TokenType.COLON, TokenType.QUOTE -> 3
            TokenType.IDENTIFIER -> 4
            else -> -1 // -1 means do not color it
        }
    }
}