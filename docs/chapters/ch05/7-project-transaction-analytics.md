---
chapter: 5
lesson: 7
---

# Project: transaction analytics

## Why Spark is built on immutable data

- Spark’s core abstraction, the RDD, is an immutable, partitioned collection
- you never change a dataset: map, filter, join... create a new one
- Spark records the lineage: which transformations made each dataset
- if amachine fails, the lost partitions are recomputed from their lineage
- this only works because the functions are pure and the data immutable
- source: Zaharia et al., “Resilient Distributed Datasets”, NSDI 2012

And the positive side of the same idea. Spark’s original core abstraction, the resilient distributed dataset, or RDD, is an immutable collection, split into partitions across many machines. You never change a dataset: map, filter and join create a new one. Spark records the lineage: which transformations, applied to which inputs, produced each dataset. If a machine fails and some partitions are lost, Spark simply recomputes them from their lineage.

That only works because the data is immutable and the functions are pure: re running them must give exactly the same result. Everything in this chapter is the foundation of how Spark recovers from failure. The design is described in the paper by Matei Zaharia and colleagues, from 2012 in your references.
