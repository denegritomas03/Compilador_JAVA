import lexer.*;
import parser.*;
import symbols.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class Main {
    public static void main(String[] args) throws Exception {
        System.out.println("🧩 Compilador iniciado...\n");

        String source = Files.readString(Path.of("test/programa.txt"));

        LexicalAnalyzer lexer = new LexicalAnalyzer();
        List<Token> tokens = lexer.analyze(source);

        System.out.println("🔹 TOKENS DETECTADOS:");
        for (Token t : tokens) System.out.println(t);

        SymbolTable table = new SymbolTable();

        System.out.println("\n🔍 Iniciando análisis sintáctico...");
        SyntaxAnalyzer parser = new SyntaxAnalyzer(tokens, table);
        try {
            parser.parse();
        } catch (RuntimeException e) {
            System.err.println(e.getMessage());
            System.out.println("\n📋 Tabla de Símbolos (parcial):");
            table.print();
            return;
        }

        table.print();
        System.out.println("\n✅ Compilación finalizada correctamente.");
    }
}
