package org.example


enum class TokenType {
    COMMAND,
    KEYWORD,
    NUMBER,
    IDENTIFIER,
    UNKNOWN,
    EOF
}

data class TokenModel(
    val type: TokenType,
    val text: String,
    val line: Int,
    val column: Int
)