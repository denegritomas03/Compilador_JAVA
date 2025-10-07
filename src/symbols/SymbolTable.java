package symbols;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public class SymbolTable {
    // LinkedHashMap para mantener orden de inserción (útil para salida)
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
        if (table.isEmpty()) {
            System.out.println("(vacía)");
            return;
        }
        System.out.printf("%-12s %-8s %-12s %-8s %s%n", "Nombre", "Tipo", "Valor", "Ámbito", "Línea");
        for (Symbol s : table.values()) {
            System.out.println(s);
        }
    }

    // Registro interno
    record Symbol(String name, String type, String value, String scope, int line) {
        public String toString() {
            return String.format("%-12s %-8s %-12s %-8s línea %d", name, type, value, scope, line);
        }
    }
}


