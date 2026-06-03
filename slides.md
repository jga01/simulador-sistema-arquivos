---
marp: true
title: Simulador de Sistema de Arquivos
description: Apresentação do simulador Java com journaling
theme: default
paginate: true
style: |
  section.diagram-slide p:has(img) {
    margin: 0;
    text-align: center;
  }

  section.diagram-slide img {
    display: block;
    margin: 10px auto 0;
    max-width: 100%;
    object-fit: contain;
  }

  section.diagram-wide img {
    max-height: 420px;
  }

  section.diagram-tall img {
    max-height: 430px;
    max-width: 82%;
  }

  section.diagram-flow img {
    max-height: 420px;
    max-width: 82%;
  }

  section.diagram-tree img {
    max-height: 390px;
    max-width: 76%;
  }

  section.compact-table table {
    width: 86%;
    margin: 12px auto 0;
    font-size: 22px;
  }

  section.compact-table th,
  section.compact-table td {
    padding: 5px 10px;
  }

  section.compact-table code {
    font-size: 0.82em;
    padding: 1px 5px;
  }
---

# Simulador de Sistema de Arquivos

## Java + Shell + Journaling

Projeto desenvolvido para demonstrar conceitos de sistemas operacionais:

- organização de arquivos e diretórios;
- manipulação por comandos;
- persistência em arquivo;
- journaling com registros `BEGIN` e `COMMIT`.

<!--
Abra apresentando o projeto como uma simulação didática de sistema de arquivos. Reforce que ele não tenta ser um sistema real completo, mas representa os principais conceitos: árvore de diretórios, arquivos, comandos e journal.
-->

---

# Objetivo

Desenvolver um simulador em Java que represente um sistema de arquivos virtual.

O simulador permite:

- criar, apagar e renomear diretórios;
- criar, escrever, copiar, apagar e renomear arquivos;
- listar conteúdo de diretórios;
- salvar o estado em `filesystem.img`;
- registrar operações em `journal.log`.

<!--
Diga que o objetivo é aproximar um conceito abstrato de sistemas operacionais de uma implementação concreta. O shell torna a demonstração mais fácil porque cada comando gera uma resposta visível.
-->

---

# Ideia Central

O programa não altera diretamente os arquivos reais do computador.

Ele cria um **sistema de arquivos virtual**, armazenado como uma árvore de objetos Java:

- `Directory` representa diretórios;
- `VirtualFile` representa arquivos;
- `FileSystemSimulator` executa as operações;
- `Journal` registra o histórico de alterações.

<!--
Explique a diferença entre o sistema real do computador e o sistema simulado. Os comandos operam dentro da estrutura virtual, então eles não modificam arquivos reais fora do simulador.
-->

---

<!-- _class: diagram-slide diagram-wide -->

# Arquitetura Geral

![Arquitetura geral](diagrams/architecture.svg)

<!--
Caminhe da esquerda para a direita: o usuário digita comandos, o shell interpreta, o simulador executa, a árvore em memória muda, o journal registra e a imagem do sistema é salva.
-->

---

<!-- _class: diagram-slide diagram-tall -->

# Estrutura de Classes

![Diagrama de classes](diagrams/classes.svg)

<!--
Destaque que FileSystemSimulator concentra a lógica principal. Main é a interface textual; Directory e VirtualFile formam a estrutura de dados; Journal cuida do log das operações.
-->

---

<!-- _class: diagram-slide diagram-flow -->

# Fluxo de Comando

![Fluxo de comando](diagrams/command-flow.svg)

<!--
Explique que toda operação que altera o sistema passa pelo journal. Operações de leitura, como ls e cat, não precisam registrar BEGIN e COMMIT porque não mudam o estado.
-->

---

# O Que É Journaling?

Journaling é uma técnica usada por sistemas de arquivos para registrar operações antes que elas sejam aplicadas definitivamente.

Neste projeto, o journal usa a ideia de **write-ahead logging**:

1. primeiro registra a intenção da operação;
2. depois modifica o sistema de arquivos;
3. por fim registra a confirmação.

Isso ajuda a identificar operações completas e incompletas.

<!--
Use uma analogia simples: antes de executar uma mudança importante, o sistema anota o que pretende fazer. Depois que termina, ele confirma que deu certo. Assim fica possível detectar operações interrompidas.
-->

---

<!-- _class: diagram-slide diagram-wide -->

# Sequência do Journaling

![Sequência do journaling](diagrams/journaling-sequence.svg)

<!--
Este exemplo mostra o comando mkdir. O ponto principal é que o BEGIN aparece antes da alteração, e o COMMIT aparece apenas depois que o novo estado foi salvo.
-->

---

<!-- _class: diagram-slide diagram-tree -->

# Exemplo de Árvore Virtual

![Árvore virtual](diagrams/file-tree.svg)

<!--
Mostre que o sistema simulado segue a mesma ideia de caminhos absolutos usados em sistemas reais. O caminho /docs/copia.txt significa que o arquivo copia.txt está dentro de docs, que está na raiz.
-->

---

<!-- _class: compact-table -->

# Comandos do Shell

| Comando | Função |
| --- | --- |
| `mkdir /docs` | cria diretório |
| `rmdir /docs` | remove diretório vazio |
| `create /docs/a.txt` | cria arquivo vazio |
| `write /docs/a.txt texto` | grava texto |
| `cat /docs/a.txt` | exibe conteúdo |
| `cp /docs/a.txt /docs/b.txt` | copia arquivo |
| `rm /docs/a.txt` | remove arquivo |
| `mv /docs/a.txt novo.txt` | renomeia |
| `ls /docs` | lista diretório |

<!--
Reforce que o shell existe para facilitar a demonstração, mas por baixo cada comando chama um método Java específico da classe FileSystemSimulator.
-->

---

# Exemplo de Uso

```text
fs> mkdir /docs
Diretório criado.

fs> create /docs/a.txt
Arquivo criado.

fs> write /docs/a.txt Olá mundo
Arquivo atualizado.

fs> cp /docs/a.txt /docs/copia.txt
Arquivo copiado.

fs> ls /docs
[FILE] a.txt (9 bytes)
[FILE] copia.txt (9 bytes)
```

<!--
Este slide pode servir como roteiro de demonstração. Se for apresentar ao vivo, execute comandos parecidos no terminal para mostrar que o comportamento bate com a explicação.
-->

---

# Persistência

O estado do sistema de arquivos virtual é salvo em:

```text
filesystem.img
```

Esse arquivo contém a árvore de diretórios e arquivos serializada pelo Java.

Ao fechar e abrir o programa novamente, o simulador recarrega esse arquivo e recupera o estado anterior.

<!--
Explique que filesystem.img funciona como o disco virtual do projeto. Sem ele, tudo existiria apenas em memória e seria perdido ao encerrar o programa.
-->

---

# Exemplo de Journal

```text
id|timestamp|BEGIN|CREATE_DIRECTORY|/docs
id|timestamp|COMMIT|CREATE_DIRECTORY|/docs
id|timestamp|BEGIN|CREATE_FILE|/docs/a.txt
id|timestamp|COMMIT|CREATE_FILE|/docs/a.txt
id|timestamp|BEGIN|WRITE_FILE|/docs/a.txt
id|timestamp|COMMIT|WRITE_FILE|/docs/a.txt
```

Cada operação de escrita gera um par `BEGIN` e `COMMIT`.

<!--
Mostre que o journal é textual e pode ser aberto para inspeção. Ele ajuda a entender a ordem das operações e se alguma delas ficou incompleta.
-->

---

# Como Executar

Compilar:

```bash
javac -d out src/*.java
```

Executar:

```bash
java -cp out Main
```

Depois disso, o programa abre o prompt:

```text
fs>
```

<!--
Informe que o projeto usa Java puro, sem Maven ou Gradle. Isso deixa a execução simples e direta para o contexto da disciplina.
-->

---

# Conclusão

O simulador mostra, em escala reduzida, como um sistema de arquivos organiza dados em uma estrutura hierárquica.

Também demonstra como o journaling registra operações de escrita para manter um histórico confiável das alterações.

Com isso, o projeto ajuda a entender conceitos importantes de sistemas operacionais: diretórios, arquivos, persistência, manipulação por comandos e recuperação baseada em log.

<!--
Feche conectando implementação e teoria: a árvore representa organização, o shell representa as operações do usuário, e o journal representa integridade e recuperação.
-->
