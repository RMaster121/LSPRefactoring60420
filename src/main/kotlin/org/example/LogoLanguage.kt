package org.example

import org.eclipse.lsp4j.ParameterInformation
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
        // Keywords
        LogoCommandDef("TO", null, TokenType.KEYWORD),
        LogoCommandDef("END", null, TokenType.KEYWORD),
        LogoCommandDef("DEFINE", null, TokenType.KEYWORD, "PROCNAME inputs ... statements ...", "Define a new named procedure with optional inputs"),
        LogoCommandDef("DEF", null, TokenType.KEYWORD, "PROCNAME", "Outputs the definition of a named procedure as a string"),
        LogoCommandDef("MAKE", null, TokenType.KEYWORD, "\"varname expr", "Update a variable or define a new global variable."),
        LogoCommandDef("NAME", null, TokenType.KEYWORD, "expr \"varname", "Like make but with the inputs reversed"),
        LogoCommandDef("LOCALMAKE", null, TokenType.KEYWORD, "\"varname expr", "Define a variable in the local scope"),
        LogoCommandDef("THING", null, TokenType.KEYWORD, "VARNAME", "Outputs the value of variable."),

        // Control Structures
        LogoCommandDef("REPEAT", null, TokenType.COMMAND, "X [ statements ... ]", "Repeat statements X times"),
        LogoCommandDef("FOR", null, TokenType.KEYWORD, "[var start limit step] [ statements ...]", "Typical for loop."),
        LogoCommandDef("REPCOUNT", null, TokenType.COMMAND, null, "Outputs the current iteration number of the current repeat or forever"),
        LogoCommandDef("IF", null, TokenType.KEYWORD, "expr [statement]", "Execute statement if expression is true"),
        LogoCommandDef("IFELSE", null, TokenType.KEYWORD, "expr [statementTrue] [statementFalse]", "Execute statementTrue if true else execute statementFalse"),
        LogoCommandDef("TEST", null, TokenType.KEYWORD, "expr", "Test the specified expression, save the result in the local scope"),
        LogoCommandDef("IFTRUE", null, TokenType.KEYWORD, "[statements]", "Run statements if test was true"),
        LogoCommandDef("IFFALSE", null, TokenType.KEYWORD, "[statements]", "Run statements if test was false"),
        LogoCommandDef("WAIT", null, TokenType.COMMAND, "X", "Will cause the turtle to wait X (60ths of seconds)"),
        LogoCommandDef("BYE", null, TokenType.COMMAND, null, "Terminate the program"),
        LogoCommandDef("DOTIMES", null, TokenType.KEYWORD, "[varname times] [ statements ...]", "Run the statements the specified number of times."),
        LogoCommandDef("DO.WHILE", null, TokenType.KEYWORD, "[ statements ...] expr", "Runs statements at least once, and repeats while expr is true."),
        LogoCommandDef("WHILE", null, TokenType.KEYWORD, "[expr] [ statements ...]", "Runs statements only while the expression remains true."),
        LogoCommandDef("DO.UNTIL", null, TokenType.KEYWORD, "[ statements ...] [expr]", "Runs statements at least once, and repeats while expr is false."),
        LogoCommandDef("UNTIL", null, TokenType.KEYWORD, "[expr] [ statements ...]", "Runs statements only while the expression remains false."),

        // Turtle Motion
        LogoCommandDef("FORWARD", "FD", TokenType.COMMAND, "X", "Moves the turtle X points"),
        LogoCommandDef("BACK", "BK", TokenType.COMMAND, "X", "The turtle backs X points"),
        LogoCommandDef("LEFT", "LT", TokenType.COMMAND, "X", "Rotate the turtle left X degrees"),
        LogoCommandDef("RIGHT", "RT", TokenType.COMMAND, "X", "Rotate the turtle right X degrees"),
        LogoCommandDef("HOME", null, TokenType.COMMAND, null, "Moves the turtle to center, pointing upwards"),
        LogoCommandDef("SETX", null, TokenType.COMMAND, "NUM_x", "Move turtle to the specified X location"),
        LogoCommandDef("SETY", null, TokenType.COMMAND, "NUM_y", "Move turtle to the specified Y location"),
        LogoCommandDef("SETXY", "SETPOS", TokenType.COMMAND, "NUM_X NUM_Y", "Move turtle to the specified location"),
        LogoCommandDef("SETHEADING", "SETH", TokenType.COMMAND, "NUM", "Rotate the turtle to the specified heading"),
        LogoCommandDef("ARC", null, TokenType.COMMAND, "ANGLE RADIUS", "Will create an arc distance RADIUS covering ANGLE angle"),
        LogoCommandDef("ELLIPSE", null, TokenType.COMMAND, "WIDTH HEIGHT", "Will create an ellipse with Width and height"),

        // Turtle Motion Queries
        LogoCommandDef("POS", null, TokenType.COMMAND, null, "Outputs the current turtle position as [x y]"),
        LogoCommandDef("XCOR", null, TokenType.COMMAND, null, "Outputs the current turtle X position"),
        LogoCommandDef("YCOR", null, TokenType.COMMAND, null, "Outputs the current turtle Y position"),
        LogoCommandDef("HEADING", null, TokenType.COMMAND, null, "Outputs the current turtle heading"),
        LogoCommandDef("TOWARDS", null, TokenType.COMMAND, "[ x y ]", "Outputs the heading towards the specified [x y] coordinates"),

        // Turtle & Window / Pen Control
        LogoCommandDef("SHOWTURTLE", "ST", TokenType.COMMAND, null, "Show the turtle"),
        LogoCommandDef("HIDETURTLE", "HT", TokenType.COMMAND, null, "Hide the turtle"),
        LogoCommandDef("CLEARSCREEN", "CS", TokenType.COMMAND, null, "Will clear the screen and return the turtle home"),
        LogoCommandDef("CLEAN", null, TokenType.COMMAND, null, "Will clear the screen but leave the turtle position"),
        LogoCommandDef("FILL", null, TokenType.COMMAND, null, "Does a paint bucket flood fill at the turtle's position"),
        LogoCommandDef("FILLED", null, TokenType.COMMAND, "fillcolor [ statements ... ]", "Fill the region traced by the turtle with fillcolor"),
        LogoCommandDef("LABEL", null, TokenType.COMMAND, "expr", "Draw a word on the graphics display at the turtle location"),
        LogoCommandDef("SETLABELHEIGHT", null, TokenType.COMMAND, "expr", "Set the height for text drawn by label, in pixels"),
        LogoCommandDef("WRAP", null, TokenType.COMMAND, null, "If the turtle moves off the edge of the screen it will continue on the other side"),
        LogoCommandDef("WINDOW", null, TokenType.COMMAND, null, "The turtle can move past the edges of the screen, unbounded."),
        LogoCommandDef("FENCE", null, TokenType.COMMAND, null, "If the turtle attempts to move past the edge of the screen it will stop."),
        LogoCommandDef("PENUP", "PU", TokenType.COMMAND, null, "Turtle stops leaving a trail"),
        LogoCommandDef("PENDOWN", "PD", TokenType.COMMAND, null, "The turtle will leave a trail"),
        LogoCommandDef("SETCOLOR", "SETPENCOLOR", TokenType.COMMAND, "color_value", "Will set the turtle color (index 0-15 or [r g b])"),
        LogoCommandDef("SETWIDTH", "SETPENSIZE", TokenType.COMMAND, "X", "Will set the pen width to X"),
        LogoCommandDef("CHANGESHAPE", "CSH", TokenType.COMMAND, "X_or_STR", "Will change the turtle to another shape (0=turtle, 1=cat, etc.)"),

        // Turtle & Pen Queries
        LogoCommandDef("SHOWNP", "SHOWN?", TokenType.COMMAND, null, "Outputs 1 if the turtle is shown, 0 if hidden"),
        LogoCommandDef("LABELSIZE", null, TokenType.COMMAND, null, "Outputs the height of text drawn by label"),
        LogoCommandDef("PENDOWNP", "PENDOWN?", TokenType.COMMAND, null, "Outputs 1 if the pen is down, 0 otherwise"),
        LogoCommandDef("PENCOLOR", "PC", TokenType.COMMAND, null, "Outputs the current pen color"),
        LogoCommandDef("PENSIZE", null, TokenType.COMMAND, null, "Outputs a two element list with the pen width and height"),

        // Lists
        LogoCommandDef("LIST", null, TokenType.COMMAND, "thing1 thing2", "Create a new list from the inputs"),
        LogoCommandDef("FIRST", null, TokenType.COMMAND, "listname", "Outputs the first item from the list"),
        LogoCommandDef("BUTFIRST", null, TokenType.COMMAND, "listname", "Outputs all the items of listname except for the first item"),
        LogoCommandDef("LAST", null, TokenType.COMMAND, "listname", "Outputs the last item from the list"),
        LogoCommandDef("BUTLAST", null, TokenType.COMMAND, "listname", "Outputs all the items of listname except for the last item"),
        LogoCommandDef("ITEM", null, TokenType.COMMAND, "index listname", "Outputs the indexlist item of the list or array"),
        LogoCommandDef("PICK", null, TokenType.COMMAND, "listname", "Outputs one item from a list, at random"),

        // =======================
        // Matematyka (Math)
        // =======================
        LogoCommandDef("SUM", null, TokenType.COMMAND, "X Y", "Will sum x+y"),
        LogoCommandDef("MINUS", null, TokenType.COMMAND, "X Y", "Returns x-y"),
        LogoCommandDef("RANDOM", null, TokenType.COMMAND, "X", "Will choose a random number between 0 and X-1"),
        LogoCommandDef("MODULO", null, TokenType.COMMAND, "expr1 expr2", "Outputs the remainder (modulus)"),
        LogoCommandDef("POWER", null, TokenType.COMMAND, "base exp", "base power exp"),

        // Receivers
        LogoCommandDef("READWORD", null, TokenType.COMMAND, null, "Prompt the user for a line of input. Outputs a single word."),
        LogoCommandDef("READLIST", null, TokenType.COMMAND, null, "Prompt the user for a line of input. Outputs a list of words."),

        // Predicates - true/false
        LogoCommandDef("WORDP", "WORD?", TokenType.COMMAND, "thing", "Returns true (1) if thing is a word"),
        LogoCommandDef("LISTP", "LIST?", TokenType.COMMAND, "thing", "Returns true (1) if thing is a list"),
        LogoCommandDef("ARRAYP", "ARRAY?", TokenType.COMMAND, "thing", "Returns true (1) if thing is an array"),
        LogoCommandDef("NUMBERP", "NUMBER?", TokenType.COMMAND, "thing", "Returns true (1) if thing is a number"),
        LogoCommandDef("EMPTYP", "EMPTY?", TokenType.COMMAND, "thing", "Test if thing is an empty list or empty string."),
        LogoCommandDef("EQUALP", "EQUAL?", TokenType.COMMAND, "expr1 expr2", "Test if expressions are equal."),
        LogoCommandDef("NOTEQUALP", "NOTEQUAL?", TokenType.COMMAND, "expr1 expr2", "Test if expressions are not equal."),
        LogoCommandDef("BEFOREP", "BEFORE?", TokenType.COMMAND, "thing1 thing2", "Test string collation order."),
        LogoCommandDef("SUBSTRINGP", "SUBSTRING?", TokenType.COMMAND, "thing1 thing2", "Test if thing1 is a substring of thing2.")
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

                val paramInfo = ParameterInformation(cmd.arguments)
                val paramsList = listOf(paramInfo)

                put(cmd.name, SignatureInformation("${cmd.name} ${cmd.arguments}", cmd.description, paramsList))

                if (cmd.shortcut != null) {
                    put(cmd.shortcut, SignatureInformation("${cmd.shortcut} ${cmd.arguments}", cmd.description, paramsList))
                }
            }
        }
    }
}