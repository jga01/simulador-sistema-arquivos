import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;

public class Main {
    private static final String HELP = """
            Comandos:
              mkdir /caminho               cria diretorio
              rmdir /caminho               remove diretorio vazio
              create /caminho/arquivo.txt  cria arquivo vazio
              write /arquivo.txt texto     grava texto no arquivo
              cat /arquivo.txt             exibe conteudo do arquivo
              cp /origem.txt /destino.txt  copia arquivo
              rm /arquivo.txt              remove arquivo
              mv /caminho novoNome         renomeia arquivo ou diretorio
              ls /caminho                  lista diretorio
              help                         mostra ajuda
              exit                         sai do simulador
            """;

    public static void main(String[] args) {
        Path imagePath = Path.of("filesystem.img");
        Path journalPath = Path.of("journal.log");

        try {
            FileSystemSimulator simulator = new FileSystemSimulator(imagePath, journalPath);
            runShell(simulator);
        } catch (IOException exception) {
            System.err.println("Erro ao iniciar o simulador: " + exception.getMessage());
        }
    }

    private static void runShell(FileSystemSimulator simulator) {
        System.out.println("Simulador de Sistema de Arquivos");
        System.out.println("Digite 'help' para ver os comandos disponiveis.");

        try (Scanner scanner = new Scanner(System.in)) {
            while (true) {
                System.out.print("fs> ");
                if (!scanner.hasNextLine()) {
                    break;
                }

                String line = scanner.nextLine().trim();
                if (line.isEmpty()) {
                    continue;
                }

                if ("exit".equalsIgnoreCase(line)) {
                    System.out.println("Encerrando simulador.");
                    break;
                }

                try {
                    execute(simulator, line);
                } catch (IllegalArgumentException | IOException exception) {
                    System.out.println("Erro: " + exception.getMessage());
                }
            }
        }
    }

    private static void execute(FileSystemSimulator simulator, String line) throws IOException {
        String[] parts = line.split("\\s+", 3);
        String command = parts[0].toLowerCase();

        switch (command) {
            case "help" -> System.out.print(HELP);
            case "mkdir" -> {
                require(parts, 2, "Uso: mkdir /caminho");
                simulator.createDirectory(parts[1]);
                System.out.println("Diretorio criado.");
            }
            case "rmdir" -> {
                require(parts, 2, "Uso: rmdir /caminho");
                simulator.deleteDirectory(parts[1]);
                System.out.println("Diretorio removido.");
            }
            case "create" -> {
                require(parts, 2, "Uso: create /caminho/arquivo.txt");
                simulator.createFile(parts[1]);
                System.out.println("Arquivo criado.");
            }
            case "write" -> {
                require(parts, 3, "Uso: write /arquivo.txt texto");
                simulator.writeFile(parts[1], parts[2]);
                System.out.println("Arquivo atualizado.");
            }
            case "cat" -> {
                require(parts, 2, "Uso: cat /arquivo.txt");
                System.out.println(simulator.readFile(parts[1]));
            }
            case "cp" -> {
                require(parts, 3, "Uso: cp /origem.txt /destino.txt");
                simulator.copyFile(parts[1], parts[2]);
                System.out.println("Arquivo copiado.");
            }
            case "rm" -> {
                require(parts, 2, "Uso: rm /arquivo.txt");
                simulator.deleteFile(parts[1]);
                System.out.println("Arquivo removido.");
            }
            case "mv" -> {
                require(parts, 3, "Uso: mv /caminho novoNome");
                rename(simulator, parts[1], parts[2]);
            }
            case "ls" -> {
                String path = parts.length >= 2 ? parts[1] : "/";
                List<String> entries = simulator.listDirectory(path);
                if (entries.isEmpty()) {
                    System.out.println("(vazio)");
                } else {
                    entries.forEach(System.out::println);
                }
            }
            default -> System.out.println("Comando desconhecido. Digite 'help' para ajuda.");
        }
    }

    private static void rename(FileSystemSimulator simulator, String path, String newName) throws IOException {
        if (simulator.isFile(path)) {
            simulator.renameFile(path, newName);
            System.out.println("Arquivo renomeado.");
        } else if (simulator.isDirectory(path)) {
            simulator.renameDirectory(path, newName);
            System.out.println("Diretorio renomeado.");
        } else {
            throw new IllegalArgumentException("Arquivo ou diretorio nao encontrado: " + path);
        }
    }

    private static void require(String[] parts, int minimumLength, String message) {
        if (parts.length < minimumLength) {
            throw new IllegalArgumentException(message);
        }
    }
}
