---
chapter: 4
lesson: 2
---

# Inheritance and traits

## Inheritance and polymorphism

### A family of accounts

{{diagram 04-014}}

Current accounts and savings accounts share a lot: a number, a balance, withdrawals. They differ in a few rules: a current account can go overdrawn up to a limit; a savings account never can, but earns interest. Inheritance lets us write what’s common once, in a parent class, and only the differences in each child class.

A current account is an account. A savings account is an account. When an “is a” sentence sounds right, inheritance may fit. The parent here is abstract: it says every account must have a kind and a `canWithdraw` rule, but doesn’t say what they are. You can’t create a plain Account; only the concrete kinds.

### A parent class and its children

{{code 04/oop-basics/src/main/scala/Inheritance.scala 1-24}}

`abstract class Account` has a number, and a balance that’s `protected`: hidden from the outside, but visible to subclasses, which need it. Two members are abstract, which means they have no body: `kind` and `canWithdraw`. Every subclass must provide them, or it won’t compile.

`withdraw` is written once: if the amount is positive and `canWithdraw` says yes, take the money. Notice that it calls `canWithdraw` without knowing its rule: each subclass fills it in. The parent defines the steps, and the children fill in the details.

`CurrentAccount` extends `Account`, and passes its number and opening balance up to the parent. Its rule: the balance after the withdrawal must not go below minus the overdraft limit. The rule of `SavingsAccount` is: never more than the balance. And it overrides `monthEnd`, which in the parent did nothing, to add a month’s interest. Scala requires the word `override` whenever you replace a method, so you can’t replace one by accident.

### One loop, different behavior

{{code 04/oop-basics/src/main/scala/Inheritance.scala 26-36}}

Here’s the payoff: a `List[Account]` with one current account and one savings account. The list’s type is the parent type, so it can hold any kind of account. One loop: for each account, withdraw £250, run the end of the month, print. The loop doesn’t know or care which kind each account is. Each object responds with its own behavior. That’s polymorphism, Greek for many shapes: the same call, different behavior depending on the actual object.

{{output 04-017}}

The current account had £100. The withdrawal of £250 takes it to -£150, within its overdraft of £200: accepted. The savings account had £1,200: minus £250 is £950, plus a month’s interest at 4% a year, £953.17. And a savings account with only £100 refuses the same withdrawal. The same method with the same arguments gives different results, because the objects are of different kinds.

### When inheritance hurts

<div class="cards"><div><h4>Good inheritance</h4><ul><li>a true “is a” relationship</li><li>shallow: one or two levels</li><li>a subclass can be used anywhere the parent is expected</li><li><code>Account</code> → <code>CurrentAccount</code></li></ul></div><div><h4>Inheritance that hurts</h4><ul><li>only to use a few methods again</li><li>deep trees: A → B → C → D → E</li><li>a change in the parent breaks the children</li><li><code>StudentPremiumSavingsAccountWithFee</code></li></ul></div></div>

Inheritance is powerful, and easily overused. Good inheritance models a true “is a” relationship, stays shallow, and a subclass can be used anywhere the parent is expected, without surprises. That last rule is called the Liskov substitution principle. Inheritance hurts when it’s used just to reuse some methods, when trees get deep, so that changing a parent breaks children three levels down, and when combinations explode: a `StudentPremiumSavingsAccountWithFee` class, for every combination of features. Later in this chapter, composition solves exactly that.

{{ask 04-019}}

## Traits

### Reusable pieces of behavior

{{code 04/oop-basics/src/main/scala/Traits.scala 1-26}}

A trait is a reusable piece of behavior, a little like an interface in Java, but it can contain real code. `Named` says: anything named has a `name`, which is abstract, and a `label`, which is the name in capitals. The finished method uses the abstract one.

`Auditable` keeps a private history of events, with a method to record one and a method to read the history. Any class that mixes it in gets an audit log for free. `FeePolicy` describes an ability: calculate a fee for an amount. Two objects implement it: a flat fee of £1, and a fee of 1%. An object, by the way, is a class with exactly one instance, created automatically: perfect for things that have no data of their own.

And `Branch` mixes in two traits at once: `extends Named with Auditable`. A class can extend only one class, but it can mix in any number of traits. That’s how Scala builds behavior from small pieces.

{{output 04-021}}

CARDIFF BAY is the label from `Named`, followed by the history from `Auditable`. Then come the two fee policies, used through the same trait. Code that needs a fee doesn’t care which policy it’s given; that’s the same polymorphism you saw with accounts, without any class hierarchy.

### Trait or abstract class?

|  | trait | abstract class |
|---|---|---|
| a class can extend… | many traits (`with … with …`) | only one class |
| constructor parameters | no (in Scala 2) | yes |
| typical use | abilities: `Named`, `Auditable`, `FeePolicy`, `Rule` | a shared base with state: `Account` |
| which one first? | start with a trait | when you need constructor parameters |

Trait or abstract class? A class can mix in many traits, but extend only one class. In Scala 2, traits can’t take constructor parameters; abstract classes can. So use traits for capabilities, things a class can do: be named, be auditable, calculate a fee, check a rule. Use an abstract class for a shared base that needs constructor parameters and state, like Account. When in doubt, start with a trait: it’s the more flexible choice.

### Extra: traits on top of each other

{{diagram 04-023}}

An optional, more advanced use of traits, which you’ll meet in libraries: stackable traits. Each trait can wrap the behavior of the one below it. Here, a basic charge is 2% of the amount. We mix in three traits: Minimum, at least 50 pence; Capped, at most five pounds; and Logged, which prints the result. When you call `feeFor`, the call starts at the rightmost trait, Logged. Each trait calls `super.feeFor`, which goes one step down the stack, until it reaches the basic charge. Then each result comes back up, adjusted on the way.

{{code 04/oop-basics/src/main/scala/Stackable.scala 1-20}}

The three traits are marked `abstract override`, which means: I change the result of whatever is below me. Each calls `super.feeFor`, then adjusts the result: `min` caps it, `max` sets a floor, and Logged prints it. And one object, built from all four pieces, in one line.

{{output 04-025}}

On £10, 2% is 20 pence, raised to the 50 pence minimum. On £100, the fee is £2, unchanged. On £1,000, it would be £20, and it is capped at £5. Three behaviors combined without a single subclass for each combination. If this feels advanced, don’t worry: you won’t need to write it in this book, but you’ll recognize it when you see it.
