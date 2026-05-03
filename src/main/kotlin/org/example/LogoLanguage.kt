package org.example

import org.eclipse.lsp4j.SignatureInformation

data class LogoCommandDef(
    val name: String,
    val shortcut: String? = null,
    val tokenType: TokenType,
    val arguments: String? = null,
    val description: String? = null
)

object LogoLanguage {

    private val COMMAND_DEFINITIONS = listOf(
        LogoCommandDef("TO", null, TokenType.KEYWORD),
        LogoCommandDef("END", null, TokenType.KEYWORD),
        LogoCommandDef(
            name = "MAKE",
            shortcut = null,
            tokenType = TokenType.KEYWORD,
            arguments = "\"<name> <value>",
            description = "Creates a new variable or updates an existing one."
        ),
        LogoCommandDef(
            name = "FORWARD",
            shortcut = "FD",
            tokenType = TokenType.COMMAND,
            arguments = "<distance>",
            description = "Moves the turtle forward by the specified distance."
        ),
        LogoCommandDef(
            name = "BACK",
            shortcut = "BK",
            tokenType = TokenType.COMMAND,
            arguments = "<distance>",
            description = "Moves the turtle backward by the specified distance."
        ),
        LogoCommandDef(
            name = "RIGHT",
            shortcut = "RT",
            tokenType = TokenType.COMMAND,
            arguments = "<angle>",
            description = "Rotates the turtle right by the specified angle."
        ),
        LogoCommandDef(
            name = "LEFT",
            shortcut = "LT",
            tokenType = TokenType.COMMAND,
            arguments = "<angle>",
            description = "Rotates the turtle left by the specified angle."
        ),
        LogoCommandDef(
            name = "REPEAT",
            shortcut = null,
            tokenType = TokenType.COMMAND,
            arguments = "<times> [ <commands> ]",
            description = "Repeats a block of commands a specified number of times."
        )
    )

    val DICTIONARY: Map<String, TokenType> = buildMap {
        for (cmd in COMMAND_DEFINITIONS) {
            put(cmd.name, cmd.tokenType)
            if (cmd.shortcut != null) {
                put(cmd.shortcut, cmd.tokenType)
            }
        }
    }

    val SIGNATURES: Map<String, SignatureInformation> = buildMap {
        for (cmd in COMMAND_DEFINITIONS) {
            if (cmd.arguments != null && cmd.description != null) {

                put(cmd.name, SignatureInformation("${cmd.name} ${cmd.arguments}", cmd.description, emptyList()))

                if (cmd.shortcut != null) {
                    put(cmd.shortcut, SignatureInformation("${cmd.shortcut} ${cmd.arguments}", cmd.description, emptyList()))
                }
            }
        }
    }
}