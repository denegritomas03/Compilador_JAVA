package lexer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.*;

public class LexicalAnalyzer {
    private List<Token> tokens = new ArrayList<>();
    private int line = 1;

    private static final Set<String> reserved = Set.of(
            "if", "then", "else", "while", "break", "read", "write", "long", "double", "int", "true", "false"
    );

    public List<Token> analyze(String source) {
        String[] lines = source.split("\n");
        for (String l : lines) {
            processLine(l);
            line++;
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
            if (Character.isWhitespace(c)) { i++; col++; continue; }

            // Comentarios de línea
            if (c == '/' && i + 1 < lineText.length() && lineText.charAt(i + 1) == '/') break;

            // Comentarios multilínea
            if (c == '/' && i + 1 < lineText.length() && lineText.charAt(i + 1) == '*') {
                int end = lineText.indexOf("*/", i + 2);
                if (end == -1) {
                    tokens.add(new Token(TokenType.ERROR, "Comentario sin cierre", line, col));
                    return;
                } else {
                    i = end + 2; col += (end - i); continue;
                }
            }

            // Cadenas "texto"
            if (c == '"') {
                int end = lineText.indexOf('"', i + 1);
                if (end == -1) {
                    tokens.add(new Token(TokenType.ERROR, "Cadena sin cierre", line, col));
                    return;
                } else {
                    String text = lineText.substring(i + 1, end);
                    tokens.add(new Token(TokenType.STRING_CONST, text, line, col));
                    i = end + 1; col += text.length() + 2; continue;
                }
            }

            // Operadores relacionales (>=, <=, ==, !=, >, <)
            if (i + 1 < lineText.length()) {
                String two = lineText.substring(i, i + 2);
                switch (two) {
                    case ">=": tokens.add(new Token(TokenType.GE, ">=", line, col)); i += 2; col += 2; continue;
                    case "<=": tokens.add(new Token(TokenType.LE, "<=", line, col)); i += 2; col += 2; continue;
                    case "==": tokens.add(new Token(TokenType.EQ, "==", line, col)); i += 2; col += 2; continue;
                    case "!=": tokens.add(new Token(TokenType.NE, "!=", line, col)); i += 2; col += 2; continue;
                    case "&&": tokens.add(new Token(TokenType.AND, "&&", line, col)); i += 2; col += 2; continue;
                    case "||": tokens.add(new Token(TokenType.OR, "||", line, col)); i += 2; col += 2; continue;
                }
            }

            // Operadores simples
            switch (c) {
                case '>': tokens.add(new Token(TokenType.GT, ">", line, col)); i++; col++; continue;
                case '<': tokens.add(new Token(TokenType.LT, "<", line, col)); i++; col++; continue;
                case '=': tokens.add(new Token(TokenType.ASSIGN, "=", line, col)); i++; col++; continue;
                case '+': tokens.add(new Token(TokenType.PLUS, "+", line, col)); i++; col++; continue;
                case '-': tokens.add(new Token(TokenType.MINUS, "-", line, col)); i++; col++; continue;
                case '*': tokens.add(new Token(TokenType.MULT, "*", line, col)); i++; col++; continue;
                case '/': tokens.add(new Token(TokenType.DIV, "/", line, col)); i++; col++; continue;
                case '(': tokens.add(new Token(TokenType.LPAREN, "(", line, col)); i++; col++; continue;
                case ')': tokens.add(new Token(TokenType.RPAREN, ")", line, col)); i++; col++; continue;
                case '{': tokens.add(new Token(TokenType.LBRACE, "{", line, col)); i++; col++; continue;
                case '}': tokens.add(new Token(TokenType.RBRACE, "}", line, col)); i++; col++; continue;
                case ';': tokens.add(new Token(TokenType.SEMICOLON, ";", line, col)); i++; col++; continue;
                case ',': tokens.add(new Token(TokenType.COMMA, ",", line, col)); i++; col++; continue;
            }

            // Números
            if (Character.isDigit(c)) {
                int start = i;
                while (i < lineText.length() && (Character.isDigit(lineText.charAt(i)) || lineText.charAt(i) == '.')) i++;
                String num = lineText.substring(start, i);
                if (num.contains(".")) tokens.add(new Token(TokenType.DOUBLE_CONST, num, line, col));
                else tokens.add(new Token(TokenType.INT_CONST, num, line, col));
                col += num.length(); continue;
            }

            // Identificadores o palabras reservadas
            if (Character.isLetter(c) || c == '_') {
                int start = i;
                while (i < lineText.length() && (Character.isLetterOrDigit(lineText.charAt(i)) || lineText.charAt(i) == '_')) i++;
                String word = lineText.substring(start, i);
                if (reserved.contains(word)) {
                    TokenType type = switch (word) {
                        case "true", "false" -> TokenType.BOOLEAN_CONST;
                        case "if" -> TokenType.IF;
                        case "then" -> TokenType.THEN;
                        case "else" -> TokenType.ELSE;
                        case "while" -> TokenType.WHILE;
                        case "break" -> TokenType.BREAK;
                        case "read" -> TokenType.READ;
                        case "write" -> TokenType.WRITE;
                        case "long" -> TokenType.LONG;
                        case "double" -> TokenType.DOUBLE;
                        case "int" -> TokenType.INT;
                        default -> TokenType.ERROR;
                    };
                    tokens.add(new Token(type, word, line, col));
                } else {
                    tokens.add(new Token(TokenType.IDENTIFIER, word, line, col));
                }
                col += word.length();
                continue;
            }

            // Si nada coincide
            tokens.add(new Token(TokenType.ERROR, String.valueOf(c), line, col));
            i++; col++;
        }
    }
}
