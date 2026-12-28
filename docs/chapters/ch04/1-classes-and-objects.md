---
chapter: 4
lesson: 1
---

# Classes and objects

## A blueprint, and the things built from it

{{diagram 04-004}}

A class is a blueprint. It says what every bank account has, an owner, a number and a balance, and what every bank account can do, accept deposits and withdrawals. Writing the class doesn’t create any account; it describes what one would be. An object, also called an instance, is one actual thing built from the blueprint, with its own data.

Amara’s account is NW-1001, with £350. And you can build as many as you need, each with its own values. Depositing into Amara’s account doesn’t affect Ben’s. That’s the key idea: the behavior is written once, in the class; the data lives in each object. In Spark, you’ll describe a sales record once, as a class, and have a billion objects of it.

## Our first class

{{code 04/oop-basics/src/main/scala/Classes.scala 1-32}}

The line that starts with `class` is both the class’s name and its constructor: the values you must give to create an account. `val owner` and `val number` become fields: outside code can read them, and they never change. `openingBalance`, without `val`, is just a constructor parameter: used inside, not visible outside.

Inside is `private var balance`. It’s a field that changes, so a `var`, but private: only code inside this class can see or change it. `currentBalance` is a public method that lets others read the balance, but not change it.

`deposit` changes the balance, but first comes `require`: the amount must be positive. If it isn’t, `require` throws an exception with our message, and the balance is never touched. The class guards its own data. `withdraw` refuses amounts that are negative or larger than the balance, and returns true or false to say whether it worked. And `toString` decides how an account looks when it is printed. Every class has a default `toString`; `override` replaces it with something readable.

## Creating and using objects

`new BankAccount(…)`, with the three constructor values, creates an object. Two accounts, two objects. You call a method with a dot: `a.deposit(100)`. Then Ben tries to withdraw £60, and £25. The last lines make a bad deposit on purpose, inside `try` and `catch`, which catches the exception so that the program can report it instead of stopping. Chapter 6 covers exceptions properly.

{{output 04-007}}

Ben’s withdrawal of £60 is refused, because it’s more than his balance. The £25 are allowed. And the negative deposit is refused: “deposit must be positive”. The object never entered an invalid state. That’s the promise a well designed class makes: whatever outside code does, the object’s data stays valid.

## Constructor parameters and fields

| You write | Outside code can… | Use it for |
|---|---|---|
| `class A(val x: Int)` | read `x` | public data that never changes |
| `class A(var x: Int)` | read and change `x` | rarely: anyone can break it |
| `class A(x: Int)` | nothing: `x` is only used inside | values needed to set things up |
| `private var y = …` (in the body) | nothing | internal state that changes |
| `def y: T = …` (in the body) | read the result | a read-only view, or a calculation |

A summary of the choices. val in the constructor: a public field that never changes. var in the constructor: a public field anyone can change, which is rarely a good idea, because any code anywhere could break the object’s rules. No val or var: just a parameter, used inside the class. A private var in the body: internal state, hidden from everyone. And a def: a method that gives a read only view, or calculates something. Mostly, you’ll write vals in constructors, and keep anything that changes private.

{{ask 04-009}}

## Encapsulation

### Encapsulation: a capsule around the data

<div class="cards"><div><h4>The idea</h4><p>Keep an object’s data private. Let the outside world change it only through methods that enforce the rules.</p></div><div><h4>An analogy</h4><p>A cash machine: you can’t open the drawer and take notes; you use the keypad, and it checks your balance first.</p></div><div><h4>The benefit</h4><p>An object can never be put into an invalid state — no negative deposits, no direct edits of the balance.</p></div><div><h4>The other benefit</h4><p>You can change HOW it works inside without changing any code that uses it.</p></div></div>

The private balance is an example of the first principle of object oriented design: encapsulation. Keep an object’s data private, and let the outside world change it only through methods that enforce the rules. Think of a cash machine. You can’t open the drawer and take notes out. You use the keypad, and the machine checks your balance and limits before giving you anything.

The benefit: an object can never be put into an invalid state. No negative deposits; no one setting the balance directly to a million pounds. And a second benefit: because outsiders only use the public methods, you can change how the class works inside, for example storing the balance in pence instead of pounds, without changing any code that uses it. In large systems, that freedom is worth a lot.

### The compiler guards the capsule

{{code 04/oop-basics/broken/PrivateAccess.scala.txt 1-7}}

This program creates Amara’s account, and then tries to set her balance to a million pounds directly. Will it compile?

{{output 04-012}}

The compiler says: “variable balance in class BankAccount cannot be accessed”. The only ways to change the balance are deposit and withdraw, and both check the rules. Encapsulation isn’t a convention that people are asked to follow; the compiler enforces it.

### Visibility in Scala

| Word | Who can use it | Typical use |
|---|---|---|
| (none) | everyone | the public part: `deposit`, `withdraw` |
| `private` | only this class, and its companion object | internal state and helpers |
| `protected` | this class and its subclasses | state that subclasses need |
| `private[bank]` | everything in the package `bank` | shared inside a module, hidden from the rest |

Scala’s visibility choices. No modifier means public: everyone can use it. In Scala, public is the default, unlike Java. That’s the interface. private: only this class, and its companion object, which you’ll meet in this chapter. protected: this class and its subclasses, which you’ll need for inheritance, in the next lesson. And private with a package name in square brackets: visible throughout that package, hidden from everyone else. The project uses it so that only the bank’s own code can change a balance. A good rule: start everything private, and make public only what other code genuinely needs.
