package pipe

/** Added after a review of this book: what if no rule can choose between two rows? */
class ConflictSpec extends SparkTestSuite {
  test("the same claim, version, time and file with two amounts is a conflict: nobody can choose, so none is valid") {
    val a = Seq("C1", "1", "M1", "2026-10-01", "10.00", "PAID", "2026-11-01 08:00:00"); val b = a.updated(4, "11.00"); val other = a.updated(0, "C2")
    val out = Transform.flagConflicts(Transform.validate(Transform.parse(rawRows(a, b, other, other)), "2026-11-02"))
    assert(out.filter("size(issues) > 0").select("claim_id", "issues").collect().map(r => (r.getString(0), r.getSeq[String](1).mkString)).toSeq == Seq.fill(2)(("C1", "conflicting copies")))
    assert(out.filter("size(issues) = 0").count() == 2)      // an exact copy is not a conflict
    val broken = Transform.flagConflicts(Transform.validate(Transform.parse(rawRows(a, a.updated(4, "-10.00"))), "2026-11-02"))
    assert(broken.filter("size(issues) = 0").select("amount").collect().map(_.getDecimal(0).toString).toSeq == Seq("10.00"))   // the good copy stays
  }
}
