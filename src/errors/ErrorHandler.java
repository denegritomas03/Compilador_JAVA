package errors;

public class ErrorHandler {
    public static void lexicalError(int line, int column, String msg) {
        System.err.println("❌ Error léxico [" + line + ":" + column + "]: " + msg);
    }

    public static void syntaxError(int line, String msg) {
        System.err.println("❌ Error sintáctico [línea " + line + "]: " + msg);
    }
}
