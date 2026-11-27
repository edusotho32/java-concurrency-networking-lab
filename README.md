# Java Concurrency & Networking Lab

[![Java](https://img.shields.io/badge/Java-8%2B-ED8B00?logo=openjdk&logoColor=white)](https://openjdk.org/)
[![JUnit 5](https://img.shields.io/badge/JUnit-5-25A162?logo=junit5&logoColor=white)](https://junit.org/junit5/)
[![TCP Sockets](https://img.shields.io/badge/Networking-TCP%20Sockets-00599C)](#protocol)

> 🌐 **Language / Idioma:** English | [Versão em Português](#-versão-em-português)

A compact reliability lab showing how a backend protects a scarce resource from concurrent requests and exposes the operation through a real TCP server.

## Problem

Concurrent clients can oversell the last available units. Retries after a timeout can also apply the same reservation twice. The domain boundary must therefore update capacity and its idempotency ledger atomically.

## Technical decision

- A monitor (`synchronized`) protects capacity and request history in one critical section.
- Every command carries a caller-provided idempotency key.
- The TCP server uses one acceptor and a bounded worker pool instead of creating unbounded threads.
- Tests create real concurrent pressure and open real loopback sockets; they do not rely on `sleep` to assert correctness.

```mermaid
flowchart LR
  C[Concurrent TCP clients] --> A[Single accept loop]
  A --> W[Fixed worker pool]
  W --> P[Line protocol parser]
  P --> I[SeatInventory monitor]
  I --> L[(Idempotency ledger)]
  I --> S[(Available capacity)]
```

## Protocol

```text
PING
AVAILABLE
RESERVE <request-id> <quantity>
```

Example responses: `PONG`, `AVAILABLE 3`, `ACCEPTED 3 NEW`, `ACCEPTED 3 REPLAY`, `REJECTED 3 NEW`.

## Quick start

On Windows PowerShell, with JDK 8 or newer:

```powershell
./scripts/test.ps1
```

The script downloads a pinned JUnit Platform Console jar into ignored `.tools/`, compiles the project and runs JUnit 5. With Maven available, `mvn test` is equivalent.

To extract only public files into a new folder, rerun the privacy gate and create a clean local commit:

```powershell
./scripts/export-clean-repository.ps1 -Destination C:\work\java-concurrency-networking-lab
```

## Invariants proved by tests

1. One hundred concurrent one-seat attempts against ten seats produce exactly ten successful reservations.
2. Available capacity never becomes negative.
3. Retrying the same request and payload replays the first result without a second debit.
4. Reusing a key with another payload is rejected.
5. TCP commands execute end to end over a loopback socket.

## Repository layout

```text
src/main/java/       domain and TCP server
src/test/java/       JUnit 5 concurrency and socket tests
scripts/test.ps1     reproducible local test runner
scripts/prepare-publication.ps1  privacy gate and optional Git commit
scripts/export-clean-repository.ps1  sanitized extraction into a fresh Git repository
.github/workflows/   Maven CI
PROVENANCE.md        defensible origin statement
```

## Provenance boundary

This repository is a clean-room, portfolio-oriented reconstruction derived from concepts found in Eduardo's coursework. It is not a claim that this exact code was submitted during the course. See [PROVENANCE.md](PROVENANCE.md).

---

# 🇧🇷 Versão em Português

# Laboratório de Concorrência e Redes em Java

Um laboratório compacto de confiabilidade demonstrando como um backend protege recursos escassos contra requisições concorrentes e expõe a operação através de um servidor TCP real.

## Problema de Engenharia

Clientes concorrentes podem causar sobre-venda (*oversell*) das últimas unidades disponíveis. Além disso, tentativas de repetição (*retries*) após timeout podem aplicar a mesma reserva duas vezes. Portanto, a fronteira do domínio precisa atualizar a capacidade disponível e seu livro-razão de idempotência (*idempotency ledger*) de forma estritamente atômica.

## Decisões Técnicas

- Um monitor (`synchronized`) protege a capacidade e o histórico de requisições em uma única seção crítica.
- Cada comando carrega uma chave de idempotência informada pelo cliente.
- O servidor TCP utiliza uma única thread de escuta (*acceptor*) e um pool delimitado de threads trabalhadoras (*bounded worker pool*), em vez de instanciar threads de forma ilimitada.
- Os testes criam pressão concorrente real e abrem sockets de loopback autênticos; eles não dependem de `sleep` para assegurar corretude.

```mermaid
flowchart LR
  C[Clientes TCP concorrentes] --> A[Loop de aceitação único]
  A --> W[Pool fixo de workers]
  W --> P[Parser do protocolo de linha]
  P --> I[Monitor SeatInventory]
  I --> L[(Ledger de idempotência)]
  I --> S[(Capacidade disponível)]
```

## Protocolo

```text
PING
AVAILABLE
RESERVE <request-id> <quantity>
```

Exemplos de resposta: `PONG`, `AVAILABLE 3`, `ACCEPTED 3 NEW`, `ACCEPTED 3 REPLAY`, `REJECTED 3 NEW`.

## Execução Rápida

No Windows PowerShell, com JDK 8 ou superior:

```powershell
./scripts/test.ps1
```

O script baixa o jar fixado do JUnit Platform Console na pasta ignorada `.tools/`, compila o projeto e executa a suíte do JUnit 5. Caso o Maven esteja instalado, o comando `mvn test` é equivalente.

Para extrair apenas os arquivos públicos para uma nova pasta, execute a validação de privacidade e crie um commit local limpo:

```powershell
./scripts/export-clean-repository.ps1 -Destination C:\work\java-concurrency-networking-lab
```

## Invariantes Comprovados por Testes

1. Cem tentativas concorrentes de reserva individual disputando dez assentos geram exatamente dez reservas bem-sucedidas.
2. A capacidade disponível jamais se torna negativa.
3. Repetir a mesma requisição com a mesma carga útil reapresenta o resultado original sem debitar duas vezes.
4. O reuso de uma chave de idempotência com uma carga útil diferente é rejeitado explicitamente.
5. Comandos TCP são executados de ponta a ponta através de sockets de loopback.

## Estrutura do Repositório

```text
src/main/java/       domínio e servidor TCP
src/test/java/       testes de concorrência e sockets com JUnit 5
scripts/test.ps1     executor reproduzível de testes locais
scripts/prepare-publication.ps1  validação de privacidade e commit Git opcional
scripts/export-clean-repository.ps1  extração higienizada para um novo repositório Git
.github/workflows/   integração contínua (CI) com Maven
PROVENANCE.md        declaração de proveniência e autoria
```

## Limite de Proveniência

Este repositório é uma reconstrução de ambiente limpo (*clean-room*) orientada a portfólio, derivada de conceitos explorados na graduação de Eduardo no IFES. Não constitui alegação de que este código exato foi entregue durante a disciplina. Consulte [PROVENANCE.md](PROVENANCE.md).
