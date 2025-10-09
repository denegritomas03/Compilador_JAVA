package parser;

import java.util.ArrayList;
import lexer.*;
import symbols.*;
import java.util.List;

public class SyntaxAnalyzer {

    private final List<Token> tokens;
    private int idx = 0;
    private final SymbolTable table;
    private final List<String> warningsShown = new ArrayList<>();

    public SyntaxAnalyzer(List<Token> tokens, SymbolTable table) {
        this.tokens = tokens;
        this.table = table;
    }

    public void parse() {
        while (current().type != TokenType.EOF) {
            statement("global");
        }
        System.out.println("✅ Análisis sintáctico completado sin errores.");
    }

// ----------------------------------------------------------
// MÉTODOS AUXILIARES PARA CONTROLAR EL FLUJO DE TOKENS
// ----------------------------------------------------------
// Verifica si el token actual coincide con el tipo esperado sin avanzar
    private boolean check(TokenType type) {
        if (isAtEnd()) {
            return false;
        }
        return current().type == type;
    }

// Indica si llegamos al final de la lista de tokens
    private boolean isAtEnd() {
        return current().type == TokenType.EOF;
    }

// ----------------------------------------------------------
// Verifica si una expresión tiene naturaleza booleana
// ----------------------------------------------------------
    private boolean isBooleanExpression(String exprType) {
        // Permitir comparaciones o expresiones con operadores lógicos
        return exprType.contains("==") || exprType.contains("!=")
                || exprType.contains(">") || exprType.contains("<")
                || exprType.contains("&&") || exprType.contains("||");
    }

    // ----------------------------- STATEMENT --------------------------------
    private void statement(String scope) {
        Token t = current();
        switch (t.type) {
            case ERROR -> {
                System.err.println("⚠️ Token no reconocido '" + t.lexeme + "' (línea " + t.line + ")");
                advance();
            }
            case LONG, DOUBLE, INT, BOOL ->
                declaration(scope);
            case IDENTIFIER ->
                assignment(scope);
            case READ, WRITE ->
                io();
            case IF ->
                control(scope);
            case WHILE -> {
                advance();
                expect(TokenType.LPAREN);

                String conditionType = parseExpressionForValue();

                if (!(conditionType.equals("bool") || isBooleanExpression(conditionType))) {
                    System.err.println("⚠️ Error semántico [línea " + current().line + "]: la condición del 'while' debe ser booleana");
                }

                expect(TokenType.RPAREN);
                expect(TokenType.LBRACE);

                while (!check(TokenType.RBRACE) && !isAtEnd()) {
                    statement(scope);
                }

                expect(TokenType.RBRACE);
            }
            case BREAK -> {
                advance();
                expect(TokenType.SEMICOLON);
            }
            case LBRACE ->
                block(scope);

            // ✅ Ahora manejamos correctamente las definiciones y llamadas
            case MAIN ->
                parseFunction("main", scope);
            case PROCEDURE ->
                parseProcedure(scope);
            default ->
                error("Declaración o sentencia inválida");
        }
    }

    // ----------------------------- FUNCIONES Y PROCEDIMIENTOS -----------------------------
    private void parseFunction(String name, String parentScope) {
        advance(); // main
        expect(TokenType.LPAREN);
        expect(TokenType.RPAREN);
        table.add(name, "function", "-", parentScope, current().line);
        block(name);
    }

    private void parseProcedure(String parentScope) {
        advance(); // procedure
        Token id = expect(TokenType.IDENTIFIER);
        String procName = id.lexeme;

        // Si ya está en la tabla, evitar duplicados
        if (table.contains(procName)) {
            System.err.println("⚠️ Procedimiento '" + procName + "' ya fue declarado (línea " + id.line + ")");
        }

        expect(TokenType.LPAREN);

        // parámetros
        String params = "";
        if (current().type != TokenType.RPAREN) {
            do {
                Token typeTok = current();
                if (typeTok.type == TokenType.LONG || typeTok.type == TokenType.DOUBLE || typeTok.type == TokenType.INT) {
                    advance();
                    Token param = expect(TokenType.IDENTIFIER);
                    table.add(param.lexeme, typeTok.lexeme, "-", procName, param.line);
                    params += typeTok.lexeme + " " + param.lexeme + ", ";
                } else {
                    error("Se esperaba tipo de parámetro en procedimiento");
                }
                if (current().type == TokenType.COMMA) {
                    advance();
                }
            } while (current().type != TokenType.RPAREN);
        }

        expect(TokenType.RPAREN);
        table.add(procName, "procedure", params, parentScope, id.line);
        block(procName);
    }

    // ----------------------------- DECLARACIÓN --------------------------------
    private void declaration(String scope) {
        Token typeTok = current();
        advance();
        String typeLex = typeTok.lexeme;

        Token id = expect(TokenType.IDENTIFIER);
        String initValue = "-";
        if (current().type == TokenType.ASSIGN) {
            advance();
            initValue = parseExpressionForValue();
        }
        table.add(id.lexeme, typeLex, initValue, scope, id.line);

        while (current().type == TokenType.COMMA) {
            advance();
            Token id2 = expect(TokenType.IDENTIFIER);
            String init2 = "-";
            if (current().type == TokenType.ASSIGN) {
                advance();
                init2 = parseExpressionForValue();
            }
            table.add(id2.lexeme, typeLex, init2, scope, id2.line);
        }

        expect(TokenType.SEMICOLON);
    }

    // ----------------------------- ASIGNACIÓN --------------------------------
    private void assignment(String scope) {
        Token id = current();

        // 🔍 Verificar si la variable fue declarada
        if (!table.contains(id.lexeme)) {
            String key = "undeclared:" + id.lexeme;
            if (!warningsShown.contains(key)) {
                warningsShown.add(key);
                System.err.println("⚠️ Variable '" + id.lexeme + "' no declarada antes de su uso (línea " + id.line + ")");
            }
        }

        advance(); // avanzar el identificador
        expect(TokenType.ASSIGN);

        // 🔢 Obtener el valor de la expresión a asignar
        String value = parseExpressionForValue();
        expect(TokenType.SEMICOLON);

        // 🧮 Actualizar valor en tabla de símbolos
        table.update(id.lexeme, value);

        // 🧠 Validación semántica extendida
        table.get(id.lexeme).ifPresent(sym -> {
            String tipo = sym.type();

            // ❌ long no puede recibir un valor con punto decimal
            if (tipo.equals("long") && value.contains(".")) {
                System.err.println("⚠️ Error semántico: no se puede asignar valor double a variable long (línea " + id.line + ")");
            } // ✅ Si la variable es bool, solo debe recibir true o false
            else if (tipo.equals("bool")) {
                if (!(value.equals("true") || value.equals("false"))) {
                    System.err.println("⚠️ Error semántico: una variable bool solo puede recibir 'true' o 'false' (línea " + id.line + ")");
                }
            }

            // (opcional) podrías agregar otras validaciones aquí si querés
        });
    }

    // ----------------------------- ENTRADA / SALIDA --------------------------------
    private void io() {
        Token ioTok = current();
        advance();
        expect(TokenType.LPAREN);
        if (ioTok.type == TokenType.READ) {
            Token id = expect(TokenType.IDENTIFIER);
            expect(TokenType.RPAREN);
            expect(TokenType.SEMICOLON);
            table.update(id.lexeme, "-");
        } else {
            parseExpression();
            expect(TokenType.RPAREN);
            expect(TokenType.SEMICOLON);
        }
    }

    // ----------------------------- CONTROL DE FLUJO --------------------------------
    private void control(String scope) {
        advance(); // IF
        expect(TokenType.LPAREN);

        // 🔍 Evaluar directamente la expresión condicional
        parseExpression();

        // 🧠 Validación semántica (verifica si la condición es booleana)
        Token prev = tokens.get(idx - 1);
        String conditionText = prev.lexeme;
        if (!(conditionText.equals("true") || conditionText.equals("false")
                || conditionText.equals("==") || conditionText.equals("!=")
                || conditionText.equals(">") || conditionText.equals("<")
                || conditionText.equals(">=") || conditionText.equals("<=")
                || conditionText.equals("&&") || conditionText.equals("||"))) {
            System.err.println("⚠️ Error semántico [línea " + current().line
                    + "]: la condición del 'if' debe ser booleana");
        }

        expect(TokenType.RPAREN);
        expect(TokenType.THEN);
        statement(scope);

        if (check(TokenType.ELSE)) {
            advance();
            statement(scope);
        }
    }

    private void whileStmt(String scope) {
        advance(); // WHILE
        expect(TokenType.LPAREN);
        parseExpression();
        expect(TokenType.RPAREN);
        block(scope);
    }

    private void block(String scope) {
        expect(TokenType.LBRACE);
        while (current().type != TokenType.RBRACE && current().type != TokenType.EOF) {
            statement(scope);
        }
        expect(TokenType.RBRACE);
    }

    // ----------------------------- EXPRESIONES Y CONDICIONES --------------------------------
    private void parseExpression() {
        parseOr();
    }

    private void parseOr() {
        parseAnd();
        while (check(TokenType.OR)) { // ||
            advance();
            parseAnd();
        }
    }

    private void parseAnd() {
        parseComparison();
        while (check(TokenType.AND)) { // &&
            advance();
            parseComparison();
        }
    }

    private void parseComparison() {
        parseSimpleExpression();
        while (check(TokenType.GT) || check(TokenType.LT)
                || check(TokenType.GE) || check(TokenType.LE)
                || check(TokenType.EQ) || check(TokenType.NE)) {
            advance();
            parseSimpleExpression();
        }
    }

    private void parseSimpleExpression() {
        parseTerm();
        while (check(TokenType.PLUS) || check(TokenType.MINUS)) {
            advance();
            parseTerm();
        }
    }

    private void parseTerm() {
        parseFactor();
        while (check(TokenType.MULT) || check(TokenType.DIV)) {
            advance();
            parseFactor();
        }
    }

    private void parseFactor() {
        Token t = current();

        switch (t.type) {
            case INT_CONST, DOUBLE_CONST, IDENTIFIER, BOOLEAN_CONST, STRING_CONST -> {
                advance();
            }
            case LPAREN -> {
                advance();

                // 🔁 Permitir expresiones entre paréntesis
                parseExpression();

                // ✅ Consumir SOLO un RPAREN (no todos)
                expect(TokenType.RPAREN);
            }
            case MINUS -> {
                advance();
                parseFactor();
            }
            default -> {
                error("Expresión inválida en factor: " + t.lexeme);
            }
        }
    }

    private String parseExpressionForValue() {
        Token t = current();
        if (t.type == TokenType.INT_CONST || t.type == TokenType.DOUBLE_CONST
                || t.type == TokenType.STRING_CONST || t.type == TokenType.BOOLEAN_CONST) {
            String v = t.lexeme;
            advance();
            return v;
        } else {
            parseExpression();
            return "-";
        }
    }

    // ----------------------------- UTILIDADES --------------------------------
    private Token expect(TokenType expected) {
        Token t = current();
        if (t.type == expected) {
            advance();
            return t;
        } else {
            error("Se esperaba " + expected + " pero se encontró " + t.lexeme);
            return null;
        }
    }

    private void advance() {
        if (idx < tokens.size() - 1) {
            idx++;
        }
    }

    private Token current() {
        return tokens.get(idx);
    }

    private void error(String msg) {
        Token t = current();
        throw new RuntimeException("❌ Error sintáctico [línea " + t.line + "]: " + msg);
    }

    // ----------------------------- LLAMADAS A PROCEDIMIENTOS --------------------------------
    private void procedureCall(String scope) {
        Token proc = current();
        String procName = proc.lexeme;

        // ⚙️ Evita confundir la palabra reservada "procedure" con una llamada
        if (procName.equals("procedure")) {
            advance();
            return;
        }

        if (!table.contains(procName)) {
            System.err.println("⚠️ Llamada a procedimiento no declarado: " + procName);
            return;
        }

        advance(); // nombre del procedimiento
        expect(TokenType.LPAREN);

        List<String> argTypes = new ArrayList<>();

        while (current().type != TokenType.RPAREN && current().type != TokenType.EOF) {
            Token arg = current();
            if (arg.type == TokenType.IDENTIFIER) {
                var symOpt = table.get(arg.lexeme);
                if (symOpt.isPresent()) {
                    argTypes.add(symOpt.get().type());
                } else {
                    argTypes.add("desconocido");
                }
            } else if (arg.type == TokenType.INT_CONST) {
                argTypes.add("int");
            } else if (arg.type == TokenType.DOUBLE_CONST) {
                argTypes.add("double");
            }
            advance();
            if (current().type == TokenType.COMMA) {
                advance();
            }
        }

        expect(TokenType.RPAREN);
        expect(TokenType.SEMICOLON);

        // validar tipos de parámetros
        table.get(procName).ifPresent(sym -> {
            String params = sym.value(); // Ej: "long horas, double sueldo"
            if (!params.isBlank()) {
                String[] paramList = params.split(",");
                if (paramList.length != argTypes.size()) {
                    System.err.println("⚠️ Número de argumentos incorrecto en llamada a '" + procName + "'");
                    return;
                }
                for (int i = 0; i < paramList.length; i++) {
                    String expected = paramList[i].trim().split(" ")[0];
                    String got = argTypes.get(i);
                    if (!expected.equals(got) && !expected.equals("double")) {
                        System.err.println("⚠️ Tipo incompatible en parámetro " + (i + 1)
                                + " de '" + procName + "': se esperaba " + expected + ", se encontró " + got);
                    }
                }
            }
        });
    }
}
