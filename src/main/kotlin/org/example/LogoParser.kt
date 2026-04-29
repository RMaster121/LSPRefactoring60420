package org.example

class LogoParser(private val tokens: List<TokenModel>) {
    private var currentToken = 0

    fun parse(): LogoProgram {
        val procedures = mutableListOf<ProcedureDeclaration>()

        while (!isAtEnd()) {
            val token = returnCurrentToken()
            if (token.type == TokenType.KEYWORD && token.text.uppercase() == "TO") {
                val proc = parseProcedure()
                if (proc != null) procedures.add(proc)
            } else {
                moveCursor()
            }
        }
        return LogoProgram(procedures)
    }

    private fun parseProcedure(): ProcedureDeclaration? {
        val toToken = moveCursor() // Eat word "TO"

        if (returnCurrentToken().type != TokenType.IDENTIFIER) {
            System.err.println("Parser error: Expected identifier after 'TO' in line ${toToken.line}")
            return null
        }

        val nameToken = moveCursor() // Eat name

        // TODO
        while (!isAtEnd() && returnCurrentToken().text.uppercase() != "END") {
            moveCursor()
        }

        if (!isAtEnd()) {
            moveCursor() // Eat "END"
        }

        return ProcedureDeclaration(
            name = nameToken.text,
            nameLine = nameToken.line,
            nameColumn = nameToken.column,
            line = toToken.line,
            column = toToken.column
        )
    }

    private fun returnCurrentToken(): TokenModel = tokens[currentToken]

    private fun moveCursor(): TokenModel {
        if (!isAtEnd()) currentToken++
        return tokens[currentToken - 1]
    }

    private fun isAtEnd(): Boolean = returnCurrentToken().type == TokenType.EOF
}