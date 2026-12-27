---
chapter: 2
lesson: 1
---

# Installing the tools

## What you will install

You need four things: Visual Studio Code to write programs, the Java Development Kit to run them, sbt to build them, and an extension called Metals that lets VS Code understand Scala.

Installers change their screens often. So this lesson gives you the official download pages and commands for Windows, macOS and Linux, and explains each choice. The programs of this book were run on Linux. What matters most is what comes after each step: a check that proves the tool works. The checks are the same on every system.

## Step 1: install VS Code

| System | How | Tip |
|---|---|---|
| Windows | code.visualstudio.com → Download for Windows → run the User Installer | tick “Add to PATH”, so that you can type `code` in a terminal |
| macOS | code.visualstudio.com → Download for Mac → drag Visual Studio Code to Applications | in VS Code, press F1 → “Shell Command: Install 'code' command in PATH” |
| Linux (Ubuntu) | code.visualstudio.com → .deb package → `sudo apt install ./code_*.deb` | or the snap: `sudo snap install code --classic` |

Step one: VS Code. Download it only from the official site, `code.visualstudio.com`. On Windows, run the user installer, and when it asks, tick Add to PATH. That lets you start VS Code by typing code in a terminal. On macOS, download it and drag Visual Studio Code into your Applications folder. Then, inside VS Code, press F1, and run the command Shell Command: Install code command in PATH, for the same reason. On Ubuntu Linux, download the `.deb` package and install it with apt, or use the snap package. Then start VS Code from your applications menu.

## The four areas of VS Code

{{picture 02-008 | Visual Studio Code with an empty folder. On the far left is a narrow bar with icons. Next to it is the Explorer, which shows the files. The large area on the right is the editor. A thin status bar runs along the bottom.}}

This is VS Code with an empty folder. There are four areas to know. On the far left, the Activity Bar: icons to switch between the Explorer, which shows your files, Search, Source Control for Git, Run and Debug, and Extensions. Metals will add its own icon here. Next to it, the Side Bar: it shows whatever the Activity Bar selected.

Right now, the Explorer, with our empty folder. The big area is the editor, where your code files open, in tabs. And at the bottom, the Status Bar, which shows information about the current file, and, once Metals is installed, the state of your build. There’s one more area, the Panel, which holds the terminal; it’s hidden here, and you’ll open it later in this lesson.

## Step 2: the Java Development Kit (JDK)

<div class="cards"><div><h4>What it is</h4><p>The JVM that runs compiled programs, plus tools: <code>java</code> (run), <code>javac</code> (compile Java), <code>jar</code>, <code>javap</code> and more.</p></div><div><h4>Which version</h4><p>Java 21, a release with long-term support (LTS). Spark 4 and Azure Databricks Runtime 18 both use Java 21.</p></div><div><h4>Which distribution</h4><p>OpenJDK is free and open. Builds from Eclipse Temurin (Adoptium), Microsoft, Azul Zulu, Amazon Corretto or your Linux distribution are all fine.</p></div><div><h4>JRE or JDK</h4><p>A JRE can only run programs. You need the full JDK, because sbt and Metals use its tools.</p></div></div>

Step two: the Java Development Kit. It contains the Java Virtual Machine, which runs compiled programs, and tools such as java, to run a program, and javac, the Java compiler. Which version? Java 21. It’s a long term support release, and it’s what Spark four and Azure Databricks Runtime 18 use. Matching the version you’ll deploy to avoids surprises later. Which distribution? Java’s source code is open, and several organizations build and publish free, equivalent versions of it: Eclipse Temurin, from the Adoptium project, Microsoft’s build, Azul Zulu, Amazon Corretto, or your Linux distribution’s own package.

Any of them is fine. Databricks itself uses Zulu. And one trap: you may see something called a JRE, a Java Runtime Environment. It can only run programs. You need the full JDK, because sbt and Metals use its development tools.

## Installing JDK 21

| System | One way to install it | Or |
|---|---|---|
| Windows | `winget install EclipseAdoptium.Temurin.21.JDK` | adoptium.net → Temurin 21 → .msi installer (tick “Set JAVA_HOME”) |
| macOS | `brew install --cask temurin@21` | adoptium.net → Temurin 21 → .pkg installer |
| Linux (Ubuntu, Debian) | `sudo apt install openjdk-21-jdk` | adoptium.net → Temurin 21 → .tar.gz |

There is one good way for each system. On Windows, open a terminal and use `winget`, the package manager of Windows. Or download the installer from adoptium.net; if you do, tick the option to set `JAVA_HOME`. On macOS, use Homebrew, or the `.pkg` installer. On Ubuntu or Debian, use `apt`. Whatever you choose, close and reopen your terminal afterwards, so it finds the new program.

## Check that Java works

{{output 02-011}}

The check is the same on every system. Open VS Code’s terminal with the menu Terminal → New Terminal, or with Ctrl and the backtick key above Tab. Then type `java -version`. If you see a version that starts with 21, Java works.

If instead you see “command not found” or “not recognized”, the terminal can’t find Java. Most often, the terminal was opened before the installation finished: close it and open a new one. If that doesn’t help, look at the troubleshooting table at the end of this chapter.

{{output 02-012}}

Two more checks. `javac -version` proves that you have the full JDK, not just a runtime. And `which java`, on macOS and Linux, shows where the java command lives; on Windows, use `where.exe java`. That is useful when a computer has several Java versions and uses the wrong one.

## JAVA_HOME and PATH, in plain words

Two words you’ll meet in installation instructions: PATH and JAVA_HOME. PATH is a list of folders. When you type a command like java, the terminal searches those folders, in order, for a program with that name. If Java’s folder isn’t on the PATH, you get command not found. JAVA_HOME is a setting that tells other tools, like sbt or Metals, where Java is installed. Installers usually set both for you. When a tool says it can’t find Java, one of these two is almost always the reason, and the fix is to set it, or to reinstall with the option ticked.

## If you need to set them yourself

| System | Where | What to set |
|---|---|---|
| Windows | Start → “Edit the system environment variables” → Environment Variables… | `JAVA_HOME` is the JDK folder, for example `C:\Program Files\Eclipse Adoptium\jdk-21…`; add `%JAVA_HOME%\bin` to Path |
| macOS (zsh) | the file `~/.zshrc`, in your home folder | `export JAVA_HOME=$(/usr/libexec/java_home -v 21)` |
| Linux (bash) | the file `~/.bashrc` | `export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64` (your path may differ) |
| Everywhere | open a **new** terminal | check with `java -version` and `echo $JAVA_HOME` (PowerShell: `$env:JAVA_HOME`) |

If an installer didn’t set them, the table shows where to do it yourself. Afterwards, always open a new terminal, and check again.

## Step 3: sbt, and with it Scala

| System | One way to install it | Or |
|---|---|---|
| Windows | scala-sbt.org → Download → the .msi installer | `choco install sbt` or `scoop install sbt` |
| macOS | `brew install sbt` | `sdk install sbt` (SDKMAN!) |
| Linux | add sbt’s apt repository (scala-sbt.org → Installing sbt on Linux), then `sudo apt install sbt` | `sdk install sbt`, or Coursier: `cs setup` |

sbt’s official home is [scala-sbt.org](https://www.scala-sbt.org), which has a download page for each system. SDKMAN! is a tool that many Java developers use to manage versions. Coursier is Scala’s own installer: `cs setup` installs a JDK, sbt and the Scala command-line tools in one go.

There’s no separate step for Scala. sbt fetches the right compiler for each project. Again, close and reopen your terminal after installing.

## Check that sbt works

{{output 02-016}}

Inside a project folder, type `sbt about`. The first time, sbt downloads what it needs, which can take a few minutes; afterwards it starts in seconds. These are the most important lines of the real output, from this chapter’s project `scala-basics`. sbt 1.13.1 runs on Java 21, and it reads the build. “The current project is built against Scala 2.13.18” is the Scala version from the project’s build file.

The very last line says that sbt itself runs on Scala 2.12. That’s internal to sbt, and doesn’t affect your code.

## Step 4: the Metals extension

<div class="cards"><div><h4>Install</h4><p>VS Code → Extensions (Ctrl+Shift+X) → search “Metals” &gt; Scala (Metals) by scalameta ~&gt; Install.</p></div><div><h4>What it adds</h4><p>Errors as you type, types on hover, go-to-definition, completions, formatting, run and debug.</p></div><div><h4>How it works</h4><p>Metals reads your sbt build (“Import build”), compiles in the background with a server called Bloop, and reports back.</p></div></div>

Step four, the last one: Metals. In VS Code, open the Extensions view, with the icon of four squares, or control shift X, and search for Metals. Metals turns VS Code into a Scala development environment: errors underlined as you type, the type of any value when you point at it, jumping to definitions, completion suggestions, formatting, and running and debugging programs.

How does it work? Metals reads your sbt build, in a step called import build, and then compiles your code in the background using a compile server called Bloop, so it can tell VS Code about errors and types. You’ll see this happen in a few minutes.

{{picture 02-018 | The Extensions view of VS Code. The search word is “Metals”. The first result is “Scala (Metals)” by scalameta.}}

This is the search. The first result is “Scala (Metals)”, published by scalameta. That’s the one. Check the publisher’s name: extension marketplaces contain look-alikes, and the other results have nothing to do with Scala. On this computer it’s already installed, so there is a settings gear instead of an Install button.

Metals shows compile errors as you type and when you save, completes names, shows the type of whatever is under the mouse, jumps to definitions, and formats your code. It also installs a small companion extension, Scala Syntax, which provides the colors.

{{ask 02-020}}
