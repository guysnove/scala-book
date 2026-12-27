---
chapter: 11
lesson: 7
---

# Case study: when types are guessed

## Gene names that became dates

Spreadsheet software, with its default settings, looks at each value you open or paste, and guesses what it is. Names of genes like SEPT2 or MARCH1 look like dates to it, so they quietly became 2 September and 1 March. In 2016, Mark Ziemann and colleagues scanned supplementary files of published genomics papers, and found that about one fifth of the papers with gene lists in Excel files contained these conversion errors. Published, peer reviewed science, with corrupted data, because a reader guessed the types.

| What happened next | The risk | What to do |
|---|---|---|
| In 2020, 27 human genes got new names, partly for this reason: SEPT1 is now SEPTIN1, and MARCH1 is MARCHF1. | A spreadsheet turned text into dates. `inferSchema` turned dates into text. Both times, the reader decided. | Declare the schema. Say what null looks like. Keep bad rows with a reason. Compare the counts, in and out. |

What happened next is remarkable. In 2020, new guidelines from the committee that names human genes renamed 27 genes, partly to stop this: SEPT1 became SEPTIN1, and MARCH1 became MARCHF1. It was easier to change the names of human genes than to change how a popular reader guesses types. Our lesson. You saw the same mechanism in this chapter: `inferSchema` turned a date column and a quantity column into strings, because of one bad line.

Whenever a reader guesses, it can guess wrong, silently. So: declare the schema, say what null looks like, keep the bad rows with a reason, and check the counts in against the counts out. That’s exactly what our ingestion application does.
