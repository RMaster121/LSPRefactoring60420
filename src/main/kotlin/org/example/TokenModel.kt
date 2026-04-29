package org.example


enum class TokenType {
    COMMAND,
    KEYWORD,
    NUMBER,
    IDENTIFIER,
    UNKNOWN,
    EOF,
    LBRACKET,
    RBRACKET,
    COLON,
    QUOTE
}

data class TokenModel(
    val type: TokenType,
    val text: String,
    val line: Int,
    val column: Int
)