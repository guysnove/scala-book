---
chapter: 1
lesson: 11
---

# Case studies and common mistakes

## Case study

### The missing 15,841 COVID cases

Here is a real story about why everything in this chapter matters. England, October 2020, during the pandemic. Public Health England announced that 15,841 positive COVID test results had been left out of the official figures, for about a week, from 25 September to 2 October. Not because of a hacker, or a virus in the computer sense. Because of a data pipeline built on a tool that silently ran out of room. This was widely reported at the time, for example by the technology news site [The Register](https://www.theregister.com/2020/10/05/excel_england_coronavirus_contact_error/).

### What happened

{{diagram 01-136}}

Here’s what happened. Commercial laboratories sent their test results as CSV files, structured data, exactly like Northwind’s. Those files were loaded into Excel, using the old XLS file format, which has a hard limit of 65,536 rows. Each test result took several rows, so each file could only hold around 1,400 cases. When a file had more, the extra rows were simply cut off.

No error, no warning. The numbers looked normal; they were just smaller than reality. And the consequence wasn’t just a wrong chart. Every missing case was a person whose contacts weren’t traced, up to around 48,000 people who should have been told to isolate. The quick fix was to split the data into smaller files; the lasting fix was to move to tools built for the volume.

### What this chapter’s ideas would have changed

| What went wrong | Principle from this chapter |
|---|---|
| a desktop tool used for a growing national dataset | pick tools for the volume: this is why we learn Spark |
| rows lost with no error | fail loudly, or quarantine with a reason — never drop silently |
| nobody compared rows in with rows out | reconcile counts at every step: arrived = clean + set aside + duplicates |
| the raw files weren’t the system of record | keep raw data (bronze), so you can reprocess |

Every failure here maps onto something you saw in this chapter. A desktop tool was used for a growing national dataset: choose tools for the volume. That’s the reason this book teaches Spark. Rows were lost with no error. Remember Spark’s ANSI mode stopping our pipeline on one bad time? Annoying for a minute, but the right behavior. Fail loudly, or quarantine with a reason, never drop silently.

Nobody compared rows in with rows out. Our pipeline prints arrived, clean and set aside, and they add up. A single check like that would have caught this on day one. And keep the raw data, as bronze does, so you can reprocess when you find a problem. These are habits, not technologies, and you’ll practice them in every chapter.

### A spacecraft lost to missing metadata

A second, shorter story, from outside business. In September 1999, NASA’s Mars Climate Orbiter, a spacecraft costing about $125 million, was lost as it arrived at Mars. NASA’s investigation found that software from one team reported thruster data in pound force seconds, an imperial unit, while the navigation software receiving it expected newton seconds, a metric unit.

Every number was calculated correctly. What was missing was agreement about what the numbers meant: their unit, which is metadata. The interface between two systems was never checked. Data engineers live at exactly those interfaces, between systems built by different teams. That’s why we write down schemas, units and definitions, and test them, rather than assuming.

## Common mistakes and troubleshooting

### Common beginner mistakes

| Mistake | Why it hurts | Do this instead |
|---|---|---|
| Trusting raw data | duplicates and broken rows quietly change totals | validate, remove duplicates, compare the counts |
| Money as `Double` | 0.1 + 0.2 is not exactly 0.3: pennies go missing | decimal types for money |
| Deleting bad rows | you lose the evidence and the count | quarantine them with a reason |
| Mixing library versions | strange errors, such as `NoSuchMethodError` | use a tested set of versions |
| Real personal data for testing | privacy breaches, legal risk | synthetic data with a fixed seed |
| Passwords in code | they end up in Git, forever | secrets in a vault or in the environment (Chapter 27) |

Some common beginner mistakes, so you can skip them. Trusting raw data: you’ve just seen duplicates change every total. Validate, deduplicate, and reconcile counts. Storing money as a floating point number, a Double. Floating point is approximate: in most languages, 0.1 plus 0.2 isn’t exactly 0.3. For money, use decimal types, as our pipeline does. Deleting bad rows: you lose the evidence, and you can no longer prove your numbers add up.

Quarantine them instead. Mixing library versions, which gives baffling errors with names like `NoSuchMethodError`; use a tested compatibility matrix, like the one in the book repository. Using real personal data for testing: use synthetic data, as we did. And putting passwords in code, where they end up in Git history, forever. Chapter 27 shows how to keep secrets properly.

### Personal data: rules every data engineer follows

<div class="cards"><div><h4>Personal data is everywhere</h4><p>Names, emails, card numbers, addresses, loyalty ids, health information: anything that identifies a person.</p></div><div><h4>The law applies</h4><p>In the UK and the EU, GDPR. In US healthcare, HIPAA. Health data is a special, stricter category.</p></div><div><h4>Keep only what’s needed</h4><p>Don’t copy whole tables “just in case”. Where possible, remove or mask what identifies people.</p></div><div><h4>Control and record access</h4><p>People get only the data their job needs. Access is logged and reviewed (Chapter 27).</p></div></div>

One more topic, because data engineers handle other people’s information. Personal data is anything that identifies a person: names, emails, addresses, card numbers, loyalty card ids, and health information. Laws protect it: in the United Kingdom and the European Union, the GDPR; in American healthcare, HIPAA. Health data is a special category with stricter rules, which matters for our capstone on insurance claims. This book isn’t legal advice, but every data engineer must know these rules exist, and ask when unsure.

Two practical principles. Collect and keep only what’s needed: don’t copy whole tables just in case, and mask or remove identifiers where analysis doesn’t need them. Our Northwind customer ids, for example, are anonymous codes. And control access: people get only the data their job needs, called least privilege, and access is logged. Chapter 27 implements this on Azure Databricks. And remember: all data in this book is synthetic, generated by programs. No real person’s information is used anywhere.

### Troubleshooting your first run

| You see | Likely cause | What to do |
|---|---|---|
| `sbt: command not found` | sbt is not installed, or the terminal is too old | install it (Chapter 2), then open a new terminal |
| `UnsupportedClassVersionError` | your Java is older than the code needs | check with `java -version`; install JDK 21 |
| `java.lang.OutOfMemoryError: Java heap space` | Spark needs more memory | keep `-Xmx3g` in `build.sbt`; close other programs |
| `CANNOT_PARSE_TIMESTAMP` or `CAST_INVALID_INPUT` | bad text, and ANSI mode is on | `try_to_timestamp` or `try_cast`, then quarantine |
| The Spark UI is not on port 4040 | another Spark program is using it | look at 4041 or 4042; the log says which |
