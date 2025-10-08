package parser;

import lexer.*;
import symbols.*;
import java.util.List;

public class SyntaxAnalyzer {
    private final List<Token> tokens;
    private int idx = 0;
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
            case LONG, DOUBLE, INT -> declaration();
            case IDENTIFIER -> assignment();
            case READ, WRITE -> io();
            case IF -> control();
            case WHILE -> whileStmt();
            case BREAK -> {
                advance(); // break
                expect(TokenType.SEMICOLON);
            }
            case LBRACE -> block();
            default -> error("Declaración o sentencia inválida");
        }
    }

    // declaration -> (LONG|DOUBLE|INT) declarator_list ;
    // declarator_list -> declarator ( , declarator )*
    // declarator -> IDENTIFIER ( = expression )?
    private void declaration() {
        Token typeTok = current(); advance(); // tipo
        String typeLex = typeTok.lexeme;

        Token id = expect(TokenType.IDENTIFIER);
        String initValue = "-";
        if (current().type == TokenType.ASSIGN) {
            advance();
            initValue = parseExpressionForValue();
        }
        table.add(id.lexeme, typeLex, initValue, "global", id.line);

        while (current().type == TokenType.COMMA) {
            advance(); // ,
            Token id2 = expect(TokenType.IDENTIFIER);
            String init2 = "-";
            if (current().type == TokenType.ASSIGN) {
                advance();
                init2 = parseExpressionForValue();
            }
            table.add(id2.lexeme, typeLex, init2, "global", id2.line);
        }

        expect(TokenType.SEMICOLON);
    }

    // assignment -> IDENTIFIER = expression ;
    private void assignment() {
        Token id = current();
        if (!table.contains(id.lexeme)) {
            System.err.println("⚠️ Variable '" + id.lexeme + "' no declarada antes de su uso (línea " + id.line + ")");
        }
        advance(); // id
        expect(TokenType.ASSIGN);
        String value = parseExpressionForValue(); // try to get literal if simple
        expect(TokenType.SEMICOLON);
        table.update(id.lexeme, value);
    }

    // io -> read ( IDENTIFIER ) ; | write ( expression ) ;
    private void io() {
        Token ioTok = current();
        advance();
        expect(TokenType.LPAREN);
        if (ioTok.type == TokenType.READ) {
            Token id = expect(TokenType.IDENTIFIER);
            expect(TokenType.RPAREN);
            expect(TokenType.SEMICOLON);
            table.update(id.lexeme, "-"); // value unknown after read
        } else {
            // write(expression)
            parseExpression();
            expect(TokenType.RPAREN);
            expect(TokenType.SEMICOLON);
        }
    }

    // if control
    private void control() {
        advance(); // if
        expect(TokenType.LPAREN);
        parseCondition();
        expect(TokenType.RPAREN);
        expect(TokenType.THEN);
        statement();
        expect(TokenType.ELSE);
        statement();
    }

    // while ( cond ) { statements }
    private void whileStmt() {
        advance(); // while
        expect(TokenType.LPAREN);
        parseCondition();
        expect(TokenType.RPAREN);
        block();
    }

    private void block() {
        expect(TokenType.LBRACE);
        while (current().type != TokenType.RBRACE && current().type != TokenType.EOF) {
            statement();
        }
        expect(TokenType.RBRACE);
    }

    // parseCondition -> handles || and &&
    private void parseCondition() {
        parseOr();
    }

    private void parseOr() {
        parseAnd();
        while (current().type == TokenType.OR) {
            advance();
            parseAnd();
        }
    }

    private void parseAnd() {
        parseNot();
        while (current().type == TokenType.AND) {
            advance();
            parseNot();
        }
    }

    private void parseNot() {
        if (current().type == TokenType.NOT) {
            advance();
            parseNot();
            return;
        }
        parseComparison();
    }

    private void parseComparison() {
        // comparison could be ( expression relop expression ) or parenthesized condition/expression
        if (current().type == TokenType.LPAREN) {
            // could be nested condition or grouped expr
            advance();
            // decide whether it's a condition or arithmetic expression by peeking for relational/logical tokens
            int saveIdx = idx;
            try {
                parseCondition(); // try parse as condition
            } catch (RuntimeException e) {
                // restore and try expression
                idx = saveIdx;
                parseExpression();
            }
            expect(TokenType.RPAREN);
            return;
        }

        // expression (relop expression)
        parseExpression();
        if (isRelOp(current().type)) {
            advance();
            parseExpression();
        } else {
            // standalone expression is allowed in some contexts
        }
    }

    private boolean isRelOp(TokenType t) {
        return switch (t) {
            case GT, LT, GE, LE, EQ, NE -> true;
            default -> false;
        };
    }

    // ----------------- Arithmetic expression parser (precedence) -----------------
    // parseExpression -> term ( (+|-) term )*
    private void parseExpression() {
        parseTerm();
        while (current().type == TokenType.PLUS || current().type == TokenType.MINUS) {
            advance();
            parseTerm();
        }
    }

    private void parseTerm() {
        parseFactor();
        while (current().type == TokenType.MULT || current().type == TokenType.DIV) {
            advance();
            parseFactor();
        }
    }

    private void parseFactor() {
        Token t = current();
        switch (t.type) {
            case INT_CONST, DOUBLE_CONST, IDENTIFIER -> advance();
            case LPAREN -> { advance(); parseExpression(); expect(TokenType.RPAREN); }
            case MINUS -> { advance(); parseFactor(); } // unary minus
            default -> error("Expresión inválida en factor: " + t.lexeme);
        }
    }

    // Helper: try to parse expression and return a simple literal value if the expression is a single literal
    private String parseExpressionForValue() {
        Token t = current();
        if (t.type == TokenType.INT_CONST || t.type == TokenType.DOUBLE_CONST || t.type == TokenType.STRING_CONST || t.type == TokenType.BOOLEAN_CONST) {
            String v = t.lexeme;
            advance();
            return v;
        } else {
            // otherwise consume a full expression (don't compute), return "-"
            parseExpression();
            return "-";
        }
    }

    // ----------------- helpers -----------------
    private Token expect(TokenType expected) {
        Token t = current();
        if (t.type == expected) {
            advance();
            return t;
        } else {
            error("Se esperaba " + expected + " pero se encontró " + t.lexeme);
            return null; // unreachable
        }
    }

    private void advance() {
        if (idx < tokens.size() - 1) idx++;
    }

    private Token current() {
        return tokens.get(idx);
    }

    private void error(String msg) {
        Token t = current();
        throw new RuntimeException("❌ Error sintáctico [línea " + t.line + "]: " + msg);
    }
}
