package receitalang;

import javax.swing.*;
import javax.swing.text.BadLocationException;
import javax.swing.text.Style;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.*;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class RCPGui extends JFrame {

    private JTextArea docArea;
    private JTextArea codeArea;
    private JTextPane logPane;
    private JButton runButton;

    private final Style infoStyle;
    private final Style errorStyle;
    private final Style warningStyle;
    private final Style successStyle;

    public RCPGui() {
        super("RCP Executor");

        // Área de documentação
        docArea = new JTextArea(5, 70);
        docArea.setEditable(false);
        docArea.setLineWrap(true);
        docArea.setWrapStyleWord(true);
        docArea.setText("""
                === GUIA RÁPIDO RECEITALANG ===

                [ESTRUTURA]
                • MISE EN PLACE  -> Início do programa (main)
                • SERVIR         -> Fecha bloco de código (})
                • CRIAR RECEITA  -> Declara nova função
                • TIRAR DO FORNO -> Retorna valor (return)

                [TIPOS & MEDIDAS]
                • COLHER CAFÉ (int)    
                • COLHER CHÁ (long)      
                • COLHER SOBREMESA (float)
                • COLHER SOPA (double)
                • XÍCARA (String)          
                • VENTO (void)

                [LÓGICA & CONTROLE]
                • É DE VÓ (...)         -> if (...)
                • SE DESANDAR (...)     -> else if (...)
                • NÃO É DE VÓ           -> else
                • MEXE ATÉ (...)        -> while (...)
                • PRA CADA PORÇÃO (...) -> for (...)

                [INTERAÇÃO]
                • LER RECEITA (...) -> System.out.println
                • ANOTAR NO CADERNINHO -> Scanner.nextLine()

                [MATEMÁTICA]
                • JUNTE (+)
                • TIRE (-)
                • AUMENTAR (*)
                • PORCIONAR (/)
                • SOBRA (%)
                """);
        docArea.setCaretPosition(0);

//        JScrollPane docScroll = new JScrollPane(docArea);
//        docScroll.setBorder(BorderFactory.createTitledBorder("Documentação"));
//        docScroll.setPreferredSize(new Dimension(290, 0));

        JScrollPane docScroll = new JScrollPane(docArea);
        docScroll.setBorder(BorderFactory.createTitledBorder("Documentação"));

        FontMetrics fm = docArea.getFontMetrics(docArea.getFont());
        int maxWidth = 0;
        for (String line : docArea.getText().split("\n")) {
            maxWidth = Math.max(maxWidth, fm.stringWidth(line));
        }

        int preferredWidth = maxWidth + 40;
        docScroll.setPreferredSize(new Dimension(preferredWidth, 0));

        // Área de código
        codeArea = new JTextArea(20, 60);
        JScrollPane codeScroll = new JScrollPane(codeArea);
        codeScroll.setBorder(BorderFactory.createTitledBorder("Editor .rcp"));

        // Área de logs
        logPane = new JTextPane();
        logPane.setEditable(false);
        JScrollPane logScroll = new JScrollPane(logPane);
        logScroll.setBorder(BorderFactory.createTitledBorder("Console / Logs"));
        logScroll.setPreferredSize(new Dimension(0, 150)); // Altura inicial do log

        // Estilos de cores
        StyledDocument doc = logPane.getStyledDocument();
        infoStyle = doc.addStyle("info", null);
        StyleConstants.setForeground(infoStyle, Color.MAGENTA);

        errorStyle = doc.addStyle("error", null);
        StyleConstants.setForeground(errorStyle, Color.RED);
        StyleConstants.setBold(errorStyle, true);

        warningStyle = doc.addStyle("warning", null);
        StyleConstants.setForeground(warningStyle, new Color(255, 140, 0));

        successStyle = doc.addStyle("success", null);
        StyleConstants.setForeground(successStyle, new Color(0, 128, 0));
        StyleConstants.setBold(successStyle, true);

        // Botão executar
        runButton = new JButton("Executar");
        runButton.addActionListener(e -> runCode());


        JSplitPane rightSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, codeScroll, logScroll);
        rightSplit.setResizeWeight(0.75);

        JSplitPane mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, docScroll, rightSplit);
        mainSplit.setResizeWeight(0.0);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottomPanel.add(runButton);

        setLayout(new BorderLayout());
        add(mainSplit, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);

        pack();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setVisible(true);
    }

    private void runCode() {
        String rcpCode = codeArea.getText().trim();
        logPane.setText(""); // Limpa o log anterior

        if (rcpCode.isEmpty()) {
            log("O forno está frio! Escreva algum código antes de executar.", errorStyle);
            return;
        }

        new Thread(() -> {
            try {
                log("=== Iniciando Preparo ===", infoStyle);

                Path projectDir = Path.of("").toAbsolutePath();
                Path traduzidosDir = projectDir.resolve("src/main/java/traduzidos");
                Path resultadoDir = projectDir.resolve("src/main/java/resultado");

                Files.createDirectories(traduzidosDir);
                Files.createDirectories(resultadoDir);

                String className = "TempTraduzido";

                // Salvar .rcp temporário
                Path tempRcp = traduzidosDir.resolve(className + ".rcp");
                Files.writeString(tempRcp, rcpCode, StandardCharsets.UTF_8);
                // log("Receita anotada em: " + tempRcp.getFileName(), infoStyle);

                // Traduzir para Java
                log("Traduzindo para Java...", infoStyle);
                Tradutor tradutor = new Tradutor();
                String codigoJava = tradutor.receitaParaJava(rcpCode, className);

                if (codigoJava == null) {
                    log("Erro: O tradutor retornou nulo.", errorStyle);
                    return;
                }

                Path javaOutputFile = resultadoDir.resolve(className + ".java");
                Files.writeString(javaOutputFile, codigoJava, StandardCharsets.UTF_8);
                log("Arquivo Java gerado: " + javaOutputFile, successStyle);

                // Compilar
                log("Colocando no forno (Compilando)...", infoStyle);
                Process compila = new ProcessBuilder(
                        "javac",
                        javaOutputFile.toAbsolutePath().toString()
                ).redirectErrorStream(true).start();

                try (BufferedReader compReader = new BufferedReader(
                        new InputStreamReader(compila.getInputStream())
                )) {
                    String line;
                    while ((line = compReader.readLine()) != null) {
                        if (line.toLowerCase().contains("error")) log(line, errorStyle);
                        else if (line.toLowerCase().contains("warning")) log(line, warningStyle);
                        else log(line, infoStyle);
                    }
                }

                compila.waitFor();
                if (compila.exitValue() != 0) {
                    log("A receita desandou! (Erro de Compilação)", errorStyle);
                    return;
                } else {
                    log("Cheiro bom! (Compilação OK)", successStyle);
                }

                // Executar
                log("=== Servindo (Execução) ===", infoStyle);
                Process exec = new ProcessBuilder(
                        "java",
                        "-cp", resultadoDir.toAbsolutePath().toString(),
                        resultadoDir + "\\" + className + ".java"
                ).redirectErrorStream(true).start();

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(exec.getInputStream())
                )) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (line.toLowerCase().contains("exception") || line.toLowerCase().contains("error"))
                            log(line, errorStyle);
                        else log(line, infoStyle);
                    }
                }

                exec.waitFor();
                log("=== Prato finalizado ===", infoStyle);

                // Apagar arquivos temporários
                Files.deleteIfExists(tempRcp);
                Files.deleteIfExists(javaOutputFile);

            } catch (Exception e) {
                log("Ocorreu um acidente na cozinha:", errorStyle);
                log(e.toString(), errorStyle);
                e.printStackTrace();
            }
        }).start();
    }

    private void log(String message, Style style) {
        SwingUtilities.invokeLater(() -> {
            try {
                StyledDocument doc = logPane.getStyledDocument();
                doc.insertString(doc.getLength(), message + "\n", style);
                logPane.setCaretPosition(doc.getLength());
            } catch (BadLocationException e) {
                e.printStackTrace();
            }
        });
    }

    public static void main(String[] args) {
        new RCPGui();
    }
}
