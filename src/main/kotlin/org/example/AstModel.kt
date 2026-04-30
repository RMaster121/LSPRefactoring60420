package org.example

sealed class AstNode {
    abstract val line: Int
    abstract val column: Int
}

data class LogoProgram(
    val procedures: List<ProcedureDeclaration>,
    val variables: List<VariableDeclaration>
)

data class ProcedureDeclaration(
    val name: String,
    val nameLine: Int,
    val nameColumn: Int,
    override val line: Int,
    override val column: Int
) : AstNode()

data class VariableDeclaration(
    val name: String,
    val nameLine: Int,
    val nameColumn: Int,
    override val line: Int,
    override val column: Int
) : AstNode()

data class CommandNode(
    val commandName: String,
    override val line: Int,
    override val column: Int
) : AstNode()