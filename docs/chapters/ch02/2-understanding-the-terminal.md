---
chapter: 2
lesson: 2
---

# Understanding the terminal

## The terminal in VS Code

<div class="cards"><div><h4>Open it</h4><p>Terminal → New Terminal, or Ctrl and the backtick key (above Tab). It is Ctrl on a Mac as well.</p></div><div><h4>The prompt</h4><p>The text before the cursor, such as the current folder and <code>$</code>, means “ready for a command”.</p></div><div><h4>Which shell</h4><p>Linux and macOS: bash or zsh. Windows: PowerShell. Most commands in this book work in all three.</p></div><div><h4>It starts in your project</h4><p>VS Code opens the terminal in the folder you opened. That is usually exactly where you want to be.</p></div></div>

In Chapter 1 you saw commands typed in a terminal. Now you’ll type them yourself, so let’s understand it properly. Open it in VS Code from the View menu, Terminal, or with Ctrl and the backtick key. The text before the cursor is the prompt. On the computer used for this book it shows the current folder’s name and a dollar sign. Yours may show more, such as your user name and computer name. The prompt means: I’m ready, type a command and press Enter.

The program reading your commands is called a shell. On Linux and macOS it’s usually bash or zsh; on Windows, VS Code uses PowerShell. They’re different programs, but the basic commands in this book work in all of them, and where they differ, I’ll show both. And a convenience: VS Code opens the terminal in the folder you opened in VS Code, which is usually exactly where you want to be.

## Where am I, and what is here?

{{output 02-022}}

You’ll use two commands constantly. `pwd`, print working directory, answers: where am I? Every terminal is always inside one folder, called the current or working directory. And `ls`, list, answers: what’s here? With `-la`, it shows a long listing, including hidden entries. This folder is empty except for two special entries: a single dot, which means this folder, and two dots, which means the folder above. On Windows PowerShell, `ls` works too, or you can use `dir`.

## Folders, paths, and moving around

```text
~                      your home folder
└── projects
    └── hello-scala    our first project
        ├── project
        └── src
```

Folders form a tree. At the top is your home folder. Inside it is a `projects` folder. Inside that is `hello-scala`, our first project, and inside that, the `src` folder.

A path is the route to a folder or file. An absolute path starts from the very top, like `/home/amara/projects/hello-scala`. A relative path starts from where you are now: if you’re in `projects`, the relative path `hello-scala/src` gets you to the `src` folder. The tilde, the wavy line `~`, is a shortcut for your home folder.

To move, use `cd`, change directory. `cd hello-scala` goes down into it. `cd ..` goes up one level. And `cd` on its own, or `cd ~`, goes home. Forward slashes work in paths on all three systems, including Windows PowerShell, so this book always uses them.

## Make the folders of a project

{{output 02-024}}

One command creates the folders for our first project. `mkdir` means make directory. With `-p`, it creates any missing folders along the way, and doesn’t complain if a folder already exists. Two ampersands, `&&`, mean: if that worked, run the next command. So `cd hello-scala` then moves into the new project, and `find . -type d` lists every folder inside it.

On Windows PowerShell, use `mkdir` once for each path, without `-p`.

## Terminal survival kit

| You want to… | bash or zsh (Linux, macOS) | PowerShell (Windows) |
|---|---|---|
| see where you are | `pwd` | `pwd` |
| list files | `ls -la` | `ls` or `dir` |
| go into a folder, up, home | `cd name`, `cd ..`, `cd ~` | `cd name`, `cd ..`, `cd ~` |
| create folders | `mkdir -p a/b/c` | `mkdir a/b/c` |
| show a file | `cat file` | `cat file` or `type file` |
| repeat or edit an earlier command | the up arrow | the up arrow |
| complete a name | Tab | Tab |
| stop a running program | Ctrl+C | Ctrl+C |
| clear the window | `clear` | `clear` or `cls` |

This is a survival kit for both kinds of shell. Four keyboard habits save hours. The up arrow brings back your previous commands, so you can rerun or edit them. Tab completes a file or folder name: type the first letters and press Tab. Control C stops a program that’s running, or stuck. And clear empties the screen. One warning: the terminal does exactly what you type, with no undo. Commands that delete files, like `rm`, delete them permanently, not into a recycle bin.

## VS Code shortcuts worth learning now

| Action | Windows, Linux | macOS |
|---|---|---|
| open or hide the terminal | Ctrl + backtick | Ctrl + backtick |
| Command Palette (every command) | Ctrl+Shift+P or F1 | Cmd+Shift+P or F1 |
| open a file by name | Ctrl+P | Cmd+P |
| save | Ctrl+S | Cmd+S |
| go to definition | F12 | F12 |
| turn lines into comments, and back | Ctrl+/ | Cmd+/ |
| show Problems | Ctrl+Shift+M | Cmd+Shift+M |
| undo, redo | Ctrl+Z, Ctrl+Y | Cmd+Z, Cmd+Shift+Z |

A handful of keyboard shortcuts pay off from day one. On a Mac, Cmd replaces Ctrl in most of them. The most powerful one is the Command Palette, which can run any command by its name. You don’t need to memorize these now; you’ll pick them up by using them.

{{ask 02-027}}
