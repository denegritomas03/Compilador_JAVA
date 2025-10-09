package lexer;

import java.util.*;

public class LexicalAnalyzer {

    private List<Token> tokens = new ArrayList<>();
    private int line = 1;
    private List<String> sourceLines; // ✅ ahora guardamos todas las líneas para manejar comentarios anidados

    private static final Set<String> reserved = Set.of(
            "if", "then", "else", "while", "break", "read", "write", "long", "double", "int", "true", "false", "bool", "main", "procedure"
    );

    public List<Token> analyze(String source) {
        sourceLines = Arrays.asList(source.split("\n"));
        for (line = 1; line <= sourceLines.size(); line++) {
            processLine(sourceLines.get(line - 1));
        }
        tokens.add(new Token(TokenType.EOF, "EOF", line, 0));
        return tokens;
    }

    private void processLine(String lineText) {
        int i = 0;
        int col = 1;

        while (i < lineText.length()) {
            char c = lineText.charAt(i);

            // Ignorar espacios
            if (Character.isWhitespace(c)) {
                i++;
                col++;
                continue;
            }

            // ------------------------------
            // 🔹 COMENTARIOS
            // ------------------------------
            if (c == '/' && i + 1 < lineText.length()) {
                char next = lineText.charAt(i + 1);

                // Comentario de una línea //
                if (next == '/') {
                    // Ignora el resto de la línea
                    return;
                }

                // Comentario multilínea /* ... */
                if (next == '*') {
                    int result = handleComment(i + 2, line, col + 2);
                    if (result == -1) {
                        System.err.println("Error léxico [línea " + line + "]: comentario sin cierre");
                        // ⚠️ No agregamos token de error para que no aparezca en TOKENS DETECTADOS
                        return;
                    } else {
                        // El comentario terminó correctamente
                        line = result; // actualizar si avanzó varias líneas
                        return;
                    }
                }
            }

            // ------------------------------
            // Cadenas de texto "..."
            // ------------------------------
            if (c == '"') {
                int end = lineText.indexOf('"', i + 1);
                if (end == -1) {
                    tokens.add(new Token(TokenType.ERROR, "Cadena sin cierre", line, col));
                    System.err.println("Error léxico [línea " + line + "]: cadena sin cierre de comillas");
                    return;
                } else {
                    String text = lineText.substring(i + 1, end);
                    tokens.add(new Token(TokenType.STRING_CONST, text, line, col));
                    i = end + 1;
                    col += text.length() + 2;
                    continue;
                }
            }

            // ------------------------------
            // Resto del análisis (igual que antes)
            // ------------------------------
            // Operadores relacionales (>=, <=, ==, !=, &&, ||, etc.)
            if (i + 1 < lineText.length()) {
                String two = lineText.substring(i, i + 2);
                switch (two) {
                    case ">=" -> {
                        tokens.add(new Token(TokenType.GE, ">=", line, col));
                        i += 2;
                        col += 2;
                        continue;
                    }
                    case "<=" -> {
                        tokens.add(new Token(TokenType.LE, "<=", line, col));
                        i += 2;
                        col += 2;
                        continue;
                    }
                    case "==" -> {
                        tokens.add(new Token(TokenType.EQ, "==", line, col));
                        i += 2;
                        col += 2;
                        continue;
                    }
                    case "!=" -> {
                        tokens.add(new Token(TokenType.NE, "!=", line, col));
                        i += 2;
                        col += 2;
                        continue;
                    }
                    case "&&" -> {
                        tokens.add(new Token(TokenType.AND, "&&", line, col));
                        i += 2;
                        col += 2;
                        continue;
                    }
                    case "||" -> {
                        tokens.add(new Token(TokenType.OR, "||", line, col));
                        i += 2;
                        col += 2;
                        continue;
                    }
                }
            }

            // Operadores simples (igual que antes)
            switch (c) {
                case '>', '<', '=', '+', '-', '*', '/', '(', ')', '{', '}', ';', ',' -> {
                    TokenType type = switch (c) {
                        case '>' ->
                            TokenType.GT;
                        case '<' ->
                            TokenType.LT;
                        case '=' ->
                            TokenType.ASSIGN;
                        case '+' ->
                            TokenType.PLUS;
                        case '-' ->
                            TokenType.MINUS;
                        case '*' ->
                            TokenType.MULT;
                        case '/' ->
                            TokenType.DIV;
                        case '(' ->
                            TokenType.LPAREN;
                        case ')' ->
                            TokenType.RPAREN;
                        case '{' ->
                            TokenType.LBRACE;
                        case '}' ->
                            TokenType.RBRACE;
                        case ';' ->
                            TokenType.SEMICOLON;
                        case ',' ->
                            TokenType.COMMA;
                        default ->
                            TokenType.ERROR;
                    };
                    tokens.add(new Token(type, String.valueOf(c), line, col));
                    i++;
                    col++;
                    continue;
                }
            }

            // Números
            if (Character.isDigit(c)) {
                int start = i;
                while (i < lineText.length() && (Character.isDigit(lineText.charAt(i)) || lineText.charAt(i) == '.')) {
                    i++;
                }
                String num = lineText.substring(start, i);
                if (num.contains(".")) {
                    tokens.add(new Token(TokenType.DOUBLE_CONST, num, line, col));
                } else {
                    tokens.add(new Token(TokenType.INT_CONST, num, line, col));
                }
                col += num.length();
                continue;
            }

            // Identificadores o palabras reservadas
            if (Character.isLetter(c) || c == '_') {
                int start = i;
                while (i < lineText.length() && (Character.isLetterOrDigit(lineText.charAt(i)) || lineText.charAt(i) == '_')) {
                    i++;
                }
                String word = lineText.substring(start, i);
                if (reserved.contains(word)) {
                    TokenType type = switch (word) {
                        case "true", "false" ->
                            TokenType.BOOLEAN_CONST;
                        case "if" ->
                            TokenType.IF;
                        case "then" ->
                            TokenType.THEN;
                        case "else" ->
                            TokenType.ELSE;
                        case "while" ->
                            TokenType.WHILE;
                        case "break" ->
                            TokenType.BREAK;
                        case "read" ->
                            TokenType.READ;
                        case "write" ->
                            TokenType.WRITE;
                        case "long" ->
                            TokenType.LONG;
                        case "double" ->
                            TokenType.DOUBLE;
                        case "int" ->
                            TokenType.INT;
                        case "bool" ->
                            TokenType.BOOL;
                        case "main" ->
                            TokenType.MAIN;
                        case "procedure" ->
                            TokenType.PROCEDURE;
                        default ->
                            TokenType.ERROR;
                    };
                    tokens.add(new Token(type, word, line, col));
                } else {
                    tokens.add(new Token(TokenType.IDENTIFIER, word, line, col));
                }
                col += word.length();
                continue;
            }

            // ❌ Si nada coincide
            System.err.println("Error léxico [línea " + line + "]: símbolo no reconocido '" + c + "'");
            tokens.add(new Token(TokenType.ERROR, String.valueOf(c), line, col));
            i++;
            col++;
        }
    }

    /**
     * Maneja comentarios multilínea con soporte para anidados.
     *
     * @param startIndex posición inicial en la línea actual
     * @param startLine línea donde empieza el comentario
     * @param startCol columna donde empieza
     * @return número de línea donde terminó, o -1 si nunca se cerró
     */
    private int handleComment(int startIndex, int startLine, int startCol) {
        int localLine = startLine - 1;
        int i = startIndex;
        int nesting = 1;

        while (localLine < sourceLines.size()) {
            String currentLine = sourceLines.get(localLine);
            while (i < currentLine.length() - 1) {
                char ch = currentLine.charAt(i);
                char next = currentLine.charAt(i + 1);

                if (ch == '/' && next == '*') {
                    nesting++;
                    i += 2;
                    continue;
                } else if (ch == '*' && next == '/') {
                    nesting--;
                    i += 2;
                    if (nesting == 0) {
                        return localLine + 1; // éxito
                    }
                    continue;
                }
                i++;
            }

            localLine++;
            i = 0;
        }

        // Si llegó hasta el final sin cerrar
        return -1;
    }
}
