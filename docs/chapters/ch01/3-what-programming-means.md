---
chapter: 1
lesson: 3
---

# What programming means

## A program is a precise recipe

<p class="key">The computer does exactly what you wrote. Not what you meant.</p>

So what does programming mean? A program is a recipe for the processor: a sequence of instructions. Programming means writing those instructions so precisely that a machine with no common sense at all can follow them, and get the right answer every time, for every possible input. That last part is the hard part. A human cook knows that a pinch of salt doesn’t mean a kilogram. A computer doesn’t. It does exactly what you wrote, not what you meant. Much of a programmer’s skill is anticipating the unusual cases: the empty file, the missing store, the time of 25:61.

## Vague instructions and precise ones

<div class="cards"><div><h4>Vague (fine for a person)</h4><ul><li>Add up yesterday’s sales per region.</li><li>Ignore the broken ones.</li><li>Don’t count anything twice.</li></ul></div><div><h4>Precise (needed for a computer)</h4><ul><li>For each line of yesterday’s file, read store, quantity and price.</li><li>Broken = no store, OR quantity ≤ 0, OR an impossible time. Put those aside, with the reason.</li><li>If a transaction id was already seen, skip the line.</li><li>Look up each store’s region. For each region: total += quantity x price.</li></ul></div></div>

Here’s the Northwind task, written for a person. Add up yesterday’s sales per region. Ignore the broken ones. Don’t count anything twice. A colleague would understand. A computer wouldn’t: what’s broken? What’s twice? Now written precisely. For each line, read the store, quantity and price. A line is broken if it has no store, or a quantity of zero or less, or an impossible time; put those aside, with the reason.

If a transaction id was already seen, skip the line. Look up each store’s region, and for each region, add quantity times price to its total. Every decision is now explicit. Turning a vague request into precise rules is the most important skill in this whole book, and it starts before any code is written.

## An algorithm, before any code

1. Start with an empty total for every region
2. Read the next line of the file; stop when there are none left
3. If the line is broken, set it aside with its reason; go back to step 2
4. If its transaction id was seen before, skip it; go back to step 2
5. Remember the transaction id
6. Find the store’s region; add quantity x price to that region’s total; go back to step 2
7. Print each region and its total

Those precise rules, put in order, form an algorithm: a finite sequence of unambiguous steps that solves a problem. You can write an algorithm in plain English, before choosing any programming language. Chapter 3 practices this, with a technique called pseudocode. Start with an empty total for every region. Read the next line; stop when there are no more. If the line is broken, set it aside. If its id was seen before, skip it.

Otherwise remember the id, find the region, and add to that region’s total. Finally, print the totals. Notice two things. It loops: the same steps repeat for every line. And it has decisions: if this, then that. Loops and decisions are the basic building blocks of every program you’ll ever write. Also notice step five: remembering every id ever seen. For a million sales that’s fine. For 10 billion, it no longer fits in one computer’s memory. Keep that in mind.

## Running an algorithm by hand

| Sale | Quantity | Amount | Is the quantity positive? | Total so far |
|---|---|---|---|---|
| (start) | | | | £0.00 |
| T1 | 2 | £6.00 | yes: add it | £6.00 |
| T2 | -1 | -£3.00 | no: skip it | £6.00 |
| T3 | 4 | £10.00 | yes: add it | **£16.00** |

{{sim trace}}

Let’s run an algorithm by hand, the way the computer would, because this is the best way to understand any program. The task: add up the amounts of the valid sales. Valid means a positive quantity.

We start with a total of zero. The first sale, T1, has a quantity of 2 and an amount of £6. The quantity is positive, so we add £6. The second sale, T2, has a quantity of -1. That is not positive, so we skip it, and the total stays at £6. This single decision is exactly the quality rule our pipeline uses later. The last sale, T3, has a quantity of 4 and an amount of £10. We add it, and the answer is £16.

That’s what the computer does, billions of times faster, and without ever getting bored. But notice: it only does what the algorithm says. If we had forgotten the check for positive quantities, it would have subtracted £3, and nobody would have noticed. Tracing a program by hand, with a pencil, is a skill you’ll use whenever code surprises you.

## Programming languages

### From what the processor understands to what people write

| Level | Example | Who reads it |
|---|---|---|
| Machine code | `10110000 01100001…` (bytes) | the processor |
| Assembly language | `mov eax, 25` then `imul eax, 3` | rarely people, today |
| High-level language | `val total = orders * pricePerOrder` | people, and then a compiler |
| Query language (SQL) | `SELECT region, SUM(amount) FROM sales GROUP BY region` | people, a database, or Spark |

The processor only understands machine code: instructions encoded as bytes, specific to each kind of processor. Writing it directly is possible, but painfully slow and error prone. Assembly language gives each machine instruction a short name, like move, or multiply. Better, but still one tiny step at a time, and still tied to one kind of processor. High-level languages, like Scala, Java or Python, let people write in terms of the problem: `total = orders * pricePerOrder`.

A program called a compiler translates that into instructions the machine can run. And there are languages for specific jobs. SQL, structured query language, describes what data you want, not how to get it: give me each region with the sum of its amounts. Data engineers use SQL every day, and Spark understands it too. You’ll learn it from Chapter 13.

### Two ways to run a high-level program

<div class="cards"><div><h4>Compiled ahead of time</h4><ul><li>a compiler translates the whole program first</li><li>mistakes in types are caught before it runs</li><li>the result runs fast</li><li>Scala, Java, C, Rust</li></ul></div><div><h4>Interpreted (run line by line)</h4><ul><li>an interpreter reads and runs it directly</li><li>quick to try ideas</li><li>many mistakes appear only while running</li><li>Python, JavaScript (mostly), shell scripts</li></ul></div></div>

There are two broad ways to run a program written in a high-level language. Compiled: a compiler translates the whole program before it runs. That takes a moment, but it catches whole classes of mistakes early, and the result runs fast. Scala and Java work this way. Interpreted: another program, an interpreter, reads your program and carries it out directly.

That’s quick for trying ideas, but many mistakes only appear while the program is running, perhaps hours into a long job. Python mostly works this way. In real life the line is blurry, and Scala also has an interactive mode for experiments. What matters for us: Scala checks a lot before your pipeline ever touches data, and that saves real money when jobs run for hours on rented machines.

{{ask 01-029}}
