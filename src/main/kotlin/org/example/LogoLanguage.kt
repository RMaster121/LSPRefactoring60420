package org.example

object LogoLanguage {
    val DICTIONARY: Map<String, TokenType> = mapOf(
        "TO" to TokenType.KEYWORD,
        "END" to TokenType.KEYWORD,

        "FD" to TokenType.COMMAND,
        "FORWARD" to TokenType.COMMAND,

        "BK" to TokenType.COMMAND,
        "BACK" to TokenType.COMMAND,

        "RT" to TokenType.COMMAND,
        "RIGHT" to TokenType.COMMAND,

        "LT" to TokenType.COMMAND,
        "LEFT" to TokenType.COMMAND,

        "REPEAT" to TokenType.COMMAND,
        "MAKE" to TokenType.KEYWORD

    )
}