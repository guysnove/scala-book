---
chapter: 20
lesson: 0
---

# 20. A Reusable Data Engineering Framework

Your company has 40 datasets. Forty engineers could write forty programs, each with its own way to handle bad rows, retries and logs. Or you write the hard parts once, and describe each dataset in a small file. In this chapter you build that framework, test it, and learn when it is not a good idea.
{ .lead }



## What you will be able to do

- Name the principles of a good framework
- Describe a pipeline as configuration, and check it before anything runs
- Use one description in several environments, with secrets outside
- Build readers, transforms, rules and writers that can be used again
- Keep a failure in one place, and recover by running again
- Write down decisions, and generate the documentation
- Decide whether to build a framework at all

{{lessons}}
