package mon

import java.sql.Timestamp
import org.apache.spark.sql.streaming.{GroupState, GroupStateTimeout}

case class Tx(txn_id: String, account_id: String, currency: String, amount: java.math.BigDecimal, event_time: Timestamp)
case class Spend(n: Long, total: Double)
/** What we remember per account between micro-batches: recent event times (last 10 minutes), and a running count and total
  * for each currency. */
case class AcctState(recent: Seq[Long], spend: Map[String, Spend], lastBurstAlertMs: Long)
case class Alert(alert_id: String, account_id: String, rule: String, txn_id: String, event_time: Timestamp, detail: String)

/** Stateful rules per account, run by flatMapGroupsWithState. Alert ids are deterministic (rule + transaction), so writing
  * the same alert twice (after a retry or a recovery) can be recognised and ignored downstream. */
object Rules {
  val burstSize = 5; val burstWindowMs = 2000L; val spikeFactor = 10.0; val idleTimeoutMs = 30 * 60000L

  def apply(account: String, txns: Iterator[Tx], state: GroupState[AcctState]): Iterator[Alert] = {
    if (state.hasTimedOut) { state.remove(); return Iterator.empty }        // no events for 30 minutes of event time: forget
    var s = state.getOption.getOrElse(AcctState(Seq(), Map(), 0))
    val out = scala.collection.mutable.ArrayBuffer[Alert]()
    for (t <- txns.toSeq.sortBy(_.event_time.getTime)) {
      val ms = t.event_time.getTime; val amount = t.amount.doubleValue
      val latest = math.max(ms, s.recent.maxOption.getOrElse(ms))
      val recent = (s.recent :+ ms).filter(_ > latest - 10 * 60000L)               // keep 10 minutes: late events still find their neighbours
      // Every 2-second window that contains this event. Not only the one that ends here: a late event can complete a burst
      // whose other events came in an earlier batch.
      val near = recent.filter(end => end >= ms && end < ms + burstWindowMs).map(end => recent.count(x => x > end - burstWindowMs && x <= end)).max
      if (near >= burstSize && math.abs(ms - s.lastBurstAlertMs) > 60000L) {         // at most one burst alert a minute
        out += Alert(s"burst-${t.txn_id}", account, "burst", t.txn_id, t.event_time, s"$near transactions within 2 s")
        s = s.copy(lastBurstAlertMs = ms)
      }
      val past = s.spend.getOrElse(t.currency, Spend(0, 0))                          // an average only makes sense in one currency
      if (past.n >= 5 && amount > spikeFactor * (past.total / past.n))
        out += Alert(s"spike-${t.txn_id}", account, "spike", t.txn_id, t.event_time, f"amount $amount%.2f vs average ${past.total / past.n}%.2f")
      s = s.copy(recent = recent, spend = s.spend.updated(t.currency, Spend(past.n + 1, past.total + amount)))
    }
    state.update(s)
    val latest = s.recent.maxOption.getOrElse(0L)
    state.setTimeoutTimestamp(math.max(latest, state.getCurrentWatermarkMs()) + idleTimeoutMs)
    out.iterator
  }
}

/** The "external" alerting system, simulated on local files (no real service is called). Delivery fails transiently
  * (about 1 attempt in 4), so the sender retries with exponential backoff; the receiver de-duplicates by alert_id,
  * the idempotency key, as a well-designed API would. */
object Notifier {
  private val dir = new java.io.File("logs/notifier"); dir.mkdirs()
  private val received = new java.io.File(dir, "received.jsonl")
  private def receivedIds(): Set[String] =
    if (!received.exists) Set() else scala.io.Source.fromFile(received).getLines().map(_.split("\"")(3)).toSet
  case class Stats(var attempts: Int = 0, var retries: Int = 0, var delivered: Int = 0, var duplicates: Int = 0)

  def deliver(alerts: Seq[Alert]): Stats = synchronized {
    val st = Stats(); var seen = receivedIds()
    val w = new java.io.FileWriter(received, true)
    for (a <- alerts) {
      var attempt = 0; var done = false
      while (!done) {
        attempt += 1; st.attempts += 1
        val transient = attempt < 4 && math.abs((a.alert_id + attempt).hashCode) % 4 == 0      // simulated network error
        if (transient) { st.retries += 1; Thread.sleep(50L << attempt) }                     // backoff: 100, 200, 400 ms
        else {
          if (seen(a.alert_id)) st.duplicates += 1                                           // already received: ignore
          else { w.write(s"""{"alert_id":"${a.alert_id}","rule":"${a.rule}","account_id":"${a.account_id}"}""" + "\n"); seen += a.alert_id; st.delivered += 1 }
          done = true
        }
      }
    }
    w.close(); st
  }
}
