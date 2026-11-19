# CSCE434-Compiler-Project

## Build the project

```bash
make run
```

## Running tests

Run all tests
```bash
make test
```

Run specific tests:
```bash
make test scanner
make test parser
make test types
make test dlx
```

## Graph

```bash
make graph FILE=tests/custom/06_function.txt OPT="-max"
```

## DLX

```bash
make dlx FILE=tests/custom/06_function.txt NR=8 OPT="-o cp -o cf -loop"
```

## Flags

`OPT` (optional, put any of these in quotes):

| Flag | Meaning |
|---|---|
| `-o cp` | constant propagation |
| `-o cpp` | copy propagation |
| `-o rlse` | redundant load/store elimination |
| `-o dce` | dead code elimination |
| `-o cf` | constant folding |
| `-o cse` | common subexpression elimination |
| `-o inl` | function inlining |
| `-o ofe` | orphan function elimination |
| `-loop` | repeat the `-o` passes until nothing changes |
| `-max` | run every pass until nothing changes |

`-o` passes run in the order given.

Other `make dlx` options:

| Option | Meaning |
|---|---|
| `NR=<n>` | number of registers, 2 to 24 (default 24) |
| `IN=<file>` | input file for the program |

## Cleaning

```bash
make clean
```