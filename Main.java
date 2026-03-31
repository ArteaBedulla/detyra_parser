import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;


public class Main {

    public static void main(String[] args) {
        try {
            // lexon tekstin nga file input.gg
            String code = Files.readString(Paths.get("input.gg"));

            // krijon parser & analizon tekstin
            Parser parser = new Parser(code);
            List<Instruction> program = parser.parseProgram();

            // ruan variablat
            Context context = new Context();

            System.out.println("ekzekutojme input.gg");

            // ekzekuton cdo komand
            for (Instruction instruction : program) {
                instruction.exec(context);
            }

            System.out.println("ekzekutimi perfundoi");

        } catch (Exception e) {
            System.out.println("Gabim: " + e.getMessage());
        }
    }

   //Memoria e programit
    
    static class Context {

        // ruajtja e variablave
        private final Map<String, Integer> variables = new HashMap<>();

        // pr lexo nga useri
        private final Scanner scanner = new Scanner(System.in);

        // vendos vleren e 1 variable
        public void setVariable(String name, int value) {
            variables.put(name, value);
        }

        // Merr vlern e nje variable
        public int getVariable(String name) {
            if (!variables.containsKey(name)) {
                throw new RuntimeException("Variabla '" + name + "' nuk ekziston");
            }
            return variables.get(name);
        }

        public Scanner getScanner() {
            return scanner;
        }
    }

    //klas abstrakte per komandat (Afisho, Lexo, Assignment)
    static abstract class Instruction {

        public abstract void exec(Context context);
    }


   //assignment a = 5, a = b + 3
    static class AssignInstruction extends Instruction {

        private final String variableName;
        private final Expr expression;

        public AssignInstruction(String variableName, Expr expression) {
            this.variableName = variableName;
            this.expression = expression;
        }

        //  llogarit shprehjen dhe e ruan
        public void exec(Context context) {
            int value = expression.eval(context);
            context.setVariable(variableName, value);
        }
    }

    // Afisho c
    static class PrintInstruction extends Instruction {

        private final Expr expression;

        public PrintInstruction(Expr expression) {
            this.expression = expression;
        }

        // Printon rezultatin 
        public void exec(Context context) {
            System.out.println(expression.eval(context));
        }
    }

    //Lexo a
    static class ReadInstruction extends Instruction {

        private final String variableName;

        public ReadInstruction(String variableName) {
            this.variableName = variableName;
        }

        // Lexon vler nga useri
        public void exec(Context context) {
            System.out.print("Jep vleren per " + variableName + ": ");
            int value = context.getScanner().nextInt();
            context.setVariable(variableName, value);
        }
    }

    // shprehje
    interface Expr {
        int eval(Context context);
    }
    //nr
    static class NumberExpr implements Expr {

        private final int value;

        public NumberExpr(int value) {
            this.value = value;
        }

        public int eval(Context context) {
            return value;
        }
    }

    // var
    static class VariableExpr implements Expr {

        private final String name;

        public VariableExpr(String name) {
            this.name = name;
        }

        public int eval(Context context) {
            return context.getVariable(name);
        }
    }

    // Operator +, -, *, /
    static class BinaryExpr implements Expr {

        private final Expr left;
        private final char operator;
        private final Expr right;

        public BinaryExpr(Expr left, char operator, Expr right) {
            this.left = left;
            this.operator = operator;
            this.right = right;
        }

        public int eval(Context context) {
            int a = left.eval(context);
            int b = right.eval(context);

            switch (operator) {
                case '+': return a + b;
                case '-': return a - b;
                case '*': return a * b;
                case '/': return a / b;
            }
            throw new RuntimeException("Operator i panjohur");
        }
    }

    // parser
   
    static class Parser {

        private final String input;
        private int pos = 0; // pozicioni aktual ne tekst

        public Parser(String input) {
            this.input = input;
        }

        // Lexon gjithë programin
        public List<Instruction> parseProgram() {

            List<Instruction> instructions = new ArrayList<>();

            skipWhitespace();

            while (!isAtEnd()) {
                instructions.add(parseInstruction());
                skipWhitespace();
                expect(';');
                skipWhitespace();
            }

            return instructions;
        }

        // Lexon nje komande
        private Instruction parseInstruction() {

            // Afisho
            if (matchWord("Afisho")) {
                skipWhitespace();
                return new PrintInstruction(parseExpression());
            }

            // Lexo
            if (matchWord("Lexo")) {
                skipWhitespace();
                return new ReadInstruction(parseIdentifier());
            }

            // vlerdhenie
            String var = parseIdentifier();
            skipWhitespace();
            expect('=');
            skipWhitespace();

            return new AssignInstruction(var, parseExpression());
        }

        // Expression = + dhe -
        private Expr parseExpression() {

            Expr expr = parseTerm();
            skipWhitespace();

            while (peek() == '+' || peek() == '-') {
                char op = consume();
                skipWhitespace();
                expr = new BinaryExpr(expr, op, parseTerm());
                skipWhitespace();
            }

            return expr;
        }

        // Term = * dhe /
        private Expr parseTerm() {

            Expr expr = parseFactor();
            skipWhitespace();

            while (peek() == '*' || peek() == '/') {
                char op = consume();
                skipWhitespace();
                expr = new BinaryExpr(expr, op, parseFactor());
                skipWhitespace();
            }

            return expr;
        }

        private Expr parseFactor() {

            skipWhitespace();

            // Kllapat
            if (peek() == '(') {
                consume();
                Expr expr = parseExpression();
                skipWhitespace();
                expect(')');
                return expr;
            }

            // Nr
            if (Character.isDigit(peek())) {
                return new NumberExpr(parseNumber());
            }

            // variabel
            return new VariableExpr(parseIdentifier());
        }

        // Lexon numr
        private int parseNumber() {
            int start = pos;
            while (!isAtEnd() && Character.isDigit(peek())) pos++;
            return Integer.parseInt(input.substring(start, pos));
        }

        // Lexon emr variable
        private String parseIdentifier() {
            int start = pos;
            while (!isAtEnd() && Character.isLetterOrDigit(peek())) pos++;
            return input.substring(start, pos);
        }

        // Kontrollon fjale (Afisho, Lexo)
        private boolean matchWord(String word) {
            skipWhitespace();
            if (input.startsWith(word, pos)) {
                pos += word.length();
                return true;
            }
            return false;
        }

        // pret nje karakter te caktuar
        private void expect(char c) {
            if (peek() != c) throw new RuntimeException("Expected " + c);
            pos++;
        }

        // Merr karakter dhe ec para
        private char consume() {
            return input.charAt(pos++);
        }

        // Shikon karakterin aktual
        private char peek() {
            if (isAtEnd()) return '\0';
            return input.charAt(pos);
        }

        // Heq hapsirat
        private void skipWhitespace() {
            while (!isAtEnd() && Character.isWhitespace(input.charAt(pos))) pos++;
        }

        private boolean isAtEnd() {
            return pos >= input.length();
        }
    }
}