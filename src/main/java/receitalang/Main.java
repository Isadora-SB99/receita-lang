package receitalang;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.stream.Stream;

public class Main {

    public static void main(String[] args) {

        try {
            Path projectDir = Path.of("").toAbsolutePath();
            Path searchDir = projectDir.resolve("src/main/java");

            Path recipeFile;
            try (Stream<Path> files = Files.walk(searchDir)) {
                recipeFile = files
                        .filter(Files::isRegularFile)
                        .filter(p -> p.toString().toLowerCase().endsWith(".rcp"))
                        .findFirst()
                        .orElse(null);
            }

            if (recipeFile == null) {
                System.out.println("Sem receitas no livro: " + searchDir);
                return;
            }

            System.out.println("Receita encontrada: " + recipeFile);

            Path traduzidosDir = searchDir.resolve("traduzidos");
            Path resultadoDir = searchDir.resolve("resultado");

            Files.createDirectories(traduzidosDir);
            Files.createDirectories(resultadoDir);

            String fileName = recipeFile.getFileName().toString();
            String baseName = fileName.substring(0, fileName.lastIndexOf('.'));
            String className = capitalize(baseName) + "Traduzido";

            Path movedPath = traduzidosDir.resolve(fileName);
            Files.move(recipeFile, movedPath, StandardCopyOption.REPLACE_EXISTING);

            String receita = Files.readString(movedPath, StandardCharsets.UTF_8);

            Tradutor tradutor = new Tradutor();

            String codigoJava = tradutor.receitaParaJava(receita, className);

            Path javaOutputFile = resultadoDir.resolve(className + ".java");
            Files.writeString(javaOutputFile, codigoJava, StandardCharsets.UTF_8);

            System.out.println("Receita traduzida salva em: " + javaOutputFile);

            System.out.println("Compilando com Javac...");
            Process compila = new ProcessBuilder(
                    "javac",
                    javaOutputFile.toAbsolutePath().toString()
            ).redirectErrorStream(true).start();

            BufferedReader compReader =
                    new BufferedReader(new InputStreamReader(compila.getInputStream()));

            StringBuilder compOut = new StringBuilder();
            String cline;
            while ((cline = compReader.readLine()) != null)
                compOut.append(cline).append("\n");

            compila.waitFor();

            if (compila.exitValue() != 0) {
                System.out.println("Desandou na compilação!");
                System.out.println(compOut);
                return;
            }

            System.out.println("Compilação concluída!");

            System.out.println("Executando programa Java...");

            Process exec = new ProcessBuilder(
                    "java",
                    "-cp", resultadoDir.toAbsolutePath().toString(),
                    resultadoDir+"\\"+className+".java"
            ).redirectErrorStream(true).start();

            BufferedReader reader = new BufferedReader(new InputStreamReader(exec.getInputStream()));

            StringBuilder saida = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null)
                saida.append(line).append("\n");

            exec.waitFor();

            System.out.println("\n===== SAÍDA DO PROGRAMA =====\n" + saida);

        } catch (Exception e) {
            System.out.println("Queimou :(");
            e.printStackTrace();
        }
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }


}
