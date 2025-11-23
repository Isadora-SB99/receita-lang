package receitalang;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Tradutor {

    public String receitaParaJava(String code, String className) {

        if (code == null) {
            return null;
        }

        // cabeçalho Java
        StringBuilder java = new StringBuilder();
        java.append("package resultado;\n\n");
        java.append("import java.util.*;\n\n");
        java.append("public class ").append(className).append(" {\n");
        java.append("       static Scanner scanner = new Scanner(System.in);\n\n");

        code = code.trim();

        code = code.replaceAll("\\bMISE EN PLACE\\b", "public static void main(String[] args) {\n");
        code = code.replaceAll("\\bMISANPLACE\\b", "public static void main(String[] args) {\n");

        Pattern funcPat = Pattern.compile("\\bCRIAR RECEITA\\b\\s*(?:([A-Za-zÀ-ÿ\\s]+?)\\s+)?([a-zA-Z_][a-zA-Z0-9_]*)\\s*\\((.*?)\\)", Pattern.DOTALL);
        Matcher funcMat = funcPat.matcher(code);
        StringBuffer sbFunc = new StringBuffer();
        while (funcMat.find()) {
            String rawType = funcMat.group(1);
            String fname = funcMat.group(2);
            String paramsRaw = funcMat.group(3);

            String javaRetType = "Object";
            if (rawType != null && !rawType.isBlank()) {
                String mapped = mapTypeToJava(rawType);
                if (mapped != null) javaRetType = mapped;
                else {
                    javaRetType = "Object";
                }
            }

            List<String> paramsOut = new ArrayList<>();
            if (paramsRaw != null && !paramsRaw.trim().isEmpty()) {
                String[] parts = paramsRaw.split(",");
                for (String p : parts) {
                    String part = p.trim();
                    String[] tokens = part.split("\\s+");
                    if (tokens.length >= 2) {
                        String name = tokens[tokens.length - 1];
                        String typeSrc = String.join(" ", Arrays.copyOf(tokens, tokens.length - 1));
                        String mapped = mapTypeToJava(typeSrc);
                        if (mapped == null) {
                            mapped = "Object";
                        }
                        paramsOut.add(mapped + " " + name);
                    } else if (tokens.length == 1) {
                        paramsOut.add("Object " + tokens[0]);
                    }
                }
            }

            String replacement = "public static " + javaRetType + " " + fname + "(" + String.join(", ", paramsOut) + "){";
            funcMat.appendReplacement(sbFunc, Matcher.quoteReplacement(replacement));
        }
        funcMat.appendTail(sbFunc);
        code = sbFunc.toString();

        // return (com e sem tipo)
        code = code.replaceAll("\\bTIRAR DO FORNO\\s+([A-Za-z0-9_]+)\\b", "return $1");
        code = code.replaceAll("\\bTIRAR DO FORNO\\b", "return");

        // finalização de bloco de código
        code = code.replaceAll("\\bSERVIR\\b", "}");

        // sout
        code = code.replaceAll("\\bLER RECEITA\\s*\\((.*?)\\)", "System.out.println($1)");
        code = code.replaceAll("\\bLER RECEITA\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\b", "System.out.println($1)");

        // scanner
        code = code.replaceAll("\\bANOTAR NO CADERNINHO\\s*\\(\\s*([a-zA-Z_][a-zA-Z0-9_]*)\\s*\\)", "scanner.nextLine()");

        // condicionais
        code = code.replaceAll("\\bÉ DE VÓ\\??\\s*(\\([^)]*\\))", "if$1 {");
        code = code.replaceAll("\\bEH DE VOH\\??\\s*(\\([^)]*\\))", "if$1 {");

        code = code.replaceAll("\\bSE DESANDAR\\s*(\\([^)]*\\))", "} else if$1 {");

        code = code.replaceAll("\\bNÃO É DE VÓ\\b", "} else {");
        code = code.replaceAll("\\bNAO EH DE VOH\\b", "} else {");

        // repetição
        code = code.replaceAll("\\bMEXE ATÉ\\s*(\\([^)]*\\))", "while$1 {");
        code = code.replaceAll("\\bMEXE ATE\\s*(\\([^)]*\\))", "while$1 {");

        code = code.replaceAll("\\bPRA CADA PORÇÃO\\s*(\\([^)]*\\))", "for$1 {");
        code = code.replaceAll("\\bPRA CADA PORCAO\\s*(\\([^)]*\\))", "for$1 {");

        // tipos
        code = code.replaceAll("\\bCOLHER CAFÉ\\b", "int");
        code = code.replaceAll("\\bCOLHER CAFE\\b", "int");
        code = code.replaceAll("\\bCOLHER CHÁ\\b", "long");
        code = code.replaceAll("\\bCOLHER CHA\\b", "long");
        code = code.replaceAll("\\bCOLHER SOBREMESA\\b", "float");
        code = code.replaceAll("\\bCOLHER SOPA\\b", "double");
        code = code.replaceAll("\\bXÍCARA\\b", "String");
        code = code.replaceAll("\\bXICARA\\b", "String");
        code = code.replaceAll("\\bVENTO\\b", "void");

        // operações matemáticas
        code = code.replaceAll("\\bJUNTE\\b", "+");
        code = code.replaceAll("\\bTIRE\\b", "-");
        code = code.replaceAll("\\bAUMENTAR\\b", "*");
        code = code.replaceAll("\\bPORCIONAR\\b", "/");
        code = code.replaceAll("\\bSOBRA\\b", "%");

        for (String line : code.split("\\R")) {
            String t = line.trim();
            if (t.isBlank()) continue;

            // adicionando ';' se necessário
            if (t.endsWith("{") || t.endsWith("}") || t.endsWith(";")) {
                java.append("        ").append(t).append("\n");
            } else {
                java.append("        ").append(t).append(";\n");
            }
        }

        java.append("}\n");

        return java.toString();
    }

    private static final Map<String, String> TYPE_MAP = Map.ofEntries(
            Map.entry(normalizeKey("COLHER CAFÉ"), "int"),
            Map.entry(normalizeKey("COLHER CHÁ"), "long"),
            Map.entry(normalizeKey("COLHER SOBREMESA"), "float"),
            Map.entry(normalizeKey("COLHER SOPA"), "double"),
            Map.entry(normalizeKey("XÍCARA"), "String"),
            Map.entry(normalizeKey("VENTO"), "void")
    );

    private static String normalizeKey(String s) {
        if (s == null) return null;
        String n = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return n.toUpperCase(Locale.ROOT);
    }

    private static String mapTypeToJava(String srcType) {
        if (srcType == null) return null;
        String key = normalizeKey(srcType.trim());
        return TYPE_MAP.getOrDefault(key, null);
    }
}
