---
chapter: 1
lesson: 2
---

# How computers work

## Four parts of every computer

{{diagram 01-011}}

Every computer, from a phone to the machines in a data center, has the same four kinds of parts. Input: ways for information to come in, like a keyboard, a network connection, or a file arriving. The processor, or CPU, central processing unit. It does the actual work, by following instructions, one after another, billions of times a second. And output: ways for results to go out, to a screen, a network, or a file. The processor works on data held in memory, often called RAM.

Memory is fast, but fairly small, and it forgets everything when the power goes off. So computers also have storage, a solid state drive or a hard disk, which is much larger and remembers, but is much slower. An analogy. Think of a chef. The recipe is the instructions. The chef is the processor. The worktop is memory: small, but everything on it is within reach. The pantry is storage: large, but every trip takes time. A good chef keeps what they need on the worktop. Keep this picture: almost every performance lesson in this book comes back to it.

## Everything is numbers: bits and bytes

| Value of the position | 128 | 64 | 32 | 16 | 8 | 4 | 2 | 1 |
|---|---|---|---|---|---|---|---|---|
| Our byte | 0 | **1** | 0 | 0 | 0 | 0 | 0 | **1** |

{{sim bits}}

Inside the computer, everything is stored as numbers. And those numbers are stored using only two symbols: zero and one. A single zero or one is called a bit, short for binary digit. Why only two? Because it’s easy and reliable to build electronics that tell on from off. Eight bits together make a byte. In ordinary decimal numbers, each position is worth ten times the one to its right. In binary, each position is worth twice as much: one, two, four, eight, and so on, up to 128.

The table shows the value of each position. This byte, 01000001, has a 1 in the position worth 64 and in the position worth 1. 64 plus one is 65. And here’s the trick that makes computers useful: the meaning of a number depends on how a program interprets it. In the standard text code, 65 means the letter capital A. The same byte could be a number, a letter, part of a color in a photo, or part of an instruction. Everything, text, images, music, programs, is bytes, plus an agreement about what they mean.

## How big is big? Units of data

| Unit | About | Something that size |
|---|---|---|
| 1 byte (B) | 8 bits | one letter |
| 1 kilobyte (KB) | 1,000 bytes | a short email |
| 1 megabyte (MB) | 1,000,000 bytes | one of Northwind’s daily files is about 7 MB |
| 1 gigabyte (GB) | 1,000 MB | a feature-length film, compressed |
| 1 terabyte (TB) | 1,000 GB | a large laptop drive |
| 1 petabyte (PB) | 1,000 TB | the data of a large company — far more than one machine |

Data is measured in bytes, and the units grow by a thousand each step. A byte holds one letter. A kilobyte, a thousand bytes, is a short email. A megabyte, a million bytes: each of Northwind’s daily sales files is about 7 megabytes. A gigabyte, a thousand megabytes, is a film. A terabyte, a thousand gigabytes, fills a large laptop drive.

And a petabyte, a thousand terabytes, is the kind of volume large companies store: far more than any single machine can hold, or process in reasonable time. That fact is the reason this book exists. Strictly, computers often count in powers of two, so a kilobyte is sometimes 1,024 bytes; for our purposes, a thousand is close enough.

## What the processor does, over and over

{{diagram 01-014}}

What does the processor actually do? Something surprisingly simple, done incredibly fast. Memory holds both the data and the instructions. Imagine that it holds two numbers, a price of 25 and a quantity of 3, and three instructions.

1. **Load the price.** The processor fetches this instruction, and copies 25 into a tiny, very fast storage place inside the processor, called a register.
2. **Multiply by the quantity.** The register now holds 75.
3. **Store the result.** The 75 goes back into memory, as the total.

Fetch, decode, execute, repeat. That’s all a processor does. A modern one does this billions of times per second, on each of several cores, which are independent processors on the same chip. The computer that ran the programs of this book has two cores. A server can have more than a hundred.

## Why memory and storage speeds matter (rough orders of magnitude)

| Where the data is | Time to fetch it | If one register read took 1 second... |
|---|---|---|
| a register inside the CPU | under 1 nanosecond | 1 second |
| the CPU’s cache | about 1-10 nanoseconds | a few seconds |
| memory (RAM) | about 100 nanoseconds | a few minutes |
| a solid-state drive | about 100 microseconds | a few days |
| another computer in the same data center | about 0.5 milliseconds | about two weeks |
| a computer on another continent | about 100 milliseconds | several years |

Now the most important table in this chapter for a future data engineer. These are rough orders of magnitude, not exact figures, but the pattern is what matters. A register, inside the processor, is read in under a nanosecond: a billionth of a second. The processor’s cache, a small memory built into the chip, takes a few nanoseconds. Main memory takes around a hundred nanoseconds. A solid state drive, about a hundred microseconds: a thousand times slower than memory.

Another computer in the same data center, about half a millisecond away. Those numbers are too small to feel, so look at the right hand column: imagine a register read took one second. Then memory takes minutes, the drive takes days, and the neighboring computer takes about two weeks. Moving data is expensive. A huge part of Spark performance, which you’ll study in Part 4, is about avoiding unnecessary trips to the pantry, and especially unnecessary trips across the network.

{{ask 01-016}}

## Hardware and software

<div class="cards"><div><h4>Hardware: the physical machine</h4><ul><li>processor, memory, drives, network card</li><li>you can touch it</li><li>fixed abilities: it can only follow very simple instructions</li><li>expensive to change</li></ul></div><div><h4>Software: instructions and data</h4><ul><li>programs: the operating system, a browser, e Spark</li><li>stored as bytes, like any data</li><li>turns a general machine into a specific tool</li><li>cheap to copy, change and update</li></ul></div></div>

Hardware is the physical machine: the processor, memory, drives, the network card. You can touch it. On its own it can only follow very simple instructions, like the three we just watched. Software is the instructions, plus the data they work on. A web browser, a spreadsheet, Spark: all software, all stored as bytes. Software is what turns one general purpose machine into a specific tool, and it’s cheap to copy and change. As a data engineer you’ll write software, and choose and configure hardware to run it on, often rented by the hour in the cloud.

### Layers: from your program down to the hardware

{{diagram 01-018}}

Software is organized in layers. At the bottom, hardware. On top of it, the operating system: Linux, Windows or macOS. The operating system shares the hardware between programs: it decides who uses the processor when, gives each program its own memory, and manages files and network connections. Above that, for us, comes a runtime called the Java Virtual Machine, which has its own lesson later in this chapter.

And at the top, your program. Each layer only talks to the one below it. Your Scala program never touches the hardware directly; it asks the layers below. That’s why the same Scala program can run on a laptop and on a cluster of Linux servers in Azure.

### Three operating system ideas you’ll use every day

| Idea | What it is | Where you’ll meet it |
|---|---|---|
| File | named bytes on storage, in folders (directories) | every input and output of a pipeline |
| Process | a running program, with its own memory | Spark’s driver and executors are processes |
| Network connection | a channel between two processes, maybe on different machines | reading from a database; Spark machines talking; Kafka |

Three operating system ideas you’ll use every day. A file: a named sequence of bytes on storage, kept in folders, which are also called directories. Every input and output of a data pipeline is, in the end, files. A process: a running program, with its own private memory. When Spark runs, it starts several processes; the main one is called the driver and the workers are called executors. And a network connection: a channel through which two processes exchange bytes, on the same machine or on opposite sides of the world. Databases, Spark clusters and Kafka all depend on them.

### Version control with Git: a time machine for your code

<div class="cards"><div><h4>What it does</h4><p>Records every change to your files as a “commit”: who, when, what, and why.</p></div><div><h4>Why it matters</h4><p>Go back to any earlier version, see exactly what changed, and work at the same time as others without overwriting each other.</p></div><div><h4>In this book</h4><p>Chapter 7 teaches the daily commands. In Chapter 28, GitHub Actions tests every change.</p></div></div>

One more everyday tool to introduce now, because you’ll use it in every chapter: Git, a version control system. Git records every change to your project as a commit: who changed what, when, and with a message saying why. That means you can go back to any earlier version, see exactly which lines changed between yesterday and today, and work on several things in parallel, on branches, without overwriting each other’s work.

For a team, it’s essential; for a learner, it’s a safety net. Break something badly? Go back. All the book code is in a Git repository. Chapter 7 teaches the commands you’ll use daily, and later in the book, GitHub Actions will automatically build and test every change you push.

### The terminal: commands in text

One more tool to know: the terminal. A terminal is a window where you type commands to the operating system, in text. List the files in a folder. Run a program. See what it printed. Data engineers use it constantly, because servers in a data center usually have no screen at all, only a text connection. Visual Studio Code has a terminal built in, and this book uses it throughout.

In this chapter you only read the commands. From Chapter 2, you type them yourself. Look for the dollar sign: whatever follows it is a command that someone typed.

### A first command: list some files

{{output 01-022}}

Here is one line with three real commands, separated by semicolons. `ls`, short for list, shows the files in Northwind’s “landing” folder: seven daily sales files, each about 7 megabytes. `wc -l` counts the lines: 1,050,023, which includes one header line per file. And `du`, for disk usage, adds up the size: 51 megabytes. Three short commands, and you already know a lot about this data.
