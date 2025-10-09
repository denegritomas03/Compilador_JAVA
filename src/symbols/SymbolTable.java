package symbols;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public class SymbolTable {

    private final Map<String, Symbol> table = new LinkedHashMap<>();

    public void add(String name, String type, String value, String scope, int line) {
        if (table.containsKey(name)) {
            System.err.println("⚠️ Variable '" + name + "' redeclarada (línea " + line + ")");
        } else {
            table.put(name, new Symbol(name, type, value, scope, line));
        }
    }

    public void update(String name, String newValue) {
        Symbol old = table.get(name);
        if (old != null) {
            table.put(name, new Symbol(old.name, old.type, newValue, old.scope, old.line));
        } else {
            System.err.println("⚠️ Variable '" + name + "' no declarada antes de su uso");
        }
    }

    public Optional<Symbol> get(String name) {
        return Optional.ofNullable(table.get(name));
    }

    public boolean contains(String name) {
        return table.containsKey(name);
    }

    public void print() {
        System.out.println("\n📋 Tabla de Símbolos:");
        System.out.printf("%-15s %-8s %-12s %-12s %-6s%n", "Nombre", "Tipo", "Valor", "Ámbito", "Línea");

        table.values().stream()
                .sorted(Comparator
                        .comparing(Symbol::scope)
                        .thenComparing(Symbol::name))
                .forEach(s -> System.out.printf(
                "%-15s %-8s %-12s %-12s línea %-6d%n",
                s.name(), s.type(), s.value(), s.scope(), s.line()
        ));
    }

    public record Symbol(String name, String type, String value, String scope, int line) {

        @Override
        public String toString() {
            return String.format("%-14s %-8s %-12s %-8s línea %d", name, type, value, scope, line);
        }
    }

    public boolean areTypesCompatible(String t1, String t2) {
        if (t1.equals(t2)) {
            return true;
        }
        if (t1.equals("int") && (t2.equals("long") || t2.equals("double"))) {
            return true;
        }
        if (t1.equals("long") && t2.equals("double")) {
            return true;
        }
        return false;
    }
}
