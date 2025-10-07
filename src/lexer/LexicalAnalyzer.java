package lexer;

import java.io.*;
import java.util.*;
import java.util.regex.*;

public class LexicalAnalyzer {
    private List<Token> tokens = new ArrayList<>();
    private int line = 1;

    // Palabras reservadas
    private static final Set<String> reserved = Set.of(
            "if", "then", "else", "while", "break", "read", "write", "long", "double", "true", "false"
    );

    public List<Token> analyze(String source) {
        String[] lines = source.split("\n");
        int column;

        for (String l : lines) {
            column = 1;

            // Eliminar comentarios tipo //
            if (l.contains("//")) {
                l = l.substring(0, l.indexOf("//"));
            }

            // Ignorar comentarios multilinea (/* ... */)
            l = l.replaceAll("/\\*.*?\\*/", "");

            // Separar por espacios y símbolos
            Matcher matcher = Pattern.compile(
                    "[a-zA-Z_][a-zA-Z0-9_]*|\\d+\\.\\d+|\\d+|==|!=|<=|>=|[+\\-*/=;(){}<>]|\"[^\"]*\""
            ).matcher(l);

            while (matcher.find()) {
                String word = matcher.group();
                Token token = classify(word, line, matcher.start() + 1);
                tokens.add(token);
            }

            line++;
        }

        tokens.add(new Token(TokenType.EOF, "EOF", line, 0));
        return tokens;
    }

    private Token classify(String word, int line, int column) {

        // 🔹 1. Palabras reservadas
        switch (word) {
            case "int":
                return new Token(TokenType.INT, word, line, column);
            case "long":
                return new Token(TokenType.LONG, word, line, column);
            case "double":
                return new Token(TokenType.DOUBLE, word, line, column);
            case "if":
                return new Token(TokenType.IF, word, line, column);
            case "then":
                return new Token(TokenType.THEN, word, line, column);
            case "else":
                return new Token(TokenType.ELSE, word, line, column);
            case "read":
                return new Token(TokenType.READ, word, line, column);
            case "write":
                return new Token(TokenType.WRITE, word, line, column);
        }

        // 🔹 2. Identificadores válidos
        if (word.matches("[_a-zA-Z][_a-zA-Z0-9]*"))
            return new Token(TokenType.IDENTIFIER, word, line, column);

        // 🔹 3. Constantes numéricas
        if (word.matches("\\d+"))
            return new Token(TokenType.INT_CONST, word, line, column);
        if (word.matches("\\d+\\.\\d+"))
            return new Token(TokenType.DOUBLE_CONST, word, line, column);

        switch (word) {
            case "+": return new Token(TokenType.PLUS, "+", line, column);
            case "-": return new Token(TokenType.MINUS, "-", line, column);
            case "*": return new Token(TokenType.MULT, "*", line, column);
            case "/": return new Token(TokenType.DIV, "/", line, column);
            case "=": return new Token(TokenType.ASSIGN, "=", line, column);
            case ";": return new Token(TokenType.SEMICOLON, ";", line, column);
            case "(": return new Token(TokenType.LPAREN, "(", line, column);
            case ")": return new Token(TokenType.RPAREN, ")", line, column);
            case "{": return new Token(TokenType.LBRACE, "{", line, column);
            case "}": return new Token(TokenType.RBRACE, "}", line, column);
            case ">": return new Token(TokenType.GT, ">", line, column);
            case "<": return new Token(TokenType.LT, "<", line, column);
        }

        // 🔹 5. Si nada coincide → error léxico
        return new Token(TokenType.ERROR, word, line, column);

    }
}
