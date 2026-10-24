# Java Concurrency & Networking Lab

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
