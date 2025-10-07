package parser;

import lexer.*;
import symbols.*;
import java.util.List;

public class SyntaxAnalyzer {
    private final List<Token> tokens;
    private int index = 0;
    private final SymbolTable table;

    public SyntaxAnalyzer(List<Token> tokens, SymbolTable table) {
        this.tokens = tokens;
        this.table = table;
    }

    public void parse() {
        while (current().type != TokenType.EOF) {
            statement();
        }
        System.out.println("✅ Análisis sintáctico completado sin errores.");
    }

    private void statement() {
        Token t = current();
        switch (t.type) {
            case INT:
            case LONG:
            case DOUBLE:
                declaration();
                break;
            case IDENTIFIER:
                assignment();
                break;
            case READ:
            case WRITE:
                io();
                break;
            case IF:
                control();
                break;
            default:
                error("Declaración o sentencia inválida");
        }
    }

    // declaration -> (INT|LONG|DOUBLE) IDENTIFIER ( = expression )? ;
    private void declaration() {
        Token typeToken = current(); // token tipo
        advance(); // consumimos tipo
        Token idToken = expect(TokenType.IDENTIFIER); // obtenemos identificador

        String initValue = "-";
        if (current().type == TokenType.ASSIGN) {
            advance(); // =
            // Si la expresión es un literal simple, capturamos su lexema para mostrar en la tabla.
            initValue = parseExpressionForValue();
        }

        table.add(idToken.lexeme, typeToken.lexeme, initValue, "global", idToken.line);
        expect(TokenType.SEMICOLON);
    }

    // assignment -> IDENTIFIER = expression ;
    private void assignment() {
        Token idToken = current();
        if (!table.contains(idToken.lexeme)) {
            System.err.println("⚠️ Variable '" + idToken.lexeme + "' no declarada antes de su uso (línea " + idToken.line + ")");
        }
        advance(); // identificador
        expect(TokenType.ASSIGN);

        String value = "-";
        if (current().type == TokenType.INT_CONST || current().type == TokenType.DOUBLE_CONST) {
            value = current().lexeme;
            advance();
        } else {
            expression(); // consume la expresión aunque no calculemos valor
        }

        expect(TokenType.SEMICOLON);
        table.update(idToken.lexeme, value);
    }

    // io -> read(write) ( IDENTIFIER ) ;
    private void io() {
        Token ioToken = current();
        advance(); // read/write
        expect(TokenType.LPAREN);
        Token id = expect(TokenType.IDENTIFIER);
        expect(TokenType.RPAREN);
        expect(TokenType.SEMICOLON);

        // Si es read, valor desconocido; si es write, no cambiamos la tabla.
        if (ioToken.type == TokenType.READ) {
            table.update(id.lexeme, "-");
        }
    }

    // control -> if ( condition ) then statement else statement
    private void control() {
        advance(); // if
        expect(TokenType.LPAREN);
        condition();
        expect(TokenType.RPAREN);
        expect(TokenType.THEN);
        statement();
        expect(TokenType.ELSE);
        statement();
    }

    private void condition() {
        expect(TokenType.IDENTIFIER);
        expectOneOf(TokenType.GT, TokenType.LT, TokenType.GE, TokenType.LE, TokenType.EQ, TokenType.NEQ);
        if (current().type == TokenType.INT_CONST || current().type == TokenType.DOUBLE_CONST || current().type == TokenType.IDENTIFIER) {
            advance();
        } else {
            error("Se esperaba un valor o identificador en la condición");
        }
    }

    // ----------------- Expresiones (simple, para parsing) -----------------
    // parseExpressionForValue intenta devolver un valor simple (si la expr empieza por un literal).
    private String parseExpressionForValue() {
        if (current().type == TokenType.INT_CONST || current().type == TokenType.DOUBLE_CONST) {
            String v = current().lexeme;
            advance();
            return v;
        } else {
            // Consumir la expresión (no calcular), para que el parser avance correctamente.
            expression();
            return "-";
        }
    }

    private void expression() {
        term();
        while (current().type == TokenType.PLUS || current().type == TokenType.MINUS) {
            advance();
            term();
        }
    }

    private void term() {
        factor();
        while (current().type == TokenType.MULT || current().type == TokenType.DIV) {
            advance();
            factor();
        }
    }

    private void factor() {
        Token t = current();
        switch (t.type) {
            case IDENTIFIER:
            case INT_CONST:
            case DOUBLE_CONST:
                advance();
                break;
            case LPAREN:
                advance();
                expression();
                expect(TokenType.RPAREN);
                break;
            default:
                error("Expresión inválida");
        }
    }
    // ----------------------------------------------------------------------

    // helpers
    private Token expect(TokenType expected) {
        Token t = current();
        if (t.type == expected) {
            advance();
            return t;
        } else {
            error("Se esperaba " + expected + " pero se encontró " + t.lexeme);
            return null; // unreachable (error lanza excepción), pero satisface compilador
        }
    }

    private void expectOneOf(TokenType... options) {
        for (TokenType opt : options) {
            if (current().type == opt) {
                advance();
                return;
            }
        }
        error("Operador de comparación inválido");
    }

    private void advance() {
        if (index < tokens.size() - 1) index++;
    }

    private Token current() {
        return tokens.get(index);
    }

    private void error(String msg) {
        Token t = current();
        throw new RuntimeException("❌ Error sintáctico [línea " + t.line + "]: " + msg);
    }
}
