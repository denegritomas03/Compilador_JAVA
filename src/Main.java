import lexer.*;
import parser.*;
import symbols.*;
import java.nio.file.*;

public class Main {
    public static void main(String[] args) throws Exception {
        System.out.println("🧩 Compilador iniciado...\n");

        String source = Files.readString(Path.of("test/programa.txt"));

        LexicalAnalyzer lexer = new LexicalAnalyzer();
        var tokens = lexer.analyze(source);

        System.out.println("🔹 TOKENS DETECTADOS:");
        tokens.forEach(System.out::println);

        SymbolTable table = new SymbolTable();

        System.out.println("\n🔍 Iniciando análisis sintáctico...");
        SyntaxAnalyzer parser = new SyntaxAnalyzer(tokens, table);
        parser.parse();
        table.print();

        System.out.println("\n✅ Compilación finalizada correctamente.");
    }
}

