package org.example

class LogoTokenizer(private val input: String) {
    private var position = 0
    private var lineNumber = 0
    private var columnNumber = 0
    private val tokens = mutableListOf<TokenModel>()

    fun tokenize(): List<TokenModel> {
        while (position < input.length) {
            val char = input[position]
            when {
                char.isWhitespace() -> moveCursor() // Go to next col
                char.isLetter() -> lexWord()
                char.isDigit() -> lexNumber()
                char == '[' -> {
                    tokens.add(TokenModel(TokenType.LBRACKET, "[", lineNumber, columnNumber))
                    moveCursor()
                }
                char == ']' -> {
                    tokens.add(TokenModel(TokenType.RBRACKET, "]", lineNumber, columnNumber))
                    moveCursor()
                }
                char == ':' -> {
                    tokens.add(TokenModel(TokenType.COLON, ":", lineNumber, columnNumber))
                    moveCursor()
                }
                char == '"' -> {
                    tokens.add(TokenModel(TokenType.QUOTE, "\"", lineNumber, columnNumber))
                    moveCursor()
                }
                else -> {
                    tokens.add(TokenModel(TokenType.UNKNOWN, char.toString(), lineNumber, columnNumber))
                    moveCursor()
                }
            }
        }
        tokens.add(TokenModel(TokenType.EOF, "", lineNumber, columnNumber))
        return tokens
    }

    private fun lexNumber() {
        val startColumn = columnNumber
        var text = ""
        while (position < input.length && input[position].isDigit()) {
            text += input[position]
            moveCursor()
        }
        tokens.add(TokenModel(TokenType.NUMBER, text, lineNumber, startColumn))
    }

    private fun lexWord() {
        val startColumn = columnNumber
        var text = ""
        while (position < input.length && (input[position].isLetterOrDigit() || input[position] == '_')) {
            text += input[position]
            moveCursor()
        }

        // If command is not known then we can assume it is identifier
        // Parser will decide whether this is the case or just a typo
        val type = LogoLanguage.DICTIONARY[text.uppercase()] ?: TokenType.IDENTIFIER

        tokens.add(TokenModel(type, text, lineNumber, startColumn))
    }

    private fun moveCursor() {
        if (input[position] == '\n') {
            lineNumber++
            columnNumber = 0
        } else {
            columnNumber++
        }
        position++
    }
}