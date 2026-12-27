---
chapter: 3
lesson: 5
---

# Recursion

## A function that calls itself

Recursion is a function that calls itself. It sounds circular; it isn’t, as long as each call works on a smaller problem. The idea: solve a problem by solving a smaller version of it, until the problem is so small the answer is obvious. Every recursive function needs two parts. A base case: the problem is small enough, stop and answer directly. And a recursive case: make the problem smaller, and call yourself. Forget the base case, and the function calls itself forever.

## Four recursive functions

{{code 03/control-flow/src/main/scala/Recursion.scala 1-31}}

`factorial(n)` is n times (n − 1) times (n − 2), and so on, down to 1. If `n` is at most 1, the answer is 1: the base case. Otherwise it is `n * factorial(n - 1)`: the recursive case, a smaller problem. The result type is `BigInt`, a whole number with no size limit, because factorials grow enormous.

`digits` counts the digits of a number. A number below 10 has one digit; otherwise, it’s one more than the digits of the number divided by 10, which drops the last digit. The third function adds compound interest, month by month: with zero months left, the balance is the answer.

The last two do the same simple counting job in two ways. `countDown` adds one after the recursive call returns. `countDownSafe`, marked with `@tailrec`, carries a running total, called an accumulator, into the call. The run below shows why the difference matters.

## What happens inside: the call stack

{{sim stack}}

What actually happens when `factorial(4)` runs? Each call is placed on the call stack, like plates on a pile. `factorial(4)` can’t answer yet: it needs `factorial(3)`. That goes on top, and waits for `factorial(2)`, which waits for `factorial(1)`. This is the base case: it answers 1 immediately, and is removed from the pile. Now `factorial(2)` can finish: 2 × 1 is 2. Then `factorial(3)`: 3 × 2 is 6. And `factorial(4)`: 4 × 6 is 24.

Each waiting call uses a little memory on the stack. Four calls are no problem. With a million calls, the pile gets too high, and the program crashes.

## Run it, including a crash

{{output 03-049}}

25! has 26 digits: an `Int` or a `Long` would have overflowed long before. `countDownSafe` of 1 million is no problem. But `countDown` of 1 million ends with `java.lang.StackOverflowError`, with the same line repeated over and over: the pile of waiting calls grew too high.

Why did the safe version work? With `@tailrec`, the recursive call is the very last thing the function does; nothing waits for it. The compiler turns such a function into a simple loop, so the stack never grows. And the annotation makes the compiler check: if the call isn’t really the last thing, it refuses to compile.

A rule of thumb: use recursion for problems of modest depth that are naturally recursive, like folders in folders. For long sequences, use a loop, or tail recursion.

## Count the files in a folder

{{code 03/control-flow/src/main/scala/FolderSize.scala 1-17}}

Recursion isn’t only for math puzzles. Some data is naturally recursive: folders contain files and other folders, which contain files and other folders. Counting all the files is a natural recursive problem. Base case: if it’s a file, it counts as one. Recursive case: a folder’s count is the sum of the counts of everything inside it. For each child, add `countFiles(child)`.

The function doesn’t need to know how deep the folders go; each call handles one level. `totalBytes` works the same way, with the file’s length as the base case. Below, main takes the folder from the command line, or uses src, and prints both numbers. `java.io.File` is a class from Java’s standard library: Scala can use any Java library directly, as Chapter 6 shows.

{{output 03-051}}

Nine files, 9,478 bytes. Is that right? Let’s check it a different way.

## An independent check

{{output 03-052}}

The `find` command lists every file below `src`, and `wc -l` counts the lines: nine. The second command adds up the file sizes: 9,478. Two different methods, the same answer. Checking a result with an independent method is one of the most reliable habits in data engineering, and it costs a few seconds.

{{ask 03-053}}
