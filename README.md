# Simulador de Sistema de Arquivos

**Link do GitHub:** [https://github.com/jga01/simulador-sistema-arquivos](https://github.com/jga01/simulador-sistema-arquivos)

## Integrantes

- Tiago Goossen de Andrade - Matrícula: 2427793
- Davi Miranda - Matrícula: 2410441

## Resumo

Este projeto implementa um simulador de sistema de arquivos em Java. O objetivo é compreender, de forma prática, como arquivos e diretórios podem ser organizados dentro de uma estrutura hierárquica, além de demonstrar o uso de journaling para registrar operações de escrita e apoiar a integridade dos dados.

O programa funciona em modo shell, permitindo executar comandos como criar diretórios, criar arquivos, escrever conteúdo, copiar, apagar, renomear e listar elementos do sistema simulado.

## Introdução

O gerenciamento eficiente de arquivos é uma função essencial dos sistemas operacionais. Um sistema de arquivos organiza os dados armazenados em dispositivos de armazenamento, permitindo que usuários e programas acessem informações por meio de nomes, caminhos, diretórios e permissões.

Neste simulador, o sistema de arquivos é representado por uma árvore de diretórios. Cada diretório pode conter outros diretórios e arquivos. Os arquivos possuem nome, conteúdo textual e metadados simples, como data de criação, data de atualização e tamanho.

## Objetivo

Desenvolver um simulador de sistema de arquivos em Java com funcionalidades básicas de manipulação de arquivos e diretórios, incluindo:

- copiar arquivos;
- apagar arquivos;
- renomear arquivos;
- criar diretórios;
- apagar diretórios;
- renomear diretórios;
- listar arquivos e diretórios;
- registrar operações em journal.

## Parte 1: Sistema de Arquivos e Journaling

Um sistema de arquivos é o componente responsável por organizar e controlar como os dados são armazenados e recuperados. Em vez de lidar diretamente com blocos físicos de armazenamento, o usuário interage com nomes de arquivos, diretórios e caminhos, como `/docs/a.txt`.

O journaling é uma técnica usada para aumentar a segurança das operações. Antes de aplicar uma alteração no sistema de arquivos, o sistema registra a intenção da operação em um log chamado journal. Depois que a operação é concluída, o journal recebe um registro de confirmação.

Neste projeto, o journal segue a ideia de **write-ahead logging**. Isso significa que a operação é registrada antes de ser aplicada. O fluxo usado é:

1. registrar `BEGIN` no `journal.log`;
2. executar a operação no sistema de arquivos em memória;
3. salvar o estado atualizado em `filesystem.img`;
4. registrar `COMMIT` no `journal.log`.

Se o programa for encerrado no meio de uma operação, uma transação pode ficar com `BEGIN` sem `COMMIT`. Ao iniciar, o simulador lê o journal e registra uma entrada de recuperação indicando que transações incompletas foram ignoradas.

Além do write-ahead logging, existem outros modelos de journaling em sistemas reais, como sistemas log-structured, nos quais o log também pode ser a estrutura principal de armazenamento. Neste trabalho, foi escolhido o write-ahead logging por ser mais simples e adequado para demonstrar o conceito.

## Parte 2: Arquitetura do Simulador

O simulador foi dividido em classes Java simples:

- `Main`: inicia o modo shell e interpreta os comandos digitados pelo usuário.
- `FileSystemSimulator`: contém os métodos principais do sistema de arquivos.
- `Directory`: representa diretórios, subdiretórios e arquivos.
- `VirtualFile`: representa um arquivo do sistema simulado.
- `Journal`: gerencia o arquivo de log das operações.

A classe que representa arquivos foi chamada de `VirtualFile` para evitar confusão com `java.io.File`, que é a classe padrão da linguagem Java para arquivos reais do sistema operacional.

O sistema simulado é salvo no arquivo `filesystem.img` usando serialização Java. Esse arquivo guarda a árvore de diretórios e arquivos. O journal é salvo separadamente no arquivo textual `journal.log`, permitindo visualizar as operações realizadas.

## Parte 3: Implementação em Java

O núcleo do projeto está na classe `FileSystemSimulator`, que oferece métodos para as operações principais:

```java
createFile(path)
writeFile(path, content)
copyFile(source, target)
deleteFile(path)
renameFile(source, newName)
createDirectory(path)
deleteDirectory(path)
renameDirectory(source, newName)
listDirectory(path)
```

Esses métodos são chamados pelo shell interativo. Por exemplo, quando o usuário digita:

```bash
mkdir /docs
```

o programa chama internamente:

```java
simulator.createDirectory("/docs");
```

Assim, o projeto possui chamadas de métodos bem definidas e também uma interface interativa para facilitar a demonstração.

## Parte 4: Instalação e Funcionamento

### Requisitos

- Java JDK instalado.
- Versão testada: OpenJDK 21.

### Compilação

Na pasta do projeto, execute:

```bash
javac -d out src/*.java
```

### Execução

Depois de compilar, execute:

```bash
java -cp out Main
```

O programa abrirá o prompt:

```text
fs>
```

Digite `help` para visualizar os comandos disponíveis.

## Comandos Disponíveis

| Comando | Descrição |
| --- | --- |
| `mkdir /docs` | Cria um diretório |
| `rmdir /docs` | Apaga um diretório vazio |
| `create /docs/a.txt` | Cria um arquivo vazio |
| `write /docs/a.txt texto` | Escreve conteúdo textual em um arquivo |
| `cat /docs/a.txt` | Mostra o conteúdo de um arquivo |
| `cp /docs/a.txt /docs/b.txt` | Copia um arquivo |
| `rm /docs/a.txt` | Apaga um arquivo |
| `mv /docs/a.txt novo.txt` | Renomeia arquivo ou diretório |
| `ls /docs` | Lista o conteúdo de um diretório |
| `help` | Mostra ajuda |
| `exit` | Encerra o simulador |

## Sequência de Teste Manual

Execute os comandos abaixo no shell do simulador:

```text
mkdir /docs
create /docs/a.txt
write /docs/a.txt Ola mundo
ls /docs
cp /docs/a.txt /docs/b.txt
mv /docs/b.txt copia.txt
cat /docs/copia.txt
rm /docs/a.txt
mkdir /temp
mv /temp temporario
rmdir /temporario
ls /
exit
```

Abra o simulador novamente:

```bash
java -cp out Main
```

Depois execute:

```text
ls /docs
cat /docs/copia.txt
exit
```

O arquivo `/docs/copia.txt` deve continuar existindo, demonstrando a persistência em `filesystem.img`.

## Exemplo de Journal

Após executar comandos de escrita, o arquivo `journal.log` terá registros parecidos com:

```text
id-da-transacao|2026-06-03T10:00:00Z|BEGIN|CREATE_DIRECTORY|/docs
id-da-transacao|2026-06-03T10:00:00Z|COMMIT|CREATE_DIRECTORY|/docs
id-da-transacao|2026-06-03T10:01:00Z|BEGIN|CREATE_FILE|/docs/a.txt
id-da-transacao|2026-06-03T10:01:00Z|COMMIT|CREATE_FILE|/docs/a.txt
```

Cada operação de alteração possui um `BEGIN` e um `COMMIT`. Esse formato permite verificar quais operações foram concluídas.

## Resultados Esperados

Espera-se que o simulador ajude a compreender como um sistema de arquivos organiza diretórios e arquivos, como operações básicas modificam essa estrutura e como o journaling pode ser usado para registrar mudanças e aumentar a confiabilidade do sistema.

O projeto demonstra, em escala reduzida, conceitos importantes vistos em sistemas operacionais, como hierarquia de diretórios, manipulação de arquivos, persistência e recuperação baseada em log.
